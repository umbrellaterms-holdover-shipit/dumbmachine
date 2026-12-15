package dumbmachine;

import dumbmachine.persistence.*;
import dumbmachine.corpus.*;
import dumbmachine.fragments.*;
import dumbmachine.production.*;
import dumbmachine.learning.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

public final class PersistenceTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dumbmachine-wave1-");
        Path train=dir.resolve("train.txt"),test=dir.resolve("test.txt"),leak=dir.resolve("leak.txt"),db=dir.resolve("new.db");
        Files.writeString(train,"The red dog.\nThe red dog.\nA cat.\n");
        Files.writeString(test,"A secret word.\n");
        Files.writeString(leak,"First unique line.\nThe red dog.\n");
        long fragment,version,query,experiment;
        try(var c=Database.open(db)){
            var importer=new CorpusImporter(c);
            var imported=importer.importFile(train,CorpusImporter.Split.TRAIN);
            check(imported.lines()==3&&imported.newSentences()==2,"Dedup");
            check(importer.importFile(train,CorpusImporter.Split.TRAIN).alreadyImported(),"Source dedup");
            importer.importFile(test,CorpusImporter.Split.TEST);
            check(Sql.number(c,"SELECT COUNT(*) FROM tokens WHERE surface='secret'")==0,"Holdout vocabulary leak");
            try{importer.importFile(leak,CorpusImporter.Split.DEV);throw new AssertionError("Expected cross-split rejection");}
            catch(SQLException expected){check(expected.getMessage().contains("Cross-split"),"Wrong failure");}
            check(Sql.number(c,"SELECT COUNT(*) FROM sentences")==3,"Import rollback");
            check(Sql.number(c,"SELECT COUNT(*) FROM corpus_sources")==2,"Source rollback");
            var f=new Fragments(c);
            long red=f.atom(new Tokenizer.Token("red",true)),dog=f.atom(new Tokenizer.Token("dog",true));
            fragment=f.compose(List.of(red,dog));
            check(f.compose(List.of(red,dog))==fragment,"Structural dedup");
            check(f.tokens(fragment).equals(List.of("red","dog")),"Ordered composition");
            check(f.compose(List.of(dog,dog))!=fragment,"Repeated token");
            var g=new GrammarStore(c);
            long root=g.root(),green=g.color("green","fixture"),orange=g.color("orange","another property");
            version=g.fork(root,"trial",List.of(new GrammarStore.Rule("fixture","(defrule fixture =>)","test")),List.of(),
                List.of(new GrammarStore.Membership(fragment,green,GrammarStore.State.VALID,GrammarStore.Basis.OBSERVED,1,"fixture"),
                new GrammarStore.Membership(fragment,orange,GrammarStore.State.UNCERTAIN,GrammarStore.Basis.INFERRED,.5,"fixture")));
            check(g.membership(root,fragment,green).equals("UNKNOWN"),"Parent changed");
            check(g.membership(version,fragment,green).equals("VALID"),"Membership lost");
            check(g.membership(version,fragment,orange).equals("UNCERTAIN"),"Overlapping property lost");
            var e=new EvidenceStore(c);
            query=e.query(new EvidenceStore.Query("composition","red dog","","natural","fake/1"));
            check(e.judgment(query).isEmpty(),"Unknown not absent");
            var jobs=new ExperimentStore(c);
            experiment=jobs.create(version,ExperimentStore.Game.COMPOSITION,42,10);
            long candidate=jobs.propose(experiment,query,.8,10,1,"disagreement");
            long q2=e.query(new EvidenceStore.Query("composition","dog red","","natural","fake/1"));
            jobs.propose(experiment,q2,.2,1,1,"explore");
            var pool=jobs.pending(experiment,10);
            check(AcquisitionSelector.impact().select(pool,1,42).getFirst().id()==candidate,"Impact rank");
            check(AcquisitionSelector.random().select(pool,2,42).equals(AcquisitionSelector.random().select(pool,2,42)),"Seed");
            var obs=new EvidenceStore.Observation(EvidenceStore.Judgment.VALID,"VALID","test",null,0,0,null,0);
            check(e.record(query,obs)&&!e.record(query,obs),"Observation cache");
            check(jobs.pending(experiment,10).size()==1,"Cached query not excluded");
        }
        try(var c=Database.open(db)){
            check(new Fragments(c).tokens(fragment).equals(List.of("red","dog")),"Reopen fragments");
            check(new EvidenceStore(c).judgment(query).orElseThrow()==EvidenceStore.Judgment.VALID,"Reopen evidence");
            check(new ExperimentStore(c).pending(experiment,10).size()==1,"Reopen experiments");
            check(Sql.number(c,"SELECT sealed FROM grammar_versions WHERE id=?",version)==1,"Reopen version");
        }finally{
            try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}
        }
        System.out.println("PASS: corpus isolation, fragment composition, snapshots, evidence and acquisition contracts");
    }
}
