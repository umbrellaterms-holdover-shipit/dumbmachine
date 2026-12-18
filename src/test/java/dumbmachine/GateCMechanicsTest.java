package dumbmachine;

import dumbmachine.clips.CompositionRule;
import dumbmachine.clips.CompositionRunner;
import dumbmachine.fragments.Fragments;
import dumbmachine.generation.Generator;
import dumbmachine.generation.Mechanics;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import dumbmachine.production.GrammarStore;
import java.sql.*;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/** Gate C — bidirectional mechanics over the ONE fragment/color/rule machine (spec §4): the same
 *  canonical ordered-sequence {@link CompositionRule} elements, versioned membership store and
 *  quarantined CLIPS worker both generate and recognize and complete material. The fixture keeps
 *  the original binary color combination as the exact special case (DemoGrammar exercises it
 *  elsewhere); here every rule is canonical sequence text with fixed literal elements.
 *
 *  Real native CLIPS throughout (CompositionRunner/CompositionWorker); no mock, no provider calls.
 *  Read-only queries: recognizing and completing never write fragments, derivations or memberships
 *  (asserted by derivation counts staying flat).
 *
 *  Gate C acceptance (spec §7): prefix constrains allowable output; supplied text preserved;
 *  recursive word formation recognizes the unseen composed word; unknown span yields hypothesis,
 *  never automatic membership; competing parses both survive; repeated occurrences; impossible vs
 *  insufficiently-bounded vs cancelled accurately distinct; deterministic matched seeds/limits;
 *  nested completion with prefix crossing a child boundary; worker caps. */
public final class GateCMechanicsTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static final Duration TIMEOUT=Duration.ofSeconds(30);

    private static GrammarStore.Membership member(long fragment,long color){
        return new GrammarStore.Membership(fragment,color,GrammarStore.State.VALID,GrammarStore.Basis.OBSERVED,1,"hand-authored Gate C fixture");
    }
    private static GrammarStore.Rule seq(String name,List<CompositionRule.Element> elements,long output){
        return new GrammarStore.Rule(name,CompositionRule.source(name,elements,output),"fixture");
    }
    private static CompositionRule.Slot slot(long color){return new CompositionRule.Slot(color);}
    private static CompositionRule.Literal lit(String m){return new CompositionRule.Literal(m);}
    private static long prodId(Connection c,String name)throws SQLException{return Sql.number(c,"SELECT id FROM productions WHERE name=?",name);}

    private record Colors(long stem,long ed,long past,long past2,long noun,long duo,long sent,long cnst){}
    private static Colors colors(Connection c)throws SQLException{
        var g=new GrammarStore(c);
        return new Colors(
            g.color("g-stem","fixture stem color"),
            g.color("g-ed","fixture suffix color"),
            g.color("g-past","fixture past color"),
            g.color("g-past2","fixture second competing past color"),
            g.color("g-noun","fixture noun color"),
            g.color("g-duo","fixture duo color"),
            g.color("g-sent","fixture sentence color"),
            g.color("g-const","fixture constant color"));
    }

    /** Canonical sequence fixture: past :: slot(stem) + "ed"; past2 :: "jump" + slot(ed) (the
     *  competing parse of "jumped"); duo :: slot(noun) + "-" + slot(noun) (repeated occurrences);
     *  sent :: slot(past) + "!" (recursive word formation and nested completion). */
    private static long install(Connection c,Colors k)throws SQLException{
        var g=new GrammarStore(c);var f=new Fragments(c);
        long jump=f.literal("jump"),ed=f.literal("ed"),a=f.literal("a");
        var m=List.of(member(jump,k.stem()),member(ed,k.ed()),member(a,k.noun()));
        var rules=List.of(
            seq("g-past",List.of(slot(k.stem()),lit("ed")),k.past()),
            seq("g-past2",List.of(lit("jump"),slot(k.ed())),k.past2()),
            seq("g-duo",List.of(slot(k.noun()),lit("-"),slot(k.noun())),k.duo()),
            seq("g-sent",List.of(slot(k.past()),lit("!")),k.sent()));
        return g.fork(g.root(),"Gate C mechanics fixture",rules,List.of(),m);
    }
    private static long installConstant(Connection c,Colors k)throws SQLException{
        return new GrammarStore(c).fork(new GrammarStore(c).root(),"Gate C constant fixture",
            List.of(seq("g-const",List.of(lit("k")),k.cnst())),List.of(),List.of());
    }
    private static Mechanics.Bounds bounds(){return new Mechanics.Bounds(8,1000,500,200,TIMEOUT,7);}

    // ------------------------------------------------------------------ generation direction
    private static void produce(Connection c,Colors k,long version)throws Exception{
        var result=new Generator(c).generate(new Generator.Request(version,42,16,4,1,3,500,100,0,List.of(),Map.of(),TIMEOUT));
        var surfaces=result.outputs().stream().map(Generator.Output::surface).collect(Collectors.toSet());
        check(surfaces.contains("jumped"),"sequence rule must produce 'jumped': "+surfaces);
        check(surfaces.contains("jumped!"),"nested sequence must produce 'jumped!': "+surfaces);
        check(surfaces.contains("a-a"),"duo rule must produce 'a-a': "+surfaces);
        for(var out:result.outputs()){
            check(out.surface().equals(fragmentSurface(c,out.fragment())),"output surface not the fragment surface for "+out.surface());
            if(out.derivation()==null)continue;
            check(reconstruct(c,out.derivation()).equals(out.surface()),
                "stored derivation must reconstruct output byte-for-byte: "+reconstruct(c,out.derivation())+" vs "+out.surface());
        }
    }
    /** Byte-for-byte exact material (literal leaves included), not a token join. */
    private static String reconstruct(Connection c,long derivation)throws SQLException{
        var sb=new StringBuilder();
        try(var p=Sql.prepare(c,"SELECT child_fragment_id,child_derivation_id FROM derivation_children WHERE derivation_id=? ORDER BY position",derivation);var r=p.executeQuery()){
            while(r.next()){
                if(r.getObject(2)!=null)sb.append(reconstruct(c,r.getLong(2)));
                else sb.append(Sql.string(c,"SELECT surface FROM fragments WHERE id=?",r.getLong(1)));
            }
        }
        return sb.toString();
    }
    private static String fragmentSurface(Connection c,long fragment)throws SQLException{
        return Sql.string(c,"SELECT surface FROM fragments WHERE id=?",fragment);
    }

    // ------------------------------------------------------------------ recognition direction
    private static void recognizeCompeting(Connection c,long version)throws Exception{
        var mech=new Mechanics(c);
        var r=mech.recognize(new Mechanics.RecognizeRequest(version,"jumped",0,0,bounds()));
        check(r.status().equals(Mechanics.STATUS_VERIFIED),"unseen composed word must be recognized: "+r.status());
        var casts=new HashSet<Long>();
        for(var p:r.fullCoverage()){check(p.verified(),"full parse not verified");casts.add(p.production());}
        check(casts.contains(prodId(c,"g-past"))&&casts.contains(prodId(c,"g-past2")),
            "both competing parses must survive: "+casts);
    }
    private static void recognizeRepeated(Connection c,Colors k,long version)throws Exception{
        var mech=new Mechanics(c);
        var r=mech.recognize(new Mechanics.RecognizeRequest(version,"a-a",0,0,bounds()));
        check(r.status().equals(Mechanics.STATUS_VERIFIED),"repeated-occurrence material must verify: "+r.status());
        for(var p:r.fullCoverage()){
            if(p.color()!=k.duo()||p.production()!=prodId(c,"g-duo"))continue;
            check(p.children()!=null&&p.children().size()==2,"duo parse must have two children");
            var first=p.children().get(0);var second=p.children().get(1);
            check(first.start()==0&&first.end()==1&&first.material().equals("a"),"first occurrence span wrong");
            check(second.start()==2&&second.end()==3&&second.material().equals("a"),"second occurrence span wrong");
            return;
        }
        throw new AssertionError("no duo parse of 'a-a' found");
    }
    private static void recognizeHypothesis(Connection c,Colors k,long version)throws Exception{
        var mech=new Mechanics(c);
        var r=mech.recognize(new Mechanics.RecognizeRequest(version,"xed",0,0,bounds()));
        check(r.status().equals(Mechanics.STATUS_HYPOTHESIS),"unknown span must be a hypothesis, not automatic membership: "+r.status());
        check(r.fullCoverage().isEmpty(),"hypothesis must never be auto-verified");
        check(r.hypotheses().size()==1,"expected exactly the stem hypothesis, got "+r.hypotheses().size());
        var h=r.hypotheses().get(0);
        check(h.color()==k.stem()&&h.production()==prodId(c,"g-past")&&h.start()==0&&h.end()==1&&h.material().equals("x"),
            "hypothesis not the unmatched stem interval: "+h);
    }
    private static void recognizeImpossible(Connection c,long version)throws Exception{
        var r=new Mechanics(c).recognize(new Mechanics.RecognizeRequest(version,"qzx",0,0,bounds()));
        check(r.status().equals(Mechanics.STATUS_IMPOSSIBLE),"material no rule can even partially place must be IMPOSSIBLE: "+r.status());
        check(r.fullCoverage().isEmpty()&&r.hypotheses().isEmpty(),"impossible material must have no parses or hypotheses");
    }
    private static void recognizeInsufficient(Connection c,long version)throws Exception{
        var tiny=new Mechanics.Bounds(8,1,50,5,TIMEOUT,7);
        var r=new Mechanics(c).recognize(new Mechanics.RecognizeRequest(version,"aaaa",0,0,tiny));
        check(r.status().equals(Mechanics.STATUS_INSUFFICIENTLY_BOUNDED),"truncated chart must be INSUFFICIENTLY_BOUNDED, not IMPOSSIBLE: "+r.status());
        check(r.truncated()&&r.fullCoverage().isEmpty(),"truncation without full coverage");
    }
    private static void recognizeCancelled(Connection c,long version)throws Exception{
        var mech=new Mechanics(c);
        var req=new Mechanics.RecognizeRequest(version,"jumped",0,0,bounds());
        var box=new Object[1];
        var t=new Thread(() -> {
            try{Thread.currentThread().interrupt();box[0]=mech.recognize(req);}
            catch(Throwable e){box[0]=e;}
        });
        t.start();t.join();
        check(box[0] instanceof Mechanics.RecognizeResult r&&r.status().equals(Mechanics.STATUS_CANCELLED),
            "pre-interrupted recognition must be CANCELLED, got "+box[0]);
    }

    // ------------------------------------------------------------------ completion direction
    private static void completeNested(Connection c,Colors k,long version)throws Exception{
        var mech=new Mechanics(c);
        var r=mech.complete(new Mechanics.CompleteRequest(version,"jump",0,0,bounds()));
        check(r.status().equals(Mechanics.STATUS_SUPPORTED),"expected completions, got "+r.status());
        check(!r.completions().isEmpty(),"no completions for 'jump'");
        for(var x:r.completions())check(x.material().startsWith("jump"),"prefix must constrain output: "+x.material());
        var jumpedBang=r.completions().stream().filter(x->x.material().equals("jumped!")).findFirst().orElse(null);
        check(jumpedBang!=null,"nested completion 'jumped!' missing: "+r.completions().stream().map(Mechanics.Completion::material).toList());
        var d=jumpedBang.derivation();
        check(d.color()==k.sent()&&d.production()==prodId(c,"g-sent")&&d.start()==0&&d.end()==7,"top derivation wrong: "+d);
        check(d.children().size()==1&&d.children().get(0).material().equals("jumped")&&d.children().get(0).color()==k.past(),
            "sentence must nest the past child: "+d.children());
        check(d.children().get(0).children().stream().anyMatch(g->g.material().equals("jump")&&g.color()==k.stem()),
            "word-formation child must nest the stem");
    }
    private static void deterministic(Connection c,long version)throws Exception{
        var mech=new Mechanics(c);
        var c1=mech.complete(new Mechanics.CompleteRequest(version,"jump",0,0,bounds()));
        var c2=mech.complete(new Mechanics.CompleteRequest(version,"jump",0,0,bounds()));
        check(c1.completions().stream().map(Mechanics.Completion::material).toList()
            .equals(c2.completions().stream().map(Mechanics.Completion::material).toList()),"completion not deterministic");
        check(c1.firings()==c2.firings(),"completion firings not deterministic");
        var r1=mech.recognize(new Mechanics.RecognizeRequest(version,"jumped",0,0,bounds()));
        var r2=mech.recognize(new Mechanics.RecognizeRequest(version,"jumped",0,0,bounds()));
        check(r1.fullCoverage().equals(r2.fullCoverage())&&r1.firings()==r2.firings(),"recognition not deterministic");
    }
    private static void completeNone(Connection c,long version)throws Exception{
        var r=new Mechanics(c).complete(new Mechanics.CompleteRequest(version,"qzx",0,0,bounds()));
        check(r.status().equals(Mechanics.STATUS_NONE),"prefix no rule accepts must be NONE, not INSUFFICIENTLY_BOUNDED: "+r.status());
        check(r.completions().isEmpty(),"no completions expected");
    }

    // ------------------------------------------------------------------ constant (zero-slot) rules
    private static void constantRule(Connection c,Colors k,long version)throws Exception{
        var mech=new Mechanics(c);
        var yes=mech.recognize(new Mechanics.RecognizeRequest(version,"k",0,0,bounds()));
        check(yes.status().equals(Mechanics.STATUS_VERIFIED),"constant rule must verify its exact material: "+yes.status());
        long constId=prodId(c,"g-const");
        check(yes.fullCoverage().stream().anyMatch(p->p.production()==constId&&p.color()==k.cnst()),"constant parse missing");
        check(new Mechanics(c).recognize(new Mechanics.RecognizeRequest(version,"kk",0,0,bounds())).status().equals(Mechanics.STATUS_IMPOSSIBLE),
            "constant 'kk' must be IMPOSSIBLE (no rule can even partially place it)");
        var comp=mech.complete(new Mechanics.CompleteRequest(version,"k",0,0,bounds()));
        check(comp.status().equals(Mechanics.STATUS_SUPPORTED)&&comp.completions().stream().anyMatch(x->x.material().equals("k")),
            "constant completion of its prefix missing: "+comp.completions().stream().map(Mechanics.Completion::material).toList());
        check(mech.complete(new Mechanics.CompleteRequest(version,"j",0,0,bounds())).status().equals(Mechanics.STATUS_NONE),
            "prefix 'j' cannot complete toward the constant rule");
    }

    // ------------------------------------------------------------------ worker protocol and caps
    private static void workerBoundsAndProtocol()throws Exception{
        var many=new ArrayList<CompositionRule>();
        for(int i=1;i<=129;i++)many.add(CompositionRule.parse((long)i,"r"+i,CompositionRule.source("r"+i,1L,1L,2L)));
        try{CompositionRunner.run(many,List.of(new CompositionRunner.Fact(1,1)),10,Duration.ofSeconds(5));throw new AssertionError("129 rules accepted");}
        catch(IllegalArgumentException expected){check(expected.getMessage().contains("Worker bounds"),"rule-count message");}
        var facts=new ArrayList<CompositionRunner.Fact>();
        for(int i=1;i<=3001;i++)facts.add(new CompositionRunner.Fact(i,1));
        try{CompositionRunner.run(List.of(CompositionRule.parse(1,"ok",CompositionRule.source("ok",1L,1L,2L))),facts,10,Duration.ofSeconds(5));throw new AssertionError("3001 facts accepted");}
        catch(IllegalArgumentException expected){check(expected.getMessage().contains("Worker bounds"),"fact-count message");}
        try{CompositionRunner.run(many.subList(0,2),List.of(new CompositionRunner.Fact(1,1)),2000,Duration.ofSeconds(5));throw new AssertionError("cap 2000 accepted");}
        catch(IllegalArgumentException expected){check(expected.getMessage().contains("Worker bounds"),"cap message");}
        try{CompositionRunner.run(many.subList(0,2),List.of(new CompositionRunner.Fact(1,1)),0,Duration.ofSeconds(5));throw new AssertionError("cap 0 accepted");}
        catch(IllegalArgumentException expected){check(expected.getMessage().contains("Worker bounds"),"zero cap message");}
        try{CompositionRunner.run(many.subList(0,2),List.of(new CompositionRunner.Fact(1,1)),10,Duration.ZERO);throw new AssertionError("zero timeout accepted");}
        catch(IllegalArgumentException expected){check(expected.getMessage().contains("Worker bounds"),"timeout message");}
        // End-to-end protocol: canonical rule lowered to multifield-slot candidate rows, variable arity.
        var mini=CompositionRule.parse(1,"m-mini",CompositionRule.source("m-mini",
            List.of(new CompositionRule.Slot(1),new CompositionRule.Literal("-"),new CompositionRule.Slot(1)),2L));
        var round=CompositionRunner.run(List.of(mini),List.of(new CompositionRunner.Fact(1,1),new CompositionRunner.Fact(2,1)),100,Duration.ofSeconds(10));
        check(round.candidates().size()==4,"expected 4 ordered slot pairs, got "+round.candidates().size());
        for(var cand:round.candidates()){
            check(cand.color()==2&&cand.production()==1&&cand.slots().size()==2,
                "bad candidate from the widened protocol: "+cand);
        }
    }

    // ------------------------------------------------------------------ serialization forms
    private static void canonicalRoundTrip(){
        var legacy=CompositionRule.parse(1,"bin",CompositionRule.source("bin",1L,2L,3L));
        check(legacy.binary()&&legacy.left()==1&&legacy.right()==2&&legacy.output()==3,"legacy binary parse");
        check(legacy.clips().equals("(defrule bin (has-color ?b0 1) (has-color ?b1 2) => (assert (candidate (slots ?b0 ?b1) (color 3) (production bin))))"),
            "legacy binary lowering changed: "+legacy.clips());
        // Escaped literals keep the canonical text single-line and tab-safe for worker rows.
        var seq=CompositionRule.source("esc",List.of(new CompositionRule.Slot(5),new CompositionRule.Literal("he\t\"llo\\x")),9);
        check(!seq.contains("\n")&&!seq.contains("\t"),"escaped literal text not row-safe: "+seq);
        var back=CompositionRule.parse(1,"esc",seq);
        check(back.elements().size()==2&&((CompositionRule.Literal)back.elements().get(1)).material().equals("he\t\"llo\\x"),
            "literal escape round-trip failed");
        check(back.encode().equals(seq),"canonical parse/encode not stable");
        var ctrl=new CompositionRule.Literal("a\u0001b"); // control char escaped as \u0001 by quote
        var ctrlText=CompositionRule.source("esc2",List.of(new CompositionRule.Slot(5),ctrl),9);
        check(!ctrlText.contains("\u0001"),"control char must be escaped in canonical text (row-safety)");
        var ctrlBack=CompositionRule.parse(1,"esc2",ctrlText);
        check(((CompositionRule.Literal)ctrlBack.elements().get(1)).material().equals("a\u0001b"),
            "\\uXXXX escape round-trip failed: "+ctrlBack);
        try{CompositionRule.parse(1,"bad","(defrule bad => (system \"dir\"))");throw new AssertionError("Unsafe rule accepted");}
        catch(IllegalArgumentException expected){}
    }

    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            var k=colors(c);
            long version=install(c,k);
            long constVersion=installConstant(c,k);
            produce(c,k,version);
            long before=Sql.number(c,"SELECT COUNT(*) FROM derivations");
            recognizeCompeting(c,version);
            recognizeRepeated(c,k,version);
            recognizeHypothesis(c,k,version);
            recognizeImpossible(c,version);
            recognizeInsufficient(c,version);
            recognizeCancelled(c,version);
            completeNested(c,k,version);
            deterministic(c,version);
            completeNone(c,version);
            constantRule(c,k,constVersion);
            check(Sql.number(c,"SELECT COUNT(*) FROM derivations")==before,
                "queries must not write derivations: "+before+" -> "+Sql.number(c,"SELECT COUNT(*) FROM derivations"));
            workerBoundsAndProtocol();
            canonicalRoundTrip();
        }
        System.out.println("PASS: Gate C mechanics over real native CLIPS");
    }
}