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
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: quick learning defaults, saved session reuse and blocked-session protection");
    }
}
