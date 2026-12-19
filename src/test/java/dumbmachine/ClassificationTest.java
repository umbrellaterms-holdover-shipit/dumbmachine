package dumbmachine;

import dumbmachine.clips.CompositionRule;
import dumbmachine.clips.CompositionRunner;
import dumbmachine.fragments.Fragments;
import dumbmachine.learning.MembershipSource;
import dumbmachine.learning.PredictionCache;
import dumbmachine.persistence.*;
import dumbmachine.production.GrammarStore;
import java.time.Duration;
import java.util.*;

/** Phase 3 acceptance (offline, in-memory + real native CLIPS worker): executable CLASSIFY
 *  rules on the real CLIPS boundary. Parser rejects free-form predicates and lookup tables;
 *  the worker derives color facts from a suffix predicate plus a has-color dependency and
 *  composes with the derived color; conflicting rules yield RULE_CONFLICT with reduced
 *  confidence and alternative sufficient predicates yield RULE_ALTERNATIVE with combined
 *  confidence; a missing derivation is UNKNOWN, never nonmembership; the prediction cache is
 *  keyed by rules_hash and invalidates on rule change; observed INVALID evidence for a derived
 *  pair overrides the basis to EVIDENCE_CONFLICT; classic COMPOSE semantics are unchanged. */
public final class ClassificationTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static void close(double a,double b,double eps,String what){check(Math.abs(a-b)<=eps,what+" expected "+b+" got "+a);}

    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            var gs=new GrammarStore(c);
            long verb=gs.color("classification-verb","fixture");
            long action=gs.color("classification-action","fixture");
            long sentence=gs.color("classification-sentence","fixture");
            long conflictColor=gs.color("classification-conflict","fixture");
            long root=gs.root();
            var frags=new Fragments(c);
            long fJump=frags.literal("jumping");
            long fRun=frags.literal("run");
            long fZz=frags.literal("zzz");
            long fIngIng=frags.literal("ing-ing");

            // ---- parser rejects free-form predicates and lookup tables ----
            check(rejected(() -> CompositionRule.parse(1,"bad","(defrule bad => (system \"dir\"))")),"arbitrary CLIPS accepted");
            check(!rejected(() -> CompositionRule.parse(1,"bad",CompositionRule.classifySource("bad",new CompositionRule.Exact("x"),verb))),"sanity: valid classify was rejected");
            check(rejected(() -> CompositionRule.parse(1,"bad","bad :: fragment-id 5 => 3")),"lookup-table atom accepted");
            check(rejected(() -> CompositionRule.parse(1,"bad","bad :: call(\"x\") => 3")),"free-form function atom accepted");
            check(rejected(() -> CompositionRule.parse(1,"bad","bad :: exact \"x\" and exact \"y\" => 3")),"unparenthesized combinator accepted");
            check(rejected(() -> CompositionRule.parse(1,"bad","bad :: and(suffix \"a\") => 3")),"single-part and() accepted");
            var orRound=CompositionRule.parse(1,"words","words :: or(suffix \"a\", suffix \"b\") => 3");
            check(orRound.predicate() instanceof CompositionRule.Or oo&&oo.parts().size()==2,"or() round-trip lost parts: "+orRound.predicate());
            check(rejected(() -> CompositionRule.parse(1,"bad","bad :: and(suffix \"a\", suffix \"b\" => 3")),"unterminated combinator accepted");
            check(rejected(() -> CompositionRule.parse(1,"bad",deep(6))),"nesting depth above 4 accepted");
            check(rejected(() -> CompositionRule.parse(1,"bad",manyAtoms(17))),"more than 16 atoms accepted");
            var lenRule=CompositionRule.parse(1,"bad","bad :: len <= 3 => 3");
            check(lenRule.predicate() instanceof CompositionRule.LenAtMost l&&l.n()==3,"len <= bound misparsed: "+lenRule.predicate());
            check(rejected(() -> CompositionRule.parse(1,"bad","bad :: has-color "+verb+" => 3 and suffix \"x\"")),"trailing free text accepted");

            // ---- CLASSIFY surface round-trips and struct refs are deterministic ----
            var classifyText=CompositionRule.classifySource("suffix-verb",new CompositionRule.And(
                List.of(new CompositionRule.Suffix("ing"),new CompositionRule.LenAtMost(20))),verb);
            var classifyRule=CompositionRule.parse(11,"suffix-verb",classifyText);
            check(classifyRule.kind()==CompositionRule.Kind.CLASSIFY,"classify kind not detected");
            check(classifyRule.encode().equals(classifyText),"classify encode/parse round-trip failed: "+classifyRule.encode());
            check(classifyRule.structPredicateRefs().size()==2,"expected two structural refs");
            check(classifyRule.structPredicateRefs().get(0).id()==1&&classifyRule.structPredicateRefs().get(1).id()==2,"struct ids not deterministic");
            check(classifyRule.colors().equals(Set.of(verb)),"classify colors wrong: "+classifyRule.colors());
            check(classifyRule.slotCount()==0,"classify rule reports slots");

            // ---- worker derives a color fact from a suffix + has-color dependency and composes ----
            var verbRule=CompositionRule.parse(1,"suffix-verb",
                CompositionRule.classifySource("suffix-verb",new CompositionRule.Suffix("ing"),verb));
            var actionRule=CompositionRule.parse(2,"action-verb",
                CompositionRule.classifySource("action-verb",new CompositionRule.HasColor(verb),action));
            var sentenceRule=CompositionRule.parse(3,"exclaim",
                CompositionRule.source("exclaim",List.of(new CompositionRule.Slot(action),new CompositionRule.Literal("!")),sentence));
            var cr=CompositionRunner.classify(List.of(verbRule,actionRule,sentenceRule),List.of(),
                Map.of(fJump,"jumping"),100,Duration.ofSeconds(10));
            check(cr.derived().stream().anyMatch(d->d.handle()==fJump&&d.color()==verb&&d.basis()==CompositionRunner.Basis.RULE&&d.confidence()==0.9),
                "suffix derivation missing: "+cr.derived());
            check(cr.derived().stream().anyMatch(d->d.handle()==fJump&&d.color()==action&&d.basis()==CompositionRunner.Basis.RULE),
                "has-color dependency on derived color missing: "+cr.derived());
            check(cr.round().candidates().stream().anyMatch(cand->cand.color()==sentence&&cand.slots().equals(List.of(fJump))),
                "composition consuming the derived color missing: "+cr.round().candidates());
            check(cr.round().firings()>0&&!cr.round().capped(),"classify run did not reach a fixpoint");

            // ---- token predicate path (lazy token facts) ----
            var tokenRule=CompositionRule.parse(4,"first-token-verb",
                CompositionRule.classifySource("first-token-verb",new CompositionRule.And(List.of(
                    new CompositionRule.TokenAt(1,"jumping"),new CompositionRule.WordsAtLeast(1))),verb));
            var tr=CompositionRunner.classify(List.of(tokenRule),List.of(),Map.of(fJump,"jumping"),50,Duration.ofSeconds(10));
            check(tr.derived().stream().anyMatch(d->d.handle()==fJump&&d.color()==verb),"token-1 predicate did not derive: "+tr.derived());

            // ---- conflicting rules yield RULE_CONFLICT with reduced confidence ----
            var conflictA=CompositionRule.parse(5,"conflict-a",
                CompositionRule.classifySource("conflict-a",new CompositionRule.Suffix("ing"),verb));
            var conflictB=CompositionRule.parse(6,"conflict-b",
                CompositionRule.classifySource("conflict-b",new CompositionRule.LenAtMost(10),conflictColor));
            var cc=CompositionRunner.classify(List.of(conflictA,conflictB),List.of(),Map.of(fJump,"jumping"),50,Duration.ofSeconds(10));
            check(cc.derived().stream().allMatch(d->d.basis()==CompositionRunner.Basis.RULE_CONFLICT),
                "conflicting derivations not flagged RULE_CONFLICT: "+cc.derived());
            check(cc.derived().stream().allMatch(d->d.confidence()<0.9),"RULE_CONFLICT confidence not reduced: "+cc.derived());
            close(cc.derived().get(0).confidence(),0.45,1e-6,"RULE_CONFLICT confidence value");

            // ---- alternative sufficient predicates yield RULE_ALTERNATIVE (disjunctive) ----
            var altA=CompositionRule.parse(7,"alt-a",
                CompositionRule.classifySource("alt-a",new CompositionRule.Suffix("ing"),verb));
            var altB=CompositionRule.parse(8,"alt-b",
                CompositionRule.classifySource("alt-b",new CompositionRule.WordsAtLeast(1),verb));
            var ac=CompositionRunner.classify(List.of(altA,altB),List.of(),Map.of(fJump,"jumping"),50,Duration.ofSeconds(10));
            check(ac.derived().stream().allMatch(d->d.basis()==CompositionRunner.Basis.RULE_ALTERNATIVE),
                "alternative predicates not RULE_ALTERNATIVE: "+ac.derived());
            close(ac.derived().get(0).confidence(),1-(1-0.9)*(1-0.9),1e-6,"RULE_ALTERNATIVE combined confidence");

            // ---- classic COMPOSE semantics unchanged ----
            var binary=CompositionRule.parse(9,"bin",CompositionRule.source("bin",verb,action,sentence));
            check(binary.binary(),"legacy binary special case lost");
            var binaryRound=CompositionRunner.run(List.of(binary),
                List.of(new CompositionRunner.Fact(1,verb),new CompositionRunner.Fact(2,action)),10,Duration.ofSeconds(10));
            check(binaryRound.candidates().stream().anyMatch(cand->cand.color()==sentence&&cand.left()==1&&cand.right()==2),
                "legacy binary composition changed: "+binaryRound.candidates());
            // a COMPOSE-only run skips CLASSIFY rules entirely
            var mixedRound=CompositionRunner.run(List.of(verbRule,sentenceRule),
                List.of(new CompositionRunner.Fact(fRun,action)),10,Duration.ofSeconds(10));
            check(mixedRound.candidates().stream().anyMatch(cand->cand.color()==sentence&&cand.slots().equals(List.of(fRun))),
                "COMPOSE-only run broke on a mixed rule set");

            // ---- missing derivation is UNKNOWN, never nonmembership ----
            var pc=new PredictionCache(c);
            List<CompositionRule> setA=List.of(verbRule);
            String hashA=PredictionCache.rulesHash(setA);
            var none=pc.classify("ctx-0",root,hashA,setA,fZz,"zzz",Map.of(),Map.of(),100,Duration.ofSeconds(10));
            check(none.isEmpty(),"unmatched fragment derived a color: "+none);
            check(PredictionCache.statusOf(pc.predictions("ctx-0",root,hashA,fZz))==MembershipSource.UNKNOWN,
                "missing derivation must be UNKNOWN, not a label");
            check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_predictions WHERE context_key='ctx-0' AND fragment_id=?",fZz)==0,
                "UNKNOWN pair was stored as a prediction row");

            // ---- cache keyed by rules_hash invalidates on rule change ----
            var derivedJump=pc.classify("ctx-0",root,hashA,setA,fJump,"jumping",Map.of(),Map.of(),100,Duration.ofSeconds(10));
            check(derivedJump.stream().anyMatch(d->d.colorId()==verb&&d.basis()==CompositionRunner.Basis.RULE),
                "suffix classification did not derive: "+derivedJump);
            check(pc.predictions("ctx-0",root,hashA,fJump).stream().anyMatch(p->p.colorId()==verb),
                "prediction not cached under its rules_hash");
            List<CompositionRule> setB=List.of(verbRule,actionRule);
            String hashB=PredictionCache.rulesHash(setB);
            check(!hashA.equals(hashB),"rules hash did not change when the rule set changed");
            check(pc.predictions("ctx-0",root,hashB,fJump).isEmpty(),
                "stale predictions served under the new rules_hash");
            var derivedJumpB=pc.classify("ctx-0",root,hashB,setB,fJump,"jumping",Map.of(),Map.of(),100,Duration.ofSeconds(10));
            check(derivedJumpB.stream().anyMatch(d->d.colorId()==action),"dependency not derived under new hash");
            int purged=pc.invalidate("ctx-0",root,hashB);
            check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_predictions WHERE context_key='ctx-0' AND rules_hash=?",hashA)==0,
                "stale-hash rows not purged by invalidate (purged="+purged+")");

            // ---- observed INVALID evidence for a derived pair => EVIDENCE_CONFLICT ----
            long evidenceVersion=gs.fork(root,"classification-evidence",List.of(),List.of(),
                List.of(new GrammarStore.Membership(fIngIng,verb,GrammarStore.State.INVALID,GrammarStore.Basis.OBSERVED,0.9,"fixture")));
            String hashC=PredictionCache.rulesHash(setA);
            var conflicted=pc.classify("ctx-0",evidenceVersion,hashC,setA,fIngIng,"ing-ing",Map.of(),Map.of(),100,Duration.ofSeconds(10));
            check(conflicted.stream().anyMatch(d->d.colorId()==verb&&d.basis()==CompositionRunner.Basis.EVIDENCE_CONFLICT),
                "observed INVALID evidence did not flag EVIDENCE_CONFLICT: "+conflicted);
            check(conflicted.stream().allMatch(d->d.basis()!=CompositionRunner.Basis.EVIDENCE_CONFLICT||d.confidence()<0.9),
                "EVIDENCE_CONFLICT confidence not reduced");

            System.out.println("PASS: classify parser gates, suffix+has-color derivation and composition, RULE_CONFLICT/RULE_ALTERNATIVE, UNKNOWN status, rules_hash invalidation, EVIDENCE_CONFLICT, COMPOSE compatibility");
        }
    }
    private static boolean rejected(Runnable r){
        try{r.run();return false;}catch(IllegalArgumentException expected){return true;}
    }
    private static String deep(int depth){
        var sb=new StringBuilder("deep :: ");
        for(int i=0;i<depth;i++)sb.append("and(");
        sb.append("suffix \"a\", suffix \"b\"");
        for(int i=0;i<depth;i++)sb.append(')');
        return sb.append(" => 3").toString();
    }
    private static String manyAtoms(int n){
        var sb=new StringBuilder("many :: and(");
        for(int i=0;i<n;i++){if(i>0)sb.append(", ");sb.append("suffix \"a").append(i).append('"');}
        return sb.append(") => 3").toString();
    }
}
