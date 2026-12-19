package dumbmachine.population;

import dumbmachine.persistence.Sql;
import dumbmachine.telemetry.SessionTelemetry;
import java.sql.*;
import java.util.*;

/** Durable learner population: shared budget/cap, per-learner head, seeds and offsets.
 *  The existing quick-learning lineage is adopted into learner 1 without changing session IDs or charges. */
public final class PopulationStore {
    public static final String QUICK_SESSION_KEY="quick-learning-session";
    private static final String ADOPTED_KEY="population.adopted";
    private static final String LEARNER_COUNT_KEY="population.learnerCount";
    public static final int DEFAULT_LEARNER_COUNT=4;
    public record Population(long id,String name,String state,long totalCapMicros,long seed){}
    public record Budget(long totalCapMicros,long authorCapMicros,long oracleCapMicros){}
    public record Learner(long id,long population,String name,long currentVersion,long seed,int offset,
                           int cycleLimit,boolean enabled,String state,String detail,String contextKey){}
    private final Connection c;
    public PopulationStore(Connection c){this.c=c;}

    public Population defaultPopulation()throws SQLException{
        try(var p=Sql.prepare(c,"SELECT id,name,state,total_cap_micros,seed FROM populations ORDER BY id LIMIT 1");var r=p.executeQuery()){
            if(!r.next())throw new SQLException("No population configured; run migrations");
            return new Population(r.getLong(1),r.getString(2),r.getString(3),r.getLong(4),r.getLong(5));
        }
    }
    public Budget budget(long population)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT total_cap_micros,author_cap_micros,oracle_cap_micros FROM populations WHERE id=?",population);var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Unknown population "+population);
            return new Budget(r.getLong(1),r.getLong(2),r.getLong(3));
        }
    }
    public void setBudget(long population,long totalCap,long authorCap,long oracleCap)throws SQLException{
        if(totalCap< -1||authorCap< -1||oracleCap< -1)throw new IllegalArgumentException("Caps must be -1 (unlimited) or non-negative");
        if(totalCap>=0&&authorCap>=0&&authorCap>totalCap)throw new IllegalArgumentException("Author cap cannot exceed the total cap");
        if(totalCap>=0&&oracleCap>=0&&oracleCap>totalCap)throw new IllegalArgumentException("Oracle cap cannot exceed the total cap");
        Sql.update(c,"UPDATE populations SET total_cap_micros=?,author_cap_micros=?,oracle_cap_micros=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",totalCap,authorCap,oracleCap,population);
    }
    public Learner getLearner(long id)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT id,population_id,name,current_version,seed,corpus_offset,cycle_limit,enabled,state,detail,context_key FROM learners WHERE id=?",id);var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Unknown learner "+id);
            return learner(r);
        }
    }
    public List<Learner> learners(long population)throws SQLException{
        var out=new ArrayList<Learner>();
        try(var p=Sql.prepare(c,"SELECT id,population_id,name,current_version,seed,corpus_offset,cycle_limit,enabled,state,detail,context_key FROM learners WHERE population_id=? ORDER BY id",population);var r=p.executeQuery()){
            while(r.next())out.add(learner(r));
        }
        return List.copyOf(out);
    }
    public Learner defaultLearner()throws SQLException{
        var learners=learners(defaultPopulation().id());
        if(learners.isEmpty())throw new SQLException("Default population has no learners");
        return learners.get(0);
    }
    private static Learner learner(ResultSet r)throws SQLException{
        return new Learner(r.getLong(1),r.getLong(2),r.getString(3),r.getLong(4),r.getLong(5),r.getInt(6),
            r.getInt(7),r.getInt(8)!=0,r.getString(9),r.getString(10),r.getString(11));
    }
    private static Long quickLearningSession(Connection c)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT value FROM settings WHERE key=?",QUICK_SESSION_KEY);var r=p.executeQuery()){
            return r.next()?Long.valueOf(r.getString(1)):null;
        }
    }
    /** Move the legacy single-lineage head into learner 1 exactly once.
     *  Historical session rows keep their IDs and learner_id stays null (ownership cannot be inferred safely). */
    public void adoptLegacy()throws SQLException{
        Sql.transaction(c,()->{adoptLegacyInTransaction();return null;});
    }
    public void adoptLegacyInTransaction()throws SQLException{
        if(c.getAutoCommit())throw new SQLException("Transaction required");
        if(Sql.number(c,"SELECT COUNT(*) FROM settings WHERE key=?",ADOPTED_KEY)!=0){
            // Report an unexpected stale head rather than silently falling back to the root.
            // Compare the durable adoption provenance with the session's OWNING learner (the lineage that
            // adopted at migration); unrelated current heads legitimately diverge and are not stale.
            Long session=quickLearningSession(c);
            if(session!=null){
                long owner=Sql.number(c,"SELECT COALESCE((SELECT learner_id FROM improvement_sessions WHERE id=?),0)",session);
                if(owner!=0){
                    long sessionHead=Sql.number(c,"SELECT COALESCE((SELECT current_version FROM improvement_sessions WHERE id=?),0)",session);
                    long learnerHead=Sql.number(c,"SELECT COALESCE((SELECT current_version FROM learners WHERE id=?),0)",owner);
                    if(sessionHead!=0&&sessionHead!=learnerHead)
                        SessionTelemetry.event("population.staleAdoption",Map.of("session",session,"owner",owner,"sessionHead",sessionHead,"learnerHead",learnerHead));
                }
            }
            return;
        }
        Long session=quickLearningSession(c);
        if(session!=null){
            try(var p=Sql.prepare(c,"SELECT current_version,seed,corpus_offset FROM improvement_sessions WHERE id=?",session);var r=p.executeQuery()){
                if(r.next()){
                    Sql.update(c,"UPDATE learners SET current_version=?,seed=?,corpus_offset=?,updated_at=CURRENT_TIMESTAMP WHERE id=?"
                        ,r.getLong(1),r.getLong(2),r.getInt(3),defaultLearner().id());
                    SessionTelemetry.event("population.adopted",Map.of("session",session,"head",r.getLong(1)));
                }
            }
        }
        Sql.update(c,"INSERT OR IGNORE INTO settings(key,value) VALUES(?,?)",ADOPTED_KEY,"1");
    }
    /** Configured population size: default four, persisted when the operator changes it. Zero leaves a trailing zero. */
    public int configuredLearnerCount()throws SQLException{
        try(var p=Sql.prepare(c,"SELECT value FROM settings WHERE key=?",LEARNER_COUNT_KEY);var r=p.executeQuery()){
            return r.next()?Math.max(0,Integer.parseInt(r.getString(1))):DEFAULT_LEARNER_COUNT;
        }
    }
    public void setLearnerCount(int count)throws SQLException{
        if(count<0||count>64)throw new IllegalArgumentException("Learner count must be 0–64");
        Sql.update(c,"INSERT INTO settings(key,value) VALUES(?,?) ON CONFLICT(key) DO UPDATE SET value=excluded.value",LEARNER_COUNT_KEY,Integer.toString(count));
    }
    /** Add learners up to the configured count, forking the adopted population head with distinct seeds.
     *  New learners are registered under the current learning context so their heads stay readable. */
    public List<Learner> ensureLearnerCount()throws SQLException{
        return Sql.transaction(c,()->{
            // Legacy adoption must complete before additional learners fork, so their parent is the adopted head.
            adoptLegacyInTransaction();
            var population=defaultPopulation();var existing=learners(population.id());
            if(existing.isEmpty())throw new SQLException("Default population has no learners");
            int target=configuredLearnerCount();
            long forkParent=existing.get(0).currentVersion();
            String contextKey=new dumbmachine.learning.LearningContext(c).current();
            for(int i=existing.size();target>existing.size()&&i<target;i++){
                long seed=population.seed()+i;
                long id=Sql.insert(c,"INSERT INTO learners(population_id,name,current_version,seed,corpus_offset,cycle_limit,enabled,state,detail,context_key) VALUES(?,?,?,?,?,0,1,'READY','Forked from the population head',?) RETURNING id",population.id(),"Learner "+(i+1),forkParent,seed,0,contextKey);
                SessionTelemetry.event("learner.forked",Map.of("learner",id,"parent",forkParent,"origin",isAdopted()?"adopted-legacy-head":"root","context",contextKey));
            }
            return learners(population.id());
        });
    }
    private boolean isAdopted()throws SQLException{
        return Sql.number(c,"SELECT COUNT(*) FROM settings WHERE key=?",ADOPTED_KEY)!=0;
    }
    /** Region check: the learner's head belongs to the learning context that forked it; a write
     *  targeting a learner whose context was invalidated is refused so stale state can never be
     *  modified. Call inside the write transaction before committing. */
    public void requireCurrentContext(long learnerId)throws SQLException{
        String key;
        try(var p=Sql.prepare(c,"SELECT context_key FROM learners WHERE id=?",learnerId);var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Unknown learner "+learnerId);
            key=r.getString(1);
        }
        String now=new dumbmachine.learning.LearningContext(c).current();
        if(!now.equals(key))
            throw new IllegalStateException("Learner "+learnerId+" belongs to learning context "+key+" but the current context is "+now
                +"; invalidated heads are frozen history and cannot be written");
    }
    /** Explicit non-destructive recovery: reparent an idle learner to a chosen sealed version.
     *  Refused while the learner still has an active (READY/RUNNING/PAUSED/BLOCKED) session. */
    public void forkLearnerFromVersion(long learnerId,long version)throws SQLException{
        Sql.transaction(c,()->{
            if(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",version)!=1)
                throw new IllegalArgumentException("Choose an existing sealed grammar version");
            requireCurrentContext(learnerId);
            if(Sql.number(c,"SELECT COUNT(*) FROM improvement_sessions WHERE learner_id=? AND state IN ('READY','RUNNING','PAUSED','BLOCKED')",learnerId)!=0)
                throw new IllegalStateException("Learner has an active session; end or finish it before reparenting");
            Sql.update(c,"UPDATE learners SET current_version=?,seed=(SELECT seed FROM learners WHERE id=?),updated_at=CURRENT_TIMESTAMP WHERE id=?",version,learnerId,learnerId);
            SessionTelemetry.event("learner.recovered",Map.of("learner",learnerId,"version",version,"origin","explicit-recovery"));
            return null;
        });
    }
    public long addLearner(String name,long version,long seed,int cycleLimit)throws SQLException{
        return addLearner(defaultPopulation().id(),name,version,seed,cycleLimit);
    }
    public long addLearner(long population,String name,long version,long seed,int cycleLimit)throws SQLException{
        return Sql.transaction(c,()->{
            if(name==null||name.isBlank()||seed<0||cycleLimit<0||cycleLimit>100)
                throw new IllegalArgumentException("Invalid learner configuration");
            if(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",version)!=1)throw new SQLException("Unknown head version");
            String contextKey=new dumbmachine.learning.LearningContext(c).current();
            return Sql.insert(c,"INSERT INTO learners(population_id,name,current_version,seed,corpus_offset,cycle_limit,enabled,state,detail,context_key) VALUES(?,?,?,?,?,?,1,'READY','',?) RETURNING id",population,name,version,seed,0,cycleLimit,contextKey);
        });
    }
    /** Promotion updates only this learner's head, fenced to the current learning context. */
    public void setHead(long learner,long version)throws SQLException{
        Sql.transaction(c,()->{setHeadInTransaction(learner,version);return null;});
    }
    public void setHeadInTransaction(long learner,long version)throws SQLException{
        if(c.getAutoCommit())throw new SQLException("Transaction required");
        requireCurrentContext(learner);
        if(Sql.update(c,"UPDATE learners SET current_version=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",version,learner)!=1)
            throw new SQLException("Unknown learner");
    }
    public void state(long learner,String value,String detail)throws SQLException{
        Sql.transaction(c,()->{
            requireCurrentContext(learner);
            if(Sql.update(c,"UPDATE learners SET state=?,detail=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",value,detail==null?"":detail,learner)!=1)
                throw new SQLException("Unknown learner");
            return null;
        });
        SessionTelemetry.event("learner.state",Map.of("learner",learner,"state",value,"detail",detail));
    }
    /** Population-scoped RUNNING guard: legacy unowned sessions still count, but sessions of other populations do not. */
    public long runningSessions(long population)throws SQLException{
        return Sql.number(c,"SELECT COUNT(*) FROM improvement_sessions WHERE state='RUNNING' AND (learner_id IS NULL OR learner_id IN (SELECT id FROM learners WHERE population_id=?))",population);
    }
}
