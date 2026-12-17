package dumbmachine.fragments;

import dumbmachine.corpus.Tokenizer;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;

/** Stable structural identities. Identical surface forms may have distinct structures. */
public final class Fragments {
    private final Connection c;
    public Fragments(Connection c) { this.c=c; }
    public long atom(Tokenizer.Token token) throws SQLException {
        return Sql.transaction(c, () -> atomInTransaction(token));
    }
    public long atomInTransaction(Tokenizer.Token token) throws SQLException {
        Sql.update(c,"INSERT OR IGNORE INTO tokens(surface,kind) VALUES(?,?)",token.surface(),token.word()?"WORD":"PUNCT");
        long tid=Sql.number(c,"SELECT id FROM tokens WHERE surface=?",token.surface());
        String key="t:"+tid;
        Sql.update(c,"INSERT OR IGNORE INTO fragments(structural_key,surface,token_id,token_count,depth) VALUES(?,?,?,1,0)",key,token.surface(),tid);
        return Sql.number(c,"SELECT id FROM fragments WHERE structural_key=?",key);
    }
    public long compose(List<Long> children) throws SQLException {
        return Sql.transaction(c,()->composeInTransaction("tokens",children));
    }
    /** Typed composition. Legacy token key format is preserved so existing fragment identities do not change. */
    public long compose(String kind,List<Long> children) throws SQLException {
        return Sql.transaction(c,()->composeInTransaction(kind,children));
    }
    /** Typed structural leaf (depth 1, no token) with a caller-supplied canonical content. */
    public long typedLeaf(String kind,String canonical)throws SQLException{
        return typedLeaf(kind,null,canonical);
    }
    /** Typed structural leaf with an optional meaningful name (e.g. a file or module name). */
    public long typedLeaf(String kind,String name,String canonical)throws SQLException{
        return Sql.transaction(c,()->typedLeafInTransaction(kind,name,canonical));
    }
    public long typedLeafInTransaction(String kind,String canonical)throws SQLException{
        return typedLeafInTransaction(kind,null,canonical);
    }
    public long typedLeafInTransaction(String kind,String name,String canonical)throws SQLException{
        if(c.getAutoCommit())throw new SQLException("Transaction required");
        if(kind==null||kind.isBlank()||canonical==null||canonical.isBlank())
            throw new IllegalArgumentException("Typed leaf requires kind and canonical content");
        String key="t:"+kind+":"+(name==null?"":name+":")+canonical;
        Sql.update(c,"INSERT OR IGNORE INTO fragments(structural_key,kind,name,surface,token_id,token_count,depth) VALUES(?,?,?,?,NULL,1,1)",key,kind,name,canonical);
        return Sql.number(c,"SELECT id FROM fragments WHERE structural_key=?",key);
    }
    /** Attach a meaningful name to a composed artifact (e.g. a file name). */
    public void setName(long fragment,String name)throws SQLException{
        if(name!=null&&!name.isBlank())Sql.update(c,"UPDATE fragments SET name=? WHERE id=? AND token_id IS NULL",name,fragment);
    }
    public long composeInTransaction(List<Long> children)throws SQLException {
        return composeInTransaction("tokens",children);
    }
    public long composeInTransaction(String kind,List<Long> children)throws SQLException {
        if (c.getAutoCommit()) throw new SQLException("Transaction required");
        if (children.size()<2) throw new IllegalArgumentException("Composition requires two or more children");
        {
            String key=(kind.equals("tokens")?"c:":"k:"+kind+":")+children.stream().map(String::valueOf).collect(Collectors.joining(","));
            try (var p=Sql.prepare(c,"SELECT id FROM fragments WHERE structural_key=?",key); var r=p.executeQuery()) {
                if(r.next()) return r.getLong(1);
            }
            List<String> tokens=new ArrayList<>();
            int count=0, depth=0;
            for(long child:children) {
                try(var p=Sql.prepare(c,"SELECT token_count,depth FROM fragments WHERE id=?",child);var r=p.executeQuery()){
                    if(!r.next()) throw new SQLException("Unknown child "+child);
                    count=Math.addExact(count,r.getInt(1));
                    depth=Math.max(depth,r.getInt(2)+1);
                }
                if(count>4096 || depth>64) throw new SQLException("Fragment storage bound exceeded");
                appendTokens(child,tokens);
            }
            String surface=kind.equals("tokens")?Tokenizer.render(tokens):canonical(kind,children);
            // Concurrent learners may compose identical spans: writers serialize on the
            // unique key, so ignore the race and re-read the committed row.
            Sql.update(c,"INSERT OR IGNORE INTO fragments(structural_key,kind,surface,token_id,token_count,depth) VALUES(?,?,?,NULL,?,?)",key,kind,surface,count,depth);
            long id=Sql.number(c,"SELECT id FROM fragments WHERE structural_key=?",key);
            for(int i=0;i<children.size();i++) Sql.update(c,"INSERT OR IGNORE INTO fragment_children VALUES(?,?,?)",id,i,children.get(i));
            return id;
        }
    }
    /** Canonical content string for a typed composite: kind plus ordered child canonical surfaces. */
    private String canonical(String kind,List<Long> children)throws SQLException{
        var joiner=new StringJoiner("|");
        for(long child:children){
            try(var p=Sql.prepare(c,"SELECT surface FROM fragments WHERE id=?",child);var r=p.executeQuery()){
                if(!r.next())throw new SQLException("Unknown child "+child);
                joiner.add(r.getString(1));
            }
        }
        return kind+"["+joiner+"]";
    }
    public List<String> tokens(long id) throws SQLException {
        List<String> out=new ArrayList<>();
        appendTokens(id,out);
        return List.copyOf(out);
    }
    private void appendTokens(long id,List<String> out)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT token_id,surface FROM fragments WHERE id=?",id);var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Unknown fragment "+id);
            if(r.getObject(1)!=null){out.add(r.getString(2));return;}
        }
        List<Long> children=new ArrayList<>();
        try(var p=Sql.prepare(c,"SELECT child_id FROM fragment_children WHERE fragment_id=? ORDER BY position",id);var r=p.executeQuery()){
            while(r.next())children.add(r.getLong(1));
        }
        for(long child:children)appendTokens(child,out);
    }
}
