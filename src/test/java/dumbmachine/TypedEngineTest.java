package dumbmachine;

import dumbmachine.api.ContractService;
import dumbmachine.api.Ref;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.fragments.Fragments;
import dumbmachine.generation.ProductionEngine;
import dumbmachine.persistence.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;

/** Contract 7.2: typed rules stage through the same author machinery, the typed engine runs over real
 *  CLIPS with multiple typed inputs, intermediate linked structures and typed outputs, production
 *  systems act as versioned evaluators, and typed execution flows through the public contract. */
public final class TypedEngineTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-typed-test-");
        try{
            Path train=dir.resolve("train.txt");Files.writeString(train,"red dogs run\nblue cats sleep\n");
            Path db=dir.resolve("fixture.db");
            try(var c=Database.open(db)){
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
                var service=new ContractService(c);
                long sentence=Sql.number(c,"SELECT id FROM sentences WHERE surface='red dogs run'");
                String proposal=typedProposal(sentence);
                // Stage a TYPED rule through the ordinary external-proposal path.
                var trial=service.modify(service.systemRef(1),proposal,"offline/scripted",null);
                long trialVersion=trial.grammarVersionId();
                check(Sql.number(c,"SELECT COUNT(*) FROM productions WHERE clips_text LIKE '%item claim%'")==1,"Typed rule staged and stored");
                // Production engine over real CLIPS: two typed claim inputs compose into scenes with links.
                var fragments=new Fragments(c);
                long claim=Sql.number(c,"SELECT id FROM colors WHERE name='claim-t'");
                long a=fragments.typedLeaf("claim","Alice walks the garden");
                long b=fragments.typedLeaf("claim","Bob watches from the gate");
                var engine=new ProductionEngine(c);
                var result=engine.generate(trialVersion,engine.typedRules(trialVersion),
                    List.of(new ProductionEngine.Item(a,"claim",null,claim),new ProductionEngine.Item(b,"claim",null,claim)),
                    Set.of("scene"),8,2,200,20,Duration.ofSeconds(30));
                check(!result.outputs().isEmpty(),"Typed engine composed scene outputs: "+result.status());
                check(!result.links().isEmpty(),"Intermediate links recorded");
                check(result.outputs().get(0).derivation()!=null,"Derivation persisted");
                check(Sql.number(c,"SELECT COUNT(*) FROM fragments WHERE kind='scene'")>=1,"Typed fragments durable with kind");
                check(Sql.number(c,"SELECT COUNT(*) FROM derivations WHERE version_id=? AND signature IS NOT NULL",trialVersion)>=1,"Typed derivations durable");
                // Production systems as evaluators: recognition verdict recorded as a judgment.
                String judge=service.evaluateRecognition(trial.ref(),List.of("scene"),10);
                check(!judge.isBlank(),"Recognition judgment recorded");
                // Typed execution through the public contract surface with real claim input bindings.
                var claimInA=service.ingestArtifact("dumbmachine/scene-claims","text/plain","Alice walks the garden");
                var claimInB=service.ingestArtifact("dumbmachine/scene-claims","text/plain","Bob watches from the gate");
                var request=new ContractService.GenerationRequest("op-typed-1","production/1.0",trial.ref(),List.of(claimInA,claimInB),
                    List.of(Map.of("port","scene-out","schemaRef","dumbmachine/scene-claims","kind","scene")),
                    Map.of(),List.of(),42L,30000,200,20,2,8,Map.of("inputKind","claim","inputColor",claim));
                var exec=service.execute(request);
                check(exec.status().equals("COMPLETE")||exec.status().equals("PARTIAL_BOUNDED"),"Typed execute completed: "+exec.status());
                check(!exec.outputs().isEmpty(),"Typed execute returned scene artifacts");
                String prose=service.findArtifact(exec.outputs().get(0).artifactRef());
                check(prose.contains("Alice walks the garden")&&prose.contains("Bob watches from the gate"),"Scene artifact renders usable prose: "+prose);
                var inspected=service.inspectExecution("op-typed-1");
                check(((List<?>)inspected.get("inputs")).size()==2&&((List<?>)inspected.get("ports")).size()==1,"Input bindings and output ports persisted");
                // Legacy token execute on the demo grammar still works in the same surface.
                var demo=dumbmachine.generation.DemoGrammar.install(c);
                var legacy=new ContractService.GenerationRequest("op-token-1","production/1.0",
                    service.systemRef(demo.version()),List.of(),
                    List.of(Map.of("port","output","schemaRef","dumbmachine/token-surface")),
                    Map.of("required",List.of("red")),List.of(),42L,30000,1000,100,4,64,Map.of());
                var legacyResult=service.execute(legacy);
                check(legacyResult.status().equals("COMPLETE")||legacyResult.status().equals("PARTIAL_BOUNDED"),"Legacy execute unchanged: "+legacyResult.status());
            }
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: typed rules, typed CLIPS engine, links, derivations, evaluators and typed execute");
    }
    private static Ref serviceRef(long version,ContractService service)throws java.sql.SQLException{return service.systemRef(version);}
    private static String typedProposal(long sentence){
        return """
            {"explanation":"Typed claim/scene hypothesis","colors":[
                {"alias":"c1","name":"claim-t","description":"narrative claim"},
                {"alias":"s1","name":"scene-t","description":"composed scene"}],
            "spans":[{"alias":"qa","sentence":%d,"start":1,"length":2},{"alias":"qb","sentence":%d,"start":1,"length":2}],
            "memberships":[{"fragment":"qa","color":"c1"},{"fragment":"qb","color":"c1"}],
            "rules":[{"name":"combine-claim","clips":"(defrule combine-claim (item claim ?a @c1) (item claim ?b @c1) => (assert (item scene new @s1 ?a ?b)) (assert (link ?a ?b joins)))"}],"remove":[]}
            """.formatted(sentence,sentence);
    }
}
