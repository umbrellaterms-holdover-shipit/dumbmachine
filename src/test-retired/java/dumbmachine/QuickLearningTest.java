package dumbmachine;

import dumbmachine.corpus.CorpusImporter;
import dumbmachine.improvement.*;
import dumbmachine.persistence.*;
import dumbmachine.settings.ModelSettings;
import java.nio.file.*;
import java.util.*;

public final class QuickLearningTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-quick-test-");
        try(var c=Database.memory()){
            var q=new QuickLearning(c);
            var models=new ModelSettings("fixture-key","provider/author","provider/oracle",16384,256,"medium","none");
            check(q.read().state().equals("NEW")&&q.read().sentences()==0,"Empty initial state");
            try{q.startOrResume(models,1);throw new AssertionError("Empty corpus accepted");}catch(IllegalStateException expected){}
            Path train=dir.resolve("train.txt");Files.writeString(train,"red dogs run\nblue cats sleep\n");
            new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
            long id=q.startOrResume(models,1);
            var loop=new Improvement(c);var session=loop.get(id);
            check(session.version()==1&&session.config().totalCap()==60_000,"Default profile");
            check(session.config().authorModel().equals("provider/author")&&session.config().authorTokens()==16384,"Model and token default");
            check(q.startOrResume(new ModelSettings("","provider/new","provider/new"),3)==id,"Duplicate session");
            check(loop.get(id).config().cycles()==1,"Existing session reconfigured");
            Sql.update(c,"UPDATE improvement_sessions SET state='PAUSED' WHERE id=?",id);
            check(q.startOrResume(models,10)==id,"Paused session not resumed");
            Sql.update(c,"UPDATE improvement_sessions SET state='BLOCKED' WHERE id=?",id);
            try{q.startOrResume(models,1);throw new AssertionError("Blocked session replayed");}catch(IllegalStateException expected){}
            Sql.update(c,"UPDATE improvement_sessions SET state='COMPLETE' WHERE id=?",id);
            long next=q.startOrResume(models,3);
            check(next!=id&&q.session()==next&&loop.get(next).config().totalCap()==180_000,"Next session");
            check(q.read().summary().contains("provider/author"),"Session summary missing model");
            check(q.read().sentences()==2,"Corpus count");
            Sql.update(c,"UPDATE improvement_sessions SET state='COMPLETE' WHERE id=?",next);
            long unlimited=q.startOrResume(models,0);
            check(loop.get(unlimited).config().cycles()==0&&loop.get(unlimited).config().totalCap()==-1,"Unlimited session persisted");
            check(q.read().summary().contains("unlimited")&&q.read().summary().contains("no session spend cap"),"Unlimited session display");
            Sql.update(c,"UPDATE improvement_sessions SET state='PAUSED' WHERE id=?",unlimited);
            check(q.startOrResume(models,17)==unlimited&&loop.get(unlimited).config().cycles()==0,"Unlimited resume changed bounds");
            // Simulate a blocked database from the previous build, with a terminal provider reply.
            var authors=new dumbmachine.author.AuthorStore(c);
            long run=authors.begin(1,models.authorModel(),"fixture");
            var exhausted=dumbmachine.oracle.ProviderDiagnostics.invalid("Author",
                "{\"id\":\"length-fixture\",\"choices\":[{\"finish_reason\":\"length\"}],\"usage\":{\"prompt_tokens\":50,\"completion_tokens\":16384,\"cost\":0.003}}");
            authors.fail(run,exhausted);
            Sql.update(c,"INSERT INTO improvement_cycles(session_id,ordinal,parent_version,author_run) VALUES(?,1,1,?)",unlimited,run);
            Sql.update(c,"UPDATE improvement_sessions SET state='BLOCKED' WHERE id=?",unlimited);
            check(q.read().state().equals("PAUSED"),"Terminal token exhaustion remains blocked");
            check(loop.progress(unlimited).finished()==1&&loop.progress(unlimited).accounted()==3000,"Recovery lost the failed round or cost");
            check(AuthorGame.total(c,unlimited)==-25&&!loop.recoverExhaustedAuthor(unlimited),"Penalty applied more than once");
            check(q.startOrResume(models,17)==unlimited,"Recovered session did not resume");
            Sql.update(c,"UPDATE improvement_sessions SET state='COMPLETE' WHERE id=?",unlimited);
            long successor=q.startOrResume(models,2);
            String nextFeedback=AuthorGame.feedback(c,successor,16384,0);
            check(AuthorGame.total(c,successor)==-25&&nextFeedback.contains("PENALTY:"),"Score and penalty lost at session boundary");
            check(nextFeedback.contains("No completed turns in this session.")&&!nextFeedback.contains("1 | -25 | RETAINED"),"Previous session leaked into the turn ledger");

            // Exercise the actual coordinator with no provider or native generator calls.
            var fake=new dumbmachine.oracle.FakeOracle();
            long scripted=loop.create(new Improvement.Config(1,"offline/scripted",fake.version(),2,512,0,10,0,20,0,0,10_000,42,0));
            var calls=new java.util.concurrent.atomic.AtomicInteger();
            var result=loop.run(scripted,prompt->{
                if(calls.incrementAndGet()==1)throw exhausted;
                check(prompt.contains("PENALTY:")&&prompt.contains("-25 points")&&prompt.contains("170 tokens"),"Next author did not receive score and target");
                check(prompt.contains("1 | -25 | RETAINED | 50 | 16384/512 | $0.003000 | \"token budget exhausted\""),"Next author did not receive complete turn accounting");
                return new dumbmachine.author.OpenRouterAuthor.Reply("{}",0,0,0L,null);
            },fake,()->false,p->{});
            check(result.state().equals("COMPLETE")&&result.finished()==2&&calls.get()==2,"Token exhaustion stopped the learner or replayed the attempt");
            check(result.version()==1&&result.accounted()==3000&&AuthorGame.total(c,scripted)==-25,"Failed proposal changed grammar, score, or accounting");
            String ledger=AuthorGame.feedback(c,scripted,512,result.accounted());
            check(ledger.contains("SESSION TURN LEDGER (2 completed; session score -25 points)")&&ledger.contains("2 | +0 | RETAINED"),"Ledger missing a completed turn");
            check(ledger.contains("1 | -25 | RETAINED"),"Ledger replaced earlier turns with the latest result");

            long longSession=loop.create(new Improvement.Config(1,"offline/scripted",fake.version(),0,512,0,10,0,20,0,0,-1,42,0));
            Sql.update(c,"WITH RECURSIVE turns(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM turns WHERE n<1000) INSERT INTO improvement_cycles(session_id,ordinal,parent_version,outcome,detail,game_points) SELECT ?,n,1,'RETAINED','fixture',1 FROM turns",longSession);
            String bounded=AuthorGame.feedback(c,longSession,512,0);
            check(bounded.contains("1000 completed; session score +1000 points")&&bounded.contains("earlier turns summarized")&&bounded.contains("1000 | +1 | RETAINED"),"Unlimited ledger lost totals or newest round");
            check(bounded.length()<25000,"Unlimited ledger exceeded context allocation");
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: quick learning defaults, saved session reuse and blocked-session protection");
    }
}
