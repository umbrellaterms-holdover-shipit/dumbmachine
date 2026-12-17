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

/** Contract 7.3: fiction and software are artifact domains of the same typed engine, not hard-coded
 *  demos. Fiction composes character claims into scene artifacts; software composes source fragments
 *  into a source-manifest artifact through the same rules, workers and derivations. */
public final class DomainProductionTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static String[] typedRule(String name,String leftKind,String rightKind,String outKind,String label){
        // aliases @in1/@out are resolved to numeric color ids at staging
        return new String[]{name,"(defrule "+name+" (item "+leftKind+" ?a @in1) (item "+rightKind+" ?b @in1) => (assert (item "+outKind+" new @out ?a ?b)) (assert (link ?a ?b "+label+")))"};
    }
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-domain-test-");
        try{
            Path train=dir.resolve("train.txt");Files.writeString(train,"red dogs run\nblue cats sleep\n");
            Path db=dir.resolve("fixture.db");
            try(var c=Database.open(db)){
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
                var service=new ContractService(c);
                long sent=Sql.number(c,"SELECT id FROM sentences WHERE surface='red dogs run'");
                // Fiction system: claim+claim -> scene (typed rule staged through the standard proposal path).
                String[] fictionRule=typedRule("combine-scene","claim","claim","scene","scene-link");
                String fictionProposal=proposal(fictionRule[0],fictionRule[1],"fiction","fiction-claim","fiction-scene",sent);
                var fiction=service.modify(service.systemRef(1),fictionProposal,"offline/scripted",null);
                long fictionVersion=fiction.grammarVersionId();
                // Software system: source+source -> manifest.
                String[] softwareRule=typedRule("combine-src","source","source","manifest","unit-link");
                String softwareProposal=proposal(softwareRule[0],softwareRule[1],"soft","software-source","software-manifest",sent);
                var software=service.modify(service.systemRef(1),softwareProposal,"offline/scripted",null);
                long softwareVersion=software.grammarVersionId();
                long fictionColor=Sql.number(c,"SELECT id FROM colors WHERE name='fiction-claim'");
                long sourceColor=Sql.number(c,"SELECT id FROM colors WHERE name='software-source'");
                var fragments=new Fragments(c);
                long claimA=fragments.typedLeaf("claim","Alice sees the garden");
                long claimB=fragments.typedLeaf("claim","The garden is overgrown");
                var engine=new ProductionEngine(c);
                var scene=engine.generate(fictionVersion,engine.typedRules(fictionVersion),
                    List.of(new ProductionEngine.Item(claimA,"claim",fictionColor),new ProductionEngine.Item(claimB,"claim",fictionColor)),
                    Set.of("scene"),8,2,200,10,Duration.ofSeconds(30));
                check(scene.outputs().size()>0&&!scene.links().isEmpty(),"Fiction scene composed with links: "+scene.status());
                long srcA=fragments.typedLeaf("source","def main(): pass");
                long srcB=fragments.typedLeaf("source","print('hello')");
                var manifest=engine.generate(softwareVersion,engine.typedRules(softwareVersion),
                    List.of(new ProductionEngine.Item(srcA,"source",sourceColor),new ProductionEngine.Item(srcB,"source",sourceColor)),
                    Set.of("manifest"),8,2,200,10,Duration.ofSeconds(30));
                check(manifest.outputs().size()>0&&manifest.outputs().get(0).kind().equals("manifest"),"Software manifest composed: "+manifest.status());
                // Both flow through the public contract with artifact provenance.
                var execRequest=new ContractService.GenerationRequest("op-soft-1","production/1.0",software.ref(),List.of(),
                    List.of(Map.of("port","output","schemaRef","dumbmachine/software-source","kind","manifest")),
                    Map.of(),List.of(),42L,30000,200,10,2,8,Map.of("inputKind","source","inputColor",sourceColor));
                var exec=service.execute(execRequest);
                check(exec.status().equals("COMPLETE")||exec.status().equals("PARTIAL_BOUNDED"),"Software contract execute: "+exec.status());
                check(service.capabilities().get("schemas").toString().contains("software-source")&&service.capabilities().get("schemas").toString().contains("scene-claims"),"Fiction and software schemas advertised");
            }
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: fiction and software artifact production share one typed engine with provenance");
    }
    private static Ref serviceRef(long version){return new Ref("dumbmachine.system","g"+version,"v1","hash");}
    private static String proposal(String ruleName,String ruleClips,String prefix,String colorName,String outName,long sentence){
        return """
            {"explanation":"%s typed fixture","colors":[
                {"alias":"in1","name":"%s","description":"input artifact type"},
                {"alias":"out","name":"%s","description":"output artifact type"}],
            "spans":[{"alias":"p1","sentence":%d,"start":1,"length":2},{"alias":"p2","sentence":%d,"start":1,"length":2}],
            "memberships":[{"fragment":"p1","color":"in1"},{"fragment":"p2","color":"in1"}],
            "rules":[{"name":"%s","clips":"%s"}],"remove":[]}
            """.formatted(prefix,colorName,outName,sentence,sentence,ruleName,ruleClips);
    }
}
