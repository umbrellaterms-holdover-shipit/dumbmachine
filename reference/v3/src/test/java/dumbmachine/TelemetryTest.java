package dumbmachine;

import dumbmachine.telemetry.*;
import dumbmachine.oracle.*;
import java.nio.file.*;
import java.util.*;

public final class TelemetryTest {
    private static void check(boolean yes,String reason){if(!yes)throw new AssertionError(reason);}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-telemetry-test");
        try{
            SessionTelemetry.start(dir.resolve("journals"));
            SessionTelemetry.event("test",Map.of("count",1));
            SessionTelemetry.exchange("Author","response","test","private-exchange-fixture fixture-key","fixture-key");
            SessionTelemetry.exchange("Author","response","long","a".repeat(26001),"fixture-key");
            SessionTelemetry.exchange("Author","response","structured","{\"api_key\":\"other-secret\",\"content\":\"sk-or-v1-fixturesecret12345\"}","fixture-key");
            String provider="{\"choices\":[{\"finish_reason\":\"length\",\"message\":{\"content\":\"\"}}],\"usage\":{\"prompt_tokens\":12,\"completion_tokens\":64,\"cost\":0.0001}}";
            var failure=ProviderDiagnostics.invalid("Author",provider);
            check(failure.getMessage().contains("length")&&failure.usage().cost()==100L,"Provider diagnostic");
            Path snapshot=dir.resolve("snapshot.jsonl");
            SessionTelemetry.snapshot(snapshot);
            String content=Files.readString(snapshot);
            check(content.contains("session.start")&&content.contains("private-exchange-fixture")&&content.contains("\"parts\":3"),"Detailed journal missing events or chunks");
            check(!content.contains("fixture-key")&&!content.contains("sk-or-v1-fixturesecret12345")&&!content.contains("other-secret"),"Credential redaction");
            try(var lines=Files.lines(snapshot)){lines.forEach(Json::parse);}
            check(SessionTelemetry.path().getParent().equals(dir.resolve("journals")),"Session file location");
            Path original=SessionTelemetry.path();
            Path packed=TelemetryExport.exportCurrent();
            if(TelemetryExport.sevenZip().isPresent()||TelemetryExport.windowsTar().isPresent()){
                byte[] bytes=Files.readAllBytes(packed);
                check(bytes.length>6&&bytes[0]==0x37&&bytes[1]==0x7a&&bytes[2]==(byte)0xbc,"7z signature");
                check(!Files.exists(original),"Packed source not deleted");
                check(!SessionTelemetry.path().equals(original),"Writer did not rotate");
                check(SessionTelemetry.path().getFileName().toString().equals(original.getFileName().toString().replace(".jsonl"," part 2.jsonl")),"Rotated part must retain original session name");
                SessionTelemetry.event("after.pack",Map.of("count",2));
                Path nextSnapshot=dir.resolve("next.jsonl");SessionTelemetry.snapshot(nextSnapshot);
                check(Files.readString(nextSnapshot).contains("after.pack"),"Recording stopped after packing");
            }else check(packed.equals(SessionTelemetry.path()),"JSONL fallback");
            SessionTelemetry.stop();
            check(Files.readString(SessionTelemetry.path()).contains("session.end"),"Closing summary");
        }finally{SessionTelemetry.stop();try(var paths=Files.walk(dir)){for(var x:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(x);}}
        System.out.println("PASS: detailed session JSONL, redaction, chunks, snapshot and optional 7z");
    }
}
