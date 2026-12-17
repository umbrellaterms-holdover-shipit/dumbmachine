package dumbmachine;

import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.fragments.Fragments;
import dumbmachine.oracle.OracleQueue;
import dumbmachine.persistence.*;
import dumbmachine.population.*;
import dumbmachine.production.GrammarStore;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;

/** Wave D: matched population head comparisons persist and report uncertainty/boundedness/productivity. */
public final class PopulationCompareTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-compare-test-");
        try{
            Path train=dir.resolve("train.txt");Files.writeString(train,"red dogs run\nblue cats sleep\n");
            Path db=dir.resolve("fixture.db");
            long trial;
            try(var c=Database.open(db)){
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
            trial=Sql.transaction(c,()->{
                var grammar=new GrammarStore(c);var fragments=new Fragments(c);
                long c1=grammar.colorInTransaction("compare-a","subject phrase");
                long c2=grammar.colorInTransaction("compare-b","verb phrase");
                long c3=grammar.colorInTransaction("compare-c","composed utterance");
                long red=Sql.number(c,"SELECT f.id FROM fragments f JOIN tokens t ON t.id=f.token_id WHERE t.surface='red'");
                long dogs=Sql.number(c,"SELECT f.id FROM fragments f JOIN tokens t ON t.id=f.token_id WHERE t.surface='dogs'");
                long run=Sql.number(c,"SELECT f.id FROM fragments f JOIN tokens t ON t.id=f.token_id WHERE t.surface='run'");
                long blue=Sql.number(c,"SELECT f.id FROM fragments f JOIN tokens t ON t.id=f.token_id WHERE t.surface='blue'");
                long cats=Sql.number(c,"SELECT f.id FROM fragments f JOIN tokens t ON t.id=f.token_id WHERE t.surface='cats'");
                long sleep=Sql.number(c,"SELECT f.id FROM fragments f JOIN tokens t ON t.id=f.token_id WHERE t.surface='sleep'");
                long p1=fragments.composeInTransaction(List.of(red,dogs)),p2=fragments.composeInTransaction(List.of(blue,cats));
                var memberships=List.of(
                    new GrammarStore.Membership(p1,c1,GrammarStore.State.VALID,GrammarStore.Basis.INFERRED,.5,"fixture"),
                    new GrammarStore.Membership(p2,c1,GrammarStore.State.VALID,GrammarStore.Basis.INFERRED,.5,"fixture"),
                    new GrammarStore.Membership(run,c2,GrammarStore.State.VALID,GrammarStore.Basis.INFERRED,.5,"fixture"),
                    new GrammarStore.Membership(sleep,c2,GrammarStore.State.VALID,GrammarStore.Basis.INFERRED,.5,"fixture"));
                var created=grammar.forkInTransaction(1,"Trial",List.of(new GrammarStore.Rule("combine-compare",CompositionRule.source("combine-compare",c1,c2,c3),"fixture")),List.of(),memberships);
                return created;
            });
            var ps=new PopulationStore(c);
            ps.setLearnerCount(2);ps.ensureLearnerCount();
            for(var l:ps.learners(1))ps.setHead(l.id(),trial);
            }
            var oracleCfg=new OracleQueue.Config("fake/demo-v1",0,-1,1000,"RANDOM",4);
            var config=new PopulationCompare.Config(42,64,4,2,24,1000,200,24,45,oracleCfg);
            long comparison;
            try(var c=Database.open(db)){comparison=new PopulationCompare(c).prepare(1,config);}
            try(var c=Database.open(db)){
                var result=new PopulationCompare(c).read(comparison);
                check(result.profile().contains("sample=24")&&result.profile().equals(result.profile()),"Matched profile persisted");
                check(result.heads().size()==2,"Every enabled learner head is measured");
                for(var head:result.heads()){
                    check(head.version()==trial,"Comparison uses the learner's own head, not a global latest");
                    check(head.eligible()>0,"Trial grammar produces eligible composed surfaces");
                    check(head.sampled()>0&&head.sampled()<=24,"Fixed sample within the matched sample cap");
                    check(head.valid()+head.invalid()+head.uncertain()+head.unknown()==head.sampled(),"Judgment accounting consistent");
                    check(head.fullyBinary()==false,"Unjudged samples are reported, not fabricated");
                }
                check(new PopulationCompare(c).recent(3).stream().anyMatch(r->r.id()==comparison),"Recent comparisons list persists");
            }
            // No global winner: comparison exposes measurements only; heads remain distinct.
            HashSet<Long> distinctHeads=new HashSet<>();
            try(var c=Database.open(db)){for(var h:new PopulationCompare(c).read(comparison).heads())distinctHeads.add(h.learner());}
            check(distinctHeads.size()==2,"Diversity retained across compared learners");
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: matched population comparisons, uncertainty reporting and head diversity");
    }
}
