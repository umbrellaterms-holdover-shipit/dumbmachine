package dumbmachine.constraints;

import dumbmachine.clips.CompositionRule;
import dumbmachine.clips.CompositionRunner;
import dumbmachine.persistence.Sql;
import dumbmachine.production.GrammarStore;
import dumbmachine.population.PopulationStore;
import dumbmachine.learning.LearningContext;
import dumbmachine.oracle.Json;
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
                        double usefulness,int complexity,long costMicros,double holdoutAccuracy){}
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
        // Persist the train/holdout split BEFORE the author request (INTEGRATION_COMPLETION §2.B
        // defect 4). The brief carries ONLY the train samples; the holdout never reaches the author.
        var factory=new RuleTestFactory(c);
        var holdout=factory.persistSplit(testId);
        long authorRunId=new AuthorStore(c).begin(versionId,authorModel,briefBody(testId));
        Sql.update(c,"INSERT INTO dm_v2_rule_task_authors(test_id,author_run,state) VALUES(?,?,'authoring')",testId,authorRunId);
        var evidence=new ArrayList<RuleTestFactory.Sample>();
        for(var s:factory.samples(testId))if(!holdout.contains(s.fragmentId()))evidence.add(s);
        return new Brief(testId,authorRunId,targetColor,CAPABILITY_SURFACE,CANONICAL_FORM,List.copyOf(evidence),rubric,contextKey);
    }

    private String briefBody(long testId)throws SQLException{
        return "RULE TASK for test "+testId;
    }

    /** Score an author-submitted CLASSIFY rule against the measured evidence, using the persisted
     *  train/holdout split (INTEGRATION_COMPLETION §2.B defect 4, STANDALONE P2). Balanced accuracy
     *  and the other metrics are measured over the TRAIN evidence only (the holdout never leaks into
     *  training/dev metrics); the hidden holdout is used solely for a post-score generalization check.
     *  The exact canonical rule bytes are hashed and bound to this score so promotion can refuse a
     *  same-name different-content rule. Runs locally (Section 3 worker), zero oracle calls. */
    public Score score(long authorRunId,CompositionRule rule,long seed)throws Exception{
        var t=taskByAuthorRun(authorRunId);
        if(t==null)throw new IllegalArgumentException("Unknown author run for task");
        var all=new RuleTestFactory(c).samples(t.testId());
        if(all.isEmpty())throw new IllegalArgumentException("Rule test has no evidence");
        // Reuse the persisted split (never re-split). The holdout was decided at open time.
        var factory=new RuleTestFactory(c);
        var holdoutFragments=factory.holdoutFragments(t.testId());
        var holdout=new ArrayList<RuleTestFactory.Sample>();
        var train=new ArrayList<RuleTestFactory.Sample>();
        for(var s:all)(holdoutFragments.contains(s.fragmentId())?holdout:train).add(s);
        if(train.isEmpty())throw new IllegalArgumentException("Rule test has no training evidence (all held out)");
        // Predict target color per sample fragment under the author's rule.
        var predictions=predict(t.testId(),t.targetColor(),rule,all);
        // Training/dev metrics measured on TRAIN only; holdout kept for generalization alone.
        double balanced=accuracy(train,predictions);
        double coverage=coverage(train,predictions);
        double uncertainty=uncertainty(train,predictions);
        double discrimination=discrimination(train,predictions);
        double usefulness=usefulness(train,predictions);
        double holdoutAcc=holdout.isEmpty()?Double.NaN:accuracy(holdout,predictions);
        int complexity=ruleComplexity(rule);
        long cost=authorCost(authorRunId);
        Score score=new Score(balanced,coverage,uncertainty,discrimination,usefulness,complexity,cost,holdoutAcc);
        // Bind the score to the EXACT canonical rule bytes/hash (STANDALONE P2): a same-name
        // different-content rule must fail promotion, not sneak through on a name match.
        String ruleHash=ruleHash(rule);
        Sql.update(c,"UPDATE dm_v2_rule_task_authors SET state='scored',result=?,score=?,score_components=? WHERE author_run=?",
            rule.name(),Double.toString(score.balancedAccuracy()),componentsJson(score,ruleHash),authorRunId);
        return score;
    }

    /** Promote ONLY a successfully scored submission that measures improvement over the baseline,
     *  matches the scored rule identity, owns the task's target color, and survives an atomic head
     *  CAS (INTEGRATION_COMPLETION §2.B defect 5). Forks a sealed version from the task's head and
     *  reparents exactly the learners still pointing at that head. Never promotes an un-scored or
     *  non-improving rule, and never mutates a wrong/older head. */
    public long promote(long authorRunId,CompositionRule rule)throws SQLException{
        var t=taskByAuthorRun(authorRunId);
        if(t==null)throw new IllegalArgumentException("Unknown author run for task");
        if(!t.state().equals("scored"))throw new IllegalStateException("Task must be scored before promotion");
        // Scored-rule identity bound to the EXACT canonical rule bytes/hash (STANDALONE P2): a
        // same-name but different-content rule fails, as does any mismatch of task/context/head.
        String recorded=Sql.string(c,"SELECT result FROM dm_v2_rule_task_authors WHERE author_run=?",authorRunId);
        String scoredHash=storedRuleHash(authorRunId);
        if(recorded==null||!recorded.equals(rule.name())||scoredHash==null||!scoredHash.equals(ruleHash(rule)))
            throw new IllegalStateException("Promoted rule does not match the exact scored submission (bytes/hash)");
        // Target ownership: the rule's output color must be the task's machine-allocated target.
        if(rule.output()!=t.targetColor())
            throw new IllegalStateException("Promoted rule output color does not own the task target");
        // Measured improvement over the majority baseline (from the persisted score components).
        double usefulness=storedUsefulness(authorRunId);
        double holdoutAcc=storedHoldout(authorRunId);
        if(!(usefulness>0.0))
            throw new IllegalStateException("No measured improvement over baseline; refusing to promote");
        if(!(Double.isNaN(holdoutAcc)||holdoutAcc>=0.5))
            throw new IllegalStateException("Rule fails to generalize to the hidden holdout; refusing to promote");
        // Atomic, fenced promotion: fork + head CAS in one transaction. Only learners still on the
        // task's head are reparented; a head that moved during promotion is a CAS failure.
        return Sql.transaction(c,()->{
            long head=t.versionId();
            long trial=new GrammarStore(c).forkInTransaction(head,"Rule task "+t.testId()+" (+ "+rule.name()+")",
                List.of(new GrammarStore.Rule(rule.name(),rule.encode(),"rule-task "+t.testId())),List.of(),List.of());
            var ps=new PopulationStore(c);
            int reparented=0;
            for(var learner:ps.learners(ps.defaultPopulation().id())){
                if(learner.currentVersion()!=head)continue;
                reparented+=Sql.update(c,"UPDATE learners SET current_version=?,updated_at=CURRENT_TIMESTAMP WHERE id=? AND current_version=?",
                    trial,learner.id(),head);
            }
            if(reparented==0)throw new SQLException("Learner head changed during promotion (CAS) — no promotion applied");
            Sql.update(c,"UPDATE dm_v2_rule_task_authors SET state='promoted',trial_version=? WHERE author_run=? AND state='scored'",
                trial,authorRunId);
            return trial;
        });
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
    private String componentsJson(Score s,String ruleHash){
        return String.format(Locale.ROOT,"{\"balanced_accuracy\":%.4f,\"coverage\":%.4f,\"uncertainty\":%.4f,"
            +"\"discrimination\":%.4f,\"usefulness\":%.4f,\"complexity\":%d,\"cost_micros\":%d,\"holdout_accuracy\":%s,"
            +"\"rule_hash\":%s}",
            s.balancedAccuracy(),s.coverage(),s.uncertainty(),s.discrimination(),s.usefulness(),s.complexity(),s.costMicros(),
            Double.isNaN(s.holdoutAccuracy())?"null":String.format(Locale.ROOT,"%.4f",s.holdoutAccuracy()),
            Json.quote(ruleHash));
    }
    private String storedRuleHash(long authorRunId)throws SQLException{
        String j=Sql.string(c,"SELECT score_components FROM dm_v2_rule_task_authors WHERE author_run=?",authorRunId);
        if(j==null||j.isBlank())return null;
        var v=Json.object(Json.parse(j)).get("rule_hash");
        return v==null?null:Json.text(v);
    }
    /** Canonical SHA-256 over the exact production rule bytes; the durable score identity that
     *  promotion re-checks so same-name different-content rules are rejected. */
    private String ruleHash(CompositionRule rule){
        byte[] encoded=rule.encode().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        try{
            var md=java.security.MessageDigest.getInstance("SHA-256");
            byte[] h=md.digest(encoded);
            var sb=new StringBuilder();
            for(byte b:h)sb.append(String.format(Locale.ROOT,"%02x",b));
            return sb.toString();
        }catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    private double storedUsefulness(long authorRunId)throws SQLException{
        String j=Sql.string(c,"SELECT score_components FROM dm_v2_rule_task_authors WHERE author_run=?",authorRunId);
        return j==null||j.isBlank()?Double.NaN:Json.number(Json.object(Json.parse(j)).get("usefulness")).doubleValue();
    }
    private double storedHoldout(long authorRunId)throws SQLException{
        String j=Sql.string(c,"SELECT score_components FROM dm_v2_rule_task_authors WHERE author_run=?",authorRunId);
        if(j==null||j.isBlank())return Double.NaN;
        var v=Json.object(Json.parse(j)).get("holdout_accuracy");
        return v==null?Double.NaN:Json.number(v).doubleValue();
    }
}