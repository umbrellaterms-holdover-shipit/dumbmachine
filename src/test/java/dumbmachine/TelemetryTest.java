package dumbmachine;

import dumbmachine.telemetry.*;
import dumbmachine.oracle.*;
import dumbmachine.persistence.*;
import java.nio.file.*;
import java.util.*;

public final class TelemetryTest {
    private static void check(boolean yes,String reason){if(!yes)throw new AssertionError(reason);}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-telemetry-test");
        try{
            Path db=dir.resolve("test.db");
            try(var c=Database.open(db)){
                Sql.insert(c,"INSERT INTO author_runs(parent_version,model,state,prompt,response,error) VALUES(1,'provider/model','FAILED',?,?,?) RETURNING id","private-corpus-fixture","sk-or-v1-fixturesecret12345","IllegalArgumentException");
            }
            SessionTelemetry.start(dir.resolve("journals"));
            SessionTelemetry.event("test",Map.of("count",1));
            SessionTelemetry.exchange("Author","response","test","private-exchange-fixture fixture-key","fixture-key");
            String provider="{\"choices\":[{\"finish_reason\":\"length\",\"message\":{\"content\":\"\"}}],\"usage\":{\"prompt_tokens\":12,\"completion_tokens\":64,\"cost\":0.0001}}";
            var failure=ProviderDiagnostics.invalid("Author",provider);
            check(failure.getMessage().contains("length")&&failure.usage().cost()==100L,"Provider diagnostic");
            Path basic=TelemetryExport.export(db,dir.resolve("basic.jsonl"),false);
            String small=Files.readString(basic);
            check(!small.contains("private-corpus-fixture")&&!small.contains("private-exchange-fixture"),"Basic export leaked transcripts");
            Path full=TelemetryExport.export(db,dir.resolve("full.jsonl"),true);
            String large=Files.readString(full);
            check(large.contains("private-corpus-fixture")&&large.contains("private-exchange-fixture"),"Detailed export missing");
            check(!large.contains("fixture-key")&&!large.contains("sk-or-v1-fixturesecret12345"),"Credential redaction");
            try(var lines=Files.lines(full)){lines.forEach(Json::parse);}
            if(TelemetryExport.sevenZip().isPresent()){
                Path packed=TelemetryExport.export(db,dir.resolve("full.7z"),true);
                byte[] bytes=Files.readAllBytes(packed);
                check(bytes.length>6&&bytes[0]==0x37&&bytes[1]==0x7a&&bytes[2]==(byte)0xbc,"7z signature");
            }
            SessionTelemetry.stop();
        }finally{try(var paths=Files.walk(dir)){for(var x:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(x);}}
        System.out.println("PASS: provider diagnostics, telemetry JSONL, redaction and optional 7z");
    }
}
