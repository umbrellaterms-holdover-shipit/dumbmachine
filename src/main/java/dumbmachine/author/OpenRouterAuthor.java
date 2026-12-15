package dumbmachine.author;

import dumbmachine.oracle.Json;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.math.RoundingMode;
import java.util.*;

public final class OpenRouterAuthor {
    public record Reply(String content,Integer input,Integer output,Long cost,String requestId){}
    private final String model,key;
    private final int maxTokens;
    public OpenRouterAuthor(String model,String key,int maxTokens){
        if(!dumbmachine.settings.ModelSettings.compatibleModel(model==null?null:model.strip())||key==null||key.isBlank()||maxTokens<128||maxTokens>8192)
            throw new IllegalArgumentException("Author model, credentials and 128–8192 output tokens required");
        this.model=model.strip();this.key=key;this.maxTokens=maxTokens;
    }
    public Reply propose(String context)throws Exception{
        String body="{\"model\":"+Json.quote(model)+",\"messages\":[{\"role\":\"system\",\"content\":"+Json.quote(AuthorContext.SYSTEM)+"},{\"role\":\"user\",\"content\":"+Json.quote(context)+"}],\"max_tokens\":"+maxTokens+",\"temperature\":0.2,\"stream\":false}";
        var client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
        var request=HttpRequest.newBuilder(URI.create("https://openrouter.ai/api/v1/chat/completions"))
            .timeout(Duration.ofSeconds(120)).header("Authorization","Bearer "+key).header("Content-Type","application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        var result=client.send(request,HttpResponse.BodyHandlers.ofString());
        if(result.statusCode()!=200)throw new IllegalStateException("OpenRouter author HTTP "+result.statusCode());
        return decode(result.body());
    }
    public static Reply decode(String body){
        var root=Json.object(Json.parse(body));
        if(!(root.get("choices") instanceof List<?> choices)||choices.isEmpty())throw new IllegalArgumentException("Missing author choice");
        var choice=Json.object(choices.get(0));
        if(!"stop".equals(choice.get("finish_reason")))throw new IllegalArgumentException("Incomplete author reply");
        String content=Json.text(Json.object(choice.get("message")).get("content")).strip();
        if(content.length()>64000)throw new IllegalArgumentException("Oversized author reply");
        var usage=Json.object(root.get("usage"));
        int in=Json.number(usage.get("prompt_tokens")).intValueExact(),out=Json.number(usage.get("completion_tokens")).intValueExact();
        Long cost=usage.get("cost")==null?null:Json.number(usage.get("cost")).movePointRight(6).setScale(0,RoundingMode.CEILING).longValueExact();
        if(in<0||out<0||(cost!=null&&cost<0))throw new IllegalArgumentException("Invalid usage");
        return new Reply(content,in,out,cost,Json.text(root.get("id")));
    }
}
