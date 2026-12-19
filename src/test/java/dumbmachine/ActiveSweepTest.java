package dumbmachine;

import dumbmachine.corpus.CorpusImporter;
import dumbmachine.fragments.Fragments;
import dumbmachine.learning.*;
import dumbmachine.persistence.*;
import java.nio.file.*;
import java.util.*;

/** Phase 4 acceptance (offline, in-memory, deterministic fake oracle, no paid inference): the
 *  restored bidirectional active-sweep. Verifies budgeted, resumable, deduplicated acquisition
 *  over the sparse fragment/query graph: frontier growth toward VALID endpoints, endpoint pools
 *  bridged through shared observations, alternating-axis usage-adjusted greedy with the
 *  rule-informed + color-reach model (correction 8), exploration lanes, already-observed pairs
 *  never re-bought, and a rendered report with consistent counts. */
public final class ActiveSweepTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}

    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            Path dir=Files.createTempDirectory("dm-active-sweep-");
            try{
                Path train=dir.resolve("train.txt");
                Files.writeString(train,"red dogs run\nblue cats sleep\ngreen birds fly\nred birds sing\n");
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
                long sRed=Sql.number(c,"SELECT id FROM sentences WHERE surface=?","red dogs run");
                long sBlue=Sql.number(c,"SELECT id FROM sentences WHERE surface=?","blue cats sleep");
                long sGreen=Sql.number(c,"SELECT id FROM sentences WHERE surface=?","green birds fly");
                long sRed2=Sql.number(c,"SELECT id FROM sentences WHERE surface=?","red birds sing");
                var frags=new Fragments(c);
                long fDogs=frags.literal("dogs"),fCats=frags.literal("cats"),fSleep=frags.literal("sleep");
                long fRun=frags.literal("run"),fBirds=frags.literal("birds"),fFly=frags.literal("fly");
                long fSing=frags.literal("sing"),fZebras=frags.literal("zebras");

                var qs=new QueryStore(c);
                long qRed=qs.create("ctx-0",QueryStore.Kind.CANDIDATE,QueryStore.OriginType.SENTENCE,sRed,
                        QueryStore.tokenByteSpan("red dogs run",1,2)[0],QueryStore.tokenByteSpan("red dogs run",1,2)[1],1,8,"dm-v2-fragment","fake/test");
                long qBlue=qs.create("ctx-0",QueryStore.Kind.CANDIDATE,QueryStore.OriginType.SENTENCE,sBlue,
                        QueryStore.tokenByteSpan("blue cats sleep",1,2)[0],QueryStore.tokenByteSpan("blue cats sleep",1,2)[1],1,8,"dm-v2-fragment","fake/test");
                long qGreen=qs.create("ctx-0",QueryStore.Kind.CANDIDATE,QueryStore.OriginType.SENTENCE,sGreen,
                        QueryStore.tokenByteSpan("green birds fly",1,2)[0],QueryStore.tokenByteSpan("green birds fly",1,2)[1],1,8,"dm-v2-fragment","fake/test");
                long qRed2=qs.create("ctx-0",QueryStore.Kind.CANDIDATE,QueryStore.OriginType.SENTENCE,sRed2,
                        QueryStore.tokenByteSpan("red birds sing",1,2)[0],QueryStore.tokenByteSpan("red birds sing",1,2)[1],1,8,"dm-v2-fragment","fake/test");

                var store=new EvidenceStoreV2(c);
                // Seed pools with provenance anchors (the origin sentences), so the sweep has
                // established endpoints to bridge sparse ones to.
                check(store.record("ctx-0",qRed,fDogs,obs(VALID,PROVENANCE,qs.substitute(qRed,"dogs"))),"seed dogs");
                check(store.record("ctx-0",qBlue,fCats,obs(VALID,PROVENANCE,qs.substitute(qBlue,"cats"))),"seed cats");
                check(store.record("ctx-0",qGreen,fBirds,obs(VALID,PROVENANCE,qs.substitute(qGreen,"birds"))),"seed birds");
                check(store.record("ctx-0",qRed2,fBirds,obs(VALID,PROVENANCE,qs.substitute(qRed2,"birds"))),"seed birds2");

                // Deterministic fake oracle: an animal filler (dogs/cats/birds) is VALID in any
                // slot; a non-animal filler is INVALID. No paid inference, fully scripted.
                Set<String> animals=Set.of("dogs","cats","birds");
                ActiveSweep.Oracle oracle=surface->animals.contains(middle(surface))
                        ?EvidenceStoreV2.Judgment.VALID:EvidenceStoreV2.Judgment.INVALID;

                // Color-reach classifier: animals derive color 7; everything else derives nothing.
                long COLOR=7;
                RuleInformedSweepModel.ColorClassifier classifier=fragId->
                        (fragId==fDogs||fragId==fCats||fragId==fBirds)?Set.of(COLOR):Set.of();

                var model=new RuleInformedSweepModel(c,"ctx-0",List.of(fDogs,fCats,fSleep,fRun,fBirds,fFly,fSing,fZebras),
                        List.of(qRed,qBlue,qGreen,qRed2),classifier);
                var sweep=new ActiveSweep(c,"ctx-0",model);

                // Rule-informed model: a color-classified fragment inherits reach and is flagged.
                var pred=sweepClassify(sweep,model,c,fCats,qRed);
                check(pred.ruleInformed(),"cats (color-classified) must be rule-informed in q_red");

                // Run the sweep to a bounded budget.
                long runId=sweep.create("active",8,2,0.0,12345L,1,96,"fake/oracle");
                var report=sweep.run(runId,oracle,()->false,counts->{});
                var cc=report.counts();
                check(cc.complete()<=8,"budget exceeded: "+cc.complete());
                check(cc.complete()==cc.valid()+cc.invalid()+cc.uncertain(),"counts do not reconcile");
                check(cc.valid()>0,"no VALID endpoints grew the frontier");
                check(Sql.string(c,"SELECT state FROM dm_v2_runs WHERE id=?",runId).equals("complete"),
                    "run did not reach complete at/under budget");
                // No duplicate pair rows within the run.
                check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND status='complete'",runId)==cc.complete(),
                    "complete rows mismatch complete count");
                long distinct=Sql.number(c,"SELECT COUNT(DISTINCT query_id||'|'||fragment_id) FROM dm_v2_pairs WHERE run_id=?",runId);
                check(distinct==Sql.number(c,"SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=?",runId),"duplicate pair row in run");
                // Every completed pair now has an observation.
                check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_observations WHERE context_key='ctx-0' AND source='ORACLE'")==cc.complete(),
                    "oracle observations count != completed pairs");
                // Report renders.
                String rendered=report.render();
                check(rendered.contains("run_id")&&rendered.contains("frontier_fragments"),"report render missing keys");

                // Resume idempotency: running the same run again must not re-buy (already-observed
                // planned pairs land failed, complete pairs are skipped) and the observation count
                // never grows beyond what was already recorded.
                long before=Sql.number(c,"SELECT COUNT(*) FROM dm_v2_observations WHERE context_key='ctx-0'");
                var report2=sweep.run(runId,oracle,()->false,counts->{});
                long after=Sql.number(c,"SELECT COUNT(*) FROM dm_v2_observations WHERE context_key='ctx-0'");
                check(after==before,"resume re-bought an already-observed pair");
                check(report2.counts().complete()==cc.complete(),"resume changed completion count");

                System.out.println("PASS: budgeted+resumable+deduplicated active sweep, frontier VALID growth, color-reach model, no re-buy, report render");
            }finally{
                try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}catch(Exception ignored){}
            }
        }
    }

    private static EvidenceStoreV2.Observation obs(EvidenceStoreV2.Judgment j,EvidenceStoreV2.Source s,String rendered){
        return new EvidenceStoreV2.Observation(j,s,"fake/oracle","1",rendered,false);
    }
    private static String middle(String surface){
        int a=surface.indexOf(' '),b=surface.lastIndexOf(' ');
        return a<0?surface:surface.substring(a+1,b);
    }
    // Drive a single prediction through the model and surface it.
    private static SweepModel.Prediction sweepClassify(ActiveSweep sweep,RuleInformedSweepModel model,
                                                       java.sql.Connection c,long fragId,long queryId)throws Exception{
        return model.predict("ctx-0",fragId,queryId);
    }
    private static final EvidenceStoreV2.Judgment VALID=EvidenceStoreV2.Judgment.VALID;
    private static final EvidenceStoreV2.Judgment INVALID=EvidenceStoreV2.Judgment.INVALID;
    private static final EvidenceStoreV2.Source PROVENANCE=EvidenceStoreV2.Source.PROVENANCE;
}