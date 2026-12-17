package dumbmachine;

import dumbmachine.api.*;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.persistence.*;
import java.nio.file.*;
import java.util.*;

/** Contract completion: typed-domain criteria-parameterized matched evaluation feeds ONE input-leaf set
 *  to parent and trial identically, artifact-level evaluators judge produced artifacts with real host
 *  structural checks, external evidence joins and may veto conclusions, and improveTyped promotes
 *  exactly once when recommended; replay is journal-backed. */
public final class TypedEvaluationTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-eval-test-");
        try{
            Path train=dir.resolve("train.txt");Files.writeString(train,"red dogs run\nblue cats sleep\n");
            Path db=dir.resolve("fixture.db");
            try(var c=Database.open(db)){
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
                var service=new ContractService(c);
                long sent=Sql.number(c,"SELECT id FROM sentences WHERE surface='red dogs run'");
                var trial=service.modify(service.systemRef(1),proposal(sent),"offline/scripted",null);
                long trialVersion=trial.grammarVersionId();
                // Matched evaluation: parent (root, no typed rules) vs trial, identical leaf set for both.
                var result=service.evaluateTyped("op-eval-1",service.systemRef(1),trial.ref(),"scene",
                    "dumbmachine/derivability/1","dumbmachine/artifact-evaluator/1",42,8,List.of());
                check(result.get("conclusionRef")!=null,"Conclusion recorded");
                Map<?,?> parentMetrics=(Map<?,?>)result.get("parentMetrics");
                Map<?,?> trialMetrics=(Map<?,?>)result.get("trialMetrics");
                check(Boolean.FALSE.equals(parentMetrics.get("derivable")),"Parent with no typed rules is not derivable (bounded)");
                check(Boolean.TRUE.equals(trialMetrics.get("derivable")),"Trial composed typed outputs under matched settings");
                check("trial-outperforms".equals(String.valueOf(result.get("comparison"))),"Comparison recognizes the producing trial");
                // Genuinely matched inputs: the SAME leaf set was fed to both versions, derived once from the trial rule.
                check(parentMetrics.get("matchedInputs").equals(trialMetrics.get("matchedInputs")),"Identical matched inputs fed to parent and trial");
                check(((List<?>)trialMetrics.get("matchedInputs")).size()==2,"Matched input set derived once from the trial rule");
                // Real artifact-level evaluator verdicts, not mock metrics.
                Map<?,?> parentJudge=(Map<?,?>)result.get("parentJudgment");
                Map<?,?> trialJudge=(Map<?,?>)result.get("trialJudgment");
                check("NO_OUTPUT".equals(String.valueOf(parentJudge.get("verdict"))),"Evaluator found no parent artifact to judge");
                check("VERIFIED".equals(String.valueOf(trialJudge.get("verdict"))),"Artifact evaluator VERIFIED the produced scene: "+trialJudge);
                // The judged artifact is durable and re-readable under its content-addressed ref.
                var trialChecks=(Map<?,?>)((Map<?,?>)trialJudge.get("checks"));
                var trialArtifacts=(List<?>)trialChecks.get("artifacts");
                var artifactRefMap=(Map<?,?>)((Map<?,?>)trialArtifacts.get(0)).get("artifactRef");
                var judgedRef=new Ref(String.valueOf(artifactRefMap.get("namespace")),String.valueOf(artifactRefMap.get("id")),
                    String.valueOf(artifactRefMap.get("version")),String.valueOf(artifactRefMap.get("contentHash")));
                String judgedContent=service.findArtifact(judgedRef);
                check(judgedContent.toLowerCase().contains("matched-scene-42-1")&&judgedContent.toLowerCase().contains("matched-scene-42-2"),
                    "Judged artifact renders the matched inputs: "+judgedContent);
                check("promote".equals(String.valueOf(result.get("recommendation"))),"Structural recommendation promotes the verified trial");
                check(Sql.number(c,"SELECT COUNT(*) FROM evidence_events WHERE event_source='dumbmachine.evaluation'")==2,"Two matched observations recorded");
                check(Sql.number(c,"SELECT COUNT(*) FROM evidence_judgments WHERE criterion_ref='dumbmachine/derivability/1'")==2,"Two metric criterion judgments recorded");
                check(Sql.number(c,"SELECT COUNT(*) FROM evidence_judgments WHERE evaluator_ref='dumbmachine/artifact-evaluator/1'")==2,"Two artifact evaluator judgments recorded");
                // Replay returns the stored evaluation without duplicating observations or judgments.
                long eventsBefore=Sql.number(c,"SELECT COUNT(*) FROM evidence_events");
                var rerun=service.evaluateTyped("op-eval-1",service.systemRef(1),trial.ref(),"scene",
                    "dumbmachine/derivability/1","dumbmachine/artifact-evaluator/1",42,8,List.of());
                check(Canonical.write(rerun).equals(Canonical.write(result)),"Replay returns the original evaluation result");
                check(Sql.number(c,"SELECT COUNT(*) FROM evidence_events")==eventsBefore,"Replay recorded no duplicate observations");
                // External evidence joins a later conclusion: a negative reader vote VETOES promotion
                // without rewriting the structural comparison.
                var artifactRef=new Ref(Contract.NAMESPACE_ARTIFACTS,"a-ext-1","v1",Contract.hash("reader saw it"));
                new EvidenceService(c).submitObservation(new EvidenceService.Event(new EvidenceService.Flink("anaCat.reader","eval-ext-1"),
                    List.of(artifactRef),"reader.feedback","anaCat/reader-sentiment/1",Map.of("vote","negative"),"2026-12-17T00:00:00Z",null,List.of()));
                var vetoEval=service.evaluateTyped("op-eval-2",service.systemRef(1),trial.ref(),"scene",
                    "dumbmachine/derivability/1","dumbmachine/artifact-evaluator/1",7,8,
                    List.of(new EvidenceService.Flink("anaCat.reader","eval-ext-1")));
                check("veto".equals(String.valueOf(vetoEval.get("recommendation"))),"Negative external evidence vetoes promotion");
                check("trial-outperforms".equals(String.valueOf(vetoEval.get("comparison"))),"Veto does not rewrite the structural comparison");
                check(Sql.number(c,"SELECT COUNT(*) FROM evidence_events WHERE event_source='dumbmachine.evaluation'")==4,"New external evidence does not change old observations");
                // improveTyped with the vetoing ref: evaluation runs, promotion is refused, head unchanged.
                var improveVeto=service.improveTyped("op-improve-1",service.systemRef(1),trial.ref(),"scene",
                    "dumbmachine/derivability/1","dumbmachine/artifact-evaluator/1",7,8,
                    List.of(new EvidenceService.Flink("anaCat.reader","eval-ext-1")));
                check(Boolean.FALSE.equals(improveVeto.get("promoted")),"External veto blocks improvement promotion");
                check(new dumbmachine.population.PopulationStore(c).defaultLearner().currentVersion()!=trialVersion,"Head untouched by vetoed improvement");
                // Exactly-once journaled promotion via expected-head CAS.
                long headBefore=new dumbmachine.population.PopulationStore(c).defaultLearner().currentVersion();
                var learnerRef=new Ref("dumbmachine.system","l1","v1","junk");
                String conclude=service.selectPromote("op-promote-eval",learnerRef,service.systemRef(headBefore),trial.ref(),
                    "dumbmachine/typed-comparison/1",Map.of("comparison","trial-outperforms"),"bounded typed pools");
                String concludeAgain=service.selectPromote("op-promote-eval",learnerRef,service.systemRef(headBefore),trial.ref(),
                    "dumbmachine/typed-comparison/1",Map.of("comparison","trial-outperforms"),"bounded typed pools");
                check(conclude.equals(concludeAgain),"Promotion replay returns the original conclusion");
                check(Sql.number(c,"SELECT COUNT(*) FROM evidence_conclusions WHERE conclusion_ref=?",conclude)==1,"Exactly one promotion conclusion");
                check(new dumbmachine.population.PopulationStore(c).defaultLearner().currentVersion()==trialVersion,"Head promoted exactly once");
                // improveTyped without external refs: evaluate -> recommend promote -> promote, exactly once.
                var improve=service.improveTyped("op-improve-2",service.systemRef(1),trial.ref(),"scene",
                    "dumbmachine/derivability/1","dumbmachine/artifact-evaluator/1",42,8,List.of());
                check(Boolean.TRUE.equals(improve.get("promoted")),"Improvement promoted the verified trial");
                check("promote".equals(String.valueOf(improve.get("recommendation"))),"Improvement recommendation drove the promotion");
                String promotionConclusion=String.valueOf(improve.get("promotionConclusion"));
                check(new dumbmachine.population.PopulationStore(c).defaultLearner().currentVersion()==trialVersion,"Head remains the promoted trial");
                var improveAgain=service.improveTyped("op-improve-2",service.systemRef(1),trial.ref(),"scene",
                    "dumbmachine/derivability/1","dumbmachine/artifact-evaluator/1",42,8,List.of());
                check(Canonical.write(improveAgain).equals(Canonical.write(improve)),"Improvement replay returns the original result");
                check(Sql.number(c,"SELECT COUNT(*) FROM evidence_conclusions WHERE conclusion_ref=?",promotionConclusion)==1,"Promotion recorded exactly once");
            }
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: matched inputs, real artifact evaluator, external veto, exactly-once improvement and replay");
    }
    private static String proposal(long sentence){
        return """
            {"explanation":"evaluation fixture","colors":[
                {"alias":"in1","name":"eval-in","description":"typed input artifact"},
                {"alias":"out","name":"eval-out","description":"typed output artifact"}],
            "spans":[{"alias":"p1","sentence":%d,"start":1,"length":2},{"alias":"p2","sentence":%d,"start":1,"length":2}],
            "memberships":[{"fragment":"p1","color":"in1"},{"fragment":"p2","color":"in1"}],
            "rules":[{"name":"eval-combine","clips":"(defrule eval-combine (item claim ?a @in1) (item claim ?b @in1) => (assert (item scene new @out ?a ?b)) (assert (link ?a ?b eval-link)))"}],"remove":[]}
            """.formatted(sentence,sentence);
    }
}
