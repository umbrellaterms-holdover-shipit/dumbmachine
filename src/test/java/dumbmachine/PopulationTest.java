package dumbmachine;

import dumbmachine.corpus.CorpusImporter;
import dumbmachine.improvement.Improvement;
import dumbmachine.improvement.QuickLearning;
import dumbmachine.persistence.*;
import dumbmachine.population.PopulationStore;
import dumbmachine.settings.ModelSettings;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** Wave A: persistent population schema, learner ownership and legacy lineage adoption. */
public final class PopulationTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-population-test-");
        try{
            Path train=dir.resolve("train.txt");Files.writeString(train,"red dogs run\nblue cats sleep\n");
            var models=new ModelSettings("fixture-key","provider/author","provider/oracle",16384,256,"medium","none");
            try(var c=Database.memory()){
                var population=new PopulationStore(c);
                check(Database.SCHEMA_VERSION==25,"Schema version");
                var pop=population.defaultPopulation();
                check(pop.name().equals("Default")&&pop.state().equals("READY")&&pop.totalCapMicros()==-1,"Default population bootstrap");
                var learner=population.defaultLearner();
                check(learner.name().equals("Learner 1")&&learner.enabled()&&learner.cycleLimit()==0
                    &&learner.currentVersion()==1&&learner.seed()==42&&learner.offset()==0,"Default learner bootstrap");
                check(population.learners(pop.id()).size()==1,"Single learner default");

                // Legacy lineage adoption: an existing unowned session becomes the learner head.
                long legacy=new Improvement(c).create(new Improvement.Config(1,"offline/scripted","fake/demo-v1",
                    1,512,0,10,0,20,0,0,0,7,3));
                Sql.update(c,"INSERT INTO settings(key,value) VALUES('quick-learning-session',?)",Long.toString(legacy));
                Sql.update(c,"UPDATE improvement_sessions SET current_version=1 WHERE id=?",legacy);
                population.adoptLegacy();
                check(population.defaultLearner().currentVersion()==1,"Adopted head (session version)");
                check(population.defaultLearner().seed()==7&&population.defaultLearner().offset()==3,"Adopted seed/offset");
                population.adoptLegacy();
                check(population.defaultLearner().seed()==7,"Adoption is idempotent");
                // Ownership is not rewritten on historical rows: IDs and charges stay untouched.
                check(Objects.isNull(new Improvement(c).get(legacy).learner()),"Legacy session stays unowned/readable");
                check(new Improvement(c).progress(legacy).accounted()==0,"Legacy charges untouched");

                // Fresh-DB adoption with no lineage leaves the current head unchanged.
                Sql.update(c,"DELETE FROM settings WHERE key='population.adopted'");
                Sql.update(c,"DELETE FROM settings WHERE key='quick-learning-session'");
                population.adoptLegacy();
                check(population.defaultLearner().currentVersion()==1,"No-lineage adoption keeps head");

                // New quick-learning sessions are owned by learner 1.
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
                long owned=new QuickLearning(c).startOrResume(models,1);
                check(Objects.equals(new Improvement(c).get(owned).learner(),learner.id()),"New session owned by learner 1");
                // At most one active session per learner.
                try{
                    Sql.update(c,"INSERT INTO improvement_sessions(current_version,author_model,oracle_version,cycle_limit,author_tokens,author_reserve,active_requests,active_spend,sample_cap,benchmark_spend,oracle_reserve,total_cap,seed,corpus_offset,state,learner_id) VALUES(1,?,?,1,512,0,10,0,20,0,0,60000,9,0,'READY',?)",models.authorModel(),models.oracleModel(),learner.id());
                    throw new AssertionError("Second active session for the same learner accepted");
                }catch(SQLException expected){}
                // At most one active cycle per session.
                Sql.update(c,"INSERT INTO improvement_cycles(session_id,ordinal,parent_version) VALUES(?,1,1)",owned);
                try{
                    Sql.update(c,"INSERT INTO improvement_cycles(session_id,ordinal,parent_version) VALUES(?,2,1)",owned);
                    throw new AssertionError("Second unfinished cycle accepted");
                }catch(SQLException expected){}

                // Learner scaling: configured count materializes extra learners forking the head with distinct seeds.
                population.setLearnerCount(4);
                var grown=population.ensureLearnerCount();
                check(grown.size()==4,"Learner count materialized");
                check(grown.get(1).name().equals("Learner 2")&&grown.get(1).currentVersion()==grown.get(0).currentVersion()&&grown.get(1).seed()!=grown.get(0).seed(),"Forked learners share head, distinct seeds");
                check(population.runningSessions(pop.id())==0,"Population running guard baseline");
                Sql.update(c,"UPDATE improvement_sessions SET state='RUNNING' WHERE id=?",owned);
                check(population.runningSessions(pop.id())==1,"Population running guard counts owned sessions");
                Sql.update(c,"UPDATE improvement_sessions SET state='PAUSED' WHERE id=?",owned);
            }
            try(var c=Database.memory()){
                // Single-learner mode remains usable on a fresh database.
                check(new PopulationStore(c).defaultLearner().id()==1,"Learner 1 bootstraps on fresh databases");
            }
            adoptionOrderingRecoveryAndSampling(dir);
            staleAdoptionComparesOwningLineage(dir);
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: population schema, learner ownership, legacy adoption, ordered forks, recovery and sampling");
    }

    /** P0 regression: legacy adoption completes before additional learners fork, stale snapshots are re-read,
     *  recovery is explicit and non-destructive, and a fresh database still starts at the legitimate root. */
    private static void adoptionOrderingRecoveryAndSampling(Path dir)throws Exception{
        Path train=dir.resolve("train.txt");Files.writeString(train,"red dogs run\nblue cats sleep\n");
        var models=new dumbmachine.settings.ModelSettings("fixture-key","provider/author","provider/oracle",16384,256,"medium","none");
        Path db=dir.resolve("adopt-order.db");
        long legacyHead;
        try(var c=Database.open(db)){
            new dumbmachine.corpus.CorpusImporter(c).importFile(train,dumbmachine.corpus.CorpusImporter.Split.TRAIN);
            var grammar=new dumbmachine.production.GrammarStore(c);
            legacyHead=grammar.fork(1,"Legacy progressed head",List.of(),List.of(),List.of());
            long session=new Improvement(c).create(new Improvement.Config(legacyHead,"offline/scripted","fake/demo-v1",1,512,0,10,0,20,0,0,0,7,3));
            Sql.update(c,"UPDATE improvement_sessions SET state='COMPLETE' WHERE id=?",session);
            Sql.update(c,"INSERT INTO settings(key,value) VALUES('quick-learning-session',?)",Long.toString(session));
            var ps=new PopulationStore(c);
            // ensureLearnerCount must complete adoption FIRST so every fork uses the legacy head, not root.
            ps.setLearnerCount(4);
            var grown=ps.ensureLearnerCount();
            check(grown.size()==4,"Four learners materialized");
            for(var l:grown)check(l.currentVersion()==legacyHead,"Additional learners fork the ADOPTED head, not root: "+l.name()+" head="+l.currentVersion());
        }
        // Restart: adoption stays idempotent, and a stale learner snapshot is re-read authoritatively.
        try(var c=Database.open(db)){
            var ps=new PopulationStore(c);
            ps.adoptLegacy();
            check(ps.defaultLearner().currentVersion()==legacyHead,"Adoption idempotent across restart");
            var stale=new PopulationStore.Learner(1,1,"Learner 1",1,42,0,1,true,"READY","stale root snapshot");
            Sql.update(c,"UPDATE learners SET cycle_limit=1 WHERE id=1");
            long sid=new QuickLearning(c).startPopulationSession(stale,models);
            check(new Improvement(c).get(sid).version()==legacyHead,"Session parent reads the authoritative head, not the stale snapshot");
            long l3=ps.learners(1).get(2).id();
            ps.forkLearnerFromVersion(l3,legacyHead);
            check(ps.getLearner(l3).currentVersion()==legacyHead,"Explicit recovery reparents an idle learner");
            try{ps.forkLearnerFromVersion(1,1);throw new AssertionError("Reparent of an active learner accepted");}
            catch(IllegalStateException expected){}
            try{ps.forkLearnerFromVersion(l3,999_999);throw new AssertionError("Reparent to an unknown version accepted");}
            catch(IllegalArgumentException expected){}
        }
        // A genuinely fresh database starts at root, with no legacy contamination.
        try(var c=Database.memory()){
            var ps=new PopulationStore(c);
            ps.setLearnerCount(3);ps.ensureLearnerCount();
            check(ps.defaultLearner().currentVersion()==1,"Fresh database starts at the legitimate root");
            for(var l:ps.learners(1))check(l.currentVersion()==1,"Fresh forks share the root");
        }
    }
    /** P1 regression: population.staleAdoption must compare durable adoption provenance with the session's
     *  OWNING learner, never unrelated current heads. Different learners legitimately hold different heads. */
    private static void staleAdoptionComparesOwningLineage(Path dir)throws Exception{
        Path telemetry=dir.resolve("telemetry");dumbmachine.telemetry.SessionTelemetry.start(telemetry);
        Path db=dir.resolve("stale.db");
        try(var c=Database.open(db)){
            new dumbmachine.corpus.CorpusImporter(c).importFile(dir.resolve("train.txt"),CorpusImporter.Split.TRAIN);
            var ps=new PopulationStore(c);var grammar=new dumbmachine.production.GrammarStore(c);
            long head=grammar.fork(1,"Lineage head",List.of(),List.of(),List.of());
            long session=new Improvement(c).create(new Improvement.Config(head,"offline/scripted","fake/demo-v1",2,512,0,10,0,20,0,0,0,7,3),1L);
            Sql.update(c,"UPDATE improvement_sessions SET state='COMPLETE' WHERE id=?",session);
            Sql.update(c,"INSERT INTO settings(key,value) VALUES('quick-learning-session',?)",Long.toString(session));
            Sql.update(c,"INSERT INTO settings(key,value) VALUES('population.adopted','1')");
            ps.setHead(1,head);
            ps.setLearnerCount(4);ps.ensureLearnerCount();
            long a=grammar.fork(1,"Other head A",List.of(),List.of(),List.of());
            long b=grammar.fork(1,"Other head B",List.of(),List.of(),List.of());
            ps.setHead(2,a);ps.setHead(3,b);ps.setHead(4,a);
            // Legitimate divergence: owners, siblings and unrelated heads all differ; nothing is stale.
            ps.adoptLegacy();ps.adoptLegacy();ps.adoptLegacy();
            check(!telemetryHas("population.staleAdoption",telemetry),"Legitimately different learner heads misreported as stale adoption");
            // Genuine divergence on the owning learner is still reported, with owner provenance preserved.
            long newer=grammar.fork(1,"Newer lineage head",List.of(),List.of(),List.of());
            Sql.update(c,"UPDATE improvement_sessions SET current_version=?,state='RUNNING' WHERE id=?",newer,session);
            ps.adoptLegacy();
            check(telemetryHas("population.staleAdoption",telemetry),"Real stale divergence was not reported or lost owner provenance");
        }finally{dumbmachine.telemetry.SessionTelemetry.stop();}
    }
    private static boolean telemetryHas(String event,Path telemetry)throws Exception{
        Path snapshot=telemetry.resolve("snapshot-"+Math.abs(java.util.concurrent.ThreadLocalRandom.current().nextInt())+".jsonl");
        dumbmachine.telemetry.SessionTelemetry.snapshot(snapshot);
        return Files.readString(snapshot).contains("\""+event+"\"");
    }
}
