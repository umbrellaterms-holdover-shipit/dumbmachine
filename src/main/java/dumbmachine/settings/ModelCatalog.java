package dumbmachine.settings;

import dumbmachine.oracle.Json;
import java.io.InputStream;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

public final class ModelCatalog {
    private static final int MAX_BYTES=8*1024*1024;
    private static volatile List<String> catalog=List.of();
    private ModelCatalog(){}
    public static List<String> cached(){return catalog;}
    public static List<String> parse(String json){
        var root=Json.object(Json.parse(json));
        var ids=new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        if(root.get("data") instanceof List<?> rows)for(Object value:rows)if(value instanceof Map<?,?> row){
            String id=Objects.toString(row.get("id"),"");
            if(ModelSettings.compatibleModel(id))ids.add(id);
        }
        return List.copyOf(ids);
    }
    public static synchronized List<String> load()throws Exception{
        var client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        var request=HttpRequest.newBuilder(URI.create("https://openrouter.ai/api/v1/models")).timeout(Duration.ofSeconds(25)).header("Accept","application/json").GET().build();
        var response=client.send(request,HttpResponse.BodyHandlers.ofInputStream());
        try(InputStream body=response.body()){
            if(response.statusCode()!=200)throw new IllegalStateException("HTTP "+response.statusCode());
            byte[] bytes=body.readNBytes(MAX_BYTES+1);
            if(bytes.length>MAX_BYTES)throw new IllegalStateException("Catalog exceeds local download limit");
            var ids=parse(new String(bytes,StandardCharsets.UTF_8));
            if(ids.isEmpty())throw new IllegalStateException("No compatible model IDs returned");
            catalog=ids;return ids;
        }
    }
}
