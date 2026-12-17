package dumbmachine.generation;

import dumbmachine.api.Contract;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

/** Host-supplied artifact renderers: produce usable, content-addressed output from generated typed
 *  structures. Fiction scenes are rendered into prose from ordered leaf claims; software source
 *  manifests are rendered into valid JSON file manifests with per-unit content hashes. The token
 *  surface keeps its legacy render. No separate generation engine is involved. */
public final class Renderers {
    private Renderers(){}

    /** Usable prose for a scene: leaf claim surfaces in structural order, capitalized as sentences. */
    public static String renderScene(Connection c,long fragment)throws SQLException{
        var leaves=collectLeaves(c,fragment,new LinkedHashSet<>(),0);
        if(leaves.isEmpty())return "";
        var out=new StringBuilder();
        for(int i=0;i<leaves.size();i++){
            String surface=leaves.get(i);
            if(surface.isBlank())continue;
            String normalized=surface.strip();
            String sentence=Character.toUpperCase(normalized.charAt(0))+normalized.substring(1);
            if(!sentence.endsWith(".")&&!sentence.endsWith("!")&&!sentence.endsWith("?"))sentence=sentence+".";
            if(out.length()>0)out.append(' ');
            out.append(sentence);
        }
        return out.toString();
    }
    /** Valid JSON source/file manifest: schema, units with names, media types and content hashes. */
    public static String renderManifest(Connection c,long fragment)throws SQLException{
        var leaves=collectLeaves(c,fragment,new LinkedHashSet<>(),0);
        var units=new StringBuilder("[");
        int index=0;
        for(String surface:leaves){
            if(surface.isBlank())continue;
            if(index>0)units.append(',');
            String hash=Contract.hash(surface);
            String name="unit-"+index+".txt";
            units.append("{\"name\":\"").append(name).append("\",\"kind\":\"source\",\"mediaType\":\"text/plain\"")
                .append(",\"contentHash\":\"").append(hash).append("\",\"content\":\"").append(escape(surface)).append("\"}");
            index++;
        }
        units.append(']');
        return "{\"schema\":\"dumbmachine/software-source\",\"units\":"+units+"}";
    }
    /** Ordered leaf surfaces of a typed fragment subtree, depth-bounded. */
    private static List<String> collectLeaves(Connection c,long fragment,Set<Long> seen,int depth)throws SQLException{
        var out=new ArrayList<String>();
        if(depth>32||!seen.add(fragment))return out;
        String surface;
        try(var p=Sql.prepare(c,"SELECT surface,token_id FROM fragments WHERE id=?",fragment);var r=p.executeQuery()){
            if(!r.next())return out;
            if(r.getObject(2)!=null){out.add(r.getString(1));return out;}
            surface=r.getString(1);
        }
        var children=new ArrayList<Long>();
        try(var p=Sql.prepare(c,"SELECT child_id FROM fragment_children WHERE fragment_id=? ORDER BY position",fragment);var r=p.executeQuery()){
            while(r.next())children.add(r.getLong(1));
        }
        if(children.isEmpty()){out.add(surface);return out;}
        for(long child:children)out.addAll(collectLeaves(c,child,seen,depth+1));
        return out;
    }
    private static String escape(String text){
        return text.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t");
    }
}
