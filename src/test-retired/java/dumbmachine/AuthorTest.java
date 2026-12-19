package dumbmachine;

import dumbmachine.author.*;
import dumbmachine.corpus.*;
import dumbmachine.oracle.*;
import dumbmachine.persistence.*;
import java.nio.file.*;
import java.sql.Connection;
import java.util.*;

public final class AuthorTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-author-test-");
        try(var c=Database.memory()){
            Path text=dir.resolve("train.txt"),held=dir.resolve("hold.txt");
            Files.writeString(text,"red dogs run\nblue cats sleep\n");Files.writeString(held,"Secret holdout.\n");
            var importer=new CorpusImporter(c);importer.importFile(text,CorpusImporter.Split.TRAIN);importer.importFile(held,CorpusImporter.Split.TEST);
            new dumbmachine.production.GrammarStore(c).color("unrelated-demo-color","Not part of the parent grammar");
            String context=AuthorContext.build(c,1,0);
            check(context.contains("red")&&!context.contains("Secret")&&!context.contains("unrelated-demo-color"),"Context isolation");
            check(context.contains("1=\"red\"")&&AuthorContext.SYSTEM.contains("STOPPING CONDITION"),"Token coordinates and experimental termination");
            long sentence=Sql.number(c,"SELECT id FROM sentences WHERE surface='red dogs run'");
            String raw="""
                {"explanation":"Test reusable spans","colors":[{"alias":"phrase","name":"fixture phrase","description":"adjective plus noun"},{"alias":"verb","name":"fixture verb","description":"predicate"},{"alias":"sentence","name":"fixture sentence","description":"complete utterance"}],
                "spans":[{"alias":"pair","sentence":%d,"start":1,"length":2},{"alias":"action","sentence":%d,"start":3,"length":1}],
                "memberships":[{"fragment":"pair","color":"phrase"},{"fragment":"action","color":"verb"}],
                "rules":[{"name":"join","clips":"(defrule join (has-color ?a @phrase) (has-color ?b @verb) => (assert (candidate (left ?a) (right ?b) (color @sentence) (production join))))"}],"remove":[]}
                """.formatted(sentence,sentence);
            var s=new AuthorStore(c);long run=s.begin(1,"offline",context);
            s.complete(run,raw,0,0,0L,null);
            long trial=s.stage(run);
            check(trial>1&&s.get(run).state().equals("STAGED"),"Staging");
            check(Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=1")==0,"Parent mutated");
            check(Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=? AND basis='INFERRED'",trial)==2,"Conjectures not recorded");
            check(Sql.number(c,"SELECT COUNT(*) FROM fragments WHERE surface='red dogs'")==1,"Span not extracted");
            long fragment=Sql.number(c,"SELECT id FROM fragments WHERE surface='red dogs'");
            long color=Sql.number(c,"SELECT id FROM colors WHERE name='fixture phrase'");
            String retractOnly="""
                {"explanation":"Correct a mistaken association","colors":[],"spans":[],"memberships":[],"rules":[],"remove":[],"retract":[{"fragment":%d,"color":%d}]}
                """.formatted(fragment,color);
            String numericReferences="""
                {"explanation":"Replay the captured numeric ID format","colors":[],"spans":[],"memberships":[{"fragment":"new_span","color":8}],"rules":[],"remove":[],"retract":[{"fragment":1209,"color":8}]}
                """;
            var numeric=Proposal.parse(numericReferences);
            check(numeric.memberships().get(0).color().equals("8")&&numeric.retract().equals(List.of(new Proposal.Retraction(1209,8))),"Numeric membership IDs from model response were rejected");
            long correction=s.begin(trial,"offline",AuthorContext.build(c,trial,0));s.complete(correction,retractOnly,0,0,0L,null);
            long corrected=s.stage(correction);
            check(Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=? AND fragment_id=? AND color_id=?",trial,fragment,color)==1,"Retraction mutated parent");
            check(Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=? AND fragment_id=? AND color_id=?",corrected,fragment,color)==0,"Retraction did not remove association");
            check(Sql.number(c,"SELECT COUNT(*) FROM version_productions WHERE version_id=?",corrected)==1,"Retraction lost inherited rule");
            check(Sql.number(c,"SELECT COUNT(*) FROM fragments WHERE id=?",fragment)==1,"Retraction deleted fragment");
            String trialContext=AuthorContext.build(c,trial,0);
            check(trialContext.contains("fixture sentence")&&!trialContext.contains("unrelated-demo-color"),"Rule output colors retained; unrelated colors excluded");
            var runner=new TrialRunner(c);var fake=new FakeOracle();
            var comparison=runner.register(run,new OracleQueue.Config(fake.version(),0,0,0,"RANDOM",1),42,Set.of("red dogs run"),Set.of("red dogs run","blue cats sleep"),false,false);
            check(comparison.shared()==1&&comparison.newOutputs()==1,"Comparison incorrect");
            new OracleQueue(c).run(comparison.experiment(),fake,()->false,p->{});
            check(runner.report(run).contains("Trial only: VALID 1"),"Evidence not linked");
            long session=new dumbmachine.improvement.Improvement(c).create(new dumbmachine.improvement.Improvement.Config(1,"offline/scripted",fake.version(),1,4096,0,10,0,20,0,0,0,42,0));
            Sql.update(c,"INSERT INTO improvement_cycles(session_id,ordinal,parent_version,author_run,active_experiment,outcome,detail) VALUES(?,1,1,?,?,'RETAINED','fixture empirical rejection')",session,run,comparison.experiment());
            String feedback=AuthorContext.build(c,1,0);
            check(feedback.contains("fixture empirical rejection")&&feedback.contains("Test reusable spans"),"Failed theory not carried forward");
            check(!feedback.contains("unrelated-demo-color")&&!feedback.contains("Secret holdout"),"Feedback context isolation");
            String unsafe=raw.replace("(assert (candidate (left ?a) (right ?b) (color @sentence) (production join)))","(system \"dir\")");
            long bad=s.begin(1,"offline",context);s.complete(bad,unsafe,0,0,0L,null);
            long before=Sql.number(c,"SELECT COUNT(*) FROM grammar_versions");
            try{s.stage(bad);throw new AssertionError("Unsafe rule accepted");}catch(IllegalArgumentException expected){}
            check(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions")==before,"Invalid proposal not rolled back");
            s.reject(bad);check(s.get(bad).state().equals("REJECTED"),"Reject");
            independentSampling(dir,c);
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: author context, offline proposal, fragment extraction, staged rules, evidence comparison, rejection and seed-aware sampling");
    }
    /** P1: seed-aware independent TRAIN sampling — deterministic, divisible, progressing, isolated from TEST. */
    private static void independentSampling(Path dir,Connection c)throws Exception{
        Path big=dir.resolve("big.txt");
        var lines=new StringBuilder();
        for(int i=0;i<250;i++)lines.append("The quick brown fox sample number ").append(i).append(" jumps over the lazy dog.\n");
        Files.writeString(big,lines.toString());
        new CorpusImporter(c).importFile(big,CorpusImporter.Split.TRAIN);
        Path held=dir.resolve("big-hold.txt");Files.writeString(held,"Secret holdout phrase.\n");
        new CorpusImporter(c).importFile(held,CorpusImporter.Split.TEST);
        var sA=AuthorContext.sample(c,0,42);
        var sAagain=AuthorContext.sample(c,0,42);
        var sB=AuthorContext.sample(c,0,43);
        check(sA.size()==32&&sA.equals(sAagain),"Same seed/offset reproduces the exact selection");
        int overlap=new HashSet<>(sA).stream().mapToInt(id->sB.contains(id)?1:0).sum();
        check(overlap<sA.size()/2,"Distinct seeds select materially different TRAIN sets (shared "+overlap+"/"+sA.size()+")");
        var sLater=AuthorContext.sample(c,32,42);
        check(!new HashSet<>(sA).containsAll(sLater)||!new HashSet<>(sLater).containsAll(sA),"Later cycles advance to new data");
        String context=AuthorContext.build(c,1,0);
        check(!context.contains("Secret holdout"),"No non-TRAIN sample enters author context");
        // Tiny and empty corpora stay defined: a one-sentence TRAIN corpus yields a bounded non-empty sample.
        try(var tc=Database.memory()){
            Path tinyFile=dir.resolve("tiny.txt");Files.writeString(tinyFile,"red dogs run\n");
            new CorpusImporter(tc).importFile(tinyFile,CorpusImporter.Split.TRAIN);
            var tinySample=AuthorContext.sample(tc,0,7);
            check(tinySample.size()==1&&tinySample.get(0)>0,"Tiny corpus returns the single sentence");
            check(AuthorContext.sample(tc,0,7).equals(tinySample),"Tiny corpus sample is reproducible");
        }
    }
}
