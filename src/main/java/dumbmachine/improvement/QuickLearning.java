package dumbmachine.improvement;

import dumbmachine.settings.ModelSettings;
import dumbmachine.author.AuthorContext;
import dumbmachine.oracle.OpenRouterOracle;
import dumbmachine.persistence.Sql;
import dumbmachine.population.PopulationStore;
import dumbmachine.evaluation.Benchmark;
import dumbmachine.telemetry.SessionTelemetry;
import java.sql.*;
import java.util.*;

/** The normal learning workflow. Manual lab experiments are not implicitly adopted. */
public final class QuickLearning {
    public static final long CYCLE_CAP=60_000;
    private static final String SESSION_KEY="quick-learning-session";
    public record Snapshot(long sentences,long vocabulary,long version,Long session,String state,
                           String summary,String examples){}
    private final Connection c;
    public QuickLearning(Connection c){this.c=c;}
    public Long session()throws SQLException{
        try(var p=Sql.prepare(c,"SELECT value FROM settings WHERE key=?",SESSION_KEY);var r=p.executeQuery()){
            return r.next()?Long.parseLong(r.getString(1)):null;
        }
    }
    public long startOrResume(ModelSettings models,int cycles)throws SQLException{
        return startOrResume(models,cycles,AuthorContext.Scope.ALL,null,false);
    }
    public long startOrResume(ModelSettings models,int cycles,AuthorContext.Scope scope,String criterion)throws SQLException{
        return startOrResume(models,cycles,scope,criterion,false);
    }
    /** Online-learning variant (spec §4/H): when {@code online}, eligible live Chat contributions for the
     *  owning learner are materialized as scoped TRAIN evidence on each cycle and may be experimented
     *  against, so a promotion can offer an improved version that subsequent Chat turns follow. */
    public long startOrResume(ModelSettings models,int cycles,AuthorContext.Scope scope,String criterion,boolean online)throws SQLException{
        if(cycles<0||cycles>100)throw new IllegalArgumentException("Enter 0–100 cycles (0 = unlimited)");
        Long selected=session();
        if(selected!=null)new Improvement(c).recoverExhaustedAuthor(selected);
        return Sql.transaction(c,()->{
            // Serialize creation, including from two application windows.
            Sql.update(c,"INSERT OR IGNORE INTO settings(key,value) VALUES('quick-learning-lock','1')");
            if(Improvement.scopeTrainingCount(c,scope)==0)throw new IllegalStateException("Import a training corpus for the selected scope ("+scope+") first");
            var population=new dumbmachine.population.PopulationStore(c);
            population.adoptLegacyInTransaction();
            var learner=population.defaultLearner();
            var loop=new Improvement(c);
            Long previous=session();
            long version=Sql.number(c,"SELECT MIN(id) FROM grammar_versions"),seed=42;
            int offset=0;
            if(previous!=null){
                var last=loop.get(previous);
                if(Set.of("READY","PAUSED").contains(last.state())){
                    if(population.runningSessions(learner.population())!=0)throw new IllegalStateException("Another session in this population is marked running");
                    return previous;
                }
                if(!last.state().equals("COMPLETE"))throw new IllegalStateException("Previous learning session requires review: "+last.state());
                version=last.version();
                long completed=loop.progress(previous).finished();
                long count=Math.max(1,Improvement.scopeTrainingCount(c,scope));
                offset=(int)Math.min(Integer.MAX_VALUE,((long)last.config().offset()+32*Math.max(1,completed))%count);
                seed=last.config().seed()+Math.max(1,completed);
            }else{
                version=learner.currentVersion();seed=learner.seed();offset=learner.offset();
            }
            if(population.runningSessions(learner.population())!=0)
                throw new IllegalStateException("Another session in this population is marked running");
            if(models.authorModel().startsWith("fake/")||models.oracleModel().startsWith("fake/"))throw new IllegalArgumentException("Select live OpenRouter models in Settings");
            long id=loop.create(new Improvement.Config(version,models.authorModel(),OpenRouterOracle.versionFor(models.oracleModel()),
                cycles,models.authorTokens(),10_000,10,10_000,20,20_000,1000,cycles==0?-1:CYCLE_CAP*cycles,seed,offset),learner.id(),scope,criterion,online);
            if(previous!=null)Sql.update(c,"UPDATE improvement_sessions SET previous_session_id=? WHERE id=?",previous,id);
            Sql.update(c,"INSERT INTO settings(key,value) VALUES(?,?) ON CONFLICT(key) DO UPDATE SET value=excluded.value",SESSION_KEY,Long.toString(id));
            return id;
        });
    }
    /** Authorize only completed failed oracle calls in this blocked cycle. Preserve its benchmarks and parent. */
    public int retryBlockedOracle(long id)throws SQLException{
        Sql.transaction(c,()->{
            Long active=session();
            if(active==null||active!=id)throw new IllegalStateException("Session selection changed");
            return Boolean.TRUE;
        });
        return retryBlockedOracleFor(id);
    }
    /** Per-learner variant without the singleton settings-key guard. */
    public int retryBlockedOracleFor(long id)throws SQLException{
        return Sql.transaction(c,()->{
            var loop=new Improvement(c);var current=loop.get(id);
            if(!current.state().equals("BLOCKED")||!current.detail().startsWith("Unresolved oracle attempts in experiment "))
                throw new IllegalStateException("This session is not blocked on an oracle request");
            var cycles=loop.cycles(id);
            if(cycles.isEmpty())throw new IllegalStateException("No active cycle");
            var cycle=cycles.get(cycles.size()-1);
            if(cycle.outcome()!=null)throw new IllegalStateException("Cycle already finished");
            long experiment=Long.parseLong(current.detail().substring("Unresolved oracle attempts in experiment ".length()).strip());
            var benchmark=new Benchmark(c);
            boolean belongs=Objects.equals(cycle.active(),experiment)
                ||cycle.base()!=null&&Objects.equals(benchmark.read(cycle.base()).experiment(),experiment)
                ||cycle.trial()!=null&&Objects.equals(benchmark.read(cycle.trial()).experiment(),experiment);
            if(!belongs)throw new IllegalStateException("Experiment is not part of the current cycle");
            int count=new dumbmachine.oracle.OracleQueue(c).authorizeRetriesInTransaction(experiment);
            if(Sql.update(c,"UPDATE improvement_sessions SET state='PAUSED',detail=? WHERE id=? AND state='BLOCKED'","Oracle retries authorized ("+count+"); resume to continue same experiment",id)!=1)
                throw new IllegalStateException("Session state changed");
            return count;
        });
    }
    /** Explicitly end a blocked session; preserve all attempts and accounted charges. */
    public void endBlocked(long id)throws SQLException{
        Sql.transaction(c,()->{
            Long active=session();
            if(active==null||active!=id)throw new IllegalStateException("Session selection changed");
            endBlockedFor(id);
            return null;
        });
        dumbmachine.telemetry.SessionTelemetry.event("improvement.endBlocked",Map.of("session",id));
    }
    /** Per-learner variant without the singleton settings-key guard. */
    public void endBlockedFor(long id)throws SQLException{
        Sql.transaction(c,()->{
            if(Sql.update(c,"UPDATE improvement_sessions SET state='COMPLETE',detail='Ended by operator after a block; unresolved charges retained, no replay' WHERE id=? AND state='BLOCKED'",id)!=1)
                throw new IllegalStateException("Only a blocked session may be ended here");
            Sql.update(c,"UPDATE improvement_cycles SET outcome='INCONCLUSIVE',detail='Operator ended blocked session; no replay or promotion' WHERE session_id=? AND outcome IS NULL",id);
            return null;
        });
        dumbmachine.telemetry.SessionTelemetry.event("improvement.endBlocked",Map.of("session",id));
    }
    /** Session for a specific learner: resume its current session or create the next one from the learner head.
     *  The population-level ledger and caps govern spending; session caps are unlimited in population mode.
     *  A stale learner snapshot is re-read inside this transaction after adoption, so the session parent is authoritative. */
    public long startPopulationSession(PopulationStore.Learner supplied,ModelSettings models)throws SQLException{
        return startPopulationSession(supplied,models,AuthorContext.Scope.ALL,null,false);
    }
    public long startPopulationSession(PopulationStore.Learner supplied,ModelSettings models,AuthorContext.Scope scope,String criterion)throws SQLException{
        return startPopulationSession(supplied,models,scope,criterion,false);
    }
    /** Online-learning population variant (spec §4/H): threads the per-session online opt-in through to
     *  {@code Improvement.create}. */
    public long startPopulationSession(PopulationStore.Learner supplied,ModelSettings models,AuthorContext.Scope scope,String criterion,boolean online)throws SQLException{
        return Sql.transaction(c,()->{
            var store=new PopulationStore(c);
            store.adoptLegacyInTransaction();
            // Read the authoritative learner state now; never trust a stale UI snapshot for the parent/seed/offset.
            var learner=store.getLearner(supplied.id());
            if(Improvement.scopeTrainingCount(c,scope)==0)throw new IllegalStateException("Import a training corpus for the selected scope ("+scope+") first");
            if(models.authorModel().startsWith("fake/")||models.oracleModel().startsWith("fake/"))throw new IllegalArgumentException("Select live OpenRouter models in Settings");
            var loop=new Improvement(c);
            Long sid=null;
            try(var p=Sql.prepare(c,"SELECT id FROM improvement_sessions WHERE learner_id=? ORDER BY id DESC LIMIT 1",learner.id());var r=p.executeQuery()){
                if(r.next())sid=r.getLong(1);
            }
            if(sid!=null){
                var s=loop.get(sid);
                if(Set.of("READY","PAUSED").contains(s.state()))return sid;
                if(!s.state().equals("COMPLETE"))throw new IllegalStateException("Learner session requires review: "+s.state());
            }
            long finished=Sql.number(c,"SELECT COUNT(*) FROM improvement_cycles cy JOIN improvement_sessions s ON s.id=cy.session_id WHERE s.learner_id=? AND cy.outcome IS NOT NULL",learner.id());
            long count=Math.max(1,Improvement.scopeTrainingCount(c,scope));
            long seed=learner.seed()+Math.max(1,finished);
            int offset=(int)Math.min(Integer.MAX_VALUE,((long)learner.offset()+32L*Math.max(1,finished))%count);
            int cycles=learner.cycleLimit();
            long id=loop.create(new Improvement.Config(learner.currentVersion(),models.authorModel(),OpenRouterOracle.versionFor(models.oracleModel()),
                cycles,models.authorTokens(),10_000,10,10_000,20,20_000,1000,cycles==0?-1:-1,seed,offset),learner.id(),scope,criterion,online);
            if(sid!=null)Sql.update(c,"UPDATE improvement_sessions SET previous_session_id=? WHERE id=?",sid,id);
            if(learner.id()==1)Sql.update(c,"INSERT INTO settings(key,value) VALUES(?,?) ON CONFLICT(key) DO UPDATE SET value=excluded.value",SESSION_KEY,Long.toString(id));
            SessionTelemetry.event("learner.sessionStart",Map.of("learner",learner.id(),"session",id,"parent",learner.currentVersion(),"seed",seed,"offset",offset));
            return id;
        });
    }
    public Snapshot read()throws SQLException{
        long count=Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'");
        long words=Sql.number(c,"SELECT COUNT(*) FROM tokens");
        long version=Sql.number(c,"SELECT MIN(id) FROM grammar_versions");
        Long id=session();
        if(id==null)return new Snapshot(count,words,version,null,"NEW","Ready for the first learning cycle.","No learned examples yet.");
        var loop=new Improvement(c);loop.recoverExhaustedAuthor(id);var s=loop.get(id);var progress=loop.progress(id);
        version=s.version();
        final String criterion=s.criterion()==null||s.criterion().isBlank()?OpenRouterOracle.criterionFor(s.config().oracleVersion()):s.criterion();
        StringBuilder details=new StringBuilder("Session "+id+" · "+s.state()+" · "+progress.finished()+"/"+(s.config().cycles()==0?"unlimited":s.config().cycles())+" cycles\n");
        details.append(s.config().totalCap()<0?String.format(Locale.ROOT,"Accounted $%.4f / no session spend cap\n",progress.accounted()/1e6):String.format(Locale.ROOT,"Accounted $%.4f / $%.2f estimated cap\n",progress.accounted()/1e6,s.config().totalCap()/1e6));
        details.append("Research score: ").append(AuthorGame.total(c,id)).append(" points\n");
        details.append("Saved author: ").append(s.config().authorModel()).append("\nSaved oracle: ").append(s.config().oracleVersion()).append('\n');
        details.append(s.detail()).append('\n');
        var history=loop.cycles(id);
        for(var cycle:history){
            if(cycle.author()!=null){
                var author=new dumbmachine.author.AuthorStore(c).get(cycle.author());
                if(author.error()!=null)details.append("Author run ").append(author.id()).append(": ").append(author.error()).append('\n');
            }
        }
        for(var cycle:history){
            if(cycle.outcome()!=null)details.append("Cycle ").append(cycle.ordinal()).append(": ").append(cycle.outcome()).append(" — ").append(cycle.detail()).append('\n');
        }
        StringBuilder examples=new StringBuilder();
        // Show the latest trial even if it was not promoted, explicitly labeled.
        for(int i=history.size()-1;i>=0;i--){
            var cycle=history.get(i);
            if(cycle.trial()==null)continue;
            var m=new Benchmark(c).read(cycle.trial());
            examples.append("Latest trial version ").append(m.version()).append(m.version()==version?" (current grammar)":" (not current grammar)").append('\n');
            examples.append("Criterion: ").append(criterion).append("\n");
            examples.append(m.eligible()).append(" observed composed outputs; ").append(m.valid()).append(" valid, ").append(m.invalid()).append(" invalid, ").append(m.uncertain()).append(" uncertain, ").append(m.unknown()).append(" unjudged in sample.\n\n");
            try(var p=Sql.prepare(c,"SELECT s.surface,COALESCE(o.judgment,'UNJUDGED'),s.novel FROM benchmark_surfaces s LEFT JOIN queries q ON q.kind='composition' AND q.candidate=s.surface AND q.context='' AND q.criterion=? AND q.oracle_version=? LEFT JOIN observations o ON o.query_id=q.id WHERE s.run_id=? AND s.heldout=0 ORDER BY CASE o.judgment WHEN 'VALID' THEN 0 WHEN 'INVALID' THEN 1 ELSE 2 END,s.novel DESC,s.surface LIMIT 30",criterion,m.oracleVersion(),m.id());var r=p.executeQuery()){
                while(r.next())examples.append('[').append(r.getString(2)).append(r.getInt(3)==1?", novel":"").append("] ").append(r.getString(1)).append('\n');
            }
            break;
        }
        if(examples.length()==0)examples.append("No evaluated trial yet. The learner is building or testing a theory.");
        return new Snapshot(count,words,version,id,s.state(),details.toString(),examples.toString());
    }
}
