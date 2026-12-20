package dumbmachine.learning;

import dumbmachine.clips.CompositionRule;
import dumbmachine.constraints.*;
import dumbmachine.generation.RuleBank;
import dumbmachine.oracle.OpenRouterOracle;
import dumbmachine.population.PopulationStore;
import dumbmachine.production.GrammarStore;
import dumbmachine.persistence.Sql;
import dumbmachine.settings.ModelSettings;
import java.sql.*;
import java.time.Duration;
import java.util.*;
import java.util.function.BooleanSupplier;

/**
 * One machine-owned integration cycle (INTEGRATION_COMPLETION §2.B critical path): the machine owns
 * every experiment, source span, membership, grammar, objective and label. From a fresh/invalidated
 * context it cold-starts from ordinary TRAIN corpus material, runs a budgeted active sweep through
 * the configured oracle, mines supported open queries, hands each open query's evidence to the theory
 * author as a code-only rule task, scores and promotes/rejects by measured policy, then mechanically
 * emits a query-backed COMPOSE rule into a new sealed head so learned classification + composition
 * reach the executable grammar used by generation.
 *
 * <p>No paid inference is used to verify implementation: the caller supplies an oracle and an author
 * (production uses the configured models; tests inject scripted fakes). The author receives only the
 * machine-allocated target color, evidence and capability surface — never spans, memberships,
 * grammars, objectives, expected labels or scores.
 */
public final class LearningCoordinator {
    /** Code-only author hook: turn a machine-built brief into a production CLASSIFY rule, or throw /
     *  return null to have the task rejected. The theory author writes rule code only. */
    @FunctionalInterface
    public interface Author {
        CompositionRule call(RuleTaskService.Brief brief) throws Exception;
    }

    /** Optional stage progress sink for the coordinated cycle (wall-clock diagnostics). The
     *  coordinator logs each stage as it executes so drivers (CoordinatorWalk, UI smoke) can show
     *  exactly where time goes — and so a stalling stage is named instead of swallowed for minutes. */
    @FunctionalInterface
    public interface StageLog {
        void log(String stage, String detail);
    }
    private static final StageLog NOOP = (stage, detail) -> {};

    public record Spec(String contextKey, long learnerId, int budget, int workers, double exploration,
                       int pool, int maxTasks, String oracleVersion, ActiveSweep.Oracle oracle, Author author){}

    public record Cycle(int sweepJudgments,int queriesExamined,int queriesOpen,int tasksOpened,
                        int promoted,int rejected,int composed,long head,boolean budgetExhausted){}

    private final Connection c;
    public LearningCoordinator(Connection c){this.c=c;}

    public Cycle runCycle(Spec s)throws Exception{return runCycle(s,NOOP,()->false);}
    public Cycle runCycle(Spec s,StageLog progress)throws Exception{return runCycle(s,progress,()->false);}

    public Cycle runCycle(Spec s,StageLog progress,BooleanSupplier pause)throws Exception{
        if(s==null||s.contextKey()==null||s.oracleVersion()==null||s.oracle()==null||s.author()==null)
            throw new IllegalArgumentException("Coordinator spec incomplete");
        if(pause==null)throw new IllegalArgumentException("Coordinator pause hook required");
        var context=new LearningContext(c);
        progress.log("fence",s.contextKey());
        context.fence(s.contextKey());
        // 1) Cold start from ordinary imported TRAIN corpus material — bounded and incremental
        // (REAL_CORPUS_ACCEPTANCE P0): each cycle extends coverage by a bounded window resuming
        // from the durable checkpoint, never a repeated full-corpus traversal. Pause is honored
        // at window boundaries; progress streams per committed window.
        progress.log("bootstrap",s.contextKey());
        var bootStats=new CorpusBootstrap(c).materialize(s.contextKey(),s.oracleVersion(),
            CorpusBootstrap.DEFAULT_WINDOW_SENTENCES,CorpusBootstrap.DEFAULT_WINDOW_MILLIS,
            pause, st->progress.log("bootstrap.window",
                "sentence "+st.lastSentenceId()+" scanned "+st.scanned()
                +" new "+st.newQueries()+" existing "+st.existingQueries()
                +" provenance "+st.provenance()+" skipped "+st.skipped()));
        progress.log("bootstrap.window.done","scanned "+bootStats.scanned()
            +" new "+bootStats.newQueries()+" complete "+bootStats.complete());
        // 2) Re-home eligible live Chat contributions as context-scoped CONVERSATION queries.
        progress.log("materialize",s.learnerId()+" -> "+s.contextKey());
        new OnlineMaterializer(c).materialize(s.learnerId(),s.contextKey(),s.oracleVersion(),
            s.oracleVersion(),64,1,8);
        var ps=new PopulationStore(c);
        var learner=ps.getLearner(s.learnerId());
        long version=learner.currentVersion();
        // Session budget: cumulative limit across ALL external inference (sweep oracle judgments +
        // theory authoring), distinct from the per-cycle sweep budget. Durable; never replenished on
        // resume/restart. Enforced centrally before each oracle dispatch (inside ActiveSweep) and
        // before each author call below.
        var budget=new SessionBudget(c);
        // 3) Active sweep builds the empirical evidence the machine owns.
        progress.log("model","head "+version);
        var model=buildModel(s.contextKey(),version);
        var sweep=new ActiveSweep(c,s.contextKey(),model,budget);
        progress.log("sweep.create","budget "+s.budget()+", exploration "+s.exploration()
            +", session "+budget.snapshot().consumed()+"/"+budget.snapshot().limit());
        // Reproducible experiment draw per (context, head): the same evidence replans the same
        // candidate order on resume/re-run (mandate: experiments reproducible), while a fresh
        // context or a newly sealed head still produces a distinct draw.
        long sweepSeed = 1000003L * version + 31L * s.contextKey().hashCode();
        long runId=sweep.create("coordinated",s.budget(),s.workers(),s.exploration(),
            sweepSeed,1,s.pool(),s.oracleVersion());
        progress.log("sweep.run","run "+runId);
        var report=sweep.run(runId,s.oracle(),pause,
            counts->progress.log("sweep",counts.complete()+"/"+s.budget()+" judged ("+counts.valid()+" valid, "+counts.invalid()+" invalid)"));
        boolean budgetExhausted=Boolean.TRUE.equals(report.payload().get("budget_exhausted"));
        // 4) Mine supported open queries (observed-only constraints; zero oracle).
        progress.log("mine","");
        var miner=new GrammarMiner(c);
        var summary=miner.mine(s.contextKey());
        var opens=miner.openQueries(s.contextKey());
        progress.log("mine.open",opens.size()+" open queries");
        // 5-7) For each open query: task -> author -> score -> promote/reject -> machine COMPOSE.
        long head=version;
        int tasksOpened=0,promoted=0,rejected=0,composed=0;
        String authorModel=ModelSettings.current().authorModel();
        for(var open:opens){
            if(tasksOpened>=s.maxTasks())break;
            // Pause stops the coordinator before it proceeds into another paid stage.
            if(pause.getAsBoolean()||Thread.currentThread().isInterrupted())break;
            // Deduplicate: never re-open a task for a query that already reached a terminal state
            // (promoted/rejected/skipped) under this context. Prevents re-authoring the same open
            // query on every continuous cycle.
            long resolved=Sql.number(c,"""
                SELECT COUNT(*) FROM dm_v2_rule_tests t JOIN dm_v2_rule_task_authors a ON a.test_id=t.id
                WHERE t.context_key=? AND t.query_id=? AND a.state IN ('promoted','rejected','skipped')
                """,s.contextKey(),open.queryId());
            if(resolved>0){progress.log("task.skip","query "+open.queryId()+" already resolved");continue;}
            // Session budget gate BEFORE the (paid) author call. Exhausted -> stop authoring.
            if(budget!=null){
                boolean acquired;
                try{acquired=budget.tryAcquire();}catch(SQLException e){acquired=false;}
                if(!acquired){budgetExhausted=true;progress.log("task.stop","session budget exhausted before authoring");break;}
            }
            var service=new RuleTaskService(c);
            progress.log("task.open","query "+open.queryId());
            var brief=service.open(open,s.contextKey(),head,"dm-v2-fragment",authorModel);
            tasksOpened++;
            CompositionRule rule;
            progress.log("task.author","run "+brief.authorRunId());
            try{rule=s.author().call(brief);}
            catch(Exception e){budget.release();service.reject(brief.authorRunId());rejected++;continue;}
            budget.release();
            if(rule==null){service.reject(brief.authorRunId());rejected++;continue;}
            progress.log("task.score",rule.name());
            var score=service.score(brief.authorRunId(),rule,1L);
            long trial;
            progress.log("task.promote",rule.name());
            try{trial=service.promote(brief.authorRunId(),rule);promoted++;head=trial;}
            catch(Exception notImproving){
                service.reject(brief.authorRunId());
                rejected++;
                progress.log("task.reject",rule.name()+" — "+notImproving.getMessage());
                continue;
            }
            long queryId=MachineCompose.queryId(c,brief.testId());
            progress.log("task.compose","query "+queryId);
            var built=new MachineCompose(c).build(head,s.contextKey(),queryId,brief.targetColor());
            // The coordinated head must BE the learner head so the machine COMPOSE rule reaches
            // generation/recognition/Chat at follow-latest. Re-parent with the same atomic CAS as
            // promotion: only learners actually sitting on the compose parent are moved, and a head
            // that moved concurrently is a CAS failure (no silent divergence).
            int reparented=0;
            for(var l:ps.learners(ps.defaultPopulation().id()))
                if(l.currentVersion()==head)
                    reparented+=Sql.update(c,"UPDATE learners SET current_version=?,updated_at=CURRENT_TIMESTAMP WHERE id=? AND current_version=?",
                        built.version(),l.id(),head);
            if(reparented==0)throw new SQLException("Learner head changed during COMPOSE (CAS) — no compose applied");
            head=built.version();
            composed++;
            progress.log("task.head","sealed head "+built.version()+" (compose "+built.name()+")");
        }
        return new Cycle(report.counts().complete(),summary.queriesExamined(),summary.queriesOpen(),
            tasksOpened,promoted,rejected,composed,head,budgetExhausted);
    }

    public record Continuous(Cycle last,int cyclesRun,boolean paused,boolean stopped,
                             boolean noProgress,boolean exhausted,boolean budgetExhausted,long head){
        public String summary(){
            return "cycles="+cyclesRun+" head=#"+head+(last==null?"":" last sweep="+last.sweepJudgments()
                +" tasks="+last.tasksOpened()+" promoted="+last.promoted()+" composed="+last.composed())
                +(paused?" · PAUSED":"")+(stopped?" · STOPPED":"")+(noProgress?" · no-progress (exhausted)":"")
                +(exhausted?" · budget/candidate-space exhausted":"")
                +(budgetExhausted?" · session budget exhausted — STOPPED":"");
        }
    }

    /** Run repeated bounded cycles automatically (continuous autonomous learning, STANDALONE P1):
     *  bootstrap/materialize → sweep → mine open queries → task author → score → promote/reject →
     *  machine COMPOSE → refresh adopted head → acquire again. Each cycle is bounded by the Spec's
     *  per-cycle budget; the loop keeps going until the caller pauses/stops, a genuine no-progress
     *  state is reached (a cycle produced no new judgments, no new tasks and no promotions), or an
     *  explicit unrecoverable error. The sweep inside each cycle honors the pause hook at safe
     *  boundaries; open queries already resolved are never re-authored (dedupe), and the adopted head
     *  is reused on the next cycle. Persists nothing beyond the coordinator's own durable rows; the
     *  caller's worker owns the connection for the whole loop (no shared CLIPS/SQLite races). */
    public Continuous runContinuous(Spec s,StageLog progress,BooleanSupplier pause,BooleanSupplier stop,
                                    int maxCycles)throws Exception{
        if(maxCycles<1)throw new IllegalArgumentException("maxCycles must be >=1");
        SessionBudget.resetInflight(); // fresh continuous run has no outstanding requests
        Cycle last=null;
        int cycles=0;
        boolean stopped=false,noProgress=false,exhausted=false,budgetExhausted=false;
        long head=-1;
        while(cycles<maxCycles){
            if(stop.getAsBoolean()){stopped=true;break;}
            if(pause.getAsBoolean())break;
            // Re-read the learner head each cycle so the adopted head is reused as the base for the
            // next cycle's acquisition (the model, rules and sweep all follow the current head).
            var ps=new PopulationStore(c);
            var learner=ps.getLearner(s.learnerId());
            head=learner.currentVersion();
            progress.log("cycle",(cycles+1)+"/"+maxCycles+" head #"+head);
            last=runCycle(s,progress,pause);
            cycles++;
            head=last.head(); // the learner head after this cycle (post promotion/COMPOSE)
            // Session budget exhausted -> stop gracefully, never replenish, keep all acquired learning.
            if(last.budgetExhausted()){
                budgetExhausted=true;
                progress.log("cycle.stop","session budget exhausted — stopping");
                break;
            }
            if(stop.getAsBoolean()){stopped=true;break;}
            if(pause.getAsBoolean())break;
            // No-progress guard: a cycle that added no judgments, opened no task and promoted nothing
            // cannot make further supported progress — stop instead of spinning.
            if(last.sweepJudgments()==0&&last.tasksOpened()==0&&last.promoted()==0){
                noProgress=true;
                progress.log("cycle.stop","no new judgments/tasks/promotions this cycle — exhausted");
                break;
            }
            if(last.sweepJudgments()==0&&last.promoted()==0){
                // Still mining/authoring but no new evidence — continue until maxTasks/promotions stop.
                if(last.tasksOpened()==0){noProgress=true;break;}
            }
        }
        if(!stopped&&!noProgress&&!budgetExhausted&&cycles>=maxCycles)exhausted=true;
        return new Continuous(last,cycles,pause.getAsBoolean(),stopped,noProgress,exhausted,budgetExhausted,head);
    }

    /** Rule-informed sweep model over the current head with lazy executable color classification.
     *  Scale-safe (REAL_CORPUS_ACCEPTANCE P0): the population enters as a SIZE over one aggregate
     *  query — never materialized fragment/query id lists (owner scale: ~74k fragments, millions of
     *  queries). All per-predict work is bounded by sparse evidence aggregates and lazily-built
     *  color indexes; classification stays lazy and prediction-cache-backed. */
    private RuleInformedSweepModel buildModel(String contextKey,long version)throws SQLException{
        var ruleBank=RuleBank.load(c,version,Set.of());
        String rulesHash=PredictionCache.rulesHash(ruleBank.rules());
        var predCache=new PredictionCache(c);
        RuleInformedSweepModel.ColorClassifier classifier=fid->{
            List<PredictionCache.Prediction> preds;
            try{preds=predCache.predictions(contextKey,version,rulesHash,fid);}
            catch(Exception e){return Collections.emptySet();}
            if(preds.isEmpty()){
                String material=Sql.string(c,"SELECT surface FROM fragments WHERE id=?",fid);
                if(material!=null){
                    try{
                        predCache.classify(contextKey,version,rulesHash,ruleBank.rules(),fid,material,
                            confidences(ruleBank),Map.of(),1000,Duration.ofSeconds(30));
                        preds=predCache.predictions(contextKey,version,rulesHash,fid);
                    }catch(Exception unavailable){preds=List.of();}
                }
            }
            var colors=new LinkedHashSet<Long>();
            for(var p:preds)colors.add(p.colorId());
            return colors;
        };
        long population=Sql.number(c,"""
            SELECT COUNT(DISTINCT id) FROM (
              SELECT f.id FROM sentence_tokens st
                JOIN fragments f ON f.structural_key='t:'||st.token_id
                JOIN sentences s ON s.id=st.sentence_id WHERE s.split='TRAIN'
              UNION
              SELECT fragment_id FROM dm_v2_observations WHERE context_key=?
            )""",contextKey);
        return new RuleInformedSweepModel(c,contextKey,population,classifier,version,rulesHash);
    }
    private static Map<Long,Double> confidences(RuleBank.Bank bank){
        var m=new HashMap<Long,Double>();
        for(var r:bank.rules())m.put(r.id(),1.0);
        return m;
    }
}