package dumbmachine.learning;

import dumbmachine.persistence.Sql;
import dumbmachine.population.PopulationStore;
import dumbmachine.production.GrammarStore;
import dumbmachine.telemetry.SessionTelemetry;
import java.sql.*;
import java.util.*;

/** Durable invalidation context (mandate §5 / plan §6). The epoch lives in the settings
 *  table under {@link #EPOCH_KEY}; every dm_v2 table and learner head is scoped by a
 *  {@code context_key} of the form {@code ctx-<epoch>}.
 *  <p>Reset ("Invalidate learning / Start fresh") increments the epoch, archives current
 *  learned state to {@code quarantine_history} under the old context and forks fresh
 *  sealed active heads for every learner from the preserved root under the new context.
 *  Corpus, provenance, settings, Chat and ledger rows are preserved byte-identical; old
 *  learned rows stay durable but are never read by the fresh context. A writer that
 *  captured an older context fails its region check and can never write into fresh
 *  learning state. */
public final class LearningContext {
    public static final String EPOCH_KEY="learning.context.epoch";
    public static final String DEFAULT_CONTEXT="ctx-0";
    private final Connection c;
    public LearningContext(Connection c){this.c=c;}

    public static String context(long epoch){return "ctx-"+epoch;}

    /** Current monotonic epoch (0 when the settings row is absent). */
    public long epoch()throws SQLException{
        try(var p=Sql.prepare(c,"SELECT value FROM settings WHERE key=?",EPOCH_KEY);var r=p.executeQuery()){
            return r.next()?Long.parseLong(r.getString(1)):0L;
        }
    }
    /** Current context key of this database. */
    public String current()throws SQLException{return context(epoch());}

    /** Capture the current context so a later {@link #fence(String)} can detect invalidation. */
    public String capture()throws SQLException{return current();}

    /** Region check for writers: throws when the writer's captured context is not the
     *  context now current (the learning context was invalidated after capture). A stale
     *  writer therefore records results as history only and can never write into fresh
     *  learning state. Call before every durable write in a worker session. */
    public void fence(String captured)throws SQLException{
        if(captured==null||captured.isBlank())throw new IllegalStateException("No learning context captured by the writer");
        String now=current();
        if(!now.equals(captured))
            throw new IllegalStateException("Learning context invalidated: writer captured "+captured+" but current is "+now
                +"; result records as history only, never into fresh learning");
    }

    public record Reset(long epoch,String contextKey,long previousEpoch,List<Long> freshHeads,int archivedRows){}

    /** Invalidate learning and start fresh. Archives current learned state (learner heads,
     *  in-flight learner states, unsealed authored work) to {@code quarantine_history} under
     *  the old context, then forks a fresh sealed head for every learner from the preserved
     *  root under the new context. No rows are deleted; corpus and provenance stay untouched. */
    public Reset reset(String reason)throws SQLException{
        return Sql.transaction(c,()->resetInTransaction(reason));
    }
    public Reset resetInTransaction(String reason)throws SQLException{
        if(c.getAutoCommit())throw new SQLException("Transaction required");
        long previous=epoch();
        long next=Math.addExact(previous,1);
        String oldKey=context(previous),newKey=context(next);
        var store=new GrammarStore(c);
        long root=store.root();
        var ps=new PopulationStore(c);
        var fresh=new ArrayList<Long>();
        int archived=0;
        String detailSuffix=(reason==null||reason.isBlank())?"":" · "+reason;
        for(var learner:ps.learners(ps.defaultPopulation().id())){
            Sql.update(c,"INSERT INTO quarantine_history(context_key,kind,ref_id,detail) VALUES(?,?,?,?)",
                oldKey,"LEARNER_HEAD",learner.id(),"head version "+learner.currentVersion()+detailSuffix);
            archived++;
            if(!learner.state().equals("READY")){
                Sql.update(c,"INSERT INTO quarantine_history(context_key,kind,ref_id,detail) VALUES(?,?,?,?)",
                    oldKey,"LEARNER_STATE",learner.id(),"state "+learner.state()+detailSuffix);
                archived++;
            }
            long head=store.forkInTransaction(root,"Fresh head after invalidation to "+newKey,List.of(),List.of(),List.of());
            Sql.update(c,"UPDATE learners SET current_version=?,context_key=?,state='READY',detail=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",
                head,newKey,"Fresh active head under "+newKey+" · prior head "+learner.currentVersion()+" archived",learner.id());
            fresh.add(head);
        }
        // Archive unsealed (in-flight) authored work under the old context; it stays durable
        // as pending-review history, never part of the fresh context.
        try(var p=Sql.prepare(c,"SELECT id FROM grammar_versions WHERE sealed=0");var r=p.executeQuery()){
            while(r.next()){
                Sql.update(c,"INSERT INTO quarantine_history(context_key,kind,ref_id,detail) VALUES(?,?,?,?)",
                    oldKey,"VERSION",r.getLong(1),"unsealed authored work"+detailSuffix);
                archived++;
            }
        }
        Sql.update(c,"INSERT INTO settings(key,value) VALUES(?,?) ON CONFLICT(key) DO UPDATE SET value=excluded.value",EPOCH_KEY,Long.toString(next));
        SessionTelemetry.event("learning.context.reset",Map.of("epoch",next,"previous",previous,
            "reason",Objects.toString(reason,""),"heads",fresh.size(),"archived",archived));
        return new Reset(next,newKey,previous,List.copyOf(fresh),archived);
    }
}
