package dumbmachine.generation;

import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.Tokenizer;
import dumbmachine.fragments.Fragments;
import dumbmachine.production.GrammarStore;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

public final class DemoGrammar {
    private DemoGrammar(){}
    public record Demo(long version,long sentenceColor){}
    public static Demo install(Connection c)throws SQLException{
        var g=new GrammarStore(c);var f=new Fragments(c);
        long adj=g.color("demo-adjective","Fixture adjective"),noun=g.color("demo-noun","Fixture noun"),
            phrase=g.color("demo-phrase","Fixture phrase"),verb=g.color("demo-verb","Fixture verb"),
            sentence=g.color("demo-sentence","Fixture complete sentence");
        try(var p=Sql.prepare(c,"SELECT id FROM grammar_versions WHERE label='Composition demonstration' AND sealed=1 ORDER BY id LIMIT 1");var rows=p.executeQuery()){
            if(rows.next())return new Demo(rows.getLong(1),sentence);
        }
        var m=new ArrayList<GrammarStore.Membership>();
        for(var entry:Map.of(adj,List.of("red","blue"),noun,List.of("dogs","cats"),verb,List.of("run","sleep")).entrySet()){
            for(String s:entry.getValue())m.add(new GrammarStore.Membership(f.atom(new Tokenizer.Token(s,true)),entry.getKey(),GrammarStore.State.VALID,GrammarStore.Basis.OBSERVED,1,"hand-authored demonstration fixture"));
        }
        var rules=List.of(new GrammarStore.Rule("demo-phrase",CompositionRule.source("demo-phrase",adj,noun,phrase),"fixture"),
            new GrammarStore.Rule("demo-sentence",CompositionRule.source("demo-sentence",phrase,verb,sentence),"fixture"));
        return new Demo(g.fork(g.root(),"Composition demonstration",rules,List.of(),m),sentence);
    }
}
