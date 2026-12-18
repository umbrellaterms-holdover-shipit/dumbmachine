package dumbmachine.fragments;

import dumbmachine.corpus.Tokenizer;
import dumbmachine.persistence.Sql;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;

/** Stable structural identities. Identical surface forms may have distinct structures.
 *  Token-leaf fragments use the legacy English material representation; {@link #literal} and
 *  {@link #composeMaterial} carry exact literal material byte-for-byte for canonical sequence
 *  rules (spec §3.3), independent of the lossy tokenizer render. */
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
        return Sql.transaction(c,()->composeInTransaction(children));
    }
    /** A fixed literal material as a fragment: exact surface carried as its one token leaf
     *  (the same leaf shape as an atom, so the schema CHECK constraints hold), distinct structural
     *  key {@code l:} so it never collides with corpus atoms. {@link #composeMaterial} records the
     *  byte-for-byte concatenation for canonical sequence rules (spec §3.3). */
    public long literal(String material) throws SQLException {
        return Sql.transaction(c,()->literalInTransaction(material));
    }
    public long literalInTransaction(String material)throws SQLException{
        if(c.getAutoCommit())throw new SQLException("Transaction required");
        if(material==null||material.isEmpty()||material.length()>4096)throw new IllegalArgumentException("Invalid literal material");
        Sql.update(c,"INSERT OR IGNORE INTO tokens(surface,kind) VALUES(?,?)",material,material.matches("[A-Za-z0-9_]+")?"WORD":"PUNCT");
        long tid=Sql.number(c,"SELECT id FROM tokens WHERE surface=?",material);
        String key="l:"+hex(material.getBytes(StandardCharsets.UTF_8));
        Sql.update(c,"INSERT OR IGNORE INTO fragments(structural_key,surface,token_id,token_count,depth) VALUES(?,?,?,1,0)",key,material,tid);
        return Sql.number(c,"SELECT id FROM fragments WHERE structural_key=?",key);
    }
    /** Compose ordered children under an explicitly supplied exact material (canonical sequence
     *  rules), instead of the lossy tokenizer render. Accepts a single child. */
    public long composeMaterial(List<Long> children,String material) throws SQLException {
        return Sql.transaction(c,()->composeMaterialInTransaction(children,material));
    }
    public long composeMaterialInTransaction(List<Long> children,String material)throws SQLException{
        if(c.getAutoCommit())throw new SQLException("Transaction required");
        if(children.isEmpty())throw new IllegalArgumentException("Composition requires children");
        {
            String key="c:"+children.stream().map(String::valueOf).collect(Collectors.joining(","));
            try (var p=Sql.prepare(c,"SELECT id FROM fragments WHERE structural_key=?",key); var r=p.executeQuery()) {
                if(r.next()) return r.getLong(1);
            }
            int count=0, depth=0;
            for(long child:children) {
                try(var p=Sql.prepare(c,"SELECT token_count,depth FROM fragments WHERE id=?",child);var r=p.executeQuery()){
                    if(!r.next()) throw new SQLException("Unknown child "+child);
                    count=Math.addExact(count,r.getInt(1));
                    depth=Math.max(depth,r.getInt(2)+1);
                }
                if(count>4096 || depth>64) throw new SQLException("Fragment storage bound exceeded");
            }
            // Concurrent learners may compose identical spans: writers serialize on the
            // unique key, so ignore the race and re-read the committed row.
            Sql.update(c,"INSERT OR IGNORE INTO fragments(structural_key,surface,token_id,token_count,depth) VALUES(?,?,NULL,?,?)",key,material,count,depth);
            long id=Sql.number(c,"SELECT id FROM fragments WHERE structural_key=?",key);
            for(int i=0;i<children.size();i++) Sql.update(c,"INSERT OR IGNORE INTO fragment_children VALUES(?,?,?)",id,i,children.get(i));
            return id;
        }
    }
    private static String hex(byte[] b){var s=new StringBuilder();for(byte v:b)s.append(String.format("%02x",v));return s.toString();}
    public long composeInTransaction(List<Long> children)throws SQLException {
        if (c.getAutoCommit()) throw new SQLException("Transaction required");
        if (children.size()<2) throw new IllegalArgumentException("Composition requires two or more children");
        {
            String key="c:"+children.stream().map(String::valueOf).collect(Collectors.joining(","));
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
            String surface=Tokenizer.render(tokens);
            // Concurrent learners may compose identical spans: writers serialize on the
            // unique key, so ignore the race and re-read the committed row.
            Sql.update(c,"INSERT OR IGNORE INTO fragments(structural_key,surface,token_id,token_count,depth) VALUES(?,?,NULL,?,?)",key,surface,count,depth);
            long id=Sql.number(c,"SELECT id FROM fragments WHERE structural_key=?",key);
            for(int i=0;i<children.size();i++) Sql.update(c,"INSERT OR IGNORE INTO fragment_children VALUES(?,?,?)",id,i,children.get(i));
            return id;
        }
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