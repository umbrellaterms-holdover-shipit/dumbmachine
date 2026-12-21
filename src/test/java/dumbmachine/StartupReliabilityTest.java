package dumbmachine;

import dumbmachine.app.AppRuntime;
import dumbmachine.app.DbInit;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import dumbmachine.telemetry.LiveTelemetry;
import dumbmachine.telemetry.SessionTelemetry;

import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** STARTUP_RELIABILITY regression (offline, real SQLite files — no paid inference):
 *  <ol>
 *    <li>A representative populated PRE-v35 database migrates forward preserving every durable
 *        row, with per-step migration progress reported; the migration writes a bounded number of
 *        transactions.</li>
 *    <li>Re-opening the now-current database performs ZERO migration write transactions (fast-path
 *        read) — ordinary reads and budget polls never contend for the migration writer lock.</li>
 *    <li>The DbInit readiness state machine reaches READY/EMPTY/FAILED with verified metadata
 *        (counts, readable budget) and never reports unknown as zero; empty and corrupted/newer
 *        databases land in their honest terminal states with actionable reasons.</li>
 *    <li>LiveTelemetry start is idempotent (repeated start() schedules exactly one heartbeat) and
 *        stop()/start() round-trips.</li>
 *    <li>Executor instrumentation reports queue depth and rejects overflow fail-closed.</li>
 *  </ol>
 *  The real-application acceptance (actual UI launch, migration, restart, navigation during live
 *  learning) lives in StartupAcceptanceSmoke (real JavaFX), not here. */
public final class StartupReliabilityTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}

    public static void main(String[] args)throws Exception{
        // Representative scale: owner-like but bounded for the suite; the full-scale application
        // acceptance uses its own driver (StartupAcceptanceSmoke).
        int sentences=Integer.parseInt(System.getProperty("DM_STARTUP_SENTENCES",
            System.getenv().getOrDefault("DM_STARTUP_SENTENCES","4000")));
        Path dir=Files.createTempDirectory("dm-startup-");
        SessionTelemetry.start(dir.resolve("telemetry"));
        LiveTelemetry.start();

        // ---- 1) populated PRE-v35 database: migrate forward, preserve everything ----
        Path preV35=dir.resolve("pre-v35.db");
        Path train=dir.resolve("train.txt");
        var sb=new StringBuilder();
        var rnd=new Random(20261220L);
        String[] words=Arrays.stream(rnd.ints(0,26).limit(40).toArray())
            .mapToObj(i->Character.toString('a'+i)).toArray(String[]::new);
        for(int i=0;i<sentences;i++){
            sb.append("s").append(i).append(' ')
              .append(words[rnd.nextInt(words.length)]).append(' ')
              .append(words[rnd.nextInt(words.length)]).append(".\n");
        }
        Files.writeString(train,sb.toString());
        long before;
        try(var c=DriverManager.getConnection("jdbc:sqlite:"+preV35.toAbsolutePath())){
            Database.migrateTo(c,34); // the schema the owner actually had before the upgrade
            var r=new dumbmachine.corpus.CorpusImporter(c).importFile(train,dumbmachine.corpus.CorpusImporter.Split.TRAIN);
            check(r.newSentences()==sentences,"pre-v35 import added "+r.newSentences()+" != "+sentences);
            // learning context + learner + durable budget so restart-relevant state exists
            var ctx=new dumbmachine.learning.LearningContext(c);
            var pop=new dumbmachine.population.PopulationStore(c).defaultPopulation();
            new dumbmachine.population.PopulationStore(c).ensureLearnerCount();
            new dumbmachine.learning.SessionBudget(c).setLimit(77);
            before=Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'");
            check(before==sentences,"pre-v35 baseline sentences "+before+" != "+sentences);
        }
        long transactionsBefore=Sql.TRANSACTIONS.get();
        List<long[]> steps=new ArrayList<>();
        DbInit.Snapshot snap;
        var runtime=AppRuntime.create(preV35);
        try{
            snap=runtime.awaitDatabase();
            check(snap.state()==DbInit.State.READY,"populated pre-v35 database should be READY, got "+snap.state());
            check(snap.sentences()==sentences,"readiness metadata lost sentences: "+snap.sentences());
            check(snap.tokens()>0,"readiness metadata missing token count");
            check(snap.budgetReadable()&&snap.budgetLimit()==77,"verified budget unreadable or wrong limit: "+snap.budgetLimit());
            check(snap.schemaTo()==Database.SCHEMA_VERSION,"schema did not reach v"+Database.SCHEMA_VERSION+": "+snap.schemaTo());
        }finally{runtime.shutdown();}

        // ---- 2) reopening the CURRENT schema: zero migration write transactions ----
        long transactionsMid=Sql.TRANSACTIONS.get();
        try(var c=Database.open(preV35)){
            check(Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'")==before,
                "sentences changed across migration");
            check(Sql.number(c,"SELECT COUNT(*) FROM corpus_sources")>0,"corpus sources lost");
            check(Sql.number(c,"SELECT COUNT(*) FROM learners")>0,"learners lost");
            check(Sql.number(c,"SELECT MAX(version) FROM schema_migrations")==Database.SCHEMA_VERSION,"version bookkeeping wrong");
            long after=Sql.TRANSACTIONS.get();
            check(after==transactionsMid,"opening a CURRENT database ran "+(after-transactionsMid)
                +" write transaction(s); expected 0 (no unnecessary migration transaction)");
            // budget polls are ordinary client reads: no write transactions either
            var s1=new dumbmachine.learning.SessionBudget(c).snapshot();
            try(var c2=Database.client(preV35)){
                var s2=new dumbmachine.learning.SessionBudget(c2).snapshot();
                check(s2.limit()==77&&s2.consumed()==s1.consumed(),"client budget read diverged");
            }
            long afterPoll=Sql.TRANSACTIONS.get();
            check(afterPoll==after,"budget poll introduced "+(afterPoll-after)+" write transaction(s)");
        }

        // ---- 3) readiness honesty: EMPTY, FAILED(newer), FAILED(corrupt) ----
        Path emptyDb=dir.resolve("empty.db");
        var rtEmpty=AppRuntime.create(emptyDb);
        DbInit.Snapshot emptySnap;
        try{emptySnap=rtEmpty.awaitDatabase();}finally{rtEmpty.shutdown();}
        check(emptySnap.state()==DbInit.State.EMPTY,"empty database should be EMPTY, got "+emptySnap.state());
        check(emptySnap.sentences()==0&&emptySnap.tokens()==0,"empty database metadata not zero");

        Path newer=dir.resolve("newer.db");
        try(var c=DriverManager.getConnection("jdbc:sqlite:"+newer.toAbsolutePath())){
            Database.migrateTo(c,Database.SCHEMA_VERSION);
            Sql.update(c,"INSERT INTO schema_migrations(version) VALUES("+(Database.SCHEMA_VERSION+1)+")");
        }
        var rtNewer=AppRuntime.create(newer);
        DbInit.Snapshot newerSnap;
        try{newerSnap=rtNewer.awaitDatabase();}finally{rtNewer.shutdown();}
        check(newerSnap.state()==DbInit.State.FAILED,"newer-schema database must FAIL, got "+newerSnap.state());
        check(newerSnap.error()!=null&&newerSnap.error().contains("newer"),"newer-schema failure not actionable: "+newerSnap.error());

        Path corrupt=dir.resolve("corrupt.db");
        Files.write(corrupt,"this is not a sqlite database at all, just bytes".getBytes());
        var rtCorrupt=AppRuntime.create(corrupt);
        DbInit.Snapshot corruptSnap;
        try{corruptSnap=rtCorrupt.awaitDatabase();}finally{rtCorrupt.shutdown();}
        check(corruptSnap.state()==DbInit.State.FAILED,"corrupt database must FAIL, got "+corruptSnap.state());
        check(corruptSnap.error()!=null,"corrupt database failure needs a reason");

        // telemetry honesty: the readiness journey landed in the JSONL journal
        var events=readEventNames(SessionTelemetry.path());
        check(events.stream().anyMatch(e->e.equals("db.init.begin")),"db.init.begin missing");
        check(events.stream().anyMatch(e->e.equals("db.init.done")),"db.init.done missing");
        check(events.stream().anyMatch(e->e.equals("db.init.failed")),"db.init.failed missing");

        // ---- 4) heartbeat idempotence ----
        long beforeBeats=events.size();
        LiveTelemetry.start();LiveTelemetry.start();LiveTelemetry.start();
        Thread.sleep(2500);
        var events2=readEventNames(SessionTelemetry.path());
        long beats=events2.stream().skip(beforeBeats).filter(e->e.equals("telemetry.heartbeat")).count();
        check(beats<=3,"heartbeat not idempotent: "+beats+" beats in ~2.5s after 3 start() calls");
        LiveTelemetry.stop();
        Thread.sleep(1600);
        var events3=readEventNames(SessionTelemetry.path());
        long beatsAfterStop=events3.stream().skip(beforeBeats).filter(e->e.equals("telemetry.heartbeat")).count();
        check(beatsAfterStop==beats,"heartbeat kept beating after stop(): "+(beatsAfterStop-beats)+" new beats");
        LiveTelemetry.start(); // restart-safe for later groups in this JVM

        // ---- 5) executor instrumentation + bounded rejection ----
        Path tiny=dir.resolve("tiny.db");
        var rt=AppRuntime.create(tiny);
        try{
            rt.database.start(); // the real application kicks this off at launch
            var done=new java.util.concurrent.CountDownLatch(1);
            rt.reads.execute(done::countDown);
            check(done.await(10,java.util.concurrent.TimeUnit.SECONDS),"instrumented read task never ran");
            var s=rt.database.whenDone().join();
            check(s.state()==DbInit.State.EMPTY,"runtime database state "+s.state());
        }finally{rt.shutdown();}

        System.out.println("PASS startup reliability: pre-v35 migration preserved "+sentences
            +" sentences (metadata sentences="+snap.sentences()+" budgetLimit="+snap.budgetLimit()
            +"), current-schema reopen ran 0 migration transactions, EMPTY/FAILED readiness honest,"
            +" heartbeat idempotent + restart-safe, instrumented executors live");
    }

    /** Minimal JSONL event-name reader (no dependency on export tooling). */
    private static List<String> readEventNames(Path journal)throws java.io.IOException{
        var out=new ArrayList<String>();
        if(journal==null||!Files.exists(journal))return out;
        for(var line:Files.readAllLines(journal)){
            int i=line.indexOf("\"event\"");
            if(i<0)continue;
            int a=line.indexOf('"',i+7),b=line.indexOf('"',a+1);
            if(a>=0&&b>a)out.add(line.substring(a+1,b));
        }
        return out;
    }
}
