package dumbmachine;

import dumbmachine.api.ContractService;
import dumbmachine.api.Ref;
import dumbmachine.api.Contract;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.fragments.Fragments;
import dumbmachine.generation.ProductionEngine;
import dumbmachine.generation.Renderers;
import dumbmachine.oracle.Json;
import dumbmachine.persistence.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;

/** Contract 7.3: fiction and software are artifact domains of the same typed engine, not hard-coded
 *  demos. Fiction composes character claims into scene artifacts; software composes named source
 *  fragments into a named source-file manifest (rule-provided file names, 'uses' imports, reusable
 *  components) through the same rules, workers and derivations. */
public final class DomainProductionTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static String[] typedRule(String name,String leftKind,String rightKind,String outKind,String outName,String label){
        // aliases @in1/@out are resolved to numeric color ids at staging; outName is a validated literal
        return new String[]{name,"(defrule "+name+" (item "+leftKind+" ?a @in1) (item "+rightKind+" ?b @in1) => (assert (item "+outKind+" "+outName+" @out ?a ?b)) (assert (link ?a ?b "+label+")))"};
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
                // Fiction system: claim+claim -> scene (unnamed literal, structural prose with connectors).
                String[] fictionRule=typedRule("combine-scene","claim","claim","scene","new","scene-link");
                String fictionProposal=proposal(fictionRule[0],fictionRule[1],"fiction","fiction-claim","fiction-scene",sent);
                var fiction=service.modify(service.systemRef(1),fictionProposal,"offline/scripted",null);
                long fictionVersion=fiction.grammarVersionId();
                // Software system: source+source -> manifest with a RULE-PROVIDED FILE NAME and 'uses' imports.
                String[] softwareRule=typedRule("combine-src","source","source","manifest","main.py","uses");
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
                    List.of(new ProductionEngine.Item(claimA,"claim",null,fictionColor),new ProductionEngine.Item(claimB,"claim",null,fictionColor)),
                    Set.of("scene"),8,2,200,10,Duration.ofSeconds(30));
                check(scene.outputs().size()>0&&!scene.links().isEmpty(),"Fiction scene composed with links: "+scene.status());
                // Named source components: reusable leaves with meaningful names, not numbered units.
                long srcA=fragments.typedLeaf("source","renderer","def main(): pass");
                long srcB=fragments.typedLeaf("source","bootstrap","print('hello')");
                var manifest=engine.generate(softwareVersion,engine.typedRules(softwareVersion),
                    List.of(new ProductionEngine.Item(srcA,"source",null,sourceColor),new ProductionEngine.Item(srcB,"source",null,sourceColor)),
                    Set.of("manifest"),8,2,200,10,Duration.ofSeconds(30));
                check(manifest.outputs().size()>0&&manifest.outputs().get(0).kind().equals("manifest"),"Software manifest composed: "+manifest.status());
                check("main.py".equals(manifest.outputs().get(0).name()),"Rule provides the meaningful output file name, got "+manifest.outputs().get(0).name());
                // Rendered manifest: one named file with real content, imports from 'uses' links, components.
                String manifestJsonText=Renderers.renderManifest(c,manifest.outputs().get(0).fragment());
                var manifestJson=(Map<?,?>)Json.parse(manifestJsonText);
                check("dumbmachine/software-source".equals(Json.text(manifestJson.get("schema"))),"Manifest carries its schema");
                var files=(List<?>)manifestJson.get("files");
                check(files!=null&&files.size()==1&&"main.py".equals(String.valueOf(((Map<?,?>)files.get(0)).get("name"))),"Manifest names the produced file main.py");
                var file=(Map<?,?>)files.get(0);
                String content=String.valueOf(file.get("content"));
                check(content.contains("def main(): pass")&&content.contains("print('hello')"),"File content carries the real module lines");
                check(String.valueOf(file.get("contentHash")).equals(Contract.hash(content)),"File content hash matches its content exactly");
                var imports=((List<?>)file.get("imports"));
                check(imports!=null&&imports.size()==2&&imports.contains("renderer")&&imports.contains("bootstrap"),"Uses links become imports of named components");
                var components=(List<?>)manifestJson.get("components");
                check(components!=null&&components.size()==2,"Components section lists the reusable named leaves");
                var compHashes=new HashMap<String,String>();
                for(var comp:components){var cm=(Map<?,?>)comp;compHashes.put(String.valueOf(cm.get("name")),String.valueOf(cm.get("contentHash")));}
                check(compHashes.getOrDefault("renderer","").equals(Contract.hash("def main(): pass"))&&compHashes.getOrDefault("bootstrap","").equals(Contract.hash("print('hello')")),"Components hash their real definitions");
                // Both flow through the public contract with artifact provenance and real input bindings.
                var srcRefA=service.ingestArtifact("dumbmachine/software-source","text/plain","def main(): pass\n");
                var srcRefB=service.ingestArtifact("dumbmachine/software-source","text/plain","print('hello')\n");
                var execRequest=new ContractService.GenerationRequest("op-soft-1","production/1.0",software.ref(),List.of(srcRefA,srcRefB),
                    List.of(Map.of("port","src","schemaRef","dumbmachine/software-source","kind","manifest")),
                    Map.of(),List.of(),42L,30000,200,10,2,8,Map.of("inputKind","source","inputColor",sourceColor));
                var exec=service.execute(execRequest);
                check(exec.status().equals("COMPLETE")||exec.status().equals("PARTIAL_BOUNDED"),"Software contract execute: "+exec.status());
                check(!exec.outputs().isEmpty(),"Software execute returned a manifest artifact");
                String execManifest=service.findArtifact(exec.outputs().get(0).artifactRef());
                var execJson=(Map<?,?>)Json.parse(execManifest);
                check("dumbmachine/software-source".equals(Json.text(execJson.get("schema"))),"Executed manifest carries its schema");
                var execFiles=(List<?>)execJson.get("files");
                check(execFiles!=null&&execFiles.size()==1,"Executed manifest lists the produced source file");
                var execFile=(Map<?,?>)execFiles.get(0);
                check("main.py".equals(String.valueOf(execFile.get("name"))),"Executed manifest names the file meaningfully");
                String execContent=String.valueOf(execFile.get("content"));
                check(execContent.contains("def main(): pass")&&execContent.contains("print('hello')"),"Executed manifest content carries the real source lines");
                check(String.valueOf(execFile.get("contentHash")).equals(Contract.hash(execContent)),"Executed manifest hash matches content exactly");
                // Fiction renders usable prose from claims through the same typed execute path.
                var claimRefA=service.ingestArtifact("dumbmachine/scene-claims","text/plain","Alice sees the garden");
                var claimRefB=service.ingestArtifact("dumbmachine/scene-claims","text/plain","The garden is overgrown");
                var fictionExec=new ContractService.GenerationRequest("op-fiction-1","production/1.0",fiction.ref(),List.of(claimRefA,claimRefB),
                    List.of(Map.of("port","scene-out","schemaRef","dumbmachine/scene-claims","kind","scene")),
                    Map.of(),List.of(),7L,30000,200,10,2,8,Map.of("inputKind","claim","inputColor",fictionColor));
                var fictionResult=service.execute(fictionExec);
                check(fictionResult.status().equals("COMPLETE")||fictionResult.status().equals("PARTIAL_BOUNDED"),"Fiction contract execute: "+fictionResult.status());
                check(!fictionResult.outputs().isEmpty(),"Fiction execute returned a scene artifact");
                String prose=service.findArtifact(fictionResult.outputs().get(0).artifactRef());
                check(prose.contains("Alice sees the garden")&&prose.contains("The garden is overgrown"),"Scene artifact contains usable prose: "+prose);
                // Inspect the persisted execution: input bindings, requested ports and outputs.
                var inspected=service.inspectExecution("op-soft-1");
                check("COMPLETE".equals(String.valueOf(inspected.get("status")))||"PARTIAL_BOUNDED".equals(String.valueOf(inspected.get("status"))),"Execution status persisted");
                check(((List<?>)inspected.get("inputs")).size()==2,"Input bindings persisted per execution");
                check(((List<?>)inspected.get("ports")).size()==1&&((List<?>)inspected.get("outputs")).size()>=1,"Requested port and outputs persisted");
                check(service.capabilities().get("schemas").toString().contains("software-source")&&service.capabilities().get("schemas").toString().contains("scene-claims"),"Fiction and software schemas advertised");
            }
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: fiction and software artifact production share one typed engine with named artifacts");
    }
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
