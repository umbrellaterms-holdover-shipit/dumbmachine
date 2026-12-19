package dumbmachine.generation;

import dumbmachine.clips.CompositionRule;
import dumbmachine.fragments.Fragments;
import dumbmachine.production.GrammarStore;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

/** Clearly labeled hand-authored chat grammar for the integrated Chat view (spec §7, Gate F).
 *  Built entirely on the ONE fragment/color/rule machine: exact literal memberships for two
 *  user-turn spans, canonical {@code lit}/{@code slot} productions turning a recognized user
 *  span of one class into a distinct response-slot COLOR, and a two-turn session rule. Two
 *  recognized inputs under the same seed therefore change the applicable production and the
 *  response-slot color; replies are real common completions, never a predefined answer map.
 *  No provider configuration, no English-only logic, no new engine. */
public final class ChatFixture {
    private ChatFixture(){}
    public record Chat(long version,long questionUser,long statementUser,long questionAssistant,
                       long statementAssistant,long turn,long session){}

    public static Chat install(Connection c)throws SQLException{
        var g=new GrammarStore(c);var f=new Fragments(c);
        long qUser=g.color("chat:q-user","question-class user span"),
            sUser=g.color("chat:s-user","statement-class user span"),
            qAssistant=g.color("chat:q-assistant","response for a question-class span"),
            sAssistant=g.color("chat:s-assistant","response for a statement-class span"),
            turn=g.color("chat:turn","one complete user+assistant turn"),
            session=g.color("chat:session","a bounded multi-turn conversation");
        try(var p=Sql.prepare(c,"SELECT id FROM grammar_versions WHERE label='Chat fixture grammar' AND sealed=1 ORDER BY id LIMIT 1");var rows=p.executeQuery()){
            if(rows.next())return new Chat(rows.getLong(1),qUser,sUser,qAssistant,sAssistant,turn,session);
        }
        var m=List.of(
            new GrammarStore.Membership(f.literal("hi"),qUser,GrammarStore.State.VALID,GrammarStore.Basis.OBSERVED,1,"hand-authored chat fixture"),
            new GrammarStore.Membership(f.literal("bye"),sUser,GrammarStore.State.VALID,GrammarStore.Basis.OBSERVED,1,"hand-authored chat fixture"));
        var rules=new ArrayList<GrammarStore.Rule>();
        rules.add(rule("chat_q_reply",List.of(lit("understood \""),slot(qUser),lit("\"")),qAssistant));
        rules.add(rule("chat_s_reply",List.of(lit("understood \""),slot(sUser),lit("\"")),sAssistant));
        rules.add(rule("chat_q_turn",List.of(lit("USER: "),slot(qUser),lit("\nASSISTANT: "),slot(qAssistant),lit("\n")),turn));
        rules.add(rule("chat_s_turn",List.of(lit("USER: "),slot(sUser),lit("\nASSISTANT: "),slot(sAssistant),lit("\n")),turn));
        rules.add(rule("chat_session",List.of(slot(turn),slot(turn)),session));
        long version=g.fork(g.root(),"Chat fixture grammar",rules,List.of(),m);
        return new Chat(version,qUser,sUser,qAssistant,sAssistant,turn,session);
    }
    private static CompositionRule.Literal lit(String m){return new CompositionRule.Literal(m);}
    private static CompositionRule.Slot slot(long color){return new CompositionRule.Slot(color);}
    private static GrammarStore.Rule rule(String name,List<CompositionRule.Element> elements,long output){
        return new GrammarStore.Rule(name,CompositionRule.source(name,elements,output),"hand-authored chat fixture");
    }
}
