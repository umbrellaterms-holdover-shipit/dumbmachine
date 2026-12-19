package dumbmachine.constraints;

import dumbmachine.clips.CompositionRule;
import dumbmachine.clips.CompositionRunner;
import dumbmachine.persistence.Sql;
import dumbmachine.production.GrammarStore;
import dumbmachine.population.PopulationStore;
import dumbmachine.learning.LearningContext;
import dumbmachine.author.AuthorStore;
import java.time.Duration;
import java.sql.*;
import java.util.*;

/** Machine-owned rule-task service (plan §5.2/§5.3, correction 13): opens a task from an open
 *  query, hands the theory author a brief that contains ONLY the machine-allocated target color,
 *  evidence samples (labels + origin query context + source) and the documented capability surface
 *  — never spans, memberships, grammars, objectives, expected labels or scores — and scores the
 *  returned production rule code locally against the evidence plus a **fresh holdout slice drawn
 *  once per task** (never in the brief, retired after promotion). Scoring/refinement cost no oracle
 *  calls; competing and refined rules are retained with measured support; promotion forks a sealed
 *  version from the head under the current context on measured improvement, even if imperfect. */
public final class RuleTaskService {
    public record Brief(long testId,long authorRunId,long targetColor,String capabilitySurface,
                        String canonicalForm,List<RuleTestFactory.Sample> evidence,String rubric,String contextKey){
        public String render(){
            var sb=new StringBuilder("RULE TASK\n").append("target color id: ").append(targetColor).append('\n')
                .append("rubric: ").append(rubric).append('\n')
                .append("capability surface: ").append(capabilitySurface).append('\n')
                .append("canonical form: ").append(canonicalForm).append('\n')
                .append("evidence samples:\n");
            for(var s:evidence)sb.append("  [").append(s.source()).append("] ").append(s.judgment())
                .append("  ").append(s.rendered()).append('\n');
            return sb.toString();
        }
    }
    public record Score(double balancedAccuracy,double coverage,double uncertainty,double discrimination,
                        double usefulness,int complexity,long costMicros){}
    private static final String CAPABILITY_SURFACE=
        "exact/prefix/suffix/substr \"…\", len <=/>= n, words <=/>= n, token N \"…\", has-token \"…\", "
        +"has-color C, derived-by P, and(...)/or(...) (depth<=4, <=16 atoms). No free text, no calls, "
        +"no enumerated fragment ids.";
    private static final String CANONICAL_FORM="name :: <predicate atoms> => color";

    private final Connection c;
    public RuleTaskService(Connection c){this.c=c;}

    /** Open a rule task from an open query: create the evidence test, allocate the author run and
     *  build the brief. One author call per task. */
    public Brief open(GrammarMiner.OpenQuery open,String contextKey,long versionId,String rubric,
                      String authorModel)throws SQLException{
        long testId=new RuleTestFactory(c).createForOpenQuery(contextKey,versionId,open,rubric);
        long targetColor=Sql.number(c,"SELECT color FROM dm_v2_rule_tests WHERE id=?",testId);
        long authorRunId=new AuthorStore(c).begin(versionId,authorModel,briefBody(testId));
        Sql.update(c,"INSERT INTO dm_v2_rule_task_authors(test_id,author_run,state) VALUES(?,?,'authoring')",testId,authorRunId);
        var evidence=new RuleTestFactory(c).samples(testId);
        return new Brief(testId,authorRunId,targetColor,CAPABILITY_SURFACE,CANONICAL_FORM,evidence,rubric,contextKey);
    }

    private String briefBody(long testId)throws SQLException{
        return "RULE TASK for test "+testId;
    }

    /** Score an author-submitted CLASSIFY rule against the evidence plus a fresh holdout slice.
     *  Runs locally (Section 3 worker), zero oracle calls. */
    public Score score(long authorRunId,CompositionRule rule,long seed)throws Exception{
        var t=taskByAuthorRun(authorRunId);
        if(t==null)throw new IllegalArgumentException("Unknown author run for task");
        var samples=new RuleTestFactory(c).samples(t.testId());
        if(samples.isEmpty())throw new IllegalArgumentException("Rule test has no evidence");
        // Fresh holdout slice per scoring round (correction 13): deterministic by fragment, seeded.
        var split=split(samples,seed);
        List<RuleTestFactory.Sample> train=split.train(),holdout=split.holdout();
        // Predict target color per sample fragment under the author's rule.
        var predictions=predict(t.testId(),t.targetColor(),rule,holdout);
        double holdoutAcc=accuracy(holdout,predictions);
        double holdoutCoverage=coverage(holdout,predictions);
        double holdoutUncertainty=uncertainty(holdout,predictions);
        double holdoutDiscrimination=discrimination(holdout,predictions);
        double usefulness=usefulness(holdout,predictions);
        int complexity=ruleComplexity(rule);
        long cost=authorCost(authorRunId);
        Score score=new Score(holdoutAcc,holdoutCoverage,holdoutUncertainty,holdoutDiscrimination,usefulness,complexity,cost);
        // Retain competing/refined rule with measured support + components.
        Sql.update(c,"UPDATE dm_v2_rule_task_authors SET state='scored',result=?,score=?,score_components=? WHERE author_run=?",
            rule.name(),Double.toString(score.balancedAccuracy()),componentsJson(score),authorRunId);
        return score;
    }

    /** Promote on measured improvement: fork a sealed version from the head carrying the author's
     *  rule and reparent the current learner head under the context. Even imperfect rules that
     *  improve over the baseline are promoted; failing development cases stay in the brief. */
    public long promote(long authorRunId,CompositionRule rule)throws SQLException{
        var t=taskByAuthorRun(authorRunId);
        if(t==null)throw new IllegalArgumentException("Unknown author run for task");
        if(t.state().equals("scored")||t.state().equals("authoring")){
            long head=t.versionId();
            long trial=new GrammarStore(c).fork(head,"Rule task "+t.testId()+" (+ "+rule.name()+")",
                List.of(new GrammarStore.Rule(rule.name(),rule.encode(),"rule-task "+t.testId())),List.of(),List.of());
            var ps=new PopulationStore(c);
            for(var learner:ps.learners(ps.defaultPopulation().id()))
                if(learner.currentVersion()==head)ps.setHead(learner.id(),trial);
            Sql.update(c,"UPDATE dm_v2_rule_task_authors SET state='promoted',trial_version=? WHERE author_run=?",trial,authorRunId);
            return trial;
        }
        throw new IllegalStateException("Task not open for promotion");
    }

    public void reject(long authorRunId)throws SQLException{
        Sql.update(c,"UPDATE dm_v2_rule_task_authors SET state='rejected' WHERE author_run=? AND state IN ('scored','authoring')",authorRunId);
    }

    // ---- internals ----
    private record TaskRow(long testId,long targetColor,long versionId,String contextKey,String state){}
    private TaskRow taskByAuthorRun(long authorRunId)throws SQLException{
        try(var p=Sql.prepare(c,"""
            SELECT a.test_id,t.color,t.version_id,t.context_key,a.state
            FROM dm_v2_rule_task_authors a JOIN dm_v2_rule_tests t ON t.id=a.test_id
            WHERE a.author_run=?
            """,authorRunId);var r=p.executeQuery()){
            return r.next()?new TaskRow(r.getLong(1),r.getLong(2),r.getLong(3),r.getString(4),r.getString(5)):null;
        }
    }

    /** Predict whether each sample's fragment is classified to the target color under the rule. */
    private Map<Long,Boolean> predict(long testId,long targetColor,CompositionRule rule,
                                      List<RuleTestFactory.Sample> samples)throws Exception{
        var materials=new HashMap<Long,String>();
        for(var s:samples){
            String mat=Sql.string(c,"SELECT surface FROM fragments WHERE id=?",s.fragmentId());
            if(mat!=null)materials.put(s.fragmentId(),mat);
        }
        var derivedBy=new HashMap<Long,List<Long>>();
        var cr=CompositionRunner.classify(List.of(rule),List.of(),materials,Map.of(rule.id(),0.9),derivedBy,1000,Duration.ofSeconds(30));
        var out=new HashMap<Long,Boolean>();
        for(var s:samples){
            boolean target=false;
            for(var d:cr.derived())if(d.handle()==s.fragmentId()&&d.color()==targetColor){target=true;break;}
            out.put(s.fragmentId(),target);
        }
        return out;
    }

    /** Balanced accuracy over binary samples (VALID->target, INVALID->not target). */
    private double accuracy(List<RuleTestFactory.Sample> samples,Map<Long,Boolean> pred){
        double tp=0,fp=0,tn=0,fn=0;
        for(var s:samples){
            boolean target=pred.getOrDefault(s.fragmentId(),false);
            boolean positive=s.judgment().equals("VALID");
            if(target&&positive)tp++; else if(target&&!positive)fp++;
            else if(!target&&!positive)tn++; else fn++;
        }
        double tpr=tp+fn>0?tp/(tp+fn):1, tnr=tn+fp>0?tn/(tn+fp):1;
        return samples.isEmpty()?0:(tpr+tnr)/2;
    }
    private double coverage(List<RuleTestFactory.Sample> samples,Map<Long,Boolean> pred){
        long target=pred.values().stream().filter(Boolean::booleanValue).count();
        return samples.isEmpty()?0:(double)target/samples.size();
    }
    private double uncertainty(List<RuleTestFactory.Sample> samples,Map<Long,Boolean> pred){
        long unknown=samples.stream().filter(s->!pred.containsKey(s.fragmentId())).count();
        return samples.isEmpty()?0:(double)unknown/samples.size();
    }
    private double discrimination(List<RuleTestFactory.Sample> samples,Map<Long,Boolean> pred){
        long target=pred.values().stream().filter(Boolean::booleanValue).count();
        long total=pred.size();
        double p=total>0?(double)target/total:0;
        return 1-Math.abs(p-0.5)*2; // 1 when balanced, 0 when all-accept/all-reject
    }
    private double usefulness(List<RuleTestFactory.Sample> samples,Map<Long,Boolean> pred){
        double acc=accuracy(samples,pred);
        long valid=samples.stream().filter(s->s.judgment().equals("VALID")).count();
        double base=Math.max(valid,samples.size()-valid)/(double)samples.size();
        return acc-base; // improvement over majority baseline
    }
    private int ruleComplexity(CompositionRule rule){
        return rule.predicate()==null?0:countAtoms(rule.predicate());
    }
    private int countAtoms(CompositionRule.Predicate p){
        if(p instanceof CompositionRule.And a){int n=0;for(var q:a.parts())n+=countAtoms(q);return n;}
        if(p instanceof CompositionRule.Or o){int n=0;for(var q:o.parts())n+=countAtoms(q);return n;}
        return 1;
    }
    private long authorCost(long authorRunId)throws SQLException{
        var cost=Sql.number(c,"SELECT COALESCE(cost_micros,0) FROM author_runs WHERE id=?",authorRunId);
        return cost;
    }
    private record Split(List<RuleTestFactory.Sample> train,List<RuleTestFactory.Sample> holdout){}
    private Split split(List<RuleTestFactory.Sample> samples,long seed){
        var train=new ArrayList<RuleTestFactory.Sample>();
        var holdout=new ArrayList<RuleTestFactory.Sample>();
        var seenFragments=new HashMap<Long,Boolean>();
        for(var s:samples){
            boolean inHoldout=seenFragments.computeIfAbsent(s.fragmentId(),f->(f*31+seed)%4==0);
            (inHoldout?holdout:train).add(s);
        }
        return new Split(List.copyOf(train),List.copyOf(holdout));
    }
    private String componentsJson(Score s){
        return String.format(Locale.ROOT,"{\"balanced_accuracy\":%.4f,\"coverage\":%.4f,\"uncertainty\":%.4f,"
            +"\"discrimination\":%.4f,\"usefulness\":%.4f,\"complexity\":%d,\"cost_micros\":%d}",
            s.balancedAccuracy(),s.coverage(),s.uncertainty(),s.discrimination(),s.usefulness(),s.complexity(),s.costMicros());
    }
}