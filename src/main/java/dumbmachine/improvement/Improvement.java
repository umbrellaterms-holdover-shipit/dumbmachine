package dumbmachine.improvement;

import dumbmachine.author.*;
import dumbmachine.telemetry.SessionTelemetry;
import dumbmachine.evaluation.Benchmark;
import dumbmachine.oracle.*;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.time.Duration;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Persistent, manually started coordinator. No automatic network replay after ambiguous failure. */
public final class Improvement {
    /** Shared prefix identifying a budget-limited pause (resumable) as opposed to a review block. */
    public static final String BUDGET_LIMITED_PREFIX="Budget limited";
    private static String budgetLimited(String step){
        return BUDGET_LIMITED_PREFIX+": "+step+"; raise the shared population spend cap (or release reservations), then resume. Paid checkpoints are retained and never replayed.";
    }
    public record Config(long version,String authorModel,String oracleVersion,int cycles,int authorTokens,
                         long authorReserve,int activeRequests,long activeSpend,int sampleCap,long benchmarkSpend,
                         long oracleReserve,long totalCap,long seed,int offset){
        public Config{
            if(version<1||authorModel.isBlank()||oracleVersion.isBlank()||cycles<0||cycles>100||
                authorTokens<128||authorTokens>dumbmachine.settings.ModelSettings.MAX_TOKENS||authorReserve<0||activeRequests<1||activeRequests>500||
                activeSpend<0||sampleCap<1||sampleCap>500||benchmarkSpend<0||oracleReserve<0||totalCap< -1||
                totalCap>1_000_000_000L||offset<0||(totalCap>=0&&(authorReserve>totalCap||activeSpend>totalCap||benchmarkSpend>totalCap))||
                (!authorModel.equals("offline/scripted")&&authorReserve==0)||
                (!oracleVersion.startsWith("fake/")&&oracleReserve==0)||
                (oracleVersion.startsWith("fake/")&&!authorModel.equals("offline/scripted")))
                throw new IllegalArgumentException("Invalid session bounds");
            if(totalCap>=0&&authorReserve+activeSpend+2*benchmarkSpend>totalCap)throw new IllegalArgumentException("Total cap must cover one cycle's reservations");
        }
    }
    public record Session(long id,long version,Config config,String state,String detail,Long learner,String scope,String criterion,boolean onlineLearning){};
    public record Cycle(long id,int ordinal,long parent,Long author,Long active,Long base,Long trial,String outcome,String detail){}
    public record Progress(long session,long version,int finished,long accounted,String state,String detail){}
    @FunctionalInterface public interface Author {OpenRouterAuthor.Reply propose(String prompt)throws Exception;}
    /** Bound concurrent native generation; the identity gate preserves legacy behavior. */
    @FunctionalInterface public interface GenerationGate {<T> T call(java.util.concurrent.Callable<T> work)throws Exception;
        static GenerationGate identity(){
            return new GenerationGate(){public <T> T call(java.util.concurrent.Callable<T> work)throws Exception{return work.call();}};
        }
    }
    private final Connection c;
    public Improvement(Connection c){this.c=c;}
    /** SQLite writes serialize in WAL; local lock contention is safe to retry with bounded backoff. */
    private static boolean busy(SQLException failure){
        for(Throwable t=failure;t!=null;t=t.getCause()){
            if(t instanceof org.sqlite.SQLiteException sq){
                String m=Objects.toString(sq.getMessage(),"");
                return m.contains("locked")||m.contains("busy");
            }
            String m=Objects.toString(t.getMessage(),"");
            if(m.contains("locked")||m.contains("busy")||t instanceof SQLException e&&(e.getErrorCode()==5||e.getErrorCode()==6))return true;
        }
        return false;
    }
    public long create(Config x)throws SQLException{
        return create(x,null);
    }
    public long create(Config x,Long learner)throws SQLException{
        return create(x,learner,AuthorContext.Scope.ALL,null,false);
    }
    /** Create a session restricted to a single TRAIN corpus scope (spec D2). The scope is durable on the
     *  session and used when sampling evidence for the author and for the training-material count, so
     *  source-only and conversation-only learning never conflate domains and never read English sentences. */
    public long create(Config x,Long learner,AuthorContext.Scope scope)throws SQLException{
        return create(x,learner,scope,null,false);
    }
    /** Create a session with a selected corpus scope and evaluation criterion. The criterion defaults to
     *  the oracle's English rubric and is durable on the session, recorded on every query, and drives the
     *  evaluator rubric so source/conversation sessions are never silently judged with the English prompt. */
    public long create(Config x,Long learner,AuthorContext.Scope scope,String criterion)throws SQLException{
        return create(x,learner,scope,criterion,false);
    }
    /** Create a session with a selected corpus scope, evaluation criterion, and online-learning opt-in
     *  (spec §4/H). When {@code online} is true the learner's cycles may draw on live user contributions
     *  from the real Chat as scoped, deduplicated, ordered evidence, so a promotion can enable subsequent
     *  turns. The flag is durable on the session and never changes an existing/historical session. */
    public long create(Config x,Long learner,AuthorContext.Scope scope,String criterion,boolean online)throws SQLException{
        if(learner!=null){
            if(Sql.number(c,"SELECT COUNT(*) FROM learners WHERE id=?",learner)!=1)throw new SQLException("Unknown learner owner");
            if(Sql.number(c,"SELECT COUNT(*) FROM improvement_sessions WHERE learner_id=? AND state IN ('READY','RUNNING','PAUSED','BLOCKED')",learner)!=0)
                throw new SQLException("Learner already owns an active session");
        }
        if(scope==null)scope=AuthorContext.Scope.ALL;
        if(criterion==null||criterion.isBlank())criterion=dumbmachine.oracle.OpenRouterOracle.criterionFor(x.oracleVersion());
        if(!dumbmachine.oracle.Criteria.known(criterion))throw new IllegalArgumentException("Unknown criterion: "+criterion);
        if(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",x.version())!=1)throw new SQLException("Unknown parent version");
        return Sql.insert(c,"INSERT INTO improvement_sessions(current_version,author_model,oracle_version,cycle_limit,author_tokens,author_reserve,active_requests,active_spend,sample_cap,benchmark_spend,oracle_reserve,total_cap,seed,corpus_offset,scope,criterion,online_learning,state,learner_id) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'READY',?) RETURNING id",x.version(),x.authorModel(),x.oracleVersion(),x.cycles(),x.authorTokens(),x.authorReserve(),x.activeRequests(),x.activeSpend(),x.sampleCap(),x.benchmarkSpend(),x.oracleReserve(),x.totalCap(),x.seed(),x.offset(),scope.name(),criterion,online?1:0,learner);
    }
    public Session get(long id)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT * FROM improvement_sessions WHERE id=?",id);var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Unknown improvement session");
            long version=r.getLong("current_version");
            return new Session(id,version,new Config(version,r.getString("author_model"),r.getString("oracle_version"),r.getInt("cycle_limit"),r.getInt("author_tokens"),r.getLong("author_reserve"),r.getInt("active_requests"),r.getLong("active_spend"),r.getInt("sample_cap"),r.getLong("benchmark_spend"),r.getLong("oracle_reserve"),r.getLong("total_cap"),r.getLong("seed"),r.getInt("corpus_offset")),r.getString("state"),r.getString("detail"),r.getObject("learner_id")==null?null:r.getLong("learner_id"),r.getString("scope"),r.getString("criterion"),r.getInt("online_learning")!=0);
        }
    }
    private static Long nullable(ResultSet r,String column)throws SQLException{return r.getObject(column)==null?null:r.getLong(column);}
    public List<Cycle> cycles(long id)throws SQLException{
        var list=new ArrayList<Cycle>();
        try(var p=Sql.prepare(c,"SELECT * FROM improvement_cycles WHERE session_id=? ORDER BY ordinal",id);var r=p.executeQuery()){
            while(r.next())list.add(new Cycle(r.getLong("id"),r.getInt("ordinal"),r.getLong("parent_version"),nullable(r,"author_run"),nullable(r,"active_experiment"),nullable(r,"parent_benchmark"),nullable(r,"trial_benchmark"),r.getString("outcome"),r.getString("detail")));
        }
        return List.copyOf(list);
    }
    public Progress progress(long id)throws SQLException{
        var s=get(id);long total=0;int done=0;
        for(var cycle:cycles(id)){
            if(cycle.outcome()!=null)done++;
            if(cycle.author()!=null)total+=Sql.number(c,"SELECT COALESCE(cost_micros,?) FROM author_runs WHERE id=?",s.config().authorReserve(),cycle.author());
            if(cycle.active()!=null)total+=new OracleQueue(c).progress(cycle.active(),"").accountedMicros();
            for(Long run:new Long[]{cycle.base(),cycle.trial()})if(run!=null){
                Long exp=new Benchmark(c).read(run).experiment();
                if(exp!=null)total+=new OracleQueue(c).progress(exp,"").accountedMicros();
            }
        }
        return new Progress(id,s.version(),done,total,s.state(),s.detail());
    }
    private void state(long id,String value,String detail)throws SQLException{
        Sql.update(c,"UPDATE improvement_sessions SET state=?,detail=? WHERE id=?",value,detail,id);
        SessionTelemetry.event("improvement.state",Map.of("session",id,"learner",Sql.number(c,"SELECT COALESCE(learner_id,0) FROM improvement_sessions WHERE id=?",id),"state",value,"detail",detail));
    }
    private void say(long id,String detail,Consumer<Progress> update)throws SQLException{
        state(id,"RUNNING",detail);var p=progress(id);SessionTelemetry.event("improvement.progress",Map.of("session",id,"version",p.version(),"cycles",p.finished(),"accountedMicros",p.accounted(),"phase",detail.split(":",2)[0]));update.accept(p);
    }
    private Cycle current(long id)throws SQLException{
        var history=cycles(id);
        return history.isEmpty()?null:history.get(history.size()-1);
    }
    private void finish(long session,Cycle cycle,Long promoted,Promotion.Decision decision)throws SQLException{
        int points=Sql.transaction(c,()->finishInTransaction(session,cycle,promoted,decision));
        SessionTelemetry.event("improvement.decision",Map.of("session",session,"cycle",cycle.ordinal(),"parent",cycle.parent(),"outcome",decision.outcome(),"reason",decision.reason(),"promoted",promoted==null?0:promoted,"gamePoints",points));
    }
    private int finishInTransaction(long session,Cycle cycle,Long promoted,Promotion.Decision decision)throws SQLException{
        int points=AuthorGame.points(c,cycle,decision);
        if(Sql.update(c,"UPDATE improvement_cycles SET outcome=?,detail=?,game_points=? WHERE id=? AND outcome IS NULL",decision.outcome(),decision.reason(),points,cycle.id())!=1)throw new SQLException("Cycle already finished");
        if(promoted!=null){
            Sql.update(c,"UPDATE improvement_sessions SET current_version=? WHERE id=?",promoted,session);
            // Promotion updates only the owning learner's head, atomically with the cycle outcome.
            var owner=Sql.number(c,"SELECT COALESCE(learner_id,0) FROM improvement_sessions WHERE id=?",session);
            if(owner!=0)new dumbmachine.population.PopulationStore(c).setHeadInTransaction(owner,promoted);
        }
        return points;
    }
    private static final Promotion.Decision EXHAUSTED=new Promotion.Decision("RETAINED","Author output token budget exhausted; incomplete proposal discarded, "+AuthorGame.EXHAUSTION_PENALTY+" game points");
    /** Recover the exact terminal-response block created by older builds. No request is dispatched. */
    public boolean recoverExhaustedAuthor(long id)throws SQLException{
        if(!get(id).state().equals("BLOCKED"))return false;
        return Sql.transaction(c,()->{
            if(Sql.update(c,"UPDATE improvement_sessions SET state=state WHERE id=? AND state='BLOCKED'",id)!=1)return false;
            var cycle=current(id);
            if(cycle==null||cycle.outcome()!=null||cycle.author()==null||cycle.active()!=null||cycle.base()!=null||cycle.trial()!=null)return false;
            var author=new AuthorStore(c).get(cycle.author());
            if(!author.state().equals("FAILED")||author.trial()!=null||!AuthorGame.exhausted(author.error()))return false;
            // A terminal finish=length reply is a completed paid request: settle the population reservation
            // with the reported cost already recorded on the failed run (unknown stays reserved).
            long population=dumbmachine.population.ResourceLedger.populationOf(c,id);
            if(population!=0&&author.cost()!=null)
                new dumbmachine.population.ResourceLedger(c).settleInTransaction(dumbmachine.population.ResourceLedger.AUTHOR_RUN,author.id(),author.cost());
            int points=finishInTransaction(id,cycle,null,EXHAUSTED);
            var cfg=get(id).config();
            boolean complete=cfg.cycles()>0&&cycle.ordinal()>=cfg.cycles()||!enough(id,cfg.authorReserve()+cfg.activeSpend()+2*cfg.benchmarkSpend());
            state(id,complete?"COMPLETE":"PAUSED",EXHAUSTED.reason());
            SessionTelemetry.event("improvement.authorExhaustionRecovered",Map.of("session",id,"cycle",cycle.ordinal(),"author",author.id(),"gamePoints",points));
            return true;
        });
    }
    /** The owning learner id of a session (0 when unowned), used to scope live Chat contributions. */
    static long learnerOwner(Connection c,long session)throws SQLException{
        return Sql.number(c,"SELECT COALESCE(learner_id,0) FROM improvement_sessions WHERE id=?",session);
    }
    /** Count of TRAIN material within the selected scope, used to derive the deterministic author-sample
     *  offset. SOURCE/CONVERSATION scopes count their span/message carriers instead of English sentences
     *  so a scope with no English training sentences is still schedulable. */
    public static long scopeTrainingCount(Connection c,AuthorContext.Scope scope)throws SQLException{
        switch(scope==null?AuthorContext.Scope.ALL:scope){
            case SOURCE: return Sql.number(c,"SELECT COUNT(*) FROM source_files sf JOIN corpus_sources cs ON cs.id=sf.source_id WHERE cs.split='TRAIN' AND cs.kind='FOLDER'");
            case CONVERSATION: return Sql.number(c,"SELECT COUNT(*) FROM corpus_sources cs WHERE cs.split='TRAIN' AND cs.kind IN ('ARCHIVE','TRANSCRIPT','LIVE')");
            default: return Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'");
        }
    }
    private OracleQueue.Config acquisition(Config x,boolean benchmark,String criterion){
        return new OracleQueue.Config(x.oracleVersion(),benchmark?0:x.activeRequests(),benchmark?x.benchmarkSpend():x.activeSpend(),x.oracleReserve(),benchmark?"RANDOM":"IMPACT",4,criterion);
    }
    private Benchmark.Config benchmark(Config x,long version,long seed,String criterion){
        return new Benchmark.Config(version,null,seed,64,4,OpenRouterOracle.minimumCompositionTokens(x.oracleVersion()),24,1000,200,x.sampleCap(),Duration.ofSeconds(45),acquisition(x,true,criterion));
    }
    private boolean enough(long session,long allowance)throws SQLException{
        long cap=get(session).config().totalCap();
        return cap<0||progress(session).accounted()<=cap-allowance;
    }
    private boolean validate(long session,long population,Long experiment,Oracle oracle,BooleanSupplier pause,Consumer<Progress> update)throws Exception{
        if(experiment==null)return true;
        var q=new OracleQueue(c);
        var before=q.progress(experiment,"");
        if(before.unresolved()>0){state(session,"BLOCKED","Unresolved oracle attempts in experiment "+experiment);return false;}
        if(before.pending()==0)return true;
        var cfg=q.config(experiment);
        long remaining=Math.max(0,cfg.spendLimit()-before.accountedMicros());
        if(!enough(session,remaining)){
            if(population!=0)state(session,"PAUSED",budgetLimited("shared spend cannot cover the remaining experiment reservation"));
            else state(session,"BLOCKED","Session cap cannot cover remaining experiment reservation");
            return false;
        }
        var result=q.run(experiment,oracle,pause,p->{
            if(p.attempts()%4==0||p.pending()==0){
                try{say(session,"Experiment "+experiment+": "+p.completed()+" judged, "+p.pending()+" pending",update);}
                catch(SQLException failure){throw new IllegalStateException("Could not report experiment progress",failure);}
            }
        },population,java.time.Duration.ofSeconds(90));
        if(result.unresolved()>0){state(session,"BLOCKED","Unresolved oracle attempts in experiment "+experiment);return false;}
        update.accept(progress(session));
        return !pause.getAsBoolean();
    }
    public Progress run(long id,Author author,Oracle oracle,BooleanSupplier pause,Consumer<Progress> update)throws Exception{
        return run(id,author,oracle,pause,update,0,GenerationGate.identity());
    }
    /** @param recoverAuthorAttempts >0 allows up to that many fresh author proposals per cycle after a recorded failure.
     *        Zero preserves the legacy behavior of blocking the session on the first author failure. */
    public Progress run(long id,Author author,Oracle oracle,BooleanSupplier pause,Consumer<Progress> update,int recoverAuthorAttempts,GenerationGate gate)throws Exception{
        var s=get(id);var x=s.config();
        final AuthorContext.Scope scope=AuthorContext.Scope.valueOf(s.scope());
        final String criterion=s.criterion()==null||s.criterion().isBlank()?dumbmachine.oracle.OpenRouterOracle.criterionFor(x.oracleVersion()):s.criterion();
        final boolean online=s.onlineLearning();
        if(!oracle.version().equals(x.oracleVersion()))throw new IllegalArgumentException("Oracle identity mismatch");
        long population=dumbmachine.population.ResourceLedger.populationOf(c,id);
        // Reconcile terminal-length author reservations recorded by earlier builds: they are completed paid
        // requests whose cost is durable on the author run, so their reservations settle before any new spend.
        if(population!=0)
            Sql.transaction(c,()->{new dumbmachine.population.ResourceLedger(c).reconcileExhaustedInTransaction(population);return null;});
        if(recoverExhaustedAuthor(id)&&get(id).state().equals("COMPLETE"))return progress(id);
        if(Sql.update(c,"UPDATE improvement_sessions SET state='RUNNING',detail='Starting' WHERE id=? AND state IN ('READY','PAUSED')",id)!=1)
            throw new IllegalStateException("Session is not ready or paused");
        int authorFailures=0;
        long failedOrdinal=-1;
        try{
            while(!pause.getAsBoolean()&&!Thread.currentThread().isInterrupted()){
                var cycle=current(id);
                if(cycle==null||cycle.outcome()!=null){
                    int ordinal=cycle==null?1:cycle.ordinal()+1;
                    if(x.cycles()>0&&ordinal>x.cycles()){state(id,"COMPLETE","Cycle limit reached");break;}
                    if(!enough(id,x.authorReserve()+x.activeSpend()+2*x.benchmarkSpend())){state(id,"COMPLETE","Remaining cap cannot cover a new cycle");break;}
                    Sql.update(c,"INSERT INTO improvement_cycles(session_id,ordinal,parent_version) VALUES(?,?,?)",id,ordinal,get(id).version());
                    cycle=current(id);
                    authorFailures=0;failedOrdinal=-1;
                }
                if(cycle.ordinal()!=failedOrdinal){failedOrdinal=cycle.ordinal();authorFailures=0;}
                long seed=x.seed()+cycle.ordinal()-1;
                if(cycle.author()==null){
                    if(!enough(id,x.authorReserve())){
                        if(population!=0)state(id,"PAUSED",budgetLimited("author reservation exceeds the cap available for this cycle"));
                        else state(id,"BLOCKED","Author reservation exceeds remaining cap");
                        break;
                    }
                    say(id,"Preparing author cycle "+cycle.ordinal(),update);
                    if(online){
                        // Make eligible live Chat contributions TRAIN-scoped evidence before sampling so the
                        // author can reference their exact spans and propose productions over new material.
                        try{dumbmachine.generation.ChatStore.materializeLiveAsMessages(c,learnerOwner(c,id),24);}
                        catch(SQLException liveFailure){SessionTelemetry.error("improvement.liveMaterialize",liveFailure);}
                    }
                    long count=scopeTrainingCount(c,scope);
                    if(count==0){state(id,"BLOCKED","Import a training corpus for the selected scope ("+scope+") first");break;}
                    int offset=(int)Math.min(Integer.MAX_VALUE,((long)x.offset()+32L*(cycle.ordinal()-1))%count);
                    final long cid=cycle.id(),parent=cycle.parent();
                    // Allocate the durable attempt identity BEFORE building its prompt so the proposal
                    // namespace exp-r<runId>- is unique under concurrency and across retries/restarts.
                    long aid=0;
                    for(int attempt=0;;attempt++){
                        try{
                            aid=Sql.transaction(c,()->{
                                long a=new AuthorStore(c).begin(parent,x.authorModel(),"");
                                // Reserve before dispatch under the writer lock; check global and stage caps here.
                                if(population!=0&&x.authorReserve()>0)
                                    new dumbmachine.population.ResourceLedger(c).reserveInTransaction(population,dumbmachine.population.ResourceLedger.AUTHOR,dumbmachine.population.ResourceLedger.AUTHOR_RUN,a,x.authorReserve());
                                Sql.update(c,"UPDATE improvement_cycles SET author_run=? WHERE id=?",a,cid);return a;
                            });
                            break;
                        }catch(SQLException busy){
                            if(!busy(busy)||attempt>=2)throw busy;
                            try{Thread.sleep(100L*(attempt+1));}catch(InterruptedException e){Thread.currentThread().interrupt();throw e;}
                        }
                    }
                    final long runId=aid;
                    try{
                        String feedback=AuthorGame.feedback(c,id,x.authorTokens(),progress(id).accounted());
                        String data=AuthorContext.build(c,runId,parent,offset,seed,scope,criterion,online,learnerOwner(c,id));
                        // Leave room for the game feedback within the existing prompt character cap.
                        int remaining=64000-feedback.length();
                        if(data.length()>remaining)data=data.substring(0,data.lastIndexOf('\n',remaining)+1);
                        final String context=feedback+data;
                        new AuthorStore(c).setPrompt(runId,context);
                        var reply=author.propose(context);new AuthorStore(c).complete(runId,reply.content(),reply.input(),reply.output(),reply.cost(),reply.requestId());
                        if(population!=0)
                            Sql.transaction(c,()->{new dumbmachine.population.ResourceLedger(c).settleInTransaction(dumbmachine.population.ResourceLedger.AUTHOR_RUN,runId,reply.cost());return null;});
                    }catch(Exception failure){
                        new AuthorStore(c).fail(runId,failure);
                        boolean exhaustedNow=AuthorGame.exhausted(ProviderDiagnostics.describe(failure));
                        // A terminal finish=length reply is a completed paid request with a reported usage cost:
                        // settle its population reservation with that cost (unknown costs keep the reservation).
                        if(population!=0&&exhaustedNow&&failure instanceof ProviderDiagnostics.Failure paid
                            &&paid.usage()!=null&&paid.usage().cost()!=null)
                            Sql.transaction(c,()->{new dumbmachine.population.ResourceLedger(c).settleInTransaction(dumbmachine.population.ResourceLedger.AUTHOR_RUN,runId,paid.usage().cost());return null;});
                        // Definitely pre-delivery connection failures release their unused reservation.
                        if(population!=0&&(failure instanceof java.net.http.HttpConnectTimeoutException||failure instanceof java.net.ConnectException))
                            Sql.transaction(c,()->{new dumbmachine.population.ResourceLedger(c).releaseInTransaction(dumbmachine.population.ResourceLedger.AUTHOR_RUN,runId);return null;});
                        SessionTelemetry.error("improvement.author",failure);
                        // A terminal token-exhaustion reply has a settled attempt: it is a scored penalty round, never replayed.
                        if(!exhaustedNow){
                            authorFailures++;
                            if(authorFailures<=recoverAuthorAttempts){
                                boolean released=Sql.transaction(c,()->Sql.update(c,"UPDATE improvement_cycles SET author_run=NULL WHERE id=? AND author_run=?",cid,runId)==1);
                                if(released){
                                    say(id,"Author attempt "+authorFailures+" failed ("+ProviderDiagnostics.describe(failure)+"); a fresh proposal is prepared within budget",update);
                                    continue;
                                }
                            }
                            state(id,"BLOCKED","Author run "+runId+": "+ProviderDiagnostics.describe(failure)+"; no automatic replay");break;
                        }
                    }
                    cycle=current(id);
                }
                var store=new AuthorStore(c);var proposal=store.get(cycle.author());
                if(proposal.state().equals("FAILED")&&AuthorGame.exhausted(proposal.error())){
                    // A terminal length response has a settled attempt, so complete this failed
                    // round and proceed to a new hypothesis under the ordinary budget checks.
                    finish(id,cycle,null,EXHAUSTED);
                    say(id,EXHAUSTED.reason(),update);
                    continue;
                }
                if(proposal.state().equals("IN_FLIGHT")){state(id,"BLOCKED","Author attempt requires review: "+proposal.id());break;}
                if(proposal.state().equals("FAILED")){
                    // A failed author run from an earlier process: bounded recovery only when configured.
                    if(recoverAuthorAttempts>0&&authorFailures<recoverAuthorAttempts&&Sql.update(c,"UPDATE improvement_cycles SET author_run=NULL WHERE id=? AND author_run=?",cycle.id(),proposal.id())==1){
                        authorFailures++;continue;
                    }
                    state(id,"BLOCKED","Author attempt requires review: "+proposal.id());break;
                }
                if(pause.getAsBoolean())break;
                if(proposal.state().equals("READY")){
                    say(id,"Staging author proposal "+proposal.id(),update);
                    try{store.stage(proposal.id());}
                    catch(IllegalArgumentException|SQLException invalid){
                        SessionTelemetry.error("author.stage",invalid);
                        // Preserve raw response for inspection; do not activate bad rules.
                        store.reject(proposal.id());finish(id,cycle,null,new Promotion.Decision("RETAINED","Proposal failed staging: "+invalid.getMessage()));continue;
                    }
                    proposal=store.get(proposal.id());
                }
                if(!proposal.state().equals("STAGED")||proposal.trial()==null){
                    finish(id,cycle,null,new Promotion.Decision("RETAINED","Proposal not staged"));continue;
                }
                if(cycle.active()==null){
                    say(id,"Preparing active comparison",update);
                    try{
                        final long authorRun=proposal.id();
                        var trial=gate.call(()->new TrialRunner(c).prepare(authorRun,acquisition(x,false,criterion),seed));
                        Sql.update(c,"UPDATE improvement_cycles SET active_experiment=? WHERE id=?",trial.experiment(),cycle.id());
                    }catch(SQLException noCandidates){
                        if(!"Neither version produced eligible composed surfaces".equals(noCandidates.getMessage()))throw noCandidates;
                        finish(id,cycle,null,new Promotion.Decision("RETAINED","No eligible composed surfaces"));continue;
                    }
                    cycle=current(id);
                }
                if(pause.getAsBoolean())break;
                say(id,"Acquiring active evidence",update);
                if(!validate(id,population,cycle.active(),oracle,pause,update))break;
                // Benchmark generation uses identical settings regardless of the active labels.
                if(cycle.base()==null){
                    say(id,"Preparing parent benchmark",update);
                    final long parent=cycle.parent();
                    long run=gate.call(()->new Benchmark(c).prepare(benchmark(x,parent,seed,criterion)));
                    Sql.update(c,"UPDATE improvement_cycles SET parent_benchmark=? WHERE id=?",run,cycle.id());cycle=current(id);
                }
                if(pause.getAsBoolean())break;
                if(cycle.trial()==null){
                    say(id,"Preparing trial benchmark",update);
                    final long trialVersion=proposal.trial();
                    long run=gate.call(()->new Benchmark(c).prepare(benchmark(x,trialVersion,seed,criterion)));
                    Sql.update(c,"UPDATE improvement_cycles SET trial_benchmark=? WHERE id=?",run,cycle.id());cycle=current(id);
                }
                if(pause.getAsBoolean())break;
                var bench=new Benchmark(c);
                say(id,"Validating fixed benchmark samples",update);
                if(!validate(id,population,bench.read(cycle.base()).experiment(),oracle,pause,update))break;
                if(!validate(id,population,bench.read(cycle.trial()).experiment(),oracle,pause,update))break;
                if(!enough(id,0)){
                    if(population!=0)state(id,"PAUSED",budgetLimited("reported costs exceeded the estimate"));
                    else state(id,"BLOCKED","Reported costs exceeded the estimated cap; no promotion");
                    break;
                }
                var decision=Promotion.decide(bench.read(cycle.base()),bench.read(cycle.trial()));
                finish(id,cycle,decision.outcome().equals("PROMOTED")?proposal.trial():null,decision);
                say(id,decision.outcome()+": "+decision.reason(),update);
                if(decision.outcome().equals("INCONCLUSIVE")){state(id,"COMPLETE","Inconclusive comparison; inspect before starting another session");break;}
                if(!enough(id,0)){
                    if(population!=0)state(id,"PAUSED",budgetLimited("reported costs exceeded the estimate"));
                    else state(id,"BLOCKED","Reported costs exceeded the estimated cap");
                    break;
                }
            }
        }catch(Exception failure){
            SessionTelemetry.error("improvement.run",failure);
            if(failure instanceof dumbmachine.population.ResourceLedger.BudgetExceeded){
                // Normal budget exhaustion is a resumable budget-limited pause, never an infrastructure block.
                state(id,"PAUSED",budgetLimited(Objects.toString(failure.getMessage(),"shared spend cap reached")));
                return progress(id);
            }
            state(id,"BLOCKED","Execution interrupted or failed: "+failure.getClass().getSimpleName());throw failure;
        }finally{
            if(get(id).state().equals("RUNNING"))state(id,"PAUSED","Paused at checkpoint");
        }
        return progress(id);
    }
}
