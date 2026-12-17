package dumbmachine.api;

import java.util.*;

/** Named schema/cardinality requirement on a production system. Zero or multiple inputs/outputs allowed. */
public record Port(String name,Ref schemaRef,int minCardinality,int maxCardinality){
    public Port{
        if(name==null||name.isBlank()||minCardinality<0||maxCardinality<minCardinality)
            throw new IllegalArgumentException("Invalid port definition");
    }
    public Map<String,Object> toMap(){
        var m=new LinkedHashMap<String,Object>();
        m.put("name",name);
        m.put("schemaRef",schemaRef.toMap());
        m.put("minCardinality",minCardinality);
        m.put("maxCardinality",maxCardinality);
        return m;
    }
    public static Port fromMap(Map<?,?> raw){
        return new Port(dumbmachine.oracle.Json.text(raw.get("name")),
            Ref.parse((Map<?,?>)raw.get("schemaRef")),
            dumbmachine.oracle.Json.number(raw.get("minCardinality")).intValueExact(),
            dumbmachine.oracle.Json.number(raw.get("maxCardinality")).intValueExact());
    }
}
