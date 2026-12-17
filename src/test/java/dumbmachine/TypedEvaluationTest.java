package dumbmachine;

import dumbmachine.api.*;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.persistence.*;
import java.nio.file.*;
import java.util.*;

/** Contract completion: typed-domain criteria-parameterized matched evaluation records observations and
 *  criterion judgments, folds external evidence into policy-versioned conclusions without treating it as
 *  structural truth, and supports exactly-once promotion; replay is journal-backed. */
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
                // Matched evaluation: parent (root, no typed rules) vs trial (typed rules), same settings.
                var result=service.evaluateTyped("op-eval-1",service.systemRef(1),trial.ref(),"scene",
                    "dumbmachine/derivability/1","dumbmachine/production-engine/1",42,8,List.of());
                check(result.get("conclusionRef")!=null,"Conclusion recorded");
                Map<?,?> parentMetrics=(Map<?,?>)result.get("parentMetrics");
                Map<?,?> trialMetrics=(Map<?,?>)result.get("trialMetrics");
                check(Boolean.FALSE.equals(parentMetrics.get("derivable")),"Parent with no typed rules is not derivable (bounded)");
                check(Boolean.TRUE.equals(trialMetrics.get("derivable")),"Trial composed typed outputs under matched settings");
                check("trial-outperforms".equals(String.valueOf(result.get("comparison"))),"Comparison recognizes the producing trial");
                check(Sql.number(c,"SELECT COUNT(*) FROM evidence_events WHERE event_source='dumbmachine.evaluation'")==2,"Two matched observations recorded");
                check(Sql.number(c,"SELECT COUNT(*) FROM evidence_judgments WHERE criterion_ref='dumbmachine/derivability/1'")==2,"Two criterion judgments recorded");
                long eventsBefore=Sql.number(c,"SELECT COUNT(*) FROM evidence_events");
                var rerun=service.evaluateTyped("op-eval-1",service.systemRef(1),trial.ref(),"scene",
                    "dumbmachine/derivability/1","dumbmachine/production-engine/1",42,8,List.of());
                check(Canonical.write(rerun).equals(Canonical.write(result)),"Replay returns the original evaluation result");
                check(Sql.number(c,"SELECT COUNT(*) FROM evidence_events")==eventsBefore,"Replay recorded no duplicate observations");
                // External evidence joins a later conclusion without altering old observations.
                var artifactRef=new Ref(Contract.NAMESPACE_ARTIFACTS,"a-ext-1","v1",Contract.hash("reader saw it"));
                new EvidenceService(c).submitObservation(new EvidenceService.Event(new EvidenceService.Flink("anaCat.reader","eval-ext-1"),
                    List.of(artifactRef),"reader.feedback","anaCat/reader-sentiment/1",Map.of("vote","negative"),"2026-12-17T00:00:00Z",null,List.of()));
                service.evaluateTyped("op-eval-2",service.systemRef(1),trial.ref(),"scene",
                    "dumbmachine/derivability/1","dumbmachine/production-engine/1",7,8,
                    List.of(new EvidenceService.Flink("anaCat.reader","eval-ext-1")));
                check(Sql.number(c,"SELECT COUNT(*) FROM evidence_events WHERE event_source='dumbmachine.evaluation'")==4,"New external evidence does not change old observations");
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
            }
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: typed matched evaluation, external evidence, exactly-once promotion and replay");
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
