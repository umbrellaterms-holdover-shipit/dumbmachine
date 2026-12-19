package dumbmachine;

import dumbmachine.corpus.CorpusImporter;
import dumbmachine.fragments.Fragments;
import dumbmachine.learning.*;
import dumbmachine.persistence.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.SQLException;
import java.util.*;

/** Phase 2 acceptance (offline, in-memory): fragment/query substrate + sparse observation store.
 *  Byte-exact offset substitution (never tokenizer render), provenance observations, UNKNOWN for
 *  unobserved pairs, idempotent cache hits with no reservation, information-gain equations at
 *  reference parity on hand-held partitions, the Beta-smoothed membership estimator, and
 *  context-scoped isolation (same pair reacquirable in a fresh context). */
public final class QuerySubstrateTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static void close(double a,double b,double eps,String what){check(Math.abs(a-b)<=eps,what+" expected "+b+" got "+a);}

    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            Path dir=Files.createTempDirectory("dm-query-substrate-");
            try{
                // ---- corpus + fragments ----
                Path train=dir.resolve("train.txt");
                Files.writeString(train,"red dogs run\nblue cats sleep\n");
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
                long sentence=Sql.number(c,"SELECT id FROM sentences WHERE surface=?","red dogs run");
                long sentence2=Sql.number(c,"SELECT id FROM sentences WHERE surface=?","blue cats sleep");
                var frags=new Fragments(c);
                long fDogs=frags.literal("dogs"), fCats=frags.literal("cats"), fSleep=frags.literal("sleep"), fRun=frags.literal("run");
                long fZed=frags.literal("zebras");
                String origin=Sql.string(c,"SELECT surface FROM sentences WHERE id=?",sentence);
                check(origin.equals("red dogs run"),"unexpected origin material: "+origin);

                var qs=new QueryStore(c);
                // ---- byte-exact hole offsets ----
                check(Arrays.equals(QueryStore.tokenByteSpan("red dogs run",1,2),new int[]{4,8}),
                    "tokenByteSpan did not locate dogs at bytes [4,8)");
                // ---- create + validate holes against origin material ----
                int[] hole=QueryStore.tokenByteSpan(origin,1,2);
                long q1=qs.create("ctx-0",QueryStore.Kind.CANDIDATE,QueryStore.OriginType.SENTENCE,sentence,hole[0],hole[1],1,8,"dm-v2-fragment","fake/test");
                long q2=qs.create("ctx-0",QueryStore.Kind.CANDIDATE,QueryStore.OriginType.SENTENCE,sentence2,QueryStore.tokenByteSpan("blue cats sleep",1,2)[0],QueryStore.tokenByteSpan("blue cats sleep",1,2)[1],1,8,"dm-v2-fragment","fake/test");
                boolean rejected=false;
                try{qs.create("ctx-0",QueryStore.Kind.CANDIDATE,QueryStore.OriginType.SENTENCE,sentence,50,60,1,8,"dm-v2-fragment","fake/test");}
                catch(IllegalArgumentException expected){rejected=true;}
                check(rejected,"Out-of-bounds hole was accepted");
                boolean emptyHoleRejected=false;
                try{qs.create("ctx-0",QueryStore.Kind.CANDIDATE,QueryStore.OriginType.SENTENCE,sentence,4,4,1,8,"dm-v2-fragment","fake/test");}
                catch(IllegalArgumentException expected){emptyHoleRejected=true;}
                check(emptyHoleRejected,"Empty hole was accepted");
                check(q1==qs.create("ctx-0",QueryStore.Kind.CANDIDATE,QueryStore.OriginType.SENTENCE,sentence,hole[0],hole[1],1,8,"dm-v2-fragment","fake/test"),
                    "Duplicate query was not deduplicated");

                // ---- byte-exact substitution via offset join (NOT tokenizer render) ----
                check(qs.substitute(q1,"cats").equals("red cats run"),"substitution surface mismatch: "+qs.substitute(q1,"cats"));
                String identity=qs.substitute(q1,"dogs");
                check(identity.equals(origin),"identity substitution does not reproduce origin: "+identity);
                check(Arrays.equals(qs.substituteBytes(q1,"dogs"),origin.getBytes(StandardCharsets.UTF_8)),
                    "identity substitution not byte-identical to origin material");
                check(Arrays.equals(qs.substituteBytes(q1,"cats"),"red cats run".getBytes(StandardCharsets.UTF_8)),
                    "substitution not byte-identical to expected surface");
                check(qs.isProvenance(q1,fDogs),"origin's own hole material is not provenance evidence");
                check(!qs.isProvenance(q1,fCats),"non-origin material claimed as provenance");
                check(qs.applicable(q1,fDogs)&&qs.applicable(q1,fRun),"applicable span window rejected a single-token fragment");

                // ---- provenance observation: VALID source PROVENANCE ----
                var store=new EvidenceStoreV2(c);
                check(store.record("ctx-0",q1,fDogs,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.VALID,EvidenceStoreV2.Source.PROVENANCE,"provenance","1.0",identity,false)),
                    "provenance row was not inserted");
                check(store.judgment("ctx-0",q1,fDogs).orElseThrow().equals(EvidenceStoreV2.Judgment.VALID),"provenance judgment not VALID");
                check(Sql.string(c,"SELECT source FROM dm_v2_observations WHERE context_key='ctx-0' AND query_id=? AND fragment_id=?",q1,fDogs).equals("PROVENANCE"),
                    "provenance source not recorded");
                check(Sql.string(c,"SELECT rendered FROM dm_v2_observations WHERE context_key='ctx-0' AND query_id=? AND fragment_id=?",q1,fDogs).equals(origin),
                    "rendered provenance surface differs from origin");

                // ---- unobserved pair is UNKNOWN ----
                check(store.judgment("ctx-0",q1,fZed).isEmpty(),"unobserved pair must be UNKNOWN (empty)");
                check(!store.observed("ctx-0",q1,fZed),"unobserved pair reported observed");

                // ---- oracle evidence + cache hits cost no reservation ----
                check(store.record("ctx-0",q1,fCats,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.INVALID,EvidenceStoreV2.Source.ORACLE,"fake/oracle","1","red cats run",false)),
                    "oracle row was not inserted");
                check(store.record("ctx-0",q1,fSleep,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.VALID,EvidenceStoreV2.Source.ORACLE,"fake/oracle","1","red sleep run",false)),
                    "oracle row was not inserted");
                check(!store.record("ctx-0",q1,fDogs,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.VALID,EvidenceStoreV2.Source.PROVENANCE,"provenance","1.0",identity,true)),
                    "cache-hit re-record must be idempotent (no second row)");
                check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_observations WHERE context_key='ctx-0' AND query_id=?",q1)==3,
                    "cache re-record created a duplicate observation row");
                check(store.observed("ctx-0",q1,fDogs),"observed pair not reported observed after cache hit");
                check(Sql.number(c,"SELECT COUNT(*) FROM oracle_attempts")==0,"v2 writer created oracle reservations");
                check(Sql.number(c,"SELECT COUNT(*) FROM reservation_ledger")==0,"v2 writer created reservation ledger rows");
                boolean conflictRejected=false;
                try{store.record("ctx-0",q1,fDogs,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.INVALID,EvidenceStoreV2.Source.ORACLE,"fake/oracle","1",identity,false));}
                catch(SQLException expected){conflictRejected=true;}
                check(conflictRejected,"Conflicting cached judgment was accepted");

                // ---- partition + score ----
                var population=new CandidatePopulation(c,"ctx-0",List.of(fDogs,fCats,fSleep,fRun));
                var partition=population.partition(q1);
                check(partition.valid().equals(List.of(fDogs,fSleep)),"valid partition wrong: "+partition.valid());
                check(partition.invalid().equals(List.of(fCats)),"invalid partition wrong: "+partition.invalid());
                check(partition.uncertain().isEmpty(),"uncertain partition wrong");
                check(partition.unknown().equals(List.of(fRun)),"unknown partition wrong: "+partition.unknown());
                check(partition.knownCount()==3,"known count wrong");

                // ---- Beta-smoothed estimator at hand-held parity ----
                store.record("ctx-0",q2,fDogs,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.VALID,EvidenceStoreV2.Source.ORACLE,"fake/oracle","1","blue dogs sleep",false));
                store.record("ctx-0",q2,fCats,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.VALID,EvidenceStoreV2.Source.ORACLE,"fake/oracle","1","blue cats sleep",false));
                store.record("ctx-0",q2,fRun,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.VALID,EvidenceStoreV2.Source.ORACLE,"fake/oracle","1","blue run sleep",false));
                var estimator=new BayesianMembershipEstimator(store,1.0,1.0);
                // q1 partition: 2 VALID, 1 INVALID. dogs: 2 more VALID across queries, 0 INVALID => (1+2+2)/(1+1+2+0+0... )
                close(estimator.probabilityValid(fDogs,q1,"ctx-0"),5.0/7.0,1e-12,"p(dogs)");
                close(estimator.probabilityValid(fCats,q1,"ctx-0"),4.0/7.0,1e-12,"p(cats)");
                close(estimator.probabilityValid(fSleep,q1,"ctx-0"),(1.0+2.0+1.0)/(1.0+1.0+2.0+1.0+1.0+0.0),1e-12,"p(sleep)");
                close(estimator.probabilityValid(fRun,q1,"ctx-0"),(1.0+2.0+1.0)/(1.0+1.0+2.0+1.0+1.0+0.0),1e-12,"p(run)");
                check(estimator.probabilityValid(fZed,q1,"ctx-0")==3.0/5.0,"p(unobserved) must reduce to the query prior (1+2)/(1+1+2)");

                // ---- score_query spreads EBI over the unknown mass (selector.py parity) ----
                var selector=new QuerySelector(c);
                var score=selector.scoreQuery(q1,population,estimator);
                check(score.valid()==2&&score.invalid()==1&&score.uncertain()==0&&score.unknown()==1,"score counts wrong");
                double validMass=2+2.0/3.0;                    // valid + p(run) over the only unknown fragment
                double invalidMass=1+1.0/3.0;                  // invalid + (1-p(run))
                close(score.utility(),Information.expectedBinaryInformation(validMass,invalidMass,0),1e-12,"score_query utility");

                // ---- context isolation: same pair reacquirable in a fresh context ----
                var context=new LearningContext(c);
                long oldEpoch=context.epoch();
                var reset=context.reset("P2 context isolation");
                check(reset.contextKey().equals("ctx-"+(oldEpoch+1)),"reset did not advance context");
                String fresh=context.current();
                int[] hole2=QueryStore.tokenByteSpan(origin,1,2);
                long qFresh=qs.create(fresh,QueryStore.Kind.CANDIDATE,QueryStore.OriginType.SENTENCE,sentence,hole2[0],hole2[1],1,8,"dm-v2-fragment","fake/test");
                check(qFresh!=q1,"fresh-context query collapsed onto the stale query row");
                check(store.judgment(fresh,qFresh,fDogs).isEmpty(),"stale-context observation leaked into the fresh context");
                check(store.record(fresh,qFresh,fDogs,new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.VALID,EvidenceStoreV2.Source.ORACLE,"fake/oracle","1",origin,false)),
                    "same pair not reacquirable in the fresh context");
                check(store.judgment(fresh,qFresh,fDogs).orElseThrow().equals(EvidenceStoreV2.Judgment.VALID),"reacquired judgment wrong");
                check(store.judgment("ctx-0",q1,fDogs).orElseThrow().equals(EvidenceStoreV2.Judgment.VALID),"stale-context row mutated");
                var freshPop=new CandidatePopulation(c,fresh,List.of(fDogs,fCats,fRun));
                var freshPart=freshPop.partition(qFresh);
                check(freshPart.unknown().contains(fCats),"cats not UNKNOWN in the fresh context (cross-context leak)");

                // ---- information equations at reference parity (hand-held) ----
                close(Information.entropy(0.5,0.5),1.0,1e-12,"entropy fair coin");
                check(Information.entropy(1.0)==0.0,"entropy single outcome");
                check(Information.entropy(0.0,1.0)==0.0,"zero-mass outcomes ignored");
                check(Information.expectedBinaryInformation(0.5,0.5,0.0)==1.0,"EBI fair coin");
                check(Information.expectedBinaryInformation(0.0,0.0,0.0)==0.0,"EBI zero mass");
                close(Information.expectedBinaryInformation(2,1,1),1.5,1e-12,"EBI [2,1,1]");
                close(Information.knownPartitionUtility(2,1,1,4),0.5625,1e-12,"known_partition_utility");
                check(Information.knownPartitionUtility(0,0,0,5)==0.0,"no known evidence => zero utility");
                check(Information.knownPartitionUtility(0,0,0,0)==0.0,"empty partition => zero utility");
                close(Information.sparseExplorationValue(2,1,1,4),0.125,1e-12,"sparse_exploration_value");
                check(Information.sparseExplorationValue(0,0,0,0)==0.0,"empty sparse value");
                close(Information.sparseExplorationValue(5,0,0,5),1.0/12.0,1e-12,"sparse value [5,0,0,5]");

                System.out.println("PASS: byte-exact substitution, provenance rows, UNKNOWN, idempotent cache with no reservation, estimator/score parity, context isolation");
            }finally{
                try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}catch(Exception ignored){}
            }
        }
    }
}
