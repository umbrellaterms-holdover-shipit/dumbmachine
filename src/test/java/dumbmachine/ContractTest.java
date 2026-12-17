package dumbmachine;

import dumbmachine.api.*;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.generation.DemoGrammar;
import dumbmachine.persistence.*;
import dumbmachine.population.PopulationStore;
import java.nio.file.*;
import java.util.*;

/** Contract production/1.0: canonical boundaries, idempotent operations, event-based evidence,
 *  system create/fork/modify/recombine, legacy execute, and expected-head promote over real SQLite + CLIPS. */
public final class ContractTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static String resource(String name)throws Exception{
        try(var in=ContractTest.class.getResourceAsStream("/contract/"+name)){return new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);}
    }
    @SuppressWarnings("unchecked")
    private static Map<String,Object> read(String name)throws Exception{return (Map<String,Object>)dumbmachine.oracle.Json.parse(resource(name));}

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-contract-test-");
        try{
            Path train=dir.resolve("train.txt");Files.writeString(train,"red dogs run\nblue cats sleep\n");
            Path db=dir.resolve("fixture.db");
            long demo;
            try(var c=Database.open(db)){
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
                demo=DemoGrammar.install(c).version();
                var service=new ContractService(c);
                // ---- capabilities are offline and describe the negotiated surface ----
                var caps=service.capabilities();
                check(caps.get("contractVersion").equals("production/1.0")&&caps.get("operations").toString().contains("execute"),"Capabilities descriptor");
                check(caps.get("criteria").toString().contains("natural-fragment-v2"),"Seeded criteria");
                // ---- operation journal idempotency and request-hash conflict ----
                var journal=new OperationJournal(c);
                var request1=read("generation-request.json");
                var first=journal.record("op-demo-1","production/1.0",request1);
                check(first.state().equals("QUEUED"),"Operation queued");
                var same=journal.record("op-demo-1","production/1.0",request1);
                check(same.state().equals("QUEUED")&&same.requestHash().equals(first.requestHash()),"Idempotent same request");
                try{journal.record("op-demo-1","production/1.0",Map.of("different",true));throw new AssertionError("Hash conflict accepted");}
                catch(IllegalStateException expected){}
                check(journal.started("op-demo-1").state().equals("RUNNING"),"Started");
                check(journal.completed("op-demo-1",Map.of("ok",true)).state().equals("COMPLETED"),"Completed");
                try{journal.started("op-demo-1");throw new AssertionError("Terminal state restarted");}
                catch(IllegalStateException expected){}
                // ---- event-based evidence: replay no-op; integrity conflict; multi-judgment coexistence ----
                var evidence=new EvidenceService(c);
                var event=EventFromFixture(dir);
                check(evidence.submitObservation(event),"First observation ingested");
                check(!evidence.submitObservation(event),"Exact replay is a no-op");
                try{
                    evidence.submitObservation(new EvidenceService.Event(new EvidenceService.Flink("anaCat.reader","ev-0001"),
                        List.of(event.subjectRefs().get(0)),event.eventKind(),event.payloadSchemaRef(),Map.of("vote","negative"),event.observedAt(),null,List.of()));
                    throw new AssertionError("Same event id with different payload accepted");
                }catch(IllegalStateException expected){}
                var artifactRef=event.subjectRefs().get(0);
                evidence.addCriterion(new EvidenceService.Criterion("alaCat.reader.v1",0,"Reader sentiment","QUALITATIVE","reader votes"));
                // Binary validity is one criterion; a second reader criterion coexists over the same subject.
                evidence.addJudgment(new EvidenceService.Judgment("j1",List.of(artifactRef),"dumbmachine/natural-fragment-v2","dumbmachine/openrouter",
                    List.of(new EvidenceService.Flink("anaCat.reader","ev-0001")),Map.of("value","VALID"),"REPORTED",null,"2026-12-17T00:00:00Z",null));
                evidence.addJudgment(new EvidenceService.Judgment("j2",List.of(artifactRef),"dumbmachine/natural-fragment-v2","dumbmachine/openrouter",
                    List.of(new EvidenceService.Flink("anaCat.reader","ev-0002")),Map.of("value","INVALID"),"REPORTED",null,"2026-12-17T00:01:00Z",null));
                check(evidence.judgmentsFor(0,artifactRef).size()==2,"Multiple judgments coexist across runs under the same criterion/evaluator");
                evidence.addConclusion(new EvidenceService.Conclusion("cn-1",List.of(artifactRef),"dumbmachine/promotion-policy/1",
                    List.of(new EvidenceService.Flink("dumbmachine","j1")),List.of(),"2026-12-17T00:02:00Z",Map.of("decision","RETAINED"),"bounded development pool"));
                check(evidence.conclusionsFor(artifactRef).size()==1,"Conclusion recorded");
                // ---- system operations ----
                var demoRef=service.systemRef(demo);
                var created=service.createSystem(null,0,"Contract baseline");
                check(created.grammarVersionId()!=demo&&created.parents().size()==1&&created.parents().get(0).id().equals("g1"),"Create from root links the root parent");
                var fork=service.fork(demoRef,"Contract fork");
                check(fork.parents().stream().anyMatch(p->p.id().equals("g"+demo)),"Fork parent recorded");
                var merged=service.recombine(service.systemRef(1),demoRef,Set.of(),Set.of(),"Contract recombine");
                check(merged.parents().size()==2&&merged.grammarVersionId()>demo,"Two-parent recombination recorded");
                // ---- external modify proposal stages a trial without mutating the parent ----
                long sentence=Sql.number(c,"SELECT id FROM sentences WHERE surface='red dogs run'");
                String proposal=proposalJson(sentence);
                long beforeMembers=Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=?",demo);
                var trial=service.modify(demoRef,proposal,"offline/scripted",null);
                check(trial.grammarVersionId()>demo,"Trials stage a new immutable version");
                check(Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=?",demo)==beforeMembers,"Parent not mutated by staging");
                // ---- execute on the legacy domain: real CLIPS, artifacts stored, status vocabulary ----
                var request=new ContractService.GenerationRequest("op-exec-1","production/1.0",demoRef,List.of(),
                    List.of(Map.of("port","output","schemaRef","dumbmachine/token-surface")),Map.of("required",List.of("red")),List.of(),
                    42L,30000,1000,100,4,64,Map.of());
                var result=service.execute(request);
                check(result.status().equals("COMPLETE")||result.status().equals("PARTIAL_BOUNDED"),"Execute completed: "+result.status());
                check(!result.outputs().isEmpty()&&result.constraintResults().stream().anyMatch(x->x.get("status").equals("SATISFIED")),"Required-token constraint satisfied");
                check(result.workMetrics().get("firings") instanceof Number,"Work metrics recorded");
                var artifact=result.outputs().get(0).artifactRef();
                check(service.findArtifact(artifact.id())!=null,"Artifact content durably stored");
                // ---- inspection is paged ----
                check(service.systems(null,10).size()>=6,"Systems paged");
                check(service.artifacts(null,10).size()>=1,"Artifacts paged");
                // ---- contract replay: the same op id + same request returns the ORIGINAL stored result ----
                long derivationsBefore=Sql.number(c,"SELECT COUNT(*) FROM derivations");
                long artifactsBefore=Sql.number(c,"SELECT COUNT(*) FROM artifacts");
                var replay=service.execute(request);
                check(replay.status().equals(result.status())&&replay.outputs().size()==result.outputs().size(),"Replay returns the stored execution result");
                check(replay.outputs().get(0).artifactRef().equals(result.outputs().get(0).artifactRef()),"Replay returns the original artifact refs");
                check(Sql.number(c,"SELECT COUNT(*) FROM derivations")==derivationsBefore&&Sql.number(c,"SELECT COUNT(*) FROM artifacts")==artifactsBefore,"Replay re-dispatched no work");
                // ---- exact immutable reference validation ----
                var tampered=new Ref(demoRef.namespace(),demoRef.id(),demoRef.version(),"0000000000000000000000000000000000000000000000000000000000000000");
                try{service.execute(new ContractService.GenerationRequest("op-badhash","production/1.0",tampered,List.of(),
                    List.of(Map.of("port","output","schemaRef","dumbmachine/token-surface")),Map.of("required",List.of("red")),List.of(),42L,30000,1000,100,4,64,Map.of()));throw new AssertionError("Tampered system hash admitted");}
                catch(IllegalArgumentException expected){}
                try{service.findArtifact(new Ref(artifact.namespace(),artifact.id(),artifact.version(),"00".repeat(32)));throw new AssertionError("Tampered artifact hash admitted");}
                catch(IllegalArgumentException expected){}
                // ---- journal-backed mutations are idempotent and replay-safe ----
                long forks=Sql.number(c,"SELECT COUNT(*) FROM grammar_versions");
                var forkA=service.fork("op-fork-replay",demoRef,"Replay fork");
                var forkB=service.fork("op-fork-replay",demoRef,"Replay fork");
                check(forkA.grammarVersionId()==forkB.grammarVersionId(),"Mutation replay returns the original trial, no duplicate");
                check(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions")==forks+1,"Mutation replay created no duplicate version");
                String promoteA=service.selectPromote("op-promote-replay",ref("l1"),service.systemRef(1),service.systemRef(demo),"policy/1",Map.of("decision","PROMOTED"),"");
                String promoteB=service.selectPromote("op-promote-replay",ref("l1"),service.systemRef(1),service.systemRef(demo),"policy/1",Map.of("decision","PROMOTED"),"");
                check(promoteA.equals(promoteB),"Promotion replay returns the original conclusion");
                check(Sql.number(c,"SELECT COUNT(*) FROM evidence_conclusions WHERE conclusion_ref=?",promoteA)==1,"Promotion conclusion stored exactly once");
                // ---- expected-head CAS promote with a policy conclusion; stale conflict refused ----
                long learner=1;
                var learnerHead=new PopulationStore(c).getLearner(learner).currentVersion();
                var newHeadRef=service.systemRef(trial.grammarVersionId());
                String conclusion=service.selectPromote(ref("l"+learner),service.systemRef(learnerHead),newHeadRef,"dumbmachine/promotion-policy/1",Map.of("decision","PROMOTED"),"matched development pools only");
                check(!conclusion.isBlank()&&new PopulationStore(c).getLearner(learner).currentVersion()==trial.grammarVersionId(),"Head promoted with CAS");
                try{service.selectPromote(ref("l"+learner),service.systemRef(learnerHead),newHeadRef,"x",Map.of(),"");throw new AssertionError("Stale head accepted");}
                catch(IllegalStateException expected){}
                check(new PopulationStore(c).getLearner(learner).currentVersion()==trial.grammarVersionId(),"CAS conflict did not move the head");
            }
            // ---- fixture files are canonical and parse round-trip ----
            var parsedRef=Ref.parse((Map<?,?>)dumbmachine.oracle.Json.parse(resource("ref.json")));
            check(parsedRef.namespace().equals("dumbmachine.system")&&parsedRef.id().equals("g3"),"Ref fixture parses");
            check(Canonical.write(parsedRef.toMap()).equals(resource("ref.json").replaceAll("\\s","")),"Ref fixture canonical");
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: contract production/1.0 boundaries, idempotent operations, evidence, systems, execute and promote");
    }
    private static Ref ref(String id){return new Ref("dumbmachine.system",id,"v1","hash");}
    private static EvidenceService.Event EventFromFixture(Path dir)throws Exception{
        var raw=read("external-evidence-event.json");
        var ref=(Map<String,Object>)raw.get("eventRef");
        var subject=(Map<String,Object>)((List<?>)raw.get("subjectRefs")).get(0);
        var provenance=new ArrayList<EvidenceService.Flink>();
        if(raw.get("provenanceRefs") instanceof List<?> list)for(Object x:list)if(x instanceof Map<?,?> m)
            provenance.add(new EvidenceService.Flink(dumbmachine.oracle.Json.text(m.get("namespace")),dumbmachine.oracle.Json.text(m.get("eventId"))));
        return new EvidenceService.Event(new EvidenceService.Flink(dumbmachine.oracle.Json.text(ref.get("sourceNamespace")),dumbmachine.oracle.Json.text(ref.get("eventId"))),
            List.of(Ref.parse(subject)),dumbmachine.oracle.Json.text(raw.get("eventKind")),dumbmachine.oracle.Json.text(raw.get("payloadSchemaRef")),
            raw.get("payload"),dumbmachine.oracle.Json.text(raw.get("observedAt")),dumbmachine.oracle.Json.text(raw.get("contextRef")),provenance);
    }
    private static String proposalJson(long sentence){
        return """
            {"explanation":"Contract modify fixture","colors":[{"alias":"p","name":"ct phrase","description":"subject"},{"alias":"v","name":"ct verb","description":"predicate"},{"alias":"s","name":"ct sentence","description":"utterance"}],
            "spans":[{"alias":"p1","sentence":%d,"start":1,"length":2},{"alias":"p2","sentence":%d,"start":1,"length":2},{"alias":"v1","sentence":%d,"start":3,"length":1},{"alias":"v2","sentence":%d,"start":3,"length":1}],
            "memberships":[{"fragment":"p1","color":"p"},{"fragment":"p2","color":"p"},{"fragment":"v1","color":"v"},{"fragment":"v2","color":"v"}],
            "rules":[{"name":"combine-ct","clips":"(defrule combine-ct (has-color ?a @p) (has-color ?b @v) => (assert (candidate (left ?a) (right ?b) (color @s) (production combine-ct))))"}],"remove":[]}
            """.formatted(sentence,sentence,sentence,sentence);
    }
}
