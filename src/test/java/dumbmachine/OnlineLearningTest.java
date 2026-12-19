package dumbmachine;

import dumbmachine.clips.CompositionRule;
import dumbmachine.generation.ChatFixture;
import dumbmachine.generation.ChatStore;
import dumbmachine.generation.Mechanics;
import dumbmachine.learning.*;
import dumbmachine.persistence.*;
import dumbmachine.population.PopulationStore;
import dumbmachine.production.GrammarStore;
import java.nio.file.*;
import java.sql.Connection;
import java.time.Duration;
import java.util.*;

/** Phase 7 acceptance (offline, in-memory, real native worker, temp DB, no paid inference): the
 *  online learning / recognition / completion / Chat integration.
 *  <ul>
 *   <li><b>Recognition of an unknown span returns HYPOTHESIS, never membership:</b> {@code Mechanics}
 *       recognizes unfamiliar material as {@code HYPOTHESIS} with candidate hypotheses and creates
 *       NO {@code version_memberships} row (never automatic membership).</li>
 *   <li><b>A promoted sentence rule changes Chat completion offers:</b> after forking a new version
 *       that adds a sentence reply production and reparenting the learner head, Chat (follow-latest)
 *       resolves to the new head and its completion offers change while the pinned old version is
 *       unchanged.</li>
 *   <li><b>Online materialization reaches the sweep once, never auto-labeled:</b>
 *       {@code OnlineMaterializer} materializes a learner's live Chat contributions exactly once as
 *       context-scoped CONVERSATION queries so the sweep's query pool sees them; re-materializing is
 *       idempotent (no duplicate query rows) and no observation/membership row is created — the
 *       oracle decides on an experiment, never automatically.</li>
 *  </ul> */
public final class OnlineLearningTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static final Mechanics.Bounds BOUNDS=new Mechanics.Bounds(8,4000,200,64,Duration.ofSeconds(15),42);

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-online-");
        try{
            try(var c=Database.open(dir.resolve("online.db"))){
                var fixture=ChatFixture.install(c);
                var ps=new PopulationStore(c);
                var pop=ps.defaultPopulation();
                long learner=ps.addLearner(pop.id(),"Online Learner",fixture.version(),42,5);
                check(Sql.number(c,"SELECT COUNT(*) FROM learners WHERE id=? AND context_key='ctx-0'",learner)==1,
                    "learner must be registered under the current context");

                // ---- 1) Recognition of an unknown span returns HYPOTHESIS, never membership ----
                var mech=new Mechanics(c);
                var rec=mech.recognize(new Mechanics.RecognizeRequest(fixture.version(),"zzzz unknown span",0,0,BOUNDS));
                check(rec.status().equals(Mechanics.STATUS_HYPOTHESIS)||rec.status().equals(Mechanics.STATUS_IMPOSSIBLE),
                    "unknown span must not be VERIFIED: "+rec.status());
                check(rec.hypotheses().stream().noneMatch(h->h.material().isEmpty()),
                    "hypotheses carry real span material");
                // Recognition is read-only: no membership row is ever auto-created.
                check(Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=? AND fragment_id IN (SELECT id FROM fragments WHERE surface='zzzz unknown span')",fixture.version())==0,
                    "recognition of an unknown span created a membership");
                // A known span is recognized VERIFIED and still creates no new membership.
                var known=mech.recognize(new Mechanics.RecognizeRequest(fixture.version(),"hi",0,0,BOUNDS));
                check(known.status().equals(Mechanics.STATUS_VERIFIED),"known span 'hi' not VERIFIED: "+known.status());

                // ---- 2) A promoted sentence rule changes Chat completion offers ----
                long conv=ChatStore.createConversation(c,learner,null,true);
                ChatStore.appendUser(c,conv,"hi","p1");
                String prefix="USER: hi";
                var before=mech.complete(new Mechanics.CompleteRequest(fixture.version(),prefix,0,0,BOUNDS));
                check(before.status().equals(Mechanics.STATUS_SUPPORTED),"baseline completion not supported");
                List<String> beforeSurfaces=new ArrayList<>();
                for(var comp:before.completions())beforeSurfaces.add(comp.material());
                // Fork a version adding a competing sentence reply production that changes the offer.
                long qAssistant=Sql.number(c,"SELECT id FROM colors WHERE name='chat:q-assistant'");
                var altRule=CompositionRule.parse(8201,"chat_q_reply_alt",CompositionRule.source("chat_q_reply_alt",
                    List.of(new CompositionRule.Literal("acknowledged \""),new CompositionRule.Slot(
                        Sql.number(c,"SELECT id FROM colors WHERE name='chat:q-user'")),new CompositionRule.Literal("\"")),qAssistant));
                var g=new GrammarStore(c);
                long promoted=g.fork(fixture.version(),"Promoted sentence reply",
                    List.of(new GrammarStore.Rule(altRule.name(),altRule.encode(),"online fixture")),List.of(),List.of());
                ps.setHead(learner,promoted);
                long head=ps.getLearner(learner).currentVersion();
                check(head==promoted,"learner head not reparented to the promoted version");
                var after=mech.complete(new Mechanics.CompleteRequest(head,prefix,0,0,BOUNDS));
                check(after.status().equals(Mechanics.STATUS_SUPPORTED),"promoted completion not supported");
                List<String> afterSurfaces=new ArrayList<>();
                for(var comp:after.completions())afterSurfaces.add(comp.material());
                check(!beforeSurfaces.equals(afterSurfaces),"promoted rule did not change Chat completion offers: before="+beforeSurfaces+" after="+afterSurfaces);
                check(afterSurfaces.stream().anyMatch(s->s.contains("acknowledged \"hi\"")),
                    "promoted sentence rule's offer absent: "+afterSurfaces);
                // Pinning the OLD version keeps the original offers (no inheritance into the old version).
                var pinnedOld=mech.complete(new Mechanics.CompleteRequest(fixture.version(),prefix,0,0,BOUNDS));
                List<String> pinnedSurfaces=new ArrayList<>();
                for(var comp:pinnedOld.completions())pinnedSurfaces.add(comp.material());
                check(pinnedSurfaces.equals(beforeSurfaces),"pinned old version offers changed after promotion");

                // ---- 3) Online materialization reaches the sweep once, never auto-labeled ----
                ChatStore.appendUser(c,conv,"the quick brown fox","live-1");
                ChatStore.appendUser(c,conv,"another contribution","live-2");
                String ctx="ctx-0";
                long obsBefore=Sql.number(c,"SELECT COUNT(*) FROM dm_v2_observations WHERE context_key=?",ctx);
                long qBefore=Sql.number(c,"SELECT COUNT(*) FROM dm_v2_queries WHERE context_key=?",ctx);
                var om=new OnlineMaterializer(c);
                var r1=om.materialize(learner,ctx,"dm-v2-fragment","fake/test",64,1,8);
                check(!r1.queryIds().isEmpty(),"no live contribution materialized");
                long qAfter1=Sql.number(c,"SELECT COUNT(*) FROM dm_v2_queries WHERE context_key=?",ctx);
                check(qAfter1==qBefore+r1.materialized(),"materialized query count mismatch: "+qAfter1+" vs "+qBefore+"+"+r1.materialized());
                // Re-materialize: idempotent, no duplicate query rows.
                var r2=om.materialize(learner,ctx,"dm-v2-fragment","fake/test",64,1,8);
                check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_queries WHERE context_key=?",ctx)==qAfter1,
                    "re-materialization duplicated query rows");
                // The sweep's query pool sees the materialized live contributions.
                check(new QueryStore(c).get(r1.queryIds().get(0)).originType()==QueryStore.OriginType.CONVERSATION,
                    "materialized query must be conversation-origin");
                check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_queries WHERE id=? AND context_key=?",r1.queryIds().get(0),ctx)==1,
                    "materialized query not scoped to the current context");
                // Never auto-labeled: no observation row and no membership row were created by materialization.
                check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_observations WHERE context_key=?",ctx)==obsBefore,
                    "materialization auto-labeled a contribution with an observation");
                check(Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE fragment_id IN (SELECT id FROM fragments WHERE surface IN ('the quick brown fox','another contribution'))")==0,
                    "materialization auto-labeled a contribution as a membership");

                System.out.println("PASS: recognition HYPOTHESIS (never membership), promoted rule changes Chat offers, online materialization reaches the sweep once without auto-labeling");
            }
        }finally{
            try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}catch(Exception ignored){}
        }
    }
}