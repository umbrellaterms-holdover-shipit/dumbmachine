package dumbmachine.oracle;

import dumbmachine.learning.*;
import dumbmachine.persistence.Sql;
import dumbmachine.telemetry.SessionTelemetry;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Coordinator owns JDBC; only oracle calls run concurrently. A reserved attempt is never blindly resent. */
public final class OracleQueue {
    public record Config(String oracleVersion,int requests,long spendLimit,long reserve,String selector,int parallelism,String criterion){
        public Config {
            if(requests<0||spendLimit< -1||reserve<0||parallelism<1||parallelism>16||
               !Set.of("RANDOM","IMPACT").contains(selector)||oracleVersion.isBlank()||
               (spendLimit>=0&&!oracleVersion.startsWith("fake/")&&reserve==0))
                throw new IllegalArgumentException("Invalid budget or selector; paid finite budgets require a positive reservation");
            if(criterion==null)criterion=OpenRouterOracle.criterionFor(oracleVersion);
            if(!Criteria.known(criterion))throw new IllegalArgumentException("Unknown criterion: "+criterion);
        }
        /** 6-argument form defaults the criterion to the oracle's default (English unless a synthetic/fake). */
        public Config(String oracleVersion,int requests,long spendLimit,long reserve,String selector,int parallelism){
            this(oracleVersion,requests,spendLimit,reserve,selector,parallelism,OpenRouterOracle.criterionFor(oracleVersion));
        }
        }
    public record Progress(long experiment,long attempts,long completed,long unresolved,long accountedMicros,long knownCostMicros,long pending,String status){}
    private record Job(long id,long candidate,long query,EvidenceStore.Query question){}
    private record Answer(Job job,EvidenceStore.Observation observation,String error,Long actualMicros,boolean preDelivery){}
    private final Connection c;
    public OracleQueue(Connection c){this.c=c;}

    public long create(long version,Collection<String> sentences,Config config,long seed)throws SQLException{
        return create(version,sentences,config,seed,false);
    }
    public long create(long version,Collection<String> sentences,Config config,long seed,boolean explore)throws SQLException{
        return Sql.transaction(c,()->createInTransaction(version,sentences,config,seed,explore));
    }
    public long createInTransaction(long version,Collection<String> sentences,Config config,long seed,boolean explore)throws SQLException{
        if(c.getAutoCommit())throw new SQLException("Transaction required");
        if(sentences.isEmpty()||sentences.size()>10000)throw new IllegalArgumentException("Provide 1–10000 candidates");
        // Canonical production surfaces may be exact material (literals carry tabs/newlines/indent), so
        // candidates are stored byte-for-byte; the token-surface normalizer is not applied to them.
        var generated=new LinkedHashSet<String>();
        for(String sentence:sentences){
            if(sentence.isBlank()||sentence.length()>4096)throw new SQLException("Empty or oversized candidate");
            generated.add(sentence);
        }
        var candidates=new LinkedHashSet<>(generated);
        if(explore)candidates.addAll(Frontier.mutations(generated,Math.min(10000-generated.size(),generated.size()),seed));
        {
            long experiment=Sql.insert(c,"INSERT INTO experiments(version_id,game,seed,budget) VALUES(?,'COMPOSITION',?,?) RETURNING id",version,seed,config.requests());
            String criterion=config.criterion();
            Sql.update(c,"INSERT INTO oracle_configs(experiment_id,oracle_version,spend_limit,reserve_micros,selector,parallelism,criterion) VALUES(?,?,?,?,?,?,?)",experiment,config.oracleVersion(),config.spendLimit(),config.reserve(),config.selector(),config.parallelism(),criterion);
            for(String sentence:candidates){
                // Prevent exact final holdout material (English TEST sentences or TEST source spans)
                // from entering the acquisition queue.
                if(dumbmachine.evaluation.Benchmark.heldoutMaterial(c,sentence))continue;
                Sql.update(c,"INSERT OR IGNORE INTO queries(kind,candidate,context,criterion,oracle_version) VALUES('composition',?,'',?,?)",sentence,criterion,config.oracleVersion());
                long q=Sql.number(c,"SELECT id FROM queries WHERE kind='composition' AND candidate=? AND context='' AND criterion=? AND oracle_version=?",sentence,criterion,config.oracleVersion());
                Sql.update(c,"INSERT OR IGNORE INTO experiment_candidates(experiment_id,query_id,information,reach,estimated_cost,reason) VALUES(?,?,0,1,1,?)",experiment,q,generated.contains(sentence)?"generated output":"mutation probe");
            }
            if(explore){
                // Competing explicit heuristic theories; not proof of grammar recognition.
                long permissive=Sql.insert(c,"INSERT INTO hypotheses(version_id,label,state,weight,description) VALUES(?,'Permissive mutation hypothesis','PROPOSED',1,'All sampled rearrangements are acceptable') RETURNING id",version);
                long restrictive=Sql.insert(c,"INSERT INTO hypotheses(version_id,label,state,weight,description) VALUES(?,'Order-sensitive mutation hypothesis','PROPOSED',1,'Generated surfaces acceptable, sampled rearrangements unacceptable') RETURNING id",version);
                Sql.update(c,"INSERT INTO candidate_predictions SELECT id,?,'ALLOW' FROM experiment_candidates WHERE experiment_id=?",permissive,experiment);
                Sql.update(c,"INSERT INTO candidate_predictions SELECT id,?,CASE WHEN reason='mutation probe' THEN 'FORBID' ELSE 'ALLOW' END FROM experiment_candidates WHERE experiment_id=?",restrictive,experiment);
            }
            if(Sql.number(c,"SELECT COUNT(*) FROM experiment_candidates WHERE experiment_id=?",experiment)==0)throw new SQLException("No eligible candidates");
            dumbmachine.telemetry.SessionTelemetry.event("experiment.created",Map.of("experiment",experiment,"version",version,"oracle",config.oracleVersion(),"selector",config.selector(),"requests",config.requests(),"spendLimit",config.spendLimit(),"candidateCount",candidates.size(),"seed",seed));
            return experiment;
        }
    }
    public Config config(long experiment)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT o.oracle_version,e.budget,o.spend_limit,o.reserve_micros,o.selector,o.parallelism,o.criterion FROM oracle_configs o JOIN experiments e ON e.id=o.experiment_id WHERE experiment_id=?",experiment);var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Unknown oracle experiment");
            String criterion=r.getString(7);
            return new Config(r.getString(1),r.getInt(2),r.getLong(3),r.getLong(4),r.getString(5),r.getInt(6),
                criterion==null||criterion.isBlank()?OpenRouterOracle.criterionFor(r.getString(1)):criterion);
        }
    }
    public Progress progress(long experiment,String status)throws SQLException{
        long attempts=Sql.number(c,"SELECT COUNT(*) FROM oracle_attempts WHERE experiment_id=?",experiment);
        long completed=Sql.number(c,"SELECT COUNT(*) FROM experiment_candidates ec JOIN observations o ON o.query_id=ec.query_id WHERE ec.experiment_id=?",experiment);
        long unresolved=Sql.number(c,"SELECT COUNT(*) FROM oracle_attempts WHERE experiment_id=? AND state!='COMPLETE' AND retry_authorized_at IS NULL",experiment);
        long accounted=Sql.number(c,"SELECT COALESCE(SUM(COALESCE(actual_micros,reserved_micros)),0) FROM oracle_attempts WHERE experiment_id=?",experiment);
        long known=Sql.number(c,"SELECT COALESCE(SUM(actual_micros),0) FROM oracle_attempts WHERE experiment_id=?",experiment);
        long pending=Sql.number(c,"SELECT COUNT(*) FROM experiment_candidates ec WHERE experiment_id=? AND state='PENDING' AND NOT EXISTS(SELECT 1 FROM observations o WHERE o.query_id=ec.query_id)",experiment);
        return new Progress(experiment,attempts,completed,unresolved,accounted,known,pending,status);
    }
    /**
     * Explicitly release a finished ambiguous attempt for another request.
     * Keep its charge/reservation and original error in the ledger. Never release a live call.
     * The new attempt consumes the remaining monetary budget, not another candidate slot.
     */
    public int authorizeRetries(long experiment)throws SQLException{
        return Sql.transaction(c,()->authorizeRetriesInTransaction(experiment));
    }
    public int authorizeRetriesInTransaction(long experiment)throws SQLException{
        if(c.getAutoCommit())throw new SQLException("Transaction required");
        Sql.update(c,"UPDATE experiments SET state=state WHERE id=?",experiment);
        if(Sql.number(c,"SELECT COUNT(*) FROM oracle_attempts WHERE experiment_id=? AND state='IN_FLIGHT'",experiment)>0)
            throw new IllegalStateException("An oracle request is still in flight");
        int count=Sql.update(c,"UPDATE oracle_attempts SET retry_authorized_at=CURRENT_TIMESTAMP WHERE experiment_id=? AND state='AMBIGUOUS' AND retry_authorized_at IS NULL",experiment);
        if(count==0)throw new IllegalStateException("No finished failed requests to retry");
        Sql.update(c,"UPDATE experiment_candidates SET state=CASE WHEN EXISTS(SELECT 1 FROM observations o WHERE o.query_id=experiment_candidates.query_id) THEN 'COMPLETE' ELSE 'PENDING' END WHERE experiment_id=? AND state='FAILED' AND EXISTS(SELECT 1 FROM oracle_attempts a WHERE a.candidate_id=experiment_candidates.id AND a.retry_authorized_at IS NOT NULL)",experiment);
        Sql.update(c,"UPDATE experiments SET state='PAUSED' WHERE id=? AND state IN ('OPEN','PAUSED')",experiment);
        dumbmachine.telemetry.SessionTelemetry.event("oracle.retryAuthorized",Map.of("experiment",experiment,"attempts",count));
        return count;
    }
    private List<Job> reserve(long experiment,Config cfg)throws SQLException{
        return reserve(experiment,cfg,0);
    }
    private List<Job> reserve(long experiment,Config cfg,long population)throws SQLException{
        return Sql.transaction(c,()->{
            // Write first: acquire SQLite writer lock before checking budgets or claims.
            Sql.update(c,"UPDATE experiments SET state='OPEN' WHERE id=? AND state IN ('OPEN','PAUSED')",experiment);
            if(!Sql.string(c,"SELECT state FROM experiments WHERE id=?",experiment).equals("OPEN"))return List.of();
            Sql.update(c,"UPDATE experiment_candidates SET state='COMPLETE' WHERE experiment_id=? AND EXISTS(SELECT 1 FROM observations o WHERE o.query_id=experiment_candidates.query_id)",experiment);
            var progress=progress(experiment,"");
            // A prior crashed coordinator's uncertain requests must be reviewed, not replayed.
            if(progress.unresolved()>0)return List.of();
            long allowance=cfg.requests()==0?cfg.parallelism():Math.min(cfg.parallelism(),cfg.requests()-progress.attempts()+Sql.number(c,"SELECT COUNT(*) FROM oracle_attempts WHERE experiment_id=? AND retry_authorized_at IS NOT NULL",experiment));
            if(cfg.spendLimit()>=0){
                long remaining=cfg.spendLimit()-progress.accountedMicros();
                if(remaining<0)return List.of();
                if(cfg.reserve()>0)allowance=Math.min(allowance,remaining/cfg.reserve());
            }
            if(allowance<=0)return List.of();
            if(cfg.selector().equals("IMPACT"))new ActiveScoring(c).refresh(experiment);
            List<ExperimentStore.Candidate> pool=new ArrayList<>();
            // Claim candidates transactionally; a query with any active attempt anywhere is not claimable
            // (authorized retries obey the same global exclusion as fresh candidates).
            try(var p=Sql.prepare(c,"SELECT ec.id,ec.query_id,ec.information,ec.reach,ec.estimated_cost,ec.reason FROM experiment_candidates ec WHERE experiment_id=? AND ec.state='PENDING' AND NOT EXISTS(SELECT 1 FROM observations o WHERE o.query_id=ec.query_id) AND NOT EXISTS(SELECT 1 FROM oracle_attempts a WHERE a.query_id=ec.query_id AND a.state IN ('IN_FLIGHT','AMBIGUOUS')) ORDER BY ec.id LIMIT 10000",experiment);var r=p.executeQuery()){
                while(r.next())pool.add(new ExperimentStore.Candidate(r.getLong(1),r.getLong(2),r.getDouble(3),r.getDouble(4),r.getDouble(5),r.getString(6)));
            }
            long seed=Sql.number(c,"SELECT seed FROM experiments WHERE id=?",experiment)+progress.attempts();
            var selector=cfg.selector().equals("RANDOM")?AcquisitionSelector.random():AcquisitionSelector.diverseImpact(progress.attempts());
            List<Job> jobs=new ArrayList<>();
            var selected=new ArrayList<ExperimentStore.Candidate>();
            var retryIds=new HashSet<Long>();
            try(var p=Sql.prepare(c,"SELECT DISTINCT ec.id,ec.query_id,ec.information,ec.reach,ec.estimated_cost,ec.reason FROM oracle_attempts a JOIN experiment_candidates ec ON ec.id=a.candidate_id WHERE a.experiment_id=? AND a.retry_authorized_at IS NOT NULL AND ec.state='PENDING' AND NOT EXISTS(SELECT 1 FROM observations o WHERE o.query_id=ec.query_id) ORDER BY a.id",experiment);var r=p.executeQuery()){
                while(r.next()&&selected.size()<allowance){
                    var candidate=new ExperimentStore.Candidate(r.getLong(1),r.getLong(2),r.getDouble(3),r.getDouble(4),r.getDouble(5),"authorized retry | "+r.getString(6));
                    selected.add(candidate);retryIds.add(candidate.id());
                }
            }
            var fresh=pool.stream().filter(candidate->!retryIds.contains(candidate.id())).toList();
            selected.addAll(selector.select(fresh,(int)(allowance-selected.size()),seed));
            for(var candidate:selected){
                long id=Sql.insert(c,"INSERT INTO oracle_attempts(candidate_id,query_id,experiment_id,state,reserved_micros,selection_reason,selection_score) VALUES(?,?,?,'IN_FLIGHT',?,?,?) RETURNING id",candidate.id(),candidate.query(),experiment,cfg.reserve(),cfg.selector()+" | "+candidate.reason(),candidate.information()*candidate.reach()/candidate.cost());
                // Population ledger reserves before dispatch in the same writer transaction; a cap overrun rolls back the claim.
                if(population!=0&&cfg.reserve()>0)
                    new dumbmachine.population.ResourceLedger(c).reserveInTransaction(population,dumbmachine.population.ResourceLedger.ORACLE,dumbmachine.population.ResourceLedger.ORACLE_ATTEMPT,id,cfg.reserve());
                Sql.update(c,"UPDATE experiment_candidates SET state='RESERVED' WHERE id=?",candidate.id());
                dumbmachine.telemetry.SessionTelemetry.event("oracle.reservation",Map.of("experiment",experiment,"attempt",id,"candidate",candidate.id(),"query",candidate.query(),"information",candidate.information(),"reach",candidate.reach(),"estimatedCost",candidate.cost(),"reason",candidate.reason(),"reservedMicros",cfg.reserve()));
                try(var p=Sql.prepare(c,"SELECT kind,candidate,context,criterion,oracle_version FROM queries WHERE id=?",candidate.query());var r=p.executeQuery()){
                    if(!r.next())throw new SQLException("Missing query");
                    jobs.add(new Job(id,candidate.id(),candidate.query(),new EvidenceStore.Query(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5))));
                }
            }
            return jobs;
        });
    }
    private void finish(Answer a)throws SQLException{
        Sql.transaction(c,()->{
            var j=a.job();var o=a.observation();
            var telemetry=new LinkedHashMap<String,Object>();telemetry.put("attempt",j.id());telemetry.put("query",j.query());telemetry.put("candidate",j.question().candidate());telemetry.put("judgment",o==null?"AMBIGUOUS":o.judgment().name());telemetry.put("error",a.error());if(o!=null){telemetry.put("costMicros",o.costMicros());telemetry.put("inputTokens",o.inputTokens());telemetry.put("outputTokens",o.outputTokens());telemetry.put("requestId",o.requestId());}
            dumbmachine.telemetry.SessionTelemetry.event("oracle.outcome",telemetry);
            if(o==null){
                Sql.update(c,"UPDATE oracle_attempts SET state='AMBIGUOUS',error=?,actual_micros=?,finished_at=CURRENT_TIMESTAMP WHERE id=? AND state='IN_FLIGHT'",a.error(),a.actualMicros(),j.id());
                Sql.update(c,"UPDATE experiment_candidates SET state='FAILED' WHERE id=?",j.candidate());
                // Definitely pre-delivery connection failures release the unused reservation; unknowns are retained.
                if(a.preDelivery())
                    new dumbmachine.population.ResourceLedger(c).releaseInTransaction(dumbmachine.population.ResourceLedger.ORACLE_ATTEMPT,j.id());
            }else{
                Sql.update(c,"INSERT INTO observations(query_id,judgment,raw_answer,provenance,request_id,input_tokens,output_tokens,cost_micros,elapsed_ms) VALUES(?,?,?,?,?,?,?,?,?) ON CONFLICT(query_id) DO NOTHING",j.query(),o.judgment().name(),o.raw(),o.provenance(),o.requestId(),o.inputTokens(),o.outputTokens(),o.costMicros(),o.elapsedMs());
                if(!o.judgment().name().equals(Sql.string(c,"SELECT judgment FROM observations WHERE query_id=?",j.query())))throw new SQLException("Conflicting observation");
                Sql.update(c,"UPDATE oracle_attempts SET state='COMPLETE',actual_micros=?,finished_at=CURRENT_TIMESTAMP WHERE id=? AND state='IN_FLIGHT'",o.costMicros(),j.id());
                Sql.update(c,"UPDATE experiment_candidates SET state='COMPLETE' WHERE query_id=?",j.query());
                new dumbmachine.population.ResourceLedger(c).settleInTransaction(dumbmachine.population.ResourceLedger.ORACLE_ATTEMPT,j.id(),o.costMicros());
            }
            return null;
        });
    }
    public Progress run(long experiment,Oracle oracle,BooleanSupplier pause,Consumer<Progress> updates)throws Exception{
        return run(experiment,oracle,pause,updates,0,java.time.Duration.ofSeconds(90));
    }
    /** @param population owning population if this experiment is part of a learner population (0 = legacy manual run). */
    public Progress run(long experiment,Oracle oracle,BooleanSupplier pause,Consumer<Progress> updates,long population,
                        java.time.Duration sharedWait)throws Exception{
        Config cfg=config(experiment);
        if(!cfg.oracleVersion().equals(oracle.version()))throw new IllegalArgumentException("Oracle identity differs from experiment");
        ExecutorService workers=Executors.newFixedThreadPool(cfg.parallelism(),r->{Thread t=new Thread(r,"oracle-http");t.setDaemon(true);return t;});
        int sharedWaitEmitted=0;
        try{
            while(!pause.getAsBoolean()&&!Thread.currentThread().isInterrupted()){
                var jobs=reserve(experiment,cfg,population);
                if(!jobs.isEmpty()){
                    var completion=new ExecutorCompletionService<Answer>(workers);
                    for(var job:jobs)completion.submit(()->{
                        try{return new Answer(job,Objects.requireNonNull(oracle.judge(job.question())),null,null,false);}
                        catch(Exception failure){return new Answer(job,null,ProviderDiagnostics.describe(failure),failure instanceof ProviderDiagnostics.Failure f?f.usage().cost():null,
                            failure instanceof java.net.http.HttpConnectTimeoutException||failure instanceof java.net.ConnectException);}
                    });
                    for(int i=0;i<jobs.size();i++){
                        finish(completion.take().get());
                        updates.accept(progress(experiment,"Running"));
                    }
                    continue;
                }
                // No jobs: a pending owner elsewhere may resolve; wait and recheck the observation cache.
                if(waitingOnShared(experiment)){
                    if(sharedWaitEmitted==0){sharedWaitEmitted=1;SessionTelemetry.event("oracle.sharedWait",Map.of("experiment",experiment,"ownerClaimed",true));}
                    long waitUntil=System.nanoTime()+sharedWait.toNanos();
                    while(waitingOnShared(experiment)&&!pause.getAsBoolean()&&!Thread.currentThread().isInterrupted()&&System.nanoTime()<waitUntil){
                        try{Thread.sleep(250);}catch(InterruptedException e){Thread.currentThread().interrupt();break;}
                    }
                    if(waitingOnShared(experiment))break; // dependent learner is left waiting, never duplicating
                    continue;
                }
                break;
            }
        }finally{workers.shutdownNow();}
        var p=progress(experiment,"");
        String status;
        if(waitingOnShared(experiment))status="Waiting for shared queries owned by another experiment";
        else status=p.unresolved()>0?"Unresolved attempt: review ledger; no automatic replay":p.pending()==0?"Complete":pause.getAsBoolean()?"Paused":"Budget or eligible candidates exhausted";
        Sql.update(c,"UPDATE experiments SET state=? WHERE id=? AND state='OPEN'",p.pending()==0&&p.unresolved()==0&&!waitingOnShared(experiment)?"COMPLETE":"PAUSED",experiment);
        var result=progress(experiment,status);
        dumbmachine.telemetry.SessionTelemetry.event("experiment.end",Map.of("experiment",experiment,"attempts",result.attempts(),"completed",result.completed(),"pending",result.pending(),"unresolved",result.unresolved(),"accountedMicros",result.accountedMicros(),"status",result.status()));
        return result;
    }
    /** Pending candidates without observations whose query is claimed by another experiment. */
    private boolean waitingOnShared(long experiment)throws SQLException{
        return Sql.number(c,"SELECT COUNT(*) FROM experiment_candidates ec JOIN queries q ON q.id=ec.query_id WHERE ec.experiment_id=? AND ec.state='PENDING' AND NOT EXISTS(SELECT 1 FROM observations o WHERE o.query_id=q.id) AND EXISTS(SELECT 1 FROM oracle_attempts a WHERE a.query_id=q.id AND a.experiment_id!=? AND a.state IN ('IN_FLIGHT','AMBIGUOUS'))",experiment,experiment)>0;
    }
}
