package dumbmachine.app;

import dumbmachine.learning.SessionBudget;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import dumbmachine.telemetry.LiveTelemetry;
import dumbmachine.telemetry.SessionTelemetry;

import java.nio.file.Path;
import java.sql.Connection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;

/**
 * STARTUP_RELIABILITY P0: one application-database lifecycle — initialize/migrate/verify EXACTLY
 * once per launch, on a dedicated background path, with a visible readiness state machine.
 *
 * <p>State machine: {@code OPENING → (MIGRATING →) LOADING → READY | EMPTY}, or
 * {@code FAILED} with an actionable reason. Every transition carries elapsed times and is emitted
 * to both telemetry channels ({@link SessionTelemetry} JSONL and {@link LiveTelemetry} stage
 * spans), so a legitimately long startup migration shows its exact operation ("migrating schema
 * v34→v35, step 1/1, 12.3s elapsed") instead of a blank placeholder — never a fake percentage.
 *
 * <p>After this completes, all ordinary reads and workers use lightweight non-migrating
 * connections ({@code Database.client}); they never acquire the migration writer lock per poll.
 * Readiness of the CORPUS is separate from learning state: {@code Start} stays disabled until
 * {@link State#READY} with a verified, readable session budget (fail closed).
 */
public final class DbInit {
    public enum State { OPENING, MIGRATING, LOADING, READY, EMPTY, FAILED }

    /** Immutable readiness snapshot; {@code sentences}/{@code tokens} are the last VERIFIED
     *  metadata (never rendered as zero while unknown). */
    public record Snapshot(State state, long schemaFrom, long schemaTo, String migrationDetail,
                           long sentences, long tokens, int budgetLimit, long budgetConsumed,
                           boolean budgetReadable, long startedAtMs, long elapsedMs, long verifiedAtMs,
                           String error, Path dbPath) {
        /** True once the corpus/database is verified usable for ordinary reads and learning. */
        public boolean ready(){return state==State.READY;}
        public boolean finished(){return state==State.READY||state==State.EMPTY||state==State.FAILED;}
    }

    private final Path dbPath;
    private final Executor initExecutor;
    private final AtomicReference<Snapshot> snapshot=new AtomicReference<>(initial());
    private final List<java.util.function.Consumer<Snapshot>> listeners=new CopyOnWriteArrayList<>();
    private final CompletableFuture<Snapshot> done=new CompletableFuture<>();
    private final java.util.concurrent.atomic.AtomicBoolean runOnce=new java.util.concurrent.atomic.AtomicBoolean(false);
    private volatile boolean started;

    private static Snapshot initial(){
        return new Snapshot(State.OPENING,0,0,null,-1,-1,0,0,false,
            System.currentTimeMillis(),0,0,null,null);
    }

    public DbInit(Path dbPath,Executor initExecutor){
        this.dbPath=dbPath.toAbsolutePath().normalize();
        this.initExecutor=initExecutor;
    }

    public Path dbPath(){return dbPath;}
    public Snapshot snapshot(){return snapshot.get();}
    /** Completion stage resolving with the terminal snapshot (also on FAILED). */
    public CompletableFuture<Snapshot> whenDone(){return done;}
    /** Observe every subsequent snapshot (called on the init thread; UI callers must hop to FX). */
    public void addListener(java.util.function.Consumer<Snapshot> l){listeners.add(l);}

    /** Kick off initialization exactly once (idempotent). */
    public synchronized void start(){
        if(started)return;
        started=true;
        initExecutor.execute(this::run);
    }

    /** Synchronous variant for tests/embedded use: waits for the one-shot initialization. */
    public Snapshot runNow(){start();return done.join();}

    private void run(){
        if(!runOnce.compareAndSet(false,true))return;
        long t0=System.currentTimeMillis();
        try{
            publish(new Snapshot(State.OPENING,0,0,null,-1,-1,0,0,false,t0,0,0,null,dbPath));
            SessionTelemetry.event("db.init.begin",Map.of("path",dbPath.toString()));
            // STARTUP_RELIABILITY acceptance pacing (default 0 = no change): stretches the honest
            // OPENING window so the real-app smoke can deterministically observe that Start stays
            // gated while readiness is unknown, on any machine speed. Migration/readiness work and
            // every journal event run unmodified.
            long gateMs=Long.getLong("dumbmachine.db.gateMs",0);
            if(gateMs>0)Thread.sleep(gateMs);
            // The ONLY migrating open in the application lifecycle. Steps report through the
            // listener; the heartbeat keeps beating independently the whole time.
            long[] from={-1};long[] to={-1};
            long openStart=System.currentTimeMillis();
            try(var c=Database.open(dbPath,(version,index,total)->{
                if(from[0]<0)from[0]=version-1;
                to[0]=version;
                long elapsed=System.currentTimeMillis()-openStart;
                String detail="migrating schema v"+(version-1)+"→v"+version+" (step "+index+"/"+total+")";
                publish(new Snapshot(State.MIGRATING,version-1,version,detail+" · "+(elapsed/1000)+"s",
                    -1,-1,0,0,false,t0,elapsed,0,null,dbPath));
                SessionTelemetry.event("db.migrate.step",Map.of("version",version,"index",index,"total",total,"elapsedMs",elapsed));
            })){
                long openMs=System.currentTimeMillis()-openStart;
                LiveTelemetry.count("db.open",1);

                publish(new Snapshot(State.LOADING,to[0]>=0?from[0]:-1,to[0]>=0?to[0]:-1,"reading corpus metadata",
                    -1,-1,0,0,false,t0,System.currentTimeMillis()-t0,0,null,dbPath));
                Database.verify(c);
                // ---- metadata load: corpus counts + readable budget (fail closed on unread) ----
                long sentences=Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'");
                long tokens=Sql.number(c,"SELECT COUNT(*) FROM tokens");
                int budgetLimit;long budgetConsumed;boolean budgetReadable=true;
                try{
                    var s=new SessionBudget(c).snapshot();
                    budgetLimit=s.limit();budgetConsumed=s.consumed();
                }catch(Exception budgetFailure){
                    budgetLimit=0;budgetConsumed=0;budgetReadable=false;
                    SessionTelemetry.event("db.init.budgetUnreadable",
                        Map.of("error",String.valueOf(budgetFailure.getMessage())));
                }
                State terminal=(sentences>0)?State.READY:State.EMPTY;

                long elapsed=System.currentTimeMillis()-t0;
                var snap=new Snapshot(terminal,to[0]>=0?from[0]:-1,to[0]>=0?to[0]:-1,null,
                    sentences,tokens,budgetLimit,budgetConsumed,budgetReadable,t0,elapsed,System.currentTimeMillis(),
                    null,dbPath);
                publish(snap);
                LiveTelemetry.count("db.init.completed",1);
                SessionTelemetry.event("db.init.done",Map.of(
                    "state",terminal.toString(),"openMs",openMs,"totalMs",elapsed,
                    "schemaFrom",Math.max(from[0],0),"schemaTo",Math.max(to[0],Math.max(from[0],0)),
                    "sentences",sentences,"tokens",tokens,"budgetReadable",budgetReadable));
                done.complete(snap);
                return;
            }
        }catch(Throwable failure){
            long elapsed=System.currentTimeMillis()-t0;
            String reason=String.valueOf(failure.getMessage()==null?failure.toString():failure.getMessage());
            var snap=new Snapshot(State.FAILED,-1,-1,null,-1,-1,0,0,false,t0,elapsed,0,reason,dbPath);

            publish(snap);
            LiveTelemetry.count("db.init.failed",1);
            SessionTelemetry.event("db.init.failed",Map.of("error",reason,"elapsedMs",elapsed));
            done.complete(snap);
        }
    }

    private void publish(Snapshot s){
        snapshot.set(s);
        for(var l:listeners){
            try{l.accept(s);}catch(Throwable listenerFailure){
                SessionTelemetry.error("db.init.listener",listenerFailure);
            }
        }
    }
}
