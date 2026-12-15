package dumbmachine;

import dumbmachine.author.OpenRouterAuthor;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.improvement.Improvement;
import dumbmachine.oracle.FakeOracle;
import dumbmachine.persistence.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class ImprovementTest {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-improvement-test-");
        try{
            Path train=dir.resolve("train.txt"),db=dir.resolve("fixture.db");
            Files.writeString(train,"red dogs run\nblue cats sleep\n");
            long id;
            var fake=new FakeOracle();var calls=new AtomicInteger();
            try(var c=Database.open(db)){
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
                var loop=new Improvement(c);
                id=loop.create(new Improvement.Config(1,"offline/scripted",fake.version(),1,512,0,10,0,20,0,0,0,42,0));
                long a=Sql.number(c,"SELECT id FROM sentences WHERE surface='red dogs run'"),b=Sql.number(c,"SELECT id FROM sentences WHERE surface='blue cats sleep'");
                String proposal="""
                    {"explanation":"Reusable phrase and verb","colors":[{"alias":"p","name":"test phrase","description":"subject"},{"alias":"v","name":"test verb","description":"predicate"},{"alias":"s","name":"test sentence","description":"utterance"}],
                    "spans":[{"alias":"p1","sentence":%d,"start":1,"length":2},{"alias":"v1","sentence":%d,"start":3,"length":1},{"alias":"p2","sentence":%d,"start":1,"length":2},{"alias":"v2","sentence":%d,"start":3,"length":1}],
                    "memberships":[{"fragment":"p1","color":"p"},{"fragment":"p2","color":"p"},{"fragment":"v1","color":"v"},{"fragment":"v2","color":"v"}],
                    "rules":[{"name":"combine-test","clips":"(defrule combine-test (has-color ?a @p) (has-color ?b @v) => (assert (candidate (left ?a) (right ?b) (color @s) (production combine-test))))"}],"remove":[]}
                    """.formatted(a,a,b,b);
                Improvement.Author author=prompt->{calls.incrementAndGet();return new OpenRouterAuthor.Reply(proposal,0,0,0L,null);};
                check(loop.run(id,author,fake,()->true,p->{}).state().equals("PAUSED")&&calls.get()==0,"Pause before dispatch");
                var result=loop.run(id,author,fake,()->false,p->{});
                check(result.state().equals("COMPLETE")&&result.finished()==1&&result.version()>1,"Scripted grammar not promoted: "+result);
                check(calls.get()==1,"Unexpected author calls");
                check(loop.cycles(id).get(0).outcome().equals("PROMOTED"),"Missing promotion record");
                check(result.accounted()==0,"Synthetic cost");
                check(Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=1")==0,"Parent mutated");
            }
            try(var c=Database.open(db)){
                var loop=new Improvement(c);
                check(loop.progress(id).state().equals("COMPLETE")&&loop.cycles(id).size()==1,"Session not durable");
                try{loop.run(id,p->{throw new AssertionError("Replayed completed session");},fake,()->false,x->{});throw new AssertionError("Completed session resumed");}
                catch(IllegalStateException expected){}
            }
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: scripted native improvement, pause/resume, promotion and persistence");
    }
}
