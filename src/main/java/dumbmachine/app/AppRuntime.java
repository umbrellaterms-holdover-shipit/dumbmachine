package dumbmachine.app;

import dumbmachine.telemetry.LiveTelemetry;
import dumbmachine.telemetry.SessionTelemetry;

import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * STARTUP_RELIABILITY P0: explicit bounded execution domains for the application. The previous
 * single shared "foundation-diagnostics" executor let one long job (a continuous learning run, a
 * foundation check, a stalled read) starve every other screen's UI reads and diagnostics.
 *
 * <ul>
 *   <li><b>init</b> (1 thread) — the one-time database lifecycle/migration ({@link DbInit}).</li>
 *   <li><b>reads</b> (2 threads) — ordinary read-only UI/diagnostic tasks; never blocked by
 *       imports, learning or migration.</li>
 *   <li><b>tasks</b> (1 thread) — long user-initiated foreground work: imports, invalidate/reparent
 *       writes, generation/export, benchmarks. Serialized, bounded queue.</li>
 *   <li><b>learning</b> (1 thread) — continuous coordinator runs only; a full queue here can never
 *       hide a UI read. {@link dumbmachine.learning.LearningLock} still forbids two coordinators.</li>
 * </ul>
 *
 * <p>Every domain is instrumented: submit/start/finish/fail with task name, executor, queue age,
 * duration and thread; queue depth and active count are exported as live gauges so a blocked or
 * saturated worker is visible in telemetry instead of silently swallowing work.
 */
public final class AppRuntime {
    public final ExecutorService init;
    public final ExecutorService reads;
    public final ExecutorService tasks;
    public final ExecutorService learning;
    public final DbInit database;

    private AppRuntime(ExecutorService init,ExecutorService reads,ExecutorService tasks,
                       ExecutorService learning,DbInit database){
        this.init=init;this.reads=reads;this.tasks=tasks;this.learning=learning;this.database=database;
    }

    /** Real application runtime: named bounded pools + asynchronous one-time database init. */
    public static AppRuntime create(Path dbPath){
        var init=pool("app-init",1,16);
        var reads=pool("app-reads",2,64);
        var tasks=pool("app-tasks",1,64);
        var learning=pool("app-learning",1,16);
        var database=new DbInit(dbPath,init);
        return new AppRuntime(init,reads,tasks,learning,database);
    }

    /** Compatibility seam for existing offline smokes/tests: every domain funnels to the given
     *  executor (preserving the historical single-worker behavior those tests assert) and the
     *  database readiness completes synchronously against the given path. */
    public static AppRuntime single(Executor shared,Path dbPath){
        ExecutorService noop=new NoShutdown();
        var database=new DbInit(dbPath,Runnable::run);
        database.runNow();
        return new AppRuntime(noop,wrap("shared",shared),wrap("shared",shared),
            wrap("shared",shared),database);
    }

    /** Blocking wait for database readiness (tests/embedded). */
    public DbInit.Snapshot awaitDatabase(){return database.runNow();}

    public void shutdown(){
        for(var e:new ExecutorService[]{init,reads,tasks,learning}){
            if(e instanceof NoShutdown)continue;
            try{e.shutdownNow();}catch(Throwable ignored){/* compat wrappers may not own shutdown */}
        }
    }

    private static ExecutorService pool(String name,int threads,int queueCap){
        var inner=new ThreadPoolExecutor(threads,threads,60,TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(queueCap),namedThreads(name));
        inner.allowCoreThreadTimeOut(true);
        return instrument(name,inner,queueCap);
    }

    /** Wrap any executor with instrumentation (used for the compatibility seam). */
    public static ExecutorService wrap(String name,Executor delegate){
        return instrument(name,new AbstractExecutorService(){
            public void execute(Runnable r){
                delegate.execute(r);
            }
            public void shutdown(){throw new UnsupportedOperationException();}
            public java.util.List<Runnable> shutdownNow(){throw new UnsupportedOperationException();}
            public boolean isShutdown(){return false;}
            public boolean isTerminated(){return false;}
            public boolean awaitTermination(long t,TimeUnit u){return false;}
        },-1);
    }

    private static ThreadFactory namedThreads(String name){
        return r->{var t=new Thread(r,name);t.setDaemon(true);return t;};
    }

    /** Instrumented ExecutorService: emits task.submit/start/end/fail with queue age + duration
     *  and maintains queue-depth/active gauges in {@link LiveTelemetry}. Bounded queues reject
     *  with a clear error (fail closed) instead of growing without limit. */
    private static ExecutorService instrument(String name,ExecutorService inner,int queueCap){
        return new AbstractExecutorService(){
            private final AtomicInteger queued=new AtomicInteger();
            private final AtomicInteger active=new AtomicInteger();
            private final AtomicLong submitted=new AtomicLong();
            private final AtomicLong failed=new AtomicLong();
            {LiveTelemetry.setCounter("executor."+name+".queued",0);LiveTelemetry.setCounter("executor."+name+".active",0);}

            @Override public void execute(Runnable command){
                // Note: deliberately NO compile-time JavaFX reference (headless groups run without
                // the toolkit); names come from the already-loaded class metadata.
                var cls=command.getClass();
                String taskName=cls.getName().startsWith("javafx.")?"javafx-task":cls.getSimpleName();
                if(taskName.isEmpty())taskName=cls.getName();
                final String name0=taskName;
                long enqueue=System.nanoTime();
                int depth=queued.incrementAndGet();
                LiveTelemetry.setCounter("executor."+name+".queued",depth);
                submitted.incrementAndGet();
                try{
                    inner.execute(()->{
                        long queueAgeMs=(System.nanoTime()-enqueue)/1_000_000;
                        queued.decrementAndGet();
                        int running=active.incrementAndGet();
                        LiveTelemetry.setCounter("executor."+name+".queued",queued.get());
                        LiveTelemetry.setCounter("executor."+name+".active",running);
                        long startNanos=System.nanoTime();
                        String thread=Thread.currentThread().getName();
                        SessionTelemetry.event("task.start",Map.of("executor",name,"task",name0,
                            "queueAgeMs",queueAgeMs,"thread",thread));
                        try{
                            command.run();
                            SessionTelemetry.event("task.end",Map.of("executor",name,"task",name0,
                                "durationMs",(System.nanoTime()-startNanos)/1_000_000,"outcome","ok"));
                        }catch(Throwable failure){
                            failed.incrementAndGet();
                            LiveTelemetry.count("task.failed",1);
                            SessionTelemetry.event("task.fail",Map.of("executor",name,"task",name0,
                                "durationMs",(System.nanoTime()-startNanos)/1_000_000,
                                "error",String.valueOf(failure)));
                            throw failure;
                        }finally{
                            int left=active.decrementAndGet();
                            LiveTelemetry.setCounter("executor."+name+".active",left);
                            LiveTelemetry.setCounter("executor."+name+".queued",queued.get());
                        }
                    });
                }catch(java.util.concurrent.RejectedExecutionException rejected){
                    queued.decrementAndGet();
                    LiveTelemetry.setCounter("executor."+name+".queued",queued.get());
                    LiveTelemetry.count("task.rejected",1);
                    SessionTelemetry.event("task.rejected",Map.of("executor",name,"task",name0,
                        "queueCap",queueCap,"error","queue full — work refused (fail closed)"));
                    throw rejected;
                }
            }
            @Override public void shutdown(){inner.shutdown();}
            @Override public java.util.List<Runnable> shutdownNow(){return inner.shutdownNow();}
            @Override public boolean isShutdown(){return inner.isShutdown();}
            @Override public boolean isTerminated(){return inner.isTerminated();}
            @Override public boolean awaitTermination(long t,TimeUnit u)throws InterruptedException{
                return inner.awaitTermination(t,u);
            }
        };
    }

    /** Placeholder ExecutorService for domains the compatibility seam does not own. */
    private static final class NoShutdown extends AbstractExecutorService{
        public void execute(Runnable r){r.run();}
        public void shutdown(){}
        public java.util.List<Runnable> shutdownNow(){return java.util.List.of();}
        public boolean isShutdown(){return true;}
        public boolean isTerminated(){return true;}
        public boolean awaitTermination(long t,TimeUnit u){return true;}
    }
}
