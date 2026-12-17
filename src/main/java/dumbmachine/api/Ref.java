package dumbmachine.api;

import java.util.*;

/** Exact immutable content reference. Version denotes exact immutable content when used for
 *  execution, evidence or publication; stable/head references resolve before admission. */
public record Ref(String namespace,String id,String version,String contentHash){
    public Ref{
        if(namespace==null||namespace.isBlank()||id==null||id.isBlank()||version==null||version.isBlank())
            throw new IllegalArgumentException("Ref requires namespace/id/version");
        contentHash=Objects.toString(contentHash,"");
        if(contentHash.length()>128)throw new IllegalArgumentException("Oversized content hash");
    }
    public Map<String,Object> toMap(){return Canonical.refMap(namespace,id,version,contentHash);}
    public String canonicalJson(){return Canonical.write(toMap());}
    public static Ref parse(Map<?,?> m){
        return new Ref(dumbmachine.oracle.Json.text(m.get("namespace")),dumbmachine.oracle.Json.text(m.get("id")),
            dumbmachine.oracle.Json.text(m.get("version")),m.get("contentHash")==null?"":dumbmachine.oracle.Json.text(m.get("contentHash")));
    }
    public static Ref parse(String json){return parse((Map<?,?>)dumbmachine.oracle.Json.parse(json));}
    public static Ref of(String namespace,String id,String version,String content){return new Ref(namespace,id,version,Contract.hash(content));}
    @Override public String toString(){return namespace+"::"+id+"@"+version;}
}
