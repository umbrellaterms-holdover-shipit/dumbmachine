package dumbmachine;

import dumbmachine.author.AuthorContext;
import dumbmachine.author.OpenRouterAuthor;
import dumbmachine.corpus.*;
import dumbmachine.generation.ChatStore;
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

            // ---- 1) live contribution becomes scoped TRAIN evidence, deduplicated/idempotent ----
            check(Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'")==0,"no TRAIN sentence yet");
            ChatStore.materializeLiveAsTrain(c,learner,24);
            check(Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE surface=? AND split='TRAIN'",Tokenizer.normalize(liveText))==1,
                "live contribution must be materialized as a TRAIN sentence");
            ChatStore.materializeLiveAsTrain(c,learner,24); // second call must be a no-op (idempotent by surface)
            check(Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE surface=? AND split='TRAIN'",Tokenizer.normalize(liveText))==1,
                "materialization must be idempotent");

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
        }
        System.out.println("PASS: Gate H online learning loop — live contributions materialized as scoped TRAIN evidence, "
            + "online session promotes and advances the learner head, Chat follow-latest reads the improved version");
        try(var paths=Files.walk(dir)){for(var path:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);}
    }
}