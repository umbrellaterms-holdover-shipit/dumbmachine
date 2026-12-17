package dumbmachine.generation;

import dumbmachine.api.Contract;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

/** Host-supplied artifact renderers: produce usable, content-addressed output from generated typed
 *  structures. Fiction scenes render into prose composed from ordered claims joined by link-label
 *  connectors; software renders into a valid JSON file manifest with rule-provided file names, real
 *  content, imports from 'uses' links and a components section. No separate generation engine. */
public final class Renderers {
    private Renderers(){}

    /** Usable prose: ordered leaf claims as sentences, joined by link-label connectors when a link
     *  connects consecutive claims (e.g. 'but'); structure-driven, not fixed concatenation. */
    public static String renderScene(Connection c,long fragment)throws SQLException{
        var leaves=fragmentLeaves(c,fragment);
        var sentenceTexts=new ArrayList<String>();
        for(var leaf:leaves){
            String surface=surface(c,leaf);
            if(surface.isBlank())continue;
            String normalized=surface.strip();
            String sentence=Character.toUpperCase(normalized.charAt(0))+normalized.substring(1);
            if(!sentence.endsWith(".")&&!sentence.endsWith("!")&&!sentence.endsWith("?"))sentence=sentence+".";
            sentenceTexts.add(sentence);
        }
        if(sentenceTexts.isEmpty())return "";
        var connectors=connectors(c,fragment,leaves);
        var out=new StringBuilder();
        for(int i=0;i<sentenceTexts.size();i++){
            if(out.length()>0){
                String connector=i>0?connectors.getOrDefault(i-1,""):"";
                out.append(connector==null||connector.isBlank()?" ":" "+connector+" ");
            }
            out.append(sentenceTexts.get(i));
        }
        return out.toString();
    }

    /** Valid JSON source/file manifest: the rule-named output fragment is ONE real file whose content is
     *  the ordered subtree lines, prefixed with '# uses <component>' headers for its 'uses' links; a
     *  components section lists the reusable named leaves with exact content hashes. Component and file
     *  names come from the rules and leaves, never from numbered placeholders. */
    public static String renderManifest(Connection c,long fragment)throws SQLException{
        var files=new ArrayList<Map<String,Object>>();
        String rootName=Sql.string(c,"SELECT COALESCE(name,'') FROM fragments WHERE id=?",fragment);
        if(!rootName.isBlank()){
            var imports=new ArrayList<String>();
            for(var row:links(c,fragment)){
                if(!"uses".equals(row.label()))continue;
                addImport(imports,Sql.string(c,"SELECT COALESCE(name,'') FROM fragments WHERE id=?",row.fromId()));
                addImport(imports,Sql.string(c,"SELECT COALESCE(name,'') FROM fragments WHERE id=?",row.toId()));
            }
            var lines=new ArrayList<String>();
            for(long leaf:fragmentLeaves(c,fragment)){
                String s=surface(c,leaf);
                if(!s.isBlank())lines.add(s);
            }
            for(String imp:imports)lines.add(0,"# uses "+imp);
            String content=String.join("\n",lines)+"\n";
            var file=new LinkedHashMap<String,Object>();
            file.put("name",rootName);
            file.put("mediaType","text/plain");
            if(!imports.isEmpty())file.put("imports",List.copyOf(imports));
            file.put("content",content);
            file.put("contentHash",Contract.hash(content));
            files.add(file);
        }
        var components=new ArrayList<Map<String,Object>>();
        for(long leaf:fragmentLeaves(c,fragment)){
            String name=Sql.string(c,"SELECT COALESCE(name,'') FROM fragments WHERE id=?",leaf);
            if(!name.isBlank())components.add(Map.of("name",name,"contentHash",Contract.hash(surface(c,leaf))));
        }
        var root=new LinkedHashMap<String,Object>();
        root.put("schema","dumbmachine/software-source");
        root.put("files",files);
        if(!components.isEmpty())root.put("components",components);
        return CanonicalJson(root);
    }
    private static void addImport(List<String> imports,String name){
        if(name==null||name.isBlank()||imports.contains(name))return;
        imports.add(name);
    }

    // ---- structural traversal helpers ----
    private static String surface(Connection c,long fragment)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT surface FROM fragments WHERE id=?",fragment);var r=p.executeQuery()){
            return r.next()?r.getString(1):"";
        }
    }
    /** Leaf ids of a typed fragment in structural order, depth-bounded and cycle-safe. */
    static List<Long> fragmentLeaves(Connection c,long fragment)throws SQLException{
        var out=new ArrayList<Long>();
        walk(c,fragment,new LinkedHashSet<>(),0,out);
        return out;
    }
    private static void walk(Connection c,long fragment,Set<Long> seen,int depth,List<Long> out)throws SQLException{
        if(depth>16||!seen.add(fragment))return;
        var kids=children(c,fragment);
        if(kids.isEmpty()){out.add(fragment);return;}
        for(long kid:kids)walk(c,kid,seen,depth+1,out);
    }
    private static List<Long> children(Connection c,long fragment)throws SQLException{
        var out=new ArrayList<Long>();
        try(var p=Sql.prepare(c,"SELECT child_id FROM fragment_children WHERE fragment_id=? ORDER BY position",fragment);var r=p.executeQuery()){
            while(r.next())out.add(r.getLong(1));
        }
        return out;
    }
    private static List<LinkRow> links(Connection c,long fragment)throws SQLException{
        var out=new ArrayList<LinkRow>();
        try(var p=Sql.prepare(c,"SELECT from_id,to_id,label FROM typed_links WHERE fragment_id=? ORDER BY position",fragment);var r=p.executeQuery()){
            while(r.next())out.add(new LinkRow(r.getLong(1),r.getLong(2),r.getString(3)));
        }
        return out;
    }
    private record LinkRow(long fromId,long toId,String label){}
    /** Connectors between consecutive leaves via typed_links: index i is the label joining leaves i and i+1. */
    private static Map<Integer,String> connectors(Connection c,long fragment,List<Long> leaves)throws SQLException{
        var out=new LinkedHashMap<Integer,String>();
        var byTo=new HashMap<Long,String>();
        for(var row:links(c,fragment))byTo.put(row.toId(),row.label());
        for(int i=0;i+1<leaves.size();i++){
            String label=byTo.get(leaves.get(i+1));
            if(label!=null&&!label.isBlank())out.put(i,label);
        }
        return out;
    }

    // ---- deterministic JSON writer ----
    private static String CanonicalJson(Map<String,Object> root){
        var b=new StringBuilder("{");
        var keys=new TreeMap<>(root);
        boolean first=true;
        for(var e:keys.entrySet()){
            if(!first)b.append(',');
            first=false;
            b.append('"').append(escape(String.valueOf(e.getKey()))).append("\":");
            b.append(jsonValue(e.getValue()));
        }
        return b.append('}').toString();
    }
    private static String jsonValue(Object v){
        if(v==null)return "null";
        if(v instanceof String s)return "\""+escape(s)+"\"";
        if(v instanceof Boolean||v instanceof Number)return String.valueOf(v);
        if(v instanceof List<?> list){
            var b=new StringBuilder("[");
            for(int i=0;i<list.size();i++){if(i>0)b.append(',');b.append(jsonValue(list.get(i)));}
            return b.append(']').toString();
        }
        if(v instanceof Map<?,?> m){
            @SuppressWarnings("unchecked")
            Map<String,Object> typed=(Map<String,Object>)m;
            return CanonicalJson(typed);
        }
        return "\"\"";
    }
    private static String escape(String text){
        return text.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t");
    }
}
