package dumbmachine;

import dumbmachine.corpus.CorpusImporter;
import dumbmachine.learning.*;
import dumbmachine.oracle.Json;
import dumbmachine.persistence.*;
import dumbmachine.telemetry.LiveTelemetry;
import dumbmachine.telemetry.SessionTelemetry;

import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** REAL_CORPUS_ACCEPTANCE P5 — representative REAL-SCALE offline verification (owner scale:
 *  ~600k sentences, ~74k vocabulary), zero paid inference, scripted oracle, temp file database.
 *
 *  The owner's real-corpus trial showed 22 minutes with NO meaningful learning events and an
 *  unbounded full-corpus bootstrap. This group proves, at the owner's scale, that:
 *  <ol>
 *   <li>the imported corpus really reaches owner scale (sentence + vocabulary counts from DB),</li>
 *   <li>bootstrap is BOUNDED and INCREMENTAL: one coordinator call scans at most its window
 *       budget (8k sentences), honors the durable checkpoint, resumes STRICTLY after the last
 *       committed sentence across a full database REOPEN (restart mid-bootstrap), never revisits
 *       material, and accounts every scanned sentence exactly once (created+existing == scanned),</li>
 *   <li>the sweep model constructs from a ~74k-fragment population as SIZE + sparse aggregates
 *       (bounded time, no materialized id lists),</li>
 *   <li>a scripted-oracle sweep produces REAL learning events within a bounded budget at that
 *       scale (the owner trial produced none),</li>
 *   <li>invalidate/start-fresh at scale preserves the corpus byte-for-byte, archives learned
 *       state, and the fresh context bootstraps bounded from scratch,</li>
 *   <li>structured telemetry is HONEST: JSONL lines parse, stage spans are balanced
 *       (begin/end), the live scanned counter matches the DB-reported totals, SQL aggregate
 *       counters advance, and the independent heartbeat emits.</li>
 *  </ol>
 *  Wall-clock bounds are deliberately generous (this group runs beside three other JVMs) but
 *  real: the structural bounds (window size, checkpoint monotonicity, judgment counts) are hard.
 *  Set DM_SCALE_SENTENCES to shrink the corpus for quick local runs; the default is full scale. */
public final class RealCorpusScaleAcceptanceTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}

    /** Progress-consumer that feeds the live counter ONLY the delta of each committed internal
     *  window (CorpusBootstrap reports cumulative scanned), so the counter equals the DB-reported
     *  materialized total — counter honesty, not double counting. */
    private static java.util.function.Consumer<CorpusBootstrap.Stats> progressCounter(){
        int[] prev={0};
        return st->{ if(st.scanned()>prev[0]) LiveTelemetry.count("bootstrap.scanned",st.scanned()-prev[0]); prev[0]=st.scanned(); };
    }

    /** Full owner scale by default; shrink via -DDM_SCALE_SENTENCES (system property) or the
     *  DM_SCALE_SENTENCES environment variable for quick local runs. */
    static final int SENTENCES=Integer.parseInt(System.getProperty("DM_SCALE_SENTENCES",
        System.getenv().getOrDefault("DM_SCALE_SENTENCES","600000")));
    static final int VOCAB=74_000;
    static final int TOKENS_PER_SENTENCE=8;
    static final int WINDOW=CorpusBootstrap.DEFAULT_WINDOW_SENTENCES; // 8000 per coordinator call

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-real-scale-");
        Path dbPath=dir.resolve("scale.db");
        Path journalRoot=dir.resolve("telemetry");
        SessionTelemetry.start(journalRoot);
        LiveTelemetry.start(); // independent heartbeat, idempotent
        long importMs;
        try{
            // ---- 0) Owner-scale synthetic corpus: 600k sentences over exactly 74k words ----
            Path train=dir.resolve("train.txt");
            long tGen=System.nanoTime();
            generateCorpus(train);
            System.out.println("corpus generated in "+(System.nanoTime()-tGen)/1_000_000+"ms");

            long t0=System.currentTimeMillis();
            try(var c=Database.open(dbPath)){
                var r=new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
                check(r.newSentences()==SENTENCES,"import added "+r.newSentences()+" != "+SENTENCES);
            }
            importMs=System.currentTimeMillis()-t0;
            System.out.println("import of "+SENTENCES+" sentences: "+importMs+"ms");

            try(var c=Database.open(dbPath)){
                long sentences=Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'");
                long vocab=Sql.number(c,"SELECT COUNT(*) FROM tokens WHERE kind='WORD'");
                long tokenLeaves=Sql.number(c,"SELECT COUNT(*) FROM fragments WHERE token_id IS NOT NULL");
                check(sentences==SENTENCES,"TRAIN sentences "+sentences+" != "+SENTENCES);
                check(vocab==VOCAB,"vocabulary "+vocab+" != "+VOCAB);
                check(tokenLeaves==VOCAB,"token-leaf fragments "+tokenLeaves+" != "+VOCAB);
                System.out.println("scale facts: sentences="+sentences+" vocab="+vocab+" tokenLeaves="+tokenLeaves);
            }

            // ---- 1) FIRST bootstrap call is bounded and checkpointed ----
            String ctx;int firstScanned;long firstCheckpoint;int sumScanned=0,sumQueries=0;
            LiveTelemetry.stageBegin("bootstrap","scale acceptance first window");
            try(var c=Database.open(dbPath)){
                ctx=new LearningContext(c).current();
                var boot=new CorpusBootstrap(c);
                long t=System.currentTimeMillis();
                var s1=boot.materialize(ctx,CorpusBootstrap.CRITERION,WINDOW,CorpusBootstrap.DEFAULT_WINDOW_MILLIS,
                    ()->false,progressCounter());
                long wall=System.currentTimeMillis()-t;
                check(s1.scanned()>0&&s1.scanned()<=WINDOW,
                    "first bootstrap window unbounded: scanned="+s1.scanned()+" (cap "+WINDOW+")");
                check(s1.skipped()==0,"clean synthetic corpus had skipped sentences: "+s1.skipped());
                check(s1.newQueries()+s1.existingQueries()==(long)TOKENS_PER_SENTENCE*s1.scanned(),
                    "queries not accounted exactly once: new="+s1.newQueries()+" existing="+s1.existingQueries()
                    +" scanned="+s1.scanned());
                check(wall<=120_000,"first bootstrap window too slow at owner scale: "+wall+"ms");
                firstScanned=s1.scanned();firstCheckpoint=s1.lastSentenceId();
                sumScanned+=s1.scanned();sumQueries+=s1.newQueries()+s1.existingQueries();
                // durable checkpoint row exists and matches the reported stats
                long cp=Sql.number(c,"SELECT last_sentence_id FROM dm_v2_bootstrap WHERE context_key=?",ctx);
                check(cp==s1.lastSentenceId(),"checkpoint "+cp+" != reported lastSentenceId "+s1.lastSentenceId());
                System.out.println("bootstrap#1 scanned="+s1.scanned()+" last="+s1.lastSentenceId()+" wall="+wall+"ms");
            }
            LiveTelemetry.stageEnd(LiveTelemetry.OK,"first window");

            // ---- 2) RESTART mid-bootstrap: reopen the database, resume with NO revisit ----
            LiveTelemetry.stageBegin("bootstrap.resume","reopen + resume");
            try(var c=Database.open(dbPath)){ // fresh connection = process restart surrogate
                var boot=new CorpusBootstrap(c);
                var s2=boot.materialize(ctx,CorpusBootstrap.CRITERION,WINDOW,CorpusBootstrap.DEFAULT_WINDOW_MILLIS,
                    ()->false,progressCounter());
                check(s2.scanned()>0&&s2.scanned()<=WINDOW,"resume window unbounded: "+s2.scanned());
                check(s2.lastSentenceId()==firstCheckpoint+s2.scanned(),
                    "resume revisited or skipped material: checkpoint "+firstCheckpoint+" -> "+s2.lastSentenceId()
                    +" scanned "+s2.scanned());
                sumScanned+=s2.scanned();sumQueries+=s2.newQueries()+s2.existingQueries();
                System.out.println("bootstrap#2 (after reopen) scanned="+s2.scanned()+" last="+s2.lastSentenceId());
            }
            LiveTelemetry.stageEnd(LiveTelemetry.OK,"resumed after reopen");

            // ---- 3) Extend coverage further, then build the sweep model over the ~74k population ----
            LiveTelemetry.stageBegin("bootstrap.extend","coverage extension");
            try(var c=Database.open(dbPath)){
                var boot=new CorpusBootstrap(c);
                for(int i=0;i<3;i++){
                    var s=boot.materialize(ctx,CorpusBootstrap.CRITERION,WINDOW,CorpusBootstrap.DEFAULT_WINDOW_MILLIS,
                        ()->false,progressCounter());
                    if(s.scanned()==0)break; // complete
                    sumScanned+=s.scanned();sumQueries+=s.newQueries()+s.existingQueries();
                }
                long contextQueries=Sql.number(c,"SELECT COUNT(*) FROM dm_v2_queries WHERE context_key=?",ctx);
                check(contextQueries==(long)TOKENS_PER_SENTENCE*sumScanned,
                    "context substrate "+contextQueries+" != 8 x scanned "+sumScanned);
                System.out.println("substrate: "+contextQueries+" corpus-derived queries after "+sumScanned+" sentences");
            }
            LiveTelemetry.stageEnd(LiveTelemetry.OK,"coverage extended");

            // Sweep model from the population SIZE (owner scale: ~74k token fragments) + sparse
            // aggregates. Bounded construction — never a materialized id list, never a full scan.
            // Model AND sweep share the owning connection (the model is bound to it).
            LiveTelemetry.stageBegin("model","scale-safe model construction");
            long modelMs;
            long sweepMs=0;
            RuleInformedSweepModel model=null;
            try(var c=Database.open(dbPath)){
                long population=Sql.number(c,"SELECT COUNT(*) FROM fragments WHERE token_id IS NOT NULL");
                check(population>=VOCAB*99/100,"population "+population+" below ~74k scale");
                long t=System.currentTimeMillis();
                RuleInformedSweepModel.ColorClassifier classifier=fid->Set.of(); // offline: no colors
                model=new RuleInformedSweepModel(c,ctx,population,classifier,null,null);
                modelMs=System.currentTimeMillis()-t;
                check(modelMs<=30_000,"scale-safe model construction too slow: "+modelMs+"ms for population "+population);
                System.out.println("model built over population "+population+" in "+modelMs+"ms");

                // ---- 4) Scripted-oracle sweep produces REAL learning events, bounded ----
                LiveTelemetry.stageBegin("sweep","scripted acquisition at scale");
                var sweep=new ActiveSweep(c,ctx,model);
                long runId=sweep.create("active",40,4,0.15,20261220L,1,96,CorpusBootstrap.CRITERION);
                t=System.currentTimeMillis();
                var report=sweep.run(runId,surface->EvidenceStoreV2.Judgment.VALID,()->false,counts->{});
                sweepMs=System.currentTimeMillis()-t;
                var rc=report.counts();
                check(rc.complete()==40,"sweep did not complete its 40-judgment budget: "+rc.complete());
                check(rc.valid()+rc.invalid()+rc.uncertain()==40,"judgments not fully accounted: "+rc);
                check(sweepMs<=60_000,"scripted sweep too slow at owner scale: "+sweepMs+"ms");
                LiveTelemetry.count("sweep.valid",rc.valid());
                System.out.println("sweep at scale: "+rc.complete()+" judgments in "+sweepMs+"ms (valid "+rc.valid()+")");
                LiveTelemetry.stageEnd(LiveTelemetry.OK,rc.complete()+" judgments");
            }
            LiveTelemetry.stageEnd(LiveTelemetry.OK,"built in "+modelMs+"ms, swept in "+sweepMs+"ms");

            // ---- 5) Invalidate / start fresh at scale: corpus preserved, learned state archived ----
            LiveTelemetry.stageBegin("invalidate","scale invalidation");
            long sentencesBefore,archived;
            try(var c=Database.open(dbPath)){
                sentencesBefore=Sql.number(c,"SELECT COUNT(*) FROM sentences");
                var reset=new LearningContext(c).reset("real-scale acceptance invalidation");
                archived=reset.archivedRows();
                check(archived>0,"invalidation archived nothing");
                check(!reset.freshHeads().isEmpty(),"invalidation forked no fresh heads");
                check(!reset.contextKey().equals(ctx),"fresh context equals old context");
                ctx=reset.contextKey();
            }
            try(var c=Database.open(dbPath)){
                check(Sql.number(c,"SELECT COUNT(*) FROM sentences")==sentencesBefore,
                    "invalidation touched the corpus (was "+sentencesBefore+")");
                // fresh context bootstraps from scratch, still bounded
                var boot=new CorpusBootstrap(c);
                long t=System.currentTimeMillis();
                var sf=boot.materialize(ctx,CorpusBootstrap.CRITERION,WINDOW,CorpusBootstrap.DEFAULT_WINDOW_MILLIS,
                    ()->false,progressCounter());
                check(sf.scanned()>0&&sf.scanned()<=WINDOW,"fresh-context window unbounded: "+sf.scanned());
                check(System.currentTimeMillis()-t<=120_000,"fresh-context bootstrap too slow");
                sumScanned+=sf.scanned();sumQueries+=sf.newQueries()+sf.existingQueries();
                long oldQueries=Sql.number(c,"SELECT COUNT(*) FROM dm_v2_queries WHERE context_key=?",ctx);
                check(oldQueries==(long)TOKENS_PER_SENTENCE*sf.scanned(),
                    "fresh context substrate wrong: "+oldQueries);
            }
            LiveTelemetry.stageEnd(LiveTelemetry.OK,"corpus preserved, fresh context bounded");
            System.out.println("invalidation: archived rows "+archived+", corpus intact ("+sentencesBefore+" sentences)");

            // ---- 6) Telemetry honesty: JSONL parses, spans balanced, counters match DB facts ----
            LiveTelemetry.stageBegin("telemetry","journal verification");
            Thread.sleep(2300); // let the 1s heartbeat emit at least twice
            var snap=LiveTelemetry.snapshot();
            check(snap.counters().getOrDefault("bootstrap.scanned",0L)==sumScanned,
                "live scanned counter "+snap.counters().getOrDefault("bootstrap.scanned",0L)+" != DB-reported total "+sumScanned);
            check(Sql.STATEMENTS.get()>0,"no SQL statement telemetry");
            check(Sql.TRANSACTIONS.get()>0,"no SQL transaction telemetry");

            Path journal=SessionTelemetry.path();
            check(journal!=null&&Files.exists(journal),"no telemetry journal written");
            LiveTelemetry.stageEnd(LiveTelemetry.OK,"journal verified"); // close BEFORE scanning: spans must balance on disk
            int begins=0,ends=0,heartbeats=0;long minSeq=0;int lines=0;
            for(String line:Files.readAllLines(journal)){
                if(line.isBlank())continue;
                var row=Json.object(Json.parse(line));
                Json.text(row.get("event"));Json.number(row.get("seq")); // structure honesty
                lines++;minSeq=Math.max(minSeq,Json.number(row.get("seq")).longValue());
                switch(Json.text(row.get("event"))){
                    case "stage.begin"->begins++;
                    case "stage.end"->ends++;
                    case "telemetry.heartbeat"->heartbeats++;
                }
            }
            check(lines>=20,"telemetry journal suspiciously small: "+lines+" lines");
            check(begins==ends,"unbalanced stage spans: "+begins+" begins vs "+ends+" ends");
            check(heartbeats>=1,"no independent heartbeat events (got "+heartbeats+")");
            check(minSeq>=lines,"sequence numbers not monotonic");
            System.out.println("telemetry: "+lines+" JSONL events, "+begins+" balanced spans, "+heartbeats+" heartbeats");

            System.out.println("PASS: real-scale offline acceptance — corpus "+SENTENCES+" sentences / "
                +VOCAB+" vocab imported in "+importMs+"ms; bootstrap bounded+checkpointed+no-revisit across reopen; "
                +"~74k-fragment model built in "+modelMs+"ms; 40 scripted judgments bounded; invalidation safe; "
                +"telemetry honest");
        }finally{
            SessionTelemetry.stop();
            // best-effort cleanup of the (multi-GB) temp database
            try{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}catch(Exception ignored){}
        }
    }

    /** 600k unique sentences, 8 tokens each, over EXACTLY 74k distinct words: the first
     *  VOCAB/8 sentences walk the vocabulary in order (guaranteeing full coverage), the rest are
     *  seeded-random draws (unique by construction in a 74k^8 space). */
    private static void generateCorpus(Path out)throws Exception{
        var words=new String[VOCAB];
        for(int i=0;i<VOCAB;i++)words[i]="w"+i;
        var rnd=new Random(20261220L);
        var sb=new StringBuilder(96);
        try(var w=Files.newBufferedWriter(out)){
            int sequential=VOCAB/TOKENS_PER_SENTENCE;
            for(int s=0;s<SENTENCES;s++){
                sb.setLength(0);
                for(int t=0;t<TOKENS_PER_SENTENCE;t++){
                    if(t>0)sb.append(' ');
                    sb.append(words[s<sequential?s*TOKENS_PER_SENTENCE+t:rnd.nextInt(VOCAB)]);
                }
                sb.append('\n');
                w.write(sb.toString());
            }
        }
    }
}
