package dumbmachine.api;

import java.util.*;

/** Typed artifact: content may be text, structured values, a linked object graph, or a file manifest.
 *  Ordered children and labeled links are part of canonical structure. */
public record Artifact(Ref ref,String schemaRef,String mediaType,String content,
                        List<Ref> children,List<Link> links,Map<String,Object> metadata){
    public record Link(String label,Ref target){}
    public Artifact{
        children=children==null?List.of():List.copyOf(children);
        links=links==null?List.of():List.copyOf(links);
        metadata=metadata==null?Map.of():Map.copyOf(metadata);
        if(schemaRef==null||schemaRef.isBlank()||mediaType==null||mediaType.isBlank()||content==null)
            throw new IllegalArgumentException("Artifact requires schemaRef, mediaType, content");
    }
    public Map<String,Object> toMap(){
        var m=new LinkedHashMap<String,Object>();
        m.put("ref",ref.toMap());
        m.put("schemaRef",schemaRef);
        m.put("mediaType",mediaType);
        m.put("content",content);
        var children=this.children.stream().map(Ref::toMap).toList();
        m.put("children",children);
        m.put("links",links.stream().map(l->{
            var x=new LinkedHashMap<String,Object>();x.put("label",l.label());x.put("target",l.target().toMap());return x;}).toList());
        m.put("metadata",metadata);
        return m;
    }
    public static Artifact fromMap(Map<?,?> raw){
        var ref=Ref.parse((Map<?,?>)raw.get("ref"));
        var children=new ArrayList<Ref>();
        if(raw.get("children") instanceof List<?> cs)for(Object c:cs)if(c instanceof Map<?,?> cm)children.add(Ref.parse(cm));
        var links=new ArrayList<Link>();
        if(raw.get("links") instanceof List<?> ls)for(Object l:ls)if(l instanceof Map<?,?> lm)
            links.add(new Link(dumbmachine.oracle.Json.text(lm.get("label")),Ref.parse((Map<?,?>)lm.get("target"))));
        Map<String,Object> metadata=new LinkedHashMap<>();
        if(raw.get("metadata") instanceof Map<?,?> mm)for(var e:mm.entrySet())metadata.put(String.valueOf(e.getKey()),e.getValue());
        return new Artifact(ref,dumbmachine.oracle.Json.text(raw.get("schemaRef")),dumbmachine.oracle.Json.text(raw.get("mediaType")),
            dumbmachine.oracle.Json.text(raw.get("content")),children,links,metadata);
    }
}
