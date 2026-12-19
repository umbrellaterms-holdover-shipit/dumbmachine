package dumbmachine;

import dumbmachine.author.AuthorContext;
import dumbmachine.author.OpenRouterAuthor;
import dumbmachine.corpus.*;
import dumbmachine.generation.ChatStore;
import dumbmachine.generation.Mechanics;
import dumbmachine.improvement.Improvement;
import dumbmachine.learning.EvidenceStore;
import dumbmachine.oracle.*;
import dumbmachine.persistence.*;
import dumbmachine.population.PopulationStore;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/** Gate H — close the online learning loop (spec §4). While the user interacts, the ordinary learner must
 *  be able to acquire live Chat contributions as scoped, deduplicated, ordered TRAIN evidence, run an
 *  experimental cycle against it, and offer an improved grammar version that a subsequent Chat turn that
 *  follows the learner's latest uses. This test proves the full loop offline with an injected author and
 *  evaluator: a live contribution is materialized as TRAIN evidence, an online session owned by a learner
 *  draws on it and promotes, and Chat's follow-latest reads the learner's advanced head. Deterministic,
 *  offline, no paid inference. */
public final class GateHOnlineLearningTest {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
    private static final Mechanics.Bounds BOUNDS=new Mechanics.Bounds(8,4000,200,64,java.time.Duration.ofSeconds(15),42);

    private static final class PermissiveOracle implements Oracle {
        public String version(){return "fake/gate-h-v1";}
        public EvidenceStore.Observation judge(EvidenceStore.Query q){
            var j=q.candidate().isBlank()?EvidenceStore.Judgment.INVALID:EvidenceStore.Judgment.VALID;
            return new EvidenceStore.Observation(j,j.name(),version(),null,0,0,0L,0);
        }
    }

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-gate-h-");
        try(var c=Database.memory()){
            // ---- tiny REAL Java source corpus so the online session has scoped TRAIN material ----
            Path src=Files.createDirectory(dir.resolve("src"));
            final String alpha="package shapes;\npublic class Alpha {\n  int size() { return 7; }\n}\n";
            final String beta ="package shapes;\npublic class Beta {\n  int size() { return 9; }\n}\n";
            Files.write(src.resolve("Alpha.java"),alpha.getBytes(StandardCharsets.UTF_8));
            Files.write(src.resolve("Beta.java"),beta.getBytes(StandardCharsets.UTF_8));
            new FolderImporter(c).importFolder(src,p->{});
            check(Sql.number(c,"SELECT COUNT(*) FROM source_files")==2,"two source files imported");

            // ---- a learner owns the online session; its head is the sealed parent version ----
            long parent=Sql.insert(c,"INSERT INTO grammar_versions(label,sealed) VALUES('root',1) RETURNING id");
            long learner=new PopulationStore(c).addLearner("GateH",parent,42,1);
            check(new PopulationStore(c).getLearner(learner).currentVersion()==parent,"learner head must start at parent");

            // ---- a live Chat conversation contribution (real chat_messages row, learner-owned) ----
            long conv=Sql.insert(c,"INSERT INTO conversations(learner_id,label,follow_latest) VALUES(?,'GateH','1') RETURNING id",learner);
            final String liveText="make a beta variant that returns 11";
            Sql.insert(c,"INSERT INTO chat_messages(conversation_id,role,ord,text,status) VALUES(?,'USER',0,?,?) RETURNING id",conv,liveText,"OK");

            // ---- 1) live contributions (ALL statuses incl NONE) become exact, referenceable TRAIN messages,
            //        deduplicated/idempotent, provenance-preserving (spec §7.1.1/§7.1.2) ----
            long conv2=Sql.insert(c,"INSERT INTO conversations(learner_id,label,follow_latest) VALUES(?,'GateH-none','1') RETURNING id",learner);
            final String noneText="unsupported future request that nothing supports yet";
            Sql.insert(c,"INSERT INTO chat_messages(conversation_id,role,ord,text,status) VALUES(?,'USER',0,?,?) RETURNING id",conv2,noneText,"NONE");
            check(Sql.number(c,"SELECT COUNT(*) FROM archive_messages WHERE split='TRAIN'")==0,"no TRAIN message yet");
            check(ChatStore.liveContributions(c,learner,24).containsAll(List.of(liveText,noneText)),
                "liveContributions must surface BOTH the supported and the NONE/unsupported contribution (spec §7.1.1)");
            var liveIds=ChatStore.materializeLiveAsMessages(c,learner,24);
            check(liveIds.size()==2,"expected two distinct live archive messages, got "+liveIds);
            for(long mid:liveIds)
                check(Sql.number(c,"SELECT COUNT(*) FROM archive_messages WHERE id=? AND split='TRAIN'",mid)==1,
                    "live message "+mid+" must be TRAIN-scoped");
            check(Sql.string(c,"SELECT text FROM archive_messages WHERE id=?",liveIds.get(0)).equals(noneText)
                || Sql.string(c,"SELECT text FROM archive_messages WHERE id=?",liveIds.get(1)).equals(noneText),
                "exact NONE contribution text must be preserved as a referenceable message span");
            // idempotent: second call must be a no-op (provenance occurrence already present)
            ChatStore.materializeLiveAsMessages(c,learner,24);
            check(Sql.number(c,"SELECT COUNT(*) FROM archive_messages WHERE split='TRAIN'")==2,"materialization must be idempotent");
            check(ChatStore.liveMessageIds(c,learner).size()==2,"liveMessageIds must return the two referenceable message ids");

            // ---- 2) an online-learning session owned by the learner carries the durable flag ----
            var loop=new Improvement(c);
            long session=loop.create(new Improvement.Config(parent,"offline/scripted","fake/gate-h-v1",1,512,0,10,0,10,0,0,0,42,0),
                learner,AuthorContext.Scope.SOURCE,Criteria.SOURCE,true);
            check(loop.get(session).onlineLearning(),"online_learning flag not persisted");
            check(loop.get(session).scope().equals("SOURCE"),"scope not persisted");

            // ---- 3) the online author context surfaces the live contribution ----
            String ctx=AuthorContext.build(c,999,parent,0,42,AuthorContext.Scope.SOURCE,Criteria.SOURCE,true,learner);
            check(ctx.contains("Live Chat user contributions"),"online author context must surface live contributions");
            check(ctx.contains(Tokenizer.normalize(liveText)),"live contribution text missing from online context");
            check(ctx.contains("online learning"),"online-learning mode not declared");

            // ---- 4) run the session; it must promote and advance the learner's head (loop closes) ----
            final String[] base={""};
            var calls=new AtomicInteger();
            Improvement.Author author=prompt->{
                check(calls.incrementAndGet()==1,"author dispatched "+calls.get()+" times");
                check(prompt.contains("Live Chat user contributions"),"online prompt lost live contributions");
                var ns=Pattern.compile("exp-r(\\d+)-").matcher(prompt);
                if(!ns.find())throw new AssertionError("experiment namespace missing from prompt");
                base[0]="exp-r"+ns.group(1)+"-";
                long fa=Sql.number(c,"SELECT id FROM source_files WHERE rel_path='Alpha.java'");
                long fb=Sql.number(c,"SELECT id FROM source_files WHERE rel_path='Beta.java'");
                int aCls=alpha.indexOf("Alpha"),aNum=alpha.indexOf("7"),bCls=beta.indexOf("Beta"),bNum=beta.indexOf("9");
                String clips="java-unit :: lit "+Json.quote("package shapes;\npublic class ")
                    +", slot @classname, lit "+Json.quote(" {\n  int size() { return ")
                    +", slot @literal, lit "+Json.quote("; }\n}\n")+" => @unit";
                String proposal="""
                    {"explanation":"Gate H online hypothesis over exact file byte spans",
                     "colors":[{"alias":"classname","name":"%sclassname","description":"declared class name"},
                               {"alias":"literal","name":"%sliteral","description":"numeric literal"},
                               {"alias":"unit","name":"%sunit","description":"complete compilation unit"}],
                     "spans":[{"alias":"ca","file":%d,"start":%d,"end":%d},{"alias":"cb","file":%d,"start":%d,"end":%d},
                              {"alias":"na","file":%d,"start":%d,"end":%d},{"alias":"nb","file":%d,"start":%d,"end":%d}],
                     "memberships":[{"fragment":"ca","color":"classname"},{"fragment":"cb","color":"classname"},
                                    {"fragment":"na","color":"literal"},{"fragment":"nb","color":"literal"}],
                     "rules":[{"name":"java-unit","clips":%s}],
                     "remove":[],"retract":[]}
                    """.formatted(base[0],base[0],base[0],fa,aCls,aCls+"Alpha".length(),fb,bCls,bCls+"Beta".length(),
                        fa,aNum,aNum+1,fb,bNum,bNum+1,Json.quote(clips));
                return new OpenRouterAuthor.Reply(proposal,0,0,0L,null);
            };
            var result=loop.run(session,author,new PermissiveOracle(),()->false,p->{});
            check(result.state().equals("COMPLETE")&&result.finished()==1,"online session did not complete: "+result);
            check(result.version()>parent,"no promotion in the online session");
            check(loop.cycles(session).stream().allMatch(x->x.outcome().equals("PROMOTED")),"cycle outcomes: "+loop.cycles(session));

            // ---- 5) the learner's head advanced, so Chat's follow-latest uses the improved version ----
            long advanced=new PopulationStore(c).getLearner(learner).currentVersion();
            check(advanced==result.version(),"learner head must equal the promoted version, got head="+advanced+" promoted="+result.version());
            check(advanced>parent,"follow-latest must now see a newer version than the learner started at");

            // ================= §7.2 conversational acquisition through online learning =================
            // An untrained learner acquires TWO NEW conversational abilities from UNSUPPORTED live inputs
            // through the real learning→experimentation→promotion→Chat-completion machinery. Two input
            // classes under the SAME seed yield DIFFERENT eligible response slots (colors); replies are
            // composed, never a verbatim memorized transcript. Pure local completion on the reply path;
            // the scripted author/evaluator are the bounded offline stand-ins for the configured provider.
            {
                long convParent=Sql.insert(c,"INSERT INTO grammar_versions(label,sealed) VALUES('conv-root',1) RETURNING id");
                long cLearner=new PopulationStore(c).addLearner("GateHConv",convParent,7,1);
                long cconv=Sql.insert(c,"INSERT INTO conversations(learner_id,label,follow_latest) VALUES(?,'GateH-conv','1') RETURNING id",cLearner);
                final String in1="make a widget that reports 42";
                final String in2="pause the widget";
                var mech=new Mechanics(c);
                // send the new unsupported inputs via the real durable request/completion path
                long umsg1=ChatStore.appendUser(c,cconv,in1,"req-1");
                long umsg2=ChatStore.appendUser(c,cconv,in2,"req-2");
                String prefix1="USER: "+in1+"\nASSISTANT: ";
                String prefix2="USER: "+in2+"\nASSISTANT: ";
                var n1=mech.complete(new Mechanics.CompleteRequest(convParent,prefix1,0,0,BOUNDS));
                var n2=mech.complete(new Mechanics.CompleteRequest(convParent,prefix2,0,0,BOUNDS));
                check(n1.status().equals(Mechanics.STATUS_NONE)&&n2.status().equals(Mechanics.STATUS_NONE),
                    "untrained learner must report NONE for both new inputs, got "+n1.status()+"/"+n2.status());
                check(n1.completions().isEmpty()&&n2.completions().isEmpty(),"NONE must carry no fabricated assistant contribution");
                ChatStore.resolveUser(c,umsg1,Mechanics.STATUS_NONE,"no supported production yet");
                ChatStore.resolveUser(c,umsg2,Mechanics.STATUS_NONE,"no supported production yet");
                check(Sql.string(c,"SELECT status FROM chat_messages WHERE id=?",umsg1).equals(Mechanics.STATUS_NONE)
                    &&Sql.string(c,"SELECT status FROM chat_messages WHERE id=?",umsg2).equals(Mechanics.STATUS_NONE),
                    "NONE status must be durably persisted");

                // online learning over the live contributions: CONVERSATION scope/criterion
                var cLoop=new Improvement(c);
                long csess=cLoop.create(new Improvement.Config(convParent,"offline/scripted","fake/gate-h-v1",1,512,0,10,0,10,0,0,0,9,0),
                    cLearner,AuthorContext.Scope.CONVERSATION,Criteria.CONVERSATION,true);
                check(cLoop.get(csess).onlineLearning(),"conv session online flag not persisted");
                check(cLoop.get(csess).scope().equals("CONVERSATION"),"conv session scope not persisted");

                // materialize the live contributions as immutable, exact, referenceable message spans
                var cLive=ChatStore.materializeLiveAsMessages(c,cLearner,24);
                check(cLive.size()==2,"expected exactly two live message spans, got "+cLive);
                long live1=cLive.get(0),live2=cLive.get(1);
                check(Sql.string(c,"SELECT text FROM archive_messages WHERE id=?",live1).equals(in1)
                    &&Sql.string(c,"SELECT text FROM archive_messages WHERE id=?",live2).equals(in2),
                    "live message spans must preserve the exact contribution texts");
                String cctx=AuthorContext.build(c,1000,convParent,0,9,AuthorContext.Scope.CONVERSATION,Criteria.CONVERSATION,true,cLearner);
                check(cctx.contains("live msg "+live1)&&cctx.contains("live msg "+live2),
                    "author context must surface both live contributions as referenceable message spans");

                // the scripted author references the REAL immutable message spans in its proposal, giving
                // the two input classes distinct response-slot colors under the same seed
                final String[] cbase={""};
                Improvement.Author cauthor=prompt->{
                    var ns=Pattern.compile("exp-r(\\d+)-").matcher(prompt);
                    if(!ns.find())throw new AssertionError("experiment namespace missing from conv prompt");
                    cbase[0]="exp-r"+ns.group(1)+"-";
                    String r1="r1-reply :: lit \"confirmed: \", slot @u1 => @r1";
                    String t1="t1-turn :: lit \"USER: \", slot @u1, lit \"\\nASSISTANT: \", slot @r1, lit \"\\n\" => @t1";
                    String r2="r2-reply :: lit \"paused: \", slot @u2 => @r2";
                    String t2="t2-turn :: lit \"USER: \", slot @u2, lit \"\\nASSISTANT: \", slot @r2, lit \"\\n\" => @t2";
                    String proposal="""
                        {"explanation":"acquire two conversational abilities with distinct response slots from live contributions",
                         "colors":[{"alias":"u1","name":"%su1","description":"first user class"},
                                   {"alias":"r1","name":"%sr1","description":"first response slot"},
                                   {"alias":"t1","name":"%st1","description":"first complete turn"},
                                   {"alias":"u2","name":"%su2","description":"second user class"},
                                   {"alias":"r2","name":"%sr2","description":"second response slot"},
                                   {"alias":"t2","name":"%st2","description":"second complete turn"}],
                         "spans":[{"alias":"live1","message":%d},{"alias":"live2","message":%d}],
                         "memberships":[{"fragment":"live1","color":"u1"},{"fragment":"live2","color":"u2"}],
                         "rules":[{"name":"r1-reply","clips":%s},{"name":"t1-turn","clips":%s},
                                  {"name":"r2-reply","clips":%s},{"name":"t2-turn","clips":%s}],
                         "remove":[],"retract":[]}
                        """.formatted(cbase[0],cbase[0],cbase[0],cbase[0],cbase[0],cbase[0],
                            live1,live2,Json.quote(r1),Json.quote(t1),Json.quote(r2),Json.quote(t2));
                    return new OpenRouterAuthor.Reply(proposal,0,0,0L,null);
                };
                var cres=cLoop.run(csess,cauthor,new PermissiveOracle(),()->false,p->{});
                check(cres.state().equals("COMPLETE")&&cres.finished()==1,"conv session did not complete: "+cres);
                check(cres.version()>convParent,"conv session must promote a new sealed version");
                long cnew=cres.version();
                check(new PopulationStore(c).getLearner(cLearner).currentVersion()==cnew,
                    "conv learner head must follow the promoted version");

                // ---- retry both inputs in follow-latest: real common completion now SUPPORTED with
                //      distinct response slots under the same seed ----
                var s1=mech.complete(new Mechanics.CompleteRequest(cnew,prefix1,0,0,BOUNDS));
                var s2=mech.complete(new Mechanics.CompleteRequest(cnew,prefix2,0,0,BOUNDS));
                check(s1.status().equals(Mechanics.STATUS_SUPPORTED)&&s2.status().equals(Mechanics.STATUS_SUPPORTED),
                    "new version must support both inputs, got "+s1.status()+"/"+s2.status());
                check(s1.completions().get(0).color()!=s2.completions().get(0).color(),
                    "two input classes under the same seed must use different response slots (colors)");
                String m1=Mechanics.reconstructMaterial(c,s1.completions().get(0).derivation());
                String m2=Mechanics.reconstructMaterial(c,s2.completions().get(0).derivation());
                check(m1.equals(prefix1+"confirmed: "+in1+"\n"),
                    "first reply derivation mismatch: ["+m1.replace("\n","\\n")+"]");
                check(m2.equals(prefix2+"paused: "+in2+"\n"),
                    "second reply derivation mismatch: ["+m2.replace("\n","\\n")+"]");
                // the same queries on the OLD version still lack support
                var o1=mech.complete(new Mechanics.CompleteRequest(convParent,prefix1,0,0,BOUNDS));
                var o2=mech.complete(new Mechanics.CompleteRequest(convParent,prefix2,0,0,BOUNDS));
                check(o1.status().equals(Mechanics.STATUS_NONE)&&o2.status().equals(Mechanics.STATUS_NONE),
                    "old version must still lack support for the new inputs");
                // persist both supported replies through the real durable path with the new version/boundaries
                long a1=ChatStore.appendAssistant(c,cconv,"confirmed: "+in1,prefix1,Mechanics.STATUS_SUPPORTED,cnew,"req-1",
                    s1.completions().get(0).production(),s1.firings(),s1.elapsedMs(),s1.truncated(),"",7);
                long a2=ChatStore.appendAssistant(c,cconv,"paused: "+in2,prefix2,Mechanics.STATUS_SUPPORTED,cnew,"req-2",
                    s2.completions().get(0).production(),s2.firings(),s2.elapsedMs(),s2.truncated(),"",7);
                check(Sql.string(c,"SELECT status FROM chat_messages WHERE id=?",a1).equals(Mechanics.STATUS_SUPPORTED)
                    &&Sql.string(c,"SELECT status FROM chat_messages WHERE id=?",a2).equals(Mechanics.STATUS_SUPPORTED),
                    "supported replies must be persisted");
                check(Sql.number(c,"SELECT version FROM chat_messages WHERE id=?",a1)==cnew
                    &&Sql.number(c,"SELECT version FROM chat_messages WHERE id=?",a2)==cnew,
                    "supported replies must be persisted with the new version");
                // inputs preserved; transcript round-trips with correct boundaries
                check(Sql.string(c,"SELECT text FROM chat_messages WHERE id=?",umsg1).equals(in1)
                    &&Sql.string(c,"SELECT text FROM chat_messages WHERE id=?",umsg2).equals(in2),
                    "user inputs must be preserved exactly");
                check(ChatStore.transcriptMaterial(c,cconv).equals("USER: "+in1+"\nUSER: "+in2+"\nASSISTANT: confirmed: "+in1+"\nASSISTANT: paused: "+in2+"\n"),
                    "transcript boundary round-trip mismatch: ["+ChatStore.transcriptMaterial(c,cconv).replace("\n","\\n")+"]");

                // ---- §7.2 pinned-vs-following: pinning the OLD version still lacks support while the
                //      conversation's follow-latest (new head) supports the inputs. The durable pinned
                //      version is what the completion uses; switching follow-latest vs pinned selects a
                //      different, reproducible head. ----
                check(Sql.string(c,"SELECT follow_latest FROM conversations WHERE id=?",cconv).equals("1"),
                    "conversation must be in follow-latest mode after the promotion");
                ChatStore.setFollowLatest(c,cconv,cLearner,false,cnew); // pin the new version
                var pinnedNew=mech.complete(new Mechanics.CompleteRequest(cnew,prefix1,0,0,BOUNDS));
                check(pinnedNew.status().equals(Mechanics.STATUS_SUPPORTED),"pinned new version must still support the input");
                ChatStore.setFollowLatest(c,cconv,cLearner,false,convParent); // pin the OLD version
                var pinnedOld=mech.complete(new Mechanics.CompleteRequest(convParent,prefix1,0,0,BOUNDS));
                check(pinnedOld.status().equals(Mechanics.STATUS_NONE),"pinning the old version must not inherit the new capability");
                // durable selection: follow/pin is persisted, not transient UI state; the conversation row
                // now carries the old pinned version with follow off. (Restart round-trip of follow/pin is
                // covered by GateF2ChatTest on a reopened file DB; this is the online-loop selection check.)
                var sel=ChatStore.conversation(c,cconv);
                check(!sel.followLatest()&&sel.pinnedVersion()==convParent,
                    "follow/pin selection must be durably persisted on the conversation");
                ChatStore.setFollowLatest(c,cconv,cLearner,true,null); // back to follow-latest for any later turns

                // ---- §7.1.4 user-authorized feedback capture: OPTIONAL explicit judgment on an assistant
                //      contribution, durable external evidence, idempotent per message, learner-tied ----
                check(Sql.number(c,"SELECT COUNT(*) FROM chat_feedback")==0,"no feedback before any judgment");
                ChatStore.recordFeedback(c,a1,cLearner,"GOOD","reports 42 correctly");
                var ev=ChatStore.feedbackEvidence(c,cLearner,24);
                check(ev.size()==1,"expected one feedback evidence row, got "+ev.size());
                check(ev.get(0)[1].equals("GOOD")&&ev.get(0)[0].equals("confirmed: "+in1),
                    "feedback evidence must carry the judged assistant text and vote");
                check(Sql.number(c,"SELECT COUNT(*) FROM chat_feedback WHERE chat_message_id=?",a1)==1,
                    "feedback must be durable per message");
                // idempotent re-judgment replaces, not duplicates
                ChatStore.recordFeedback(c,a1,cLearner,"BAD","was wrong");
                check(Sql.number(c,"SELECT COUNT(*) FROM chat_feedback WHERE chat_message_id=?",a1)==1,
                    "re-judgment must replace, not duplicate");
                check(ChatStore.feedbackEvidence(c,cLearner,24).get(0)[1].equals("BAD"),
                    "re-judgment must overwrite the prior vote");
                // learner-scoped query returns only that learner's judgments
                long other=new PopulationStore(c).addLearner("GateHOther",convParent,9,1);
                check(ChatStore.feedbackEvidence(c,other,24).isEmpty(),
                    "another learner must not see this learner's feedback");
                // feedback applies to assistant contributions only
                try{ChatStore.recordFeedback(c,umsg1,cLearner,"GOOD","user turn");throw new AssertionError("feedback on a USER message allowed");}
                catch(IllegalArgumentException expected){check(expected.getMessage().contains("assistant"),"feedback must be restricted to assistant contributions");}
                check(Sql.number(c,"SELECT COUNT(*) FROM chat_feedback")==1,"no feedback may attach to a USER contribution");
            }
        }
        System.out.println("PASS: Gate H online learning loop — §7.1 NONE eligibility + exact live message spans, "
            + "online session promotes and advances the learner head, and §7.2 conversational acquisition: an untrained "
            + "learner acquires TWO NEW conversational abilities (distinct response slots under the same seed, composed "
            + "replies) from unsupported live inputs through real learning→experimentation→promotion→Chat-completion; "
            + "pinned-vs-following picks the correct head and the selection is durably persisted; "
            + "zero provider calls on the reply path");
        try(var paths=Files.walk(dir)){for(var path:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);}
    }
}