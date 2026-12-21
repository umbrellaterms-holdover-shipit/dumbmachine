package dumbmachine.oracle;

import dumbmachine.learning.EvidenceStore;
import java.net.URI;
import dumbmachine.telemetry.SessionTelemetry;
import dumbmachine.oracle.ProviderDiagnostics;
import java.net.http.*;
import java.time.Duration;
import java.math.RoundingMode;
import java.util.*;

public final class OpenRouterOracle implements Oracle {
    public static final String LEGACY_CRITERION="natural-english-v1", CRITERION="natural-fragment-v2";
    public static final String LEGACY_SUFFIX="/natural-v1", SUFFIX="/fragment-v2";
    private final String model,key,effort,identity;
    private final int maxTokens,timeoutSeconds;
    private final HttpClient client;
    /** Nullable per-attempt budget gate (learning paths); null = allow-all (non-learning callers). */
    private dumbmachine.learning.SessionBudget.AttemptGate attemptGate;
    /** Enforce the durable session attempt cap at the HTTP attempt boundary (connect retries). */
    public void setAttemptGate(dumbmachine.learning.SessionBudget.AttemptGate gate){this.attemptGate=gate;}
    public OpenRouterOracle(String model,String key){this(model,key,dumbmachine.settings.ModelSettings.current());}
    private OpenRouterOracle(String model,String key,dumbmachine.settings.ModelSettings settings){this(model,key,settings.oracleTokens(),settings.oracleEffort(),settings.oracleTimeoutSeconds(),versionFor(model));}
    public OpenRouterOracle(String model,String key,int maxTokens,String effort){this(model,key,maxTokens,effort,dumbmachine.settings.ModelSettings.current().oracleTimeoutSeconds(),versionFor(model));}
    private OpenRouterOracle(String model,String key,int maxTokens,String effort,int timeoutSeconds,String identity){
        if(!dumbmachine.settings.ModelSettings.compatibleModel(model==null?null:model.strip())||key==null||key.isBlank())throw new IllegalArgumentException("Model and OPENROUTER_API_KEY required");
        this.model=model.strip();this.key=key;this.identity=identity;
        if(maxTokens<16||maxTokens>dumbmachine.settings.ModelSettings.MAX_TOKENS)throw new IllegalArgumentException("Oracle token limit must be 16–65536");
        dumbmachine.settings.ModelSettings.reasoningJson(effort);this.maxTokens=maxTokens;this.effort=effort;dumbmachine.settings.ModelSettings.validateTimeout(timeoutSeconds);this.timeoutSeconds=timeoutSeconds;
        this.client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(timeoutSeconds)).build();
    }
    public static String versionFor(String model){return "openrouter/"+model.strip()+SUFFIX;}
    public static boolean supports(String identity){
        return identity!=null&&identity.startsWith("openrouter/")&&(identity.endsWith(SUFFIX)||identity.endsWith(LEGACY_SUFFIX));
    }
    public static String criterionFor(String identity){
        if(identity.startsWith("fake/"))return "synthetic-demo-v1";
        return supports(identity)&&identity.endsWith(SUFFIX)?CRITERION:LEGACY_CRITERION;
    }
    public static OpenRouterOracle forVersion(String identity,String key){
        var s=dumbmachine.settings.ModelSettings.current();
        return forVersion(identity,key,s.oracleTokens(),s.oracleEffort(),s.oracleTimeoutSeconds());
    }
    public static OpenRouterOracle forVersion(String identity,String key,int maxTokens,String effort){return forVersion(identity,key,maxTokens,effort,dumbmachine.settings.ModelSettings.current().oracleTimeoutSeconds());}
    public static OpenRouterOracle forVersion(String identity,String key,int maxTokens,String effort,int timeoutSeconds){
        if(!supports(identity))throw new IllegalArgumentException("Unsupported oracle identity");
        String suffix=identity.endsWith(SUFFIX)?SUFFIX:LEGACY_SUFFIX;
        return new OpenRouterOracle(identity.substring("openrouter/".length(),identity.length()-suffix.length()),key,maxTokens,effort,timeoutSeconds,identity);
    }
    public static int minimumCompositionTokens(String identity){return identity.endsWith(LEGACY_SUFFIX)?3:2;}
    public String version(){return identity;}
    public EvidenceStore.Observation judge(EvidenceStore.Query q)throws Exception{
        // The criterion drives the rubric; a source/conversational criterion must NOT be silently judged
        // with the natural-English prompt. Validation only requires the criterion be a known, registered
        // rubric appropriate for this oracle, so distinct criteria never reuse incompatible judgments.
        if(!q.oracleVersion().equals(version())||!Criteria.known(q.criterion()))throw new IllegalArgumentException("Oracle protocol mismatch");
        if(q.candidate().length()>4096||q.context().length()>4096)throw new IllegalArgumentException("Oracle input too long");
        String system=Criteria.prompt(q.criterion());
        String user="Utterance: "+Json.quote(q.candidate())+"\nContext: "+Json.quote(q.context());
        String body="{\"model\":"+Json.quote(model)+",\"messages\":[{\"role\":\"system\",\"content\":"+Json.quote(system)+"},{\"role\":\"user\",\"content\":"+Json.quote(user)+"}],\"max_tokens\":"+maxTokens+",\"temperature\":0,\"stream\":false"+dumbmachine.settings.ModelSettings.reasoningJson(effort)+"}";
        var request=HttpRequest.newBuilder(URI.create("https://openrouter.ai/api/v1/chat/completions"))
            .timeout(Duration.ofSeconds(timeoutSeconds)).header("Authorization","Bearer "+key).header("Content-Type","application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        long start=System.nanoTime();
        String ticket=UUID.randomUUID().toString();
        try{
            HttpResponse<String> response=null;
            for(int retry=0;retry<=2;retry++){
                if(retry>0&&attemptGate!=null&&!attemptGate.tryAcquire("Oracle","connect-retry-"+retry)){
                    SessionTelemetry.event("provider.attemptRefused",Map.of("actor","Oracle","attempt",retry+1,"reason","Session attempt budget exhausted before connect retry"));
                    throw new java.io.IOException("Session attempt budget exhausted before connect retry");
                }
                ticket=UUID.randomUUID().toString();start=System.nanoTime();
                SessionTelemetry.event("provider.request",Map.of("actor","Oracle","ticket",ticket,"model",model,"maxTokens",maxTokens,"reasoningEffort",effort,"timeoutSeconds",timeoutSeconds,"requestChars",body.length(),"connectionRetry",retry));
                SessionTelemetry.exchange("Oracle","request",ticket,body,key);
                try{response=client.send(request,HttpResponse.BodyHandlers.ofString());break;}
                catch(HttpConnectTimeoutException connectFailure){
                    if(retry==2)throw connectFailure;
                    SessionTelemetry.event("provider.connectRetry",Map.of("actor","Oracle","ticket",ticket,"retry",retry+1,"reason","Connection timed out before request delivery"));
                    try{Thread.sleep(500L<<retry);}catch(InterruptedException interrupted){Thread.currentThread().interrupt();throw interrupted;}
                }
            }
            if(response==null)throw new java.io.IOException("OpenRouter connection retries exhausted");
            ProviderDiagnostics.response("Oracle",ticket,response.statusCode(),response.body(),(System.nanoTime()-start)/1_000_000);
            SessionTelemetry.exchange("Oracle","response",ticket,response.body(),key);
            if(response.statusCode()!=200)throw ProviderDiagnostics.http(response.statusCode(),response.body());
            try{return decode(response.body(),(System.nanoTime()-start)/1_000_000,version());}catch(RuntimeException malformed){throw ProviderDiagnostics.invalid("Oracle",response.body());}
        }catch(Exception failure){SessionTelemetry.event("provider.failure",Map.of("actor","Oracle","ticket",ticket,"reason",ProviderDiagnostics.describe(failure)));SessionTelemetry.error("oracle.provider",failure);throw failure;}
    }
    public static EvidenceStore.Observation decode(String body,long elapsed,String version){
        var root=Json.object(Json.parse(body));
        if(!(root.get("choices") instanceof List<?> choices)||choices.isEmpty())throw new IllegalArgumentException("Missing choice");
        var choice=Json.object(choices.get(0));
        if(!"stop".equals(choice.get("finish_reason")))throw new IllegalArgumentException("Incomplete provider response");
        var message=Json.object(choice.get("message"));
        String raw=Json.text(message.get("content")).strip();
        EvidenceStore.Judgment judgment;
        try{judgment=EvidenceStore.Judgment.valueOf(raw);}catch(IllegalArgumentException e){throw new IllegalArgumentException("Oracle returned a non-label response");}
        var usage=Json.object(root.get("usage"));
        int in=Json.number(usage.get("prompt_tokens")).intValueExact(),out=Json.number(usage.get("completion_tokens")).intValueExact();
        Long cost=usage.get("cost")==null?null:Json.number(usage.get("cost")).movePointRight(6).setScale(0,RoundingMode.CEILING).longValueExact();
        if(in<0||out<0||cost!=null&&cost<0)throw new IllegalArgumentException("Invalid usage");
        String actual=Objects.toString(root.get("model"),"unknown");
        return new EvidenceStore.Observation(judgment,raw,version+" served="+actual,Json.text(root.get("id")),in,out,cost,elapsed);
    }
}
