package dumbmachine;

import dumbmachine.api.ContractService;
import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.Tokenizer;
import dumbmachine.fragments.Fragments;
import dumbmachine.generation.DemoGrammar;
import dumbmachine.generation.Generator;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import dumbmachine.population.PopulationStore;
import dumbmachine.production.GrammarStore;
import java.nio.file.*;
import java.sql.*;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/** Gate A — the ONE fragment/color/rule machine over real CLIPS (CompositionRunner/CompositionWorker).
 *  The retired typed engine is gone; there is no kind field, no typed worker, no renderer, no
 *  output-count fitness. Covers: old-database fixture opens with unchanged learner ownership and
 *  version hash identities; the English reference fixture still produces its combinations;
 *  overlapping color membership; recursive intermediates and their reuse; output by learned color;
 *  repeated same fragment twice in distinct positions (output and derivation); exact round-trip
 *  derivation reconstruction; deterministic repeat with no duplicate derivations; journal replay
 *  of the unified execute. */
public final class UnifiedEngineTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static Tokenizer.Token token(String s){return new Tokenizer.Token(s,true);}

    private static GrammarStore.Membership member(long fragment,long color){
        return new GrammarStore.Membership(fragment,color,GrammarStore.State.VALID,GrammarStore.Basis.OBSERVED,1,"hand-authored unified fixture");
    }
    private static GrammarStore.Rule rule(String name,long left,long right,long output){
        return new GrammarStore.Rule(name,CompositionRule.source(name,left,right,output),"fixture");
    }
    private record Colors(long adjective,long warm,long noun,long verb,long phrase,long sentence,
                          long warmPhrase,long warmSentence,long noun2,long duo,long rec){}
    private static Colors colors(Connection c)throws SQLException{
        var g=new GrammarStore(c);
        return new Colors(
            g.color("u-adjective","fixture color"),
            g.color("u-warm","second overlapping color"),
            g.color("u-noun","fixture noun"),
            g.color("u-verb","fixture verb"),
            g.color("u-phrase","fixture phrase"),
            g.color("u-sentence","fixture sentence"),
            g.color("u-warm-phrase","warm device phrase"),
            g.color("u-warm-sentence","warm device sentence"),
            g.color("u-noun-2","repeated-slot noun"),
            g.color("u-duo","repeated-slot output"),
            g.color("u-rec","recursive color"));
    }
    /** Overlapping memberships (red,blue in adjective AND warm) plus a second disjoint rule device. */
    private static long unify(Connection c,Colors k)throws SQLException{
        var g=new GrammarStore(c);var f=new Fragments(c);
        var m=new ArrayList<GrammarStore.Membership>();
        for(String s:List.of("red","blue")){
            long leaf=f.atom(token(s));
            m.add(member(leaf,k.adjective()));m.add(member(leaf,k.warm()));
        }
        for(String s:List.of("dogs","cats","birds"))m.add(member(f.atom(token(s)),k.noun()));
        for(String s:List.of("run","sleep"))m.add(member(f.atom(token(s)),k.verb()));
        var rules=List.of(
            rule("u-phrase",k.adjective(),k.noun(),k.phrase()),
            rule("u-sentence",k.phrase(),k.verb(),k.sentence()),
            rule("u-warm-phrase",k.warm(),k.noun(),k.warmPhrase()),
            rule("u-warm-sentence",k.warmPhrase(),k.verb(),k.warmSentence()));
        return g.fork(g.root(),"Unified invariant fixture",rules,List.of(),m);
    }
    private static long repeat(Connection c,Colors k)throws SQLException{
        var g=new GrammarStore(c);var f=new Fragments(c);
        var m=new ArrayList<GrammarStore.Membership>();
        for(String s:List.of("dogs","cats","birds"))m.add(member(f.atom(token(s)),k.noun2()));
        return g.fork(g.root(),"Repeated-slot fixture",List.of(rule("u-duo",k.noun2(),k.noun2(),k.duo())),List.of(),m);
    }
    private static long recursion(Connection c,Colors k)throws SQLException{
        var g=new GrammarStore(c);var f=new Fragments(c);
        long a=f.atom(token("a"));
        return g.fork(g.root(),"Recursive composition fixture",
            List.of(rule("u-rec",k.rec(),k.rec(),k.rec())),List.of(),List.of(member(a,k.rec())));
    }

    /** Older database fixture: demo grammar + learner head + contract execute; then reopen and verify
     *  nothing moved: version hash identical, learner ownership identical, journal replay stored. */
    private static void legacyIdentityAndReplay()throws Exception{
        Path dir=Files.createTempDirectory("dm-unified-");
        try{
            Path db=dir.resolve("fixture.db");
            String hash1;long version;List<ContractService.OutputRef> replay;
            try(var c=Database.open(db)){
                var demo=DemoGrammar.install(c);
                version=demo.version();
                var service=new ContractService(c);
                hash1=service.systemHash(version); // sealed content identity baseline
                new PopulationStore(c).ensureLearnerCount();
                new PopulationStore(c).setHead(1,version);
                var request=new ContractService.GenerationRequest("op-gateA-1","production/1.0",service.systemRef(version),List.of(),
                    List.of(Map.of("port","output","schemaRef","dumbmachine/token-surface")),
                    Map.of("required",List.of("red")),List.of(),42L,30000,1000,100,4,64,Map.of());
                var result=service.execute(request);
                check("COMPLETE".equals(result.status())||"PARTIAL_BOUNDED".equals(result.status()),"unified execute status "+result.status());
                check(!result.outputs().isEmpty(),"no outputs on the required-red fixture");
                replay=result.outputs();
                long before=Sql.number(c,"SELECT COUNT(*) FROM derivations");
                var again=service.execute(request); // journal replay: stored result, no re-dispatch
                check(again.outputs().equals(replay),"journal replay returned different outputs");
                var second=new Generator(c).generate(new Generator.Request(version,42,64,4,2,3,500,100,0,List.of("red"),Map.of(),Duration.ofSeconds(30)));
                check(!second.outputs().isEmpty()&&second.outputs().stream().map(Generator.Output::surface).distinct().count()==second.outputs().size(),
                    "repeat generation not deterministic or duplicated surfaces: "+second.outputs().stream().map(Generator.Output::surface).toList());
                long after=Sql.number(c,"SELECT COUNT(*) FROM derivations");
                check(before==after,"repeat generation persisted duplicate derivations: "+before+" -> "+after);
                check(Sql.number(c,"SELECT current_version FROM learners WHERE id=1")==version,"learner head changed during the run");
            }
            try(var c2=Database.open(db)){
                var service2=new ContractService(c2);
                check(service2.systemHash(version).equals(hash1),"version content hash changed across reopen");
                check(Sql.number(c2,"SELECT current_version FROM learners WHERE id=1")==version,"learner ownership changed across reopen");
                check(DemoGrammar.install(c2).version()==version,"demo grammar identity changed across reopen");
            }
        }finally{
            try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}
        }
    }

    private static void overlappingAndLearnedColor(Connection c,Colors k)throws Exception{
        long version=unify(c,k);
        var g=new Generator(c);
        var sentences=g.generate(new Generator.Request(version,42,64,3,3,3,500,100,k.sentence(),List.of(),Map.of(),Duration.ofSeconds(30)));
        check(sentences.outputs().size()==12,"expected 12 learned-color sentence outputs, got "+sentences.outputs().size()
            +": "+sentences.outputs().stream().map(Generator.Output::surface).toList());
        check(sentences.outputs().stream().allMatch(o->o.derivation()!=null&&o.tokens().size()==3),"derivation or length filter broken");
        var surfaces=sentences.outputs().stream().map(Generator.Output::surface).collect(Collectors.toSet());
        check(surfaces.contains("red dogs run")&&surfaces.contains("blue cats sleep"),"reference combinations missing");
        // The same 'red' leaf is a member of two colors; it must fire through its second color.
        var warm=g.generate(new Generator.Request(version,42,64,3,3,3,500,100,k.warmSentence(),List.of(),Map.of(),Duration.ofSeconds(30)));
        check(warm.outputs().stream().anyMatch(o->o.surface().equals("red dogs run")),
            "overlapping membership not honored: 'red' must be usable via the warm color too");
        // Exact round-trip derivation: the stored derivation reconstructs the output byte-for-byte.
        var fragments=new Fragments(c);
        for(var out:sentences.outputs()){
            var leaves=new ArrayList<String>();
            collectLeaves(c,out.derivation(),leaves);
            check(String.join(" ",leaves).equals(out.surface()),"round-trip mismatch for "+out.surface()+" -> "+leaves);
            check(fragments.tokens(out.fragment()).equals(out.tokens()),"fragment tokens differ from output tokens");
        }
        // No input-kind field anywhere: the validated production form is kind-free by construction.
        check(!CompositionRule.source("u-no-kind",k.noun(),k.verb(),k.sentence()).contains("(item "),
            "typed item-kind patterns must not appear in the unified rule form");
    }

    private static void repetitionInDistinctPositions(Connection c,Colors k)throws Exception{
        long version=repeat(c,k);
        var g=new Generator(c);
        var result=g.generate(new Generator.Request(version,42,64,2,2,2,500,100,k.duo(),
            List.of("dogs","dogs"),Map.of(1,"dogs",2,"dogs"),Duration.ofSeconds(30)));
        check(result.outputs().size()==1,"expected exactly the repeated-dogs output, got "
            +result.outputs().stream().map(Generator.Output::surface).toList());
        var out=result.outputs().get(0);
        check(out.surface().equals("dogs dogs"),"repeated fragment surface: "+out.surface());
        check(out.derivation()!=null,"repetition derivation missing");
        long first=0,second=0;
        try(var p=Sql.prepare(c,"SELECT child_fragment_id,child_derivation_id FROM derivation_children WHERE derivation_id=? ORDER BY position",out.derivation());var r=p.executeQuery()){
            check(r.next(),"no first derivation child");first=r.getLong(1);
            check(r.next(),"no second derivation child");second=r.getLong(1);
        }
        check(first==second,"the same fragment must fill both distinct positions: "+first+" vs "+second);
        var leaves=new ArrayList<String>();
        collectLeaves(c,out.derivation(),leaves);
        check(leaves.equals(List.of("dogs","dogs")),"round-trip repetition leaves "+leaves);
    }

    private static void recursionAndReuse(Connection c,Colors k)throws Exception{
        long version=recursion(c,k);
        var g=new Generator(c);
        var result=g.generate(new Generator.Request(version,42,16,4,2,4,500,100,k.rec(),List.of(),Map.of(),Duration.ofSeconds(30)));
        var surfaces=result.outputs().stream().map(Generator.Output::surface).collect(Collectors.toSet());
        check(surfaces.containsAll(Set.of("a a","a a a","a a a a")),"recursive outputs missing: "+surfaces);
        check(result.intermediateFragments()>0,"no recursive intermediates recorded");
        check(result.reusedIntermediates()>0,"recursive intermediate not reused as an input: "+result.reusedIntermediates());
        boolean nested=false;
        for(var out:result.outputs())if(derivationDepth(c,out.derivation())>=2){nested=true;break;}
        check(nested,"no nested (recursive) derivation observed");
    }

    // ---- derivation helpers ----
    private static void collectLeaves(Connection c,long derivation,List<String> out)throws SQLException{
        var children=new ArrayList<long[]>();
        try(var p=Sql.prepare(c,"SELECT child_fragment_id,child_derivation_id FROM derivation_children WHERE derivation_id=? ORDER BY position",derivation);var r=p.executeQuery()){
            while(r.next()){
                long frag=r.getLong(1);
                long childDer=r.getObject(2)==null?-1:r.getLong(2);
                children.add(new long[]{frag,childDer});
            }
        }
        for(var ch:children){
            if(ch[1]<0)out.add(Sql.string(c,"SELECT surface FROM fragments WHERE id=?",ch[0]));
            else collectLeaves(c,ch[1],out);
        }
    }
    private static int derivationDepth(Connection c,long derivation)throws SQLException{
        int max=0;
        try(var p=Sql.prepare(c,"SELECT child_derivation_id FROM derivation_children WHERE derivation_id=?",derivation);var r=p.executeQuery()){
            while(r.next()){
                Long child=r.getObject(1)==null?null:r.getLong(1);
                max=Math.max(max,child==null?0:derivationDepth(c,child));
            }
        }
        return 1+max;
    }

    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            var k=colors(c);
            overlappingAndLearnedColor(c,k);
            repetitionInDistinctPositions(c,k);
            recursionAndReuse(c,k);
        }
        legacyIdentityAndReplay();
        System.out.println("PASS: unified Gate A invariants over real native CLIPS");
    }
}