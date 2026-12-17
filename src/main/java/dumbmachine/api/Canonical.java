package dumbmachine.api;

import dumbmachine.oracle.Json;
import java.util.*;

/** Canonical deterministic JSON writer for contract boundaries. Keys are sorted recursively. */
public final class Canonical {
    private Canonical(){}
    public static String write(Object value){
        var out=new StringBuilder();
        append(out,value);
        return out.toString();
    }
    private static void append(StringBuilder out,Object v){
        if(v==null){out.append("null");return;}
        if(v instanceof String s){out.append(Json.quote(s));return;}
        if(v instanceof Boolean b){out.append(b);return;}
        if(v instanceof Number n){out.append(n);return;}
        if(v instanceof Map<?,?> m){
            var keys=new TreeMap<String,Object>();
            for(var e:m.entrySet())keys.put(String.valueOf(e.getKey()),e.getValue());
            out.append('{');
            boolean first=true;
            for(var e:keys.entrySet()){
                if(!first)out.append(',');
                first=false;
                out.append(Json.quote(e.getKey())).append(':');
                append(out,e.getValue());
            }
            out.append('}');
            return;
        }
        if(v instanceof Iterable<?> list){
            out.append('[');
            boolean first=true;
            for(Object x:list){
                if(!first)out.append(',');
                first=false;
                append(out,x);
            }
            out.append(']');
            return;
        }
        if(v instanceof Ref ref){append(out,ref.toMap());return;}
        throw new IllegalArgumentException("Not serializable: "+v.getClass());
    }
    /** Single normalized map view of a Ref; shared by requests and hashing. */
    public static Map<String,Object> refMap(String namespace,String id,String version,String hash){
        var m=new LinkedHashMap<String,Object>();
        m.put("namespace",namespace);
        m.put("id",id);
        m.put("version",version);
        m.put("contentHash",hash);
        return m;
    }
}
