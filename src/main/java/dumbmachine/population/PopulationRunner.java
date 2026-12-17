package dumbmachine.population;

import dumbmachine.improvement.Improvement;
import dumbmachine.oracle.Oracle;
import dumbmachine.oracle.ProviderDiagnostics;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import dumbmachine.telemetry.SessionTelemetry;
import java.io.IOException;
import java.nio.channels.*;
import java.nio.file.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Population coordinator: one independent task per learner, each on its own JDBC connection.
 *  Global fair semaphores bound author, oracle and native generation concurrency (defaults 4, 8, 2).
 *  Exclusive process ownership via an OS file lock; stale RUNNING sessions are never replayed automatically. */
public final class PopulationRunner implements AutoCloseable {
    public record Limits(int authorConcurrency,int oracleConcurrency,int generationConcurrency){
        public Limits{
            if(authorConcurrency<1||authorConcurrency>32||oracleConcurrency<1||oracleConcurrency>64||generationConcurrency<1||generationConcurrency>16)
                throw new IllegalArgumentException("Invalid population concurrency limits");
        }
        public static Limits defaults(){return new Limits(4,8,2);}
    }
    @FunctionalInterface public interface SessionSource { Long create(Connection c, PopulationStore.Learner learner)throws Exception; }
    @FunctionalInterface public interface AuthorFactory { Improvement.Author author(Connection c, PopulationStore.Learner learner)throws Exception; }

    private final Path db;
    private FileLock fileLock;private FileChannel lockChannel;
    private Semaphore authorPermits,oraclePermits,generationPermits;
    private final ConcurrentHashMap<Long,AtomicBoolean> paused=new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long,String> states=new ConcurrentHashMap<>();
    private final AtomicBoolean stopped=new AtomicBoolean(),pauseAll=new AtomicBoolean();
    private final Object wakeup=new Object();
    private final List<Thread> threads=new CopyOnWriteArrayList<>();
    private volatile boolean started;
    public PopulationRunner(Path db){this.db=db;}

    public void start(long population,Limits limits,AuthorFactory authors,Oracle oracle,SessionSource sessions,
                      int recoverAuthorAttempts,Consumer<Improvement.Progress> updates)throws Exception{
        if(started)throw new IllegalStateException("Runner already started");
        // Complete migrations before spawning learner connections; no learner thread migrates.
        try(var c=Database.open(db)){Database.verify(c);}
        Path lock=db.resolveSibling(db.getFileName()+".population.lock");
        lockChannel=FileChannel.open(lock,StandardOpenOption.CREATE,StandardOpenOption.WRITE);
        try{fileLock=lockChannel.tryLock();}catch(OverlappingFileLockException e){fileLock=null;}
        if(fileLock==null){
            lockChannel.close();lockChannel=null;
            throw new IllegalStateException("Another population coordinator owns this database");
        }
        authorPermits=new Semaphore(Math.max(1,limits.authorConcurrency()),true);
        oraclePermits=new Semaphore(Math.max(1,limits.oracleConcurrency()),true);
        generationPermits=new Semaphore(Math.max(1,limits.generationConcurrency()),true);
        List<PopulationStore.Learner> learners;
        try(var c=Database.open(db)){
            learners=new PopulationStore(c).learners(population).stream().filter(PopulationStore.Learner::enabled).toList();
        }
        if(learners.isEmpty()){releaseLock();throw new SQLException("No enabled learners in population "+population);}
        started=true;
        for(var learner:learners){
            var thread=new Thread(()->learnerMain(learner,authors,oracle,sessions,recoverAuthorAttempts,updates),
                "population-learner-"+learner.id());
            thread.setDaemon(true);threads.add(thread);thread.start();
        }
    }
    /** Wait until every learner task has reached a terminal or parked state. */
    public void await()throws InterruptedException{
        for(Thread t:threads)t.join();
    }
    public void pause(long learner){
        paused.computeIfAbsent(learner,k->new AtomicBoolean()).set(true);
        synchronized(wakeup){wakeup.notifyAll();}
    }
    public void resume(long learner){
        var flag=paused.get(learner);if(flag!=null)flag.set(false);
        synchronized(wakeup){wakeup.notifyAll();}
    }
    public void pauseAll(){pauseAll.set(true);synchronized(wakeup){wakeup.notifyAll();}}
    public void resumeAll(){pauseAll.set(false);synchronized(wakeup){wakeup.notifyAll();}}
    public Map<Long,String> learnerStates(){return Map.copyOf(states);}
    public boolean paused(long learner){var f=paused.get(learner);return f!=null&&f.get();}

    private void learnerMain(PopulationStore.Learner learner,AuthorFactory authors,Oracle oracle,SessionSource sessions,
                             int recoverAuthorAttempts,Consumer<Improvement.Progress> updates){
        Connection c=null;
        int lockBudget=0;
        try{
            while(!stopped.get()){
                if(pauseAll.get()||pauseRequested(learner.id())){
                    states.put(learner.id(),"PAUSED");
                    if(c!=null){try{c.close();}catch(SQLException ignored){}}
                    waitWhilePaused(learner.id());
                    if(stopped.get())return;
                    c=null;continue;
                }
                if(c==null||!safe(c))c=Database.client(db);
                final Connection fc=c;
                var ps=new PopulationStore(fc);var loop=new Improvement(fc);
                states.put(learner.id(),"READY");
                Improvement.Author gatedAuthor=prompt->{
                    authorPermits.acquire();
                    try{return authors.author(fc,learner).propose(prompt);}finally{authorPermits.release();}
                };
                var gatedOracle=new Oracle(){
                    @Override public String version(){return oracle.version();}
                    @Override public dumbmachine.learning.EvidenceStore.Observation judge(dumbmachine.learning.EvidenceStore.Query q)throws Exception{
                        oraclePermits.acquire();
                        try{return oracle.judge(q);}finally{oraclePermits.release();}
                    }
                };
                Improvement.GenerationGate gate=new Improvement.GenerationGate(){
                    public <T> T call(java.util.concurrent.Callable<T> work)throws Exception{
                        generationPermits.acquire();
                        try{return work.call();}finally{generationPermits.release();}
                    }
                };
                String done=runLearnerUntilTerminal(fc,learner,ps,loop,gatedAuthor,gatedOracle,gate,sessions,recoverAuthorAttempts,updates,lockBudget);
                if("LOCK".equals(done)){
                    lockBudget++;
                    if(lockBudget>=8)return;
                    if(c!=null){try{c.close();}catch(SQLException ignored){}}c=null;
                    continue;
                }
                if(done!=null){states.put(learner.id(),done);return;}
                // Session ended parked without a pause flag (defensive): back off and re-check.
                states.put(learner.id(),"PAUSED");
                Thread.sleep(200);
            }
        }catch(InterruptedException e){
            Thread.currentThread().interrupt();
            states.put(learner.id(),"BLOCKED");
        }catch(Throwable failure){
            SessionTelemetry.error("learner.run",failure);
            String reason="Learner task failed: "+failure.getClass().getSimpleName();
            if(failure.getMessage()!=null&&!failure.getMessage().isBlank())reason+=": "+failure.getMessage();
            try(var c2=Database.client(db)){
                new PopulationStore(c2).state(learner.id(),"BLOCKED",reason);
            }catch(Exception ignored){}
            states.put(learner.id(),"BLOCKED");
        }finally{
            if(c!=null)try{c.close();}catch(SQLException ignored){}
            threads.remove(Thread.currentThread());
            synchronized(wakeup){wakeup.notifyAll();}
        }
    }
    private static boolean safe(Connection c){
        try{return c!=null&&!c.isClosed();}catch(SQLException e){return false;}
    }
    /** One pass over the learner's current work. Returns a terminal state, "LOCK" for a healed contention retry,
     *  or null when the learner parked on pause (outer loop re-checks the pause flag). */
    private String runLearnerUntilTerminal(Connection c,PopulationStore.Learner learner,PopulationStore ps,Improvement loop,
                             Improvement.Author gatedAuthor,Oracle gatedOracle,Improvement.GenerationGate gate,SessionSource sessions,
                             int recoverAuthorAttempts,Consumer<Improvement.Progress> updates,int lockBudget)throws Exception{
        while(!stopped.get()){
            Long sid=activeSession(c,learner);
            if(sid==null){
                if(cycleLimitReached(c,learner)){
                    ps.state(learner.id(),"COMPLETE","Learner cycle limit reached");
                    return "COMPLETE";
                }
                sid=sessions.create(c,learner);
                if(sid==null){
                    ps.state(learner.id(),"BLOCKED","No learning session could be created; import a training corpus first");
                    return "BLOCKED";
                }
            }
            var session=loop.get(sid);
            switch(session.state()){
                case "RUNNING" -> {
                    ps.state(learner.id(),"BLOCKED","Stale running session "+sid+" requires review; resume it explicitly");
                    return "BLOCKED";
                }
                case "BLOCKED" -> {
                    ps.state(learner.id(),"BLOCKED",session.detail());
                    return "BLOCKED";
                }
                case "READY","PAUSED" -> {
                    states.put(learner.id(),"RUNNING");
                    try{
                        runSession(c,learner,sid,loop,gatedAuthor,gatedOracle,gate,recoverAuthorAttempts,updates);
                    }catch(org.sqlite.SQLiteException busy){
                        if(!isLockContention(busy))throw busy;
                        if(lockBudget>=6)throw busy;
                        // Heal: keep the session resumable, drop the contended connection and park briefly.
                        Sql.update(c,"UPDATE improvement_sessions SET state='PAUSED',detail='Recovering from local SQLite lock contention' WHERE id=? AND state='BLOCKED'",sid);
                        SessionTelemetry.event("learner.lockWait",Map.of("learner",learner.id(),"session",sid,"wait",lockBudget));
                        Thread.sleep(200L*(lockBudget+1));
                        return "LOCK";
                    }
                    var after=loop.get(sid);
                    switch(after.state()){
                        case "COMPLETE" -> {
                            if(cycleLimitReached(c,learner)){
                                ps.state(learner.id(),"COMPLETE",after.detail());
                                return "COMPLETE";
                            }
                        }
                        case "PAUSED" -> {
                            ps.state(learner.id(),"PAUSED",after.detail());
                            states.put(learner.id(),"PAUSED");
                            // A budget-limited pause is terminal for this run: the coordinator ends so the operator
                            // can raise the shared spend cap. Resuming later continues the exact checkpoint without
                            // repeating paid work. User-initiated pauses stay parked and wait for resume.
                            return after.detail()!=null&&after.detail().startsWith(Improvement.BUDGET_LIMITED_PREFIX)?"PAUSED":null;
                        }
                        case "BLOCKED" -> {
                            ps.state(learner.id(),"BLOCKED",after.detail());
                            return "BLOCKED";
                        }
                        default -> {
                            ps.state(learner.id(),after.state(),after.detail());
                            return after.state();
                        }
                    }
                }
                default -> {
                    ps.state(learner.id(),"BLOCKED","Session "+sid+" is not resumable: "+session.state());
                    return "BLOCKED";
                }
            }
        }
        return "PAUSED";
    }
    /** SQLite writes serialize in WAL; local lock contention is safe to retry with bounded backoff. */
    static boolean isLockContention(Throwable failure){
        for(Throwable t=failure;t!=null;t=t.getCause()){
            if(t instanceof org.sqlite.SQLiteException sq){
                String m=Objects.toString(sq.getMessage(),"");
                return m.contains("locked")||m.contains("busy");
            }
            if(t instanceof SQLException sq){
                String m=Objects.toString(sq.getMessage(),"");
                if(m.contains("locked")||m.contains("busy")||sq.getErrorCode()==5||sq.getErrorCode()==6)return true;
            }
        }
        return false;
    }
    private boolean pauseRequested(long learner){
        var flag=paused.get(learner);return flag!=null&&flag.get();
    }
    /** Run the resumable session loop, retrying only safe transient SQLite lock contention. */
    private void runSession(Connection c,dumbmachine.population.PopulationStore.Learner learner,long sid,Improvement loop,
                             Improvement.Author gatedAuthor,Oracle gatedOracle,Improvement.GenerationGate gate,
                             int recoverAuthorAttempts,Consumer<Improvement.Progress> updates)throws Exception{
        int retries=0;
        while(true){
            try{
                BooleanSupplier pause=()->stopped.get()||pauseAll.get()||pauseRequested(learner.id());
                loop.run(sid,gatedAuthor,gatedOracle,pause,p->{
                    states.put(learner.id(),p.state());
                    updates.accept(p);
                },recoverAuthorAttempts,gate);
                return;
            }catch(Exception failure){
                if(retries>=4||!isLockContention(failure))throw failure;
                retries++;
                SessionTelemetry.event("learner.contention",Map.of("learner",learner.id(),"session",sid,"attempt",retries));
                // Leave the session resumable so the retry can re-enter at the same checkpoint.
                Sql.update(c,"UPDATE improvement_sessions SET state='PAUSED',detail='Recovering from local SQLite lock contention' WHERE id=? AND state='BLOCKED'",sid);
                try{Thread.sleep(100L*(1L<<retries));}catch(InterruptedException e){Thread.currentThread().interrupt();throw e;}
            }
        }
    }
    private void waitWhilePaused(long learner)throws InterruptedException{
        synchronized(wakeup){
            while(!stopped.get()&&(pauseAll.get()||pauseRequested(learner)))wakeup.wait(500);
        }
    }
    /** The latest owned session is authoritative: READY/PAUSED resume, BLOCKED/RUNNING surface for review. */
    private static Long activeSession(Connection c,PopulationStore.Learner learner)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT id,state FROM improvement_sessions WHERE learner_id=? ORDER BY id DESC LIMIT 1",learner.id());var r=p.executeQuery()){
            if(r.next()&&!r.getString(2).equals("COMPLETE"))return r.getLong(1);
        }
        return null;
    }
    private static long finishedCycles(Connection c,long learner)throws SQLException{
        return Sql.number(c,"SELECT COUNT(*) FROM improvement_cycles cy JOIN improvement_sessions s ON s.id=cy.session_id WHERE s.learner_id=? AND cy.outcome IS NOT NULL",learner);
    }
    private static boolean cycleLimitReached(Connection c,PopulationStore.Learner learner)throws SQLException{
        return learner.cycleLimit()>0&&finishedCycles(c,learner.id())>=learner.cycleLimit();
    }
    private void releaseLock()throws java.io.IOException{
        if(fileLock!=null){try{fileLock.release();}catch(ClosedChannelException ignored){}
            FileChannel channel=lockChannel;
            if(channel!=null&&channel.isOpen())channel.close();
            Path lock=db.resolveSibling(db.getFileName()+".population.lock");
            try{Files.deleteIfExists(lock);}catch(IOException ignored){}
            fileLock=null;lockChannel=null;
        }
    }
    @Override public void close()throws Exception{
        if(!started)return;
        stopped.set(true);
        synchronized(wakeup){wakeup.notifyAll();}
        for(Thread t:threads)t.join(5000);
        releaseLock();started=false;
    }
}
