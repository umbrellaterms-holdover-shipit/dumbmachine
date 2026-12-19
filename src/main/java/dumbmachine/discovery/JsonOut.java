package dumbmachine.discovery;

import dumbmachine.oracle.Json;
import java.util.*;

/** Minimal dependency-free JSON writer for the {@link DiscoveryMain} line protocol. The runtime
 *  has no general JSON writer (oracle.Json provides reading and string quoting only), so this small
 *  additive writer emits maps/lists/strings/numbers/booleans/null — exactly what the response
 *  envelopes need. Never passed NaN/infinity (finite scores only; non-finite become null). */
public final class JsonOut {
    private JsonOut(){}
    public static String write(Object value){
        var sb=new StringBuilder();
        emit(sb,value);
        return sb.toString();
    }
    private static void emit(StringBuilder sb,Object v){
        if(v==null) sb.append("null");
        else if(v instanceof String s) sb.append(Json.quote(s));
        else if(v instanceof Boolean b) sb.append(b);
        else if(v instanceof Number n) sb.append(n);
        else if(v instanceof Map<?,?> m){
            sb.append('{');boolean first=true;
            for(var e:m.entrySet()){
                if(!first)sb.append(',');
                first=false;
                sb.append(Json.quote(String.valueOf(e.getKey()))).append(':').append(emit0(e.getValue()));
            }
            sb.append('}');
        }
        else if(v instanceof Iterable<?> it){
            sb.append('[');boolean first=true;
            for(Object x:it){
                if(!first)sb.append(',');
                first=false;
                emit(sb,x);
            }
            sb.append(']');
        }
        else if(v instanceof Object[] a){
            sb.append('[');boolean first=true;
            for(Object x:a){
                if(!first)sb.append(',');
                first=false;
                emit(sb,x);
            }
            sb.append(']');
        }
        else throw new IllegalArgumentException("Unsupported JSON value: "+v);
    }
    private static CharSequence emit0(Object v){
        var sb=new StringBuilder();
        emit(sb,v);
        return sb;
    }
}
