package dumbmachine.api;

import java.util.*;

/** Wraps an immutable grammar version as an ownable, composable production system.
 *  DumbMachine owns exact rule/version identity and lineage. */
public record ProductionSystem(Ref ref,List<Ref> parents,List<Ref> donors,List<Port> inputPorts,
                               List<Port> outputPorts,List<Ref> domainSchemaRefs,long grammarVersionId){
    public ProductionSystem{
        parents=parents==null?List.of():List.copyOf(parents);
        donors=donors==null?List.of():List.copyOf(donors);
        inputPorts=inputPorts==null?List.of():List.copyOf(inputPorts);
        outputPorts=outputPorts==null?List.of():List.copyOf(outputPorts);
        domainSchemaRefs=domainSchemaRefs==null?List.of():List.copyOf(domainSchemaRefs);
        if(grammarVersionId<1)throw new IllegalArgumentException("grammarVersionId required");
    }
    public Map<String,Object> toMap(){
        var m=new LinkedHashMap<String,Object>();
        m.put("ref",ref.toMap());
        m.put("parents",parents.stream().map(Ref::toMap).toList());
        m.put("donors",donors.stream().map(Ref::toMap).toList());
        m.put("inputPorts",inputPorts.stream().map(Port::toMap).toList());
        m.put("outputPorts",outputPorts.stream().map(Port::toMap).toList());
        m.put("domainSchemaRefs",domainSchemaRefs.stream().map(Ref::toMap).toList());
        m.put("grammarVersionId",grammarVersionId);
        return m;
    }
    public static ProductionSystem fromMap(Map<?,?> raw){
        var ref=Ref.parse((Map<?,?>)raw.get("ref"));
        List<Port> in=ports(raw,"inputPorts"),out=ports(raw,"outputPorts");
        List<Ref> parents=refs(raw,"parents"),donors=refs(raw,"donors"),schemas=refs(raw,"domainSchemaRefs");
        return new ProductionSystem(ref,parents,donors,in,out,schemas,dumbmachine.oracle.Json.number(raw.get("grammarVersionId")).longValueExact());
    }
    private static List<Port> ports(Map<?,?> raw,String key){
        var out=new ArrayList<Port>();
        if(raw.get(key) instanceof List<?> list)for(Object x:list)if(x instanceof Map<?,?> m)out.add(Port.fromMap(m));
        return out;
    }
    private static List<Ref> refs(Map<?,?> raw,String key){
        var out=new ArrayList<Ref>();
        if(raw.get(key) instanceof List<?> list)for(Object x:list)if(x instanceof Map<?,?> m)out.add(Ref.parse(m));
        return out;
    }
}
