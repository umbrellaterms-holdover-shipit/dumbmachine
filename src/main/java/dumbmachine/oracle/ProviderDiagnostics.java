package dumbmachine.oracle;

import dumbmachine.telemetry.SessionTelemetry;
import java.math.*;
import java.util.*;

public final class ProviderDiagnostics {
    private ProviderDiagnostics(){}
    public record Usage(Integer input,Integer output,Long cost,String requestId){}
    public static final class Failure extends IllegalArgumentException {
        private final Usage usage;
        public Failure(String message,Usage usage){super(message);this.usage=usage;}
        public Usage usage(){return usage;}
    }
    private static Map<?,?> map(Object x){return x instanceof Map<?,?> m?m:Map.of();}
    private static Map<?,?> parse(String body){
        try{return map(Json.parse(body));}catch(RuntimeException ex){return Map.of();}
    }
    private static Integer count(Object x){
        try{int v=Json.number(x).intValueExact();return v<0?null:v;}catch(RuntimeException ex){return null;}
    }
    private static Long micros(Object x){
        try{long v=Json.number(x).movePointRight(6).setScale(0,RoundingMode.CEILING).longValueExact();return v<0?null:v;}catch(RuntimeException ex){return null;}
    }
    private static String safeCode(Object x){
        String s=Objects.toString(x,"");
        return s.matches("[A-Za-z0-9_-]{1,64}")?s:"unknown";
    }
    public static Usage usage(String body){
        var root=parse(body);var usage=map(root.get("usage"));
        String id=Objects.toString(root.get("id"),"");
        return new Usage(count(usage.get("prompt_tokens")),count(usage.get("completion_tokens")),micros(usage.get("cost")),id.matches("[A-Za-z0-9._:-]{1,200}")?id:null);
    }
    public static void response(String actor,String ticket,int status,String body,long elapsedMs){
        var root=parse(body);var usage=usage(body);var row=new LinkedHashMap<String,Object>();
        row.put("actor",actor);row.put("ticket",ticket);row.put("httpStatus",status);row.put("elapsedMs",elapsedMs);
        row.put("inputTokens",usage.input());row.put("outputTokens",usage.output());row.put("costMicros",usage.cost());row.put("requestId",usage.requestId());
        row.put("responseChars",body.length());row.put("errorCode",safeCode(map(root.get("error")).get("code")));
        if(root.get("choices") instanceof List<?> list&&!list.isEmpty()){
            var choice=map(list.get(0));var message=map(choice.get("message"));
            row.put("finishReason",safeCode(choice.get("finish_reason")));
            row.put("nativeFinishReason",safeCode(choice.get("native_finish_reason")));
            row.put("contentChars",message.get("content") instanceof String s?s.length():0);
            row.put("reasoningChars",message.get("reasoning") instanceof String s?s.length():0);
        }
        row.put("reasoningTokens",count(map(map(root.get("usage")).get("completion_tokens_details")).get("reasoning_tokens")));
        SessionTelemetry.event("provider.response",row);
    }
    public static Failure http(int code,String body){return new Failure("OpenRouter HTTP "+code,usage(body));}
    public static Failure invalid(String actor,String body){
        var root=parse(body);String reason;
        if(root.containsKey("error"))reason="provider error "+safeCode(map(root.get("error")).get("code"));
        else if(!(root.get("choices") instanceof List<?> list)||list.isEmpty())reason="missing choices";
        else{
            var choice=map(list.get(0));var message=map(choice.get("message"));
            String finish=safeCode(choice.get("finish_reason"));
            if(!"stop".equals(finish))reason="finish="+finish;
            else if(!(message.get("content") instanceof String s)||s.isBlank())reason="empty or missing content";
            else reason="invalid response format or usage";
        }
        return new Failure(actor+" reply "+reason,usage(body));
    }
    public static String describe(Exception e){
        if(e instanceof Failure)return e.getMessage();
        if(e instanceof java.net.http.HttpConnectTimeoutException)return "OpenRouter connection timed out before request delivery";
        if(e instanceof java.net.http.HttpTimeoutException)return "OpenRouter request timed out; delivery or charge may be unknown";
        if(e instanceof java.net.ConnectException)return "Could not connect to OpenRouter";
        if(e instanceof InterruptedException)return "Request interrupted; delivery or charge may be unknown";
        return e.getClass().getSimpleName();
    }
}
