package dumbmachine.author;

import dumbmachine.generation.Generator;
import dumbmachine.learning.Committee;
import dumbmachine.oracle.OracleQueue;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.time.Duration;
import java.util.*;

public final class TrialRunner {
    public record Result(long trial,long experiment,int parentOutputs,int trialOutputs,int shared,int newOutputs,int lost,boolean bounded){}
    private final Connection c;
    public TrialRunner(Connection c){this.c=c;}

    /** Bounded development comparison; no paid requests are sent. */
    public Result prepare(long authorRun,OracleQueue.Config config,long seed)throws Exception{
        var run=new AuthorStore(c).get(authorRun);
        if(!run.state().equals("STAGED")||run.trial()==null)throw new IllegalArgumentException("Stage a proposal first");
        var generator=new Generator(c);
        var a=generator.generate(request(run.parent(),seed,config.oracleVersion()),Set.of(),true);
        var b=generator.generate(request(run.trial(),seed,config.oracleVersion()),Set.of(),true);
        var parent=eligible(a);var child=eligible(b);
        return register(authorRun,config,seed,parent,child,a.truncated(),b.truncated());
    }
    private static Generator.Request request(long version,long seed,String oracleVersion){
        return new Generator.Request(version,seed,64,4,dumbmachine.oracle.OpenRouterOracle.minimumCompositionTokens(oracleVersion),24,1000,200,0,List.of(),Map.of(),Duration.ofSeconds(45));
    }
    private Set<String> eligible(Generator.Result result)throws SQLException{
        var set=new LinkedHashSet<String>();
        for(var output:result.outputs()){
            // Count newly composed surfaces, not pre-existing colored seed fragments; exact material
            // must also avoid TEST-corpus source spans, not only English TEST sentences.
            if(output.derivation()!=null&&!dumbmachine.evaluation.Benchmark.heldoutMaterial(c,output.surface()))set.add(output.surface());
        }
        return set;
    }
    /** Separate from native generation so the comparison and caching can be tested offline. */
    public Result register(long authorRun,OracleQueue.Config config,long seed,Set<String> parent,Set<String> child,boolean parentBounded,boolean childBounded)throws SQLException{
        return Sql.transaction(c,()->{
            var run=new AuthorStore(c).get(authorRun);
            if(!run.state().equals("STAGED")||run.trial()==null)throw new SQLException("Not a staged trial");
            var p=new LinkedHashSet<String>();var t=new LinkedHashSet<String>();
            for(String surface:parent)if(!dumbmachine.evaluation.Benchmark.heldoutMaterial(c,surface))p.add(surface);
            for(String surface:child)if(!dumbmachine.evaluation.Benchmark.heldoutMaterial(c,surface))t.add(surface);
            var union=new LinkedHashSet<>(p);union.addAll(t);
            if(union.isEmpty())throw new SQLException("Neither version produced eligible composed surfaces");
            long experiment=new OracleQueue(c).createInTransaction(run.trial(),union,config,seed,false);
            long trial=Sql.insert(c,"INSERT INTO author_trials(author_run,experiment_id,parent_version,trial_version,seed,parent_count,trial_count,parent_truncated,trial_truncated) VALUES(?,?,?,?,?,?,?,?,?) RETURNING id",authorRun,experiment,run.parent(),run.trial(),seed,p.size(),t.size(),parentBounded?1:0,childBounded?1:0);
            long ph=Sql.insert(c,"INSERT INTO hypotheses(version_id,label,state,weight,description) VALUES(?,'Parent grammar','PROPOSED',1,'ALLOW if generated; UNKNOWN otherwise') RETURNING id",run.parent());
            long th=Sql.insert(c,"INSERT INTO hypotheses(version_id,label,state,weight,description) VALUES(?,'Trial grammar','PROPOSED',1,'ALLOW if generated; UNKNOWN otherwise') RETURNING id",run.trial());
            for(String surface:union){
                boolean inP=p.contains(surface),inT=t.contains(surface);
                Sql.update(c,"INSERT INTO author_trial_surfaces VALUES(?,?,?,?)",trial,surface,inP?1:0,inT?1:0);
                long candidate=Sql.number(c,"SELECT ec.id FROM experiment_candidates ec JOIN queries q ON q.id=ec.query_id WHERE ec.experiment_id=? AND q.candidate=?",experiment,surface);
                Sql.update(c,"INSERT INTO candidate_predictions VALUES(?,?,?)",candidate,ph,inP?Committee.Prediction.ALLOW.name():Committee.Prediction.UNKNOWN.name());
                Sql.update(c,"INSERT INTO candidate_predictions VALUES(?,?,?)",candidate,th,inT?Committee.Prediction.ALLOW.name():Committee.Prediction.UNKNOWN.name());
                if(inP!=inT)Sql.update(c,"UPDATE experiment_candidates SET reach=2,reason='version-specific generated surface' WHERE id=?",candidate);
            }
            int shared=p.size()+t.size()-union.size();
            return new Result(trial,experiment,p.size(),t.size(),shared,t.size()-shared,p.size()-shared,parentBounded||childBounded);
        });
    }
    public String report(long authorRun)throws SQLException{
        var out=new StringBuilder();
        try(var p=Sql.prepare(c,"SELECT id,experiment_id,parent_count,trial_count,parent_truncated,trial_truncated FROM author_trials WHERE author_run=? ORDER BY id DESC LIMIT 10",authorRun);var r=p.executeQuery()){
            while(r.next()){
                long trial=r.getLong(1),experiment=r.getLong(2);
                out.append("Trial ").append(trial).append(" / experiment ").append(experiment).append(": parent ").append(r.getInt(3)).append(", trial ").append(r.getInt(4)).append(" composed surfaces");
                if(r.getInt(5)!=0||r.getInt(6)!=0)out.append(" (bounded/truncated)");
                out.append('\n');
                try(var q=Sql.prepare(c,"SELECT a.parent_generated,a.trial_generated,COALESCE(o.judgment,'UNKNOWN'),COUNT(*) FROM author_trial_surfaces a JOIN experiment_candidates ec ON ec.experiment_id=? JOIN queries q ON q.id=ec.query_id AND q.candidate=a.surface LEFT JOIN observations o ON o.query_id=q.id WHERE a.trial_id=? GROUP BY a.parent_generated,a.trial_generated,COALESCE(o.judgment,'UNKNOWN') ORDER BY 1,2,3",experiment,trial);var rows=q.executeQuery()){
                    while(rows.next())out.append("  ").append(rows.getInt(1)==1?(rows.getInt(2)==1?"Shared":"Parent only"):"Trial only").append(": ").append(rows.getString(3)).append(" ").append(rows.getLong(4)).append('\n');
                }
            }
        }
        return out.isEmpty()?"No comparison prepared":out+"Development acquisition sample, not unbiased validity or proof of coverage.";
    }
}
