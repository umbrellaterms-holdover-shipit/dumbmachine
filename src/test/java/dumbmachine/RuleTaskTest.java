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

/** Phase 5 acceptance (offline, in-memory, scripted author, real native worker, no paid inference):
 *  the machine-owned rule-task pipeline. GrammarMiner marks a supported open query and writes
 *  observed-only constraints; RuleTaskFactory builds an evidence-only rule test; RuleTaskService
 *  hands the author a brief containing ONLY target color + evidence + capability surface (never
 *  spans/memberships/grammars/objectives/scores), scores a scripted CLASSIFY rule locally against a
 *  fresh holdout slice with logged components and zero oracle calls, and promotes on measured
 *  improvement by forking a sealed version and reparenting the learner head. */
public final class RuleTaskTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static void close(double a,double b,double eps,String what){check(Math.abs(a-b)<=eps,what+" expected "+b+" got "+a);}

    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            Path dir=Files.createTempDirectory("dm-rule-task-");
            try{
                Path train=dir.resolve("train.txt");
                Files.writeString(train,"red dogs run\nred cats sleep\ngreen birds fly\n");
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
                long sRed=Sql.number(c,"SELECT id FROM sentences WHERE surface=?","red dogs run");
                var frags=new Fragments(c);
                long fDogs=frags.literal("dogs"),fCats=frags.literal("cats"),fRun=frags.literal("run");
                var qs=new QueryStore(c);
                long qRed=qs.create("ctx-0",QueryStore.Kind.RULE_TARGET,QueryStore.OriginType.SENTENCE,sRed,
                    QueryStore.tokenByteSpan("red dogs run",1,2)[0],QueryStore.tokenByteSpan("red dogs run",1,2)[1],1,8,"dm-v2-fragment","fake/test");
                var store=new EvidenceStoreV2(c);
                check(store.record("ctx-0",qRed,fDogs,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.VALID,EvidenceStoreV2.Source.PROVENANCE,"provenance","1",qs.substitute(qRed,"dogs"),false)),"seed dogs provenance");
                check(store.record("ctx-0",qRed,fCats,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.VALID,EvidenceStoreV2.Source.ORACLE,"fake/oracle","1",qs.substitute(qRed,"cats"),false)),"seed cats valid");
                check(store.record("ctx-0",qRed,fRun,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.INVALID,EvidenceStoreV2.Source.ORACLE,"fake/oracle","1",qs.substitute(qRed,"run"),false)),"seed run invalid");

                var version=DemoGrammar.install(c).version();
                var ps=new PopulationStore(c);
                var learner=ps.defaultLearner();
                ps.setHead(learner.id(),version);   // align learner head to the demo grammar the task targets

                // ---- GrammarMiner: open query + observed-only constraints ----
                var miner=new GrammarMiner(c);
                var summary=miner.mine("ctx-0");
                check(summary.queriesExamined()==1,"expected 1 examined query");
                check(summary.queriesOpen()==1,"query must be open (alternative_valid>=1, binary_support>=2)");
                check(summary.constraints()>=3,"constraints not written for observed edges");
                check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_constraints WHERE context_key='ctx-0' AND basis='PROVENANCE'")==1,"provenance constraint missing");
                check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_constraints WHERE context_key='ctx-0' AND basis='ORACLE'")==2,"oracle constraints missing");
                var open=miner.openQueries("ctx-0");
                check(open.size()==1&&open.get(0).queryId()==qRed,"open query resolution wrong");

                // ---- RuleTaskService: brief has only target color + evidence + surface ----
                var service=new RuleTaskService(c);
                var brief=service.open(open.get(0),"ctx-0",version,"dm-v2-fragment","fake/author");
                String rendered=brief.render();
                check(rendered.contains("target color id: "+brief.targetColor()),"brief lacks target color");
                check(rendered.contains("capability surface")&&rendered.contains("canonical form"),"brief lacks capability surface");
                // Defect-4 fix: the train/holdout split is persisted at open time and the holdout is
                // hidden from the author brief — the brief carries only the train samples.
                var persistedSplit=new RuleTestFactory(c).holdoutFragments(brief.testId());
                check(brief.evidence().size()==3-persistedSplit.size(),"brief evidence count wrong: brief must exclude the persisted holdout");
                for(var s:brief.evidence()){
                    check(!persistedSplit.contains(s.fragmentId()),"brief leaks a holdout fragment");
                    check(Set.of("ORACLE","PROVENANCE","HOLDOUT").contains(s.source()),"brief leaks non-evidence label");
                }
                check(!rendered.contains("objective")&&!rendered.contains("expected label")&&!rendered.contains("score"),
                    "brief leaks objective/expected labels/scores");

                // ---- scripted author: a CLASSIFY rule recognizing the animal slot population ----
                var rule=CompositionRule.parse(9001,"animals",CompositionRule.classifySource("animals",
                    new CompositionRule.Or(List.of(new CompositionRule.HasToken("dogs"),new CompositionRule.HasToken("cats"),new CompositionRule.HasToken("birds"))),
                    brief.targetColor()));

                // ---- score against evidence + fresh holdout (zero oracle calls) ----
                var score=service.score(brief.authorRunId(),rule,42L);
                check(score.balancedAccuracy()>0.5,"rule should separate animals from non-animals: "+score.balancedAccuracy());
                check(score.coverage()>0.0,"rule must cover valid animals");
                check(score.complexity()==3,"or(3 tokens) should cost 3 atoms, got "+score.complexity());
                check(Sql.string(c,"SELECT state FROM dm_v2_rule_task_authors WHERE author_run=?",brief.authorRunId()).equals("scored"),
                    "task not scored");

                // ---- promote on measured improvement: fork + reparent head ----
                long before=learner.currentVersion();
                long trial=service.promote(brief.authorRunId(),rule);
                check(trial>before,"promotion did not fork a newer version");
                check(Sql.number(c,"SELECT current_version FROM learners WHERE id=?",learner.id())==trial,"learner head not reparented to trial");
                check(Sql.string(c,"SELECT state FROM dm_v2_rule_task_authors WHERE author_run=?",brief.authorRunId()).equals("promoted"),
                    "task not marked promoted");
                check(Sql.number(c,"SELECT COUNT(*) FROM version_productions WHERE version_id=? AND production_id IN (SELECT id FROM productions WHERE name='animals')",trial)==1,"trial should carry the promoted rule");

                System.out.println("PASS: open-query mining, observed-only constraints, evidence-only rule test, bounded author brief, zero-oracle scoring with components, promote-on-improvement fork+reparent");
            }finally{
                try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}catch(Exception ignored){}
            }
        }
    }
}