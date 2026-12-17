package dumbmachine;

import dumbmachine.api.*;
import dumbmachine.persistence.Database;
import java.nio.file.*;
import java.util.*;

/** Headless contract smoke: opens a database, advertises capabilities, executes a legacy-domain
 *  generation through the public contract, ingests external evidence, and promotes with a conclusion.
 *  Runs with no JavaFX and no UI classes on the classpath - this is the headless library surface. */
public final class HeadlessSmoke {
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-headless-");
        try{
            Path db=dir.resolve("fixture.db");
            try(var c=Database.open(db)){
                var demo=dumbmachine.generation.DemoGrammar.install(c);
                var service=new ContractService(c);
                if(!service.capabilities().get("contractVersion").equals("production/1.0"))throw new AssertionError("Contract version mismatch");
                var request=new ContractService.GenerationRequest("op-headless-1","production/1.0",service.systemRef(demo.version()),List.of(),
                    List.of(Map.of("port","output","schemaRef","dumbmachine/token-surface")),
                    Map.of("required",List.of("red")),List.of(),42L,30000,1000,100,4,64,Map.of());
                var result=service.execute(request);
                if(!(result.status().equals("COMPLETE")||result.status().equals("PARTIAL_BOUNDED")))
                    throw new AssertionError("Headless execute failed: "+result.status());
                var evidence=new EvidenceService(c);
                var artifactRef=result.outputs().get(0).artifactRef();
                evidence.submitObservation(new EvidenceService.Event(new EvidenceService.Flink("anaCat.reader","headless-1"),
                    List.of(artifactRef),"reader.feedback","anaCat/reader-sentiment/1",Map.of("vote","positive"),
                    "2026-12-17T00:00:00Z",null,List.of()));
                var learnerRef=new Ref("dumbmachine.system","l1","v1","headless");
                String conclusion=service.selectPromote(learnerRef,service.systemRef(1),service.systemRef(demo.version()),
                    "dumbmachine/promotion-policy/1",Map.of("headless","smoke"),"matched development pools only");
                if(conclusion.isBlank())throw new AssertionError("Promotion conclusion missing");
                System.out.println("PASS: headless production/1.0 contract smoke (no JavaFX)");
            }
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
    }
}
