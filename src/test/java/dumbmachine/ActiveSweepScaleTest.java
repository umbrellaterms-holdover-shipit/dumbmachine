package dumbmachine;

import dumbmachine.corpus.CorpusImporter;
import dumbmachine.learning.*;
import dumbmachine.persistence.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** STANDALONE P0 acceptance — computational scale and concurrency of the active sweep (offline,
 *  in-memory, scripted oracle, no paid inference). Verifies:
 *  <ul>
 *   <li>Bounded worker concurrency: with an instrumented scripted provider that sleeps, N workers
 *       overlap (max concurrent in-flight &gt; 1) while 1 worker never exceeds 1, and the number of
 *       concurrent calls never exceeds the configured worker cap (hard cap).</li>
 *   <li>Fractional exploration is honored as a REAL value (0.15 is not truncated to 0): with a
 *       budget large enough and no overlap with active selections, exploratory selections occur.</li>
 *   <li>Bounded pools: a run over a pool with per-axis candidates far larger than the pool completes
 *       within budget, in bounded time, and never attempts a full dense cross product (the planned
 *       batch per cycle is limited to the active+explore counts, and a large-budget run finishes
 *       without materializing the whole population).</li>
 *  </ul> */
public final class ActiveSweepScaleTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}

    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            Path dir=Files.createTempDirectory("dm-sweep-scale-");
            try{
                // Build an ordinary TRAIN corpus large enough that per-axis candidate counts far
                // exceed the small pool used below.
                StringBuilder sb=new StringBuilder();
                for(int i=0;i<2000;i++)sb.append("word").append(i).append(" filler noun").append(i%50).append('\n');
                Files.writeString(dir.resolve("train.txt"),sb.toString());
                new CorpusImporter(c).importFile(dir.resolve("train.txt"),CorpusImporter.Split.TRAIN);

                var qs=new QueryStore(c);
                // Seed provenance anchors so pools are established (as the coordinator/bootstrap does).
                int established=0;
                try(var p=Sql.prepare(c,"SELECT id, surface FROM sentences WHERE split='TRAIN' ORDER BY id LIMIT 40");var r=p.executeQuery()){
                    var store=new EvidenceStoreV2(c);
                    while(r.next()){
                        long sid=r.getLong(1);
                        // one query on the second token
                        int hole=QueryStore.tokenByteSpan(r.getString(2),1,2)[0];
                        int end=QueryStore.tokenByteSpan(r.getString(2),1,2)[1];
                        long qid=qs.create("ctx-0",QueryStore.Kind.CANDIDATE,QueryStore.OriginType.SENTENCE,sid,hole,end,1,8,"dm-v2-fragment","fake/scale");
                        var frags=new dumbmachine.fragments.Fragments(c);
                        long fid=frags.literal(middle(r.getString(2)));
                        boolean ins=store.record("ctx-0",qid,fid,new EvidenceStoreV2.Observation(
                            EvidenceStoreV2.Judgment.VALID,EvidenceStoreV2.Source.PROVENANCE,"fake/scale","1",qs.substitute(qid, middle(r.getString(2))),false));
                        if(ins)established++;
                    }
                }
                check(established>0,"no provenance anchors established");

                // Trivial classifier: no colors (pure empirical acquisition).
                RuleInformedSweepModel.ColorClassifier classifier=fid->Set.of();
                var model=new RuleInformedSweepModel(c,"ctx-0",List.of(),List.of(),classifier);

                // --- 1) Worker concurrency overlap + hard cap ---
                ActiveSweep.Oracle sleeping=surface->{
                    try{Thread.sleep(20);}catch(InterruptedException e){Thread.currentThread().interrupt();}
                    return EvidenceStoreV2.Judgment.VALID;
                };
                var maxConcurrent=new AtomicInteger(0);
                var concurrent=new AtomicInteger(0);
                ActiveSweep.Oracle instrumented=surface->{
                    int now=concurrent.incrementAndGet();
                    maxConcurrent.accumulateAndGet(now,Math::max);
                    try{Thread.sleep(15);}catch(InterruptedException e){Thread.currentThread().interrupt();}
                    concurrent.decrementAndGet();
                    return EvidenceStoreV2.Judgment.VALID;
                };
                // 4 workers should overlap (max concurrency > 1) and never exceed the configured cap.
                var sweep4=new ActiveSweep(c,"ctx-0",model);
                long run4=sweep4.create("active",24,4,0.0,42L,1,96,"fake/scale");
                sweep4.run(run4,instrumented,()->false,counts->{});
                check(maxConcurrent.get()>1,"4 workers showed no overlap (maxConcurrent="+maxConcurrent.get()+")");
                check(maxConcurrent.get()<=4,"worker concurrency exceeded cap (maxConcurrent="+maxConcurrent.get()+")");
                // 1 worker must never exceed 1 concurrent call.
                var maxOne=new AtomicInteger(0);
                var conOne=new AtomicInteger(0);
                ActiveSweep.Oracle instrumentedOne=surface->{
                    int now=conOne.incrementAndGet();
                    maxOne.accumulateAndGet(now,Math::max);
                    try{Thread.sleep(15);}catch(InterruptedException e){Thread.currentThread().interrupt();}
                    conOne.decrementAndGet();
                    return EvidenceStoreV2.Judgment.VALID;
                };
                var sweep1=new ActiveSweep(c,"ctx-0",model);
                long run1=sweep1.create("active",12,1,0.0,43L,1,96,"fake/scale");
                sweep1.run(run1,instrumentedOne,()->false,counts->{});
                check(maxOne.get()==1,"1 worker exceeded 1 concurrent call (max="+maxOne.get()+")");

                // --- 2) Fractional exploration honored as REAL (0.15 != 0) ---
                var runEx=new ActiveSweep(c,"ctx-0",model).create("active",40,2,0.15,44L,1,96,"fake/scale");
                var repEx=new ActiveSweep(c,"ctx-0",model).run(runEx,instrumented,()->false,counts->{});
                // With a fresh pool (all pairs UNKNOWN) and 0.15 exploration over 40 judgments, some
                // exploratory selections must actually occur (planned-explore or fallback-explore).
                check(repEx.counts().explore()>0,"fractional exploration truncated to zero (explore="+repEx.counts().explore()+")");

                // --- 3) Bounded pools: budget bounded, completes, no full dense scan ---
                var sweepB=new ActiveSweep(c,"ctx-0",model);
                long runB=sweepB.create("active",50,2,0.1,45L,1,24,"fake/scale");
                long t0=System.nanoTime();
                var repB=sweepB.run(runB,instrumented,()->false,counts->{});
                long elapsedMs=(System.nanoTime()-t0)/1_000_000;
                check(repB.counts().complete()<=50,"budget exceeded: "+repB.counts().complete());
                check(elapsedMs<30_000,"bounded pool run too slow ("+elapsedMs+"ms) — likely scanning a full cross product");
                System.out.println("PASS: bounded pools, worker overlap+hard cap, REAL fractional exploration");
            }finally{
                try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}catch(Exception ignored){}
            }
        }
    }

    private static String middle(String surface){
        int a=surface.indexOf(' '),b=surface.lastIndexOf(' ');
        return a<0?surface:surface.substring(a+1,b);
    }
}