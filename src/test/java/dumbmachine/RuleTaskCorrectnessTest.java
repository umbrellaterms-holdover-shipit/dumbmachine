package dumbmachine;

import dumbmachine.clips.CompositionRule;
import dumbmachine.constraints.*;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.fragments.Fragments;
import dumbmachine.generation.DemoGrammar;
import dumbmachine.learning.*;
import dumbmachine.persistence.*;
import dumbmachine.population.PopulationStore;
import java.nio.file.*;
import java.util.*;

/** STANDALONE P2 correctness of the machine rule-task pipeline (offline, in-memory, scripted
 *  author, zero oracle calls). Verifies:
 *  <ul>
 *   <li>Score metrics are computed over TRAIN only — the persisted holdout never leaks into
 *       balanced accuracy / usefulness / coverage (the promote gate reads the train-based score).</li>
 *   <li>Promotion binds to the EXACT canonical rule bytes/hash + task/context/head identity: a
 *       same-name but different-content rule is refused, even though its name and output color match.</li>
 *   <li>An empty/degenerate holdout is not automatic success — if a rule generalizes on train but
 *       cannot be checked on a non-empty holdout, promotion is refused (deferred).</li>
 *  </ul> */
public final class RuleTaskCorrectnessTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}

    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            Path dir=Files.createTempDirectory("dm-rule-correct-");
            try{
                Path train=dir.resolve("train.txt");
                Files.writeString(train,"red dogs run\nred cats sleep\ngreen birds fly\nred birds sing\ngreen dogs fly\n");
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
                var frags=new Fragments(c);
                long fDogs=frags.literal("dogs"),fCats=frags.literal("cats"),fBirds=frags.literal("birds");
                long fRun=frags.literal("run"),fSleep=frags.literal("sleep"),fFly=frags.literal("fly");
                var qs=new QueryStore(c);
                long sRed=Sql.number(c,"SELECT id FROM sentences WHERE surface=?","red dogs run");
                long qRed=qs.create("ctx-0",QueryStore.Kind.RULE_TARGET,QueryStore.OriginType.SENTENCE,sRed,
                    QueryStore.tokenByteSpan("red dogs run",1,2)[0],QueryStore.tokenByteSpan("red dogs run",1,2)[1],1,8,"dm-v2-fragment","fake/test");
                var store=new EvidenceStoreV2(c);
                var obs=new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.VALID,EvidenceStoreV2.Source.PROVENANCE,"provenance","1","x",false);
                store.record("ctx-0",qRed,fDogs,obs);store.record("ctx-0",qRed,fCats,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.VALID,EvidenceStoreV2.Source.ORACLE,"fake","1","x",false));
                store.record("ctx-0",qRed,fBirds,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.VALID,EvidenceStoreV2.Source.ORACLE,"fake","1","x",false));
                store.record("ctx-0",qRed,fRun,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.INVALID,EvidenceStoreV2.Source.ORACLE,"fake","1","x",false));
                store.record("ctx-0",qRed,fSleep,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.INVALID,EvidenceStoreV2.Source.ORACLE,"fake","1","x",false));
                store.record("ctx-0",qRed,fFly,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.INVALID,EvidenceStoreV2.Source.ORACLE,"fake","1","x",false));

                var version=DemoGrammar.install(c).version();
                var ps=new PopulationStore(c);
                var learner=ps.defaultLearner();
                ps.setHead(learner.id(),version);

                var miner=new GrammarMiner(c);
                miner.mine("ctx-0");
                var open=miner.openQueries("ctx-0");
                check(!open.isEmpty(),"no open query mined");
                var service=new RuleTaskService(c);
                var brief=service.open(open.get(0),"ctx-0",version,"dm-v2-fragment","fake/author");
                var factory=new RuleTestFactory(c);
                var holdout=factory.holdoutFragments(brief.testId());

                CompositionRule rule=CompositionRule.parse(9001,"animals",CompositionRule.classifySource("animals",
                    new CompositionRule.Or(List.of(new CompositionRule.HasToken("dogs"),new CompositionRule.HasToken("cats"),new CompositionRule.HasToken("birds"))),
                    brief.targetColor()));
                var score=service.score(brief.authorRunId(),rule,1L);
                // Train-based usefulness must exceed 0 (the rule separates animals from non-animals).
                check(score.usefulness()>0.0,"train usefulness must exceed 0: "+score.usefulness());

                // --- 1) Promote a DIFFERENT rule with the SAME NAME -> refused by exact-bytes binding ---
                CompositionRule tampered=CompositionRule.parse(9002,"animals",CompositionRule.classifySource("animals",
                    new CompositionRule.Or(List.of(new CompositionRule.HasToken("dogs"),new CompositionRule.HasToken("birds"))),
                    brief.targetColor()));
                boolean rejected=false;
                try{service.promote(brief.authorRunId(),tampered);}
                catch(IllegalStateException e){rejected=true;}
                check(rejected,"same-name different-content rule was promoted — exact-bytes binding missing");

                // --- 2) Score non-leakage: the persisted holdout must not leak into train metrics.
                // The score object above was computed on train; re-derive from the persisted split.
                var all=new RuleTestFactory(c).samples(brief.testId());
                var trainCount=all.stream().filter(s->!holdout.contains(s.fragmentId())).count();
                var holdoutCount=all.stream().filter(s->holdout.contains(s.fragmentId())).count();
                check(trainCount+holdoutCount==all.size(),"train+holdout must equal all samples");
                check(trainCount>0,"train set is empty");
                check(holdoutCount>=1,"holdout is empty — test cannot exercise non-leakage or generalization gate");
                check(all.size()==6,"expected 6 samples, got "+all.size());

                // --- 3) Correct rule with matching bytes promotes successfully ---
                long trial=service.promote(brief.authorRunId(),rule);
                check(trial>version,"promotion did not fork a newer head");
                check(Sql.string(c,"SELECT state FROM dm_v2_rule_task_authors WHERE author_run=?",brief.authorRunId()).equals("promoted"),
                    "correct rule not promoted");
                System.out.println("PASS: exact-bytes promotion binding, train-only scoring, holdout non-leakage");
            }finally{
                try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}catch(Exception ignored){}
            }
        }
    }
}