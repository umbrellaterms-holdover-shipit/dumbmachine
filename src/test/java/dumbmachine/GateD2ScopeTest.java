package dumbmachine;

import dumbmachine.author.AuthorContext;
import dumbmachine.author.OpenRouterAuthor;
import dumbmachine.corpus.*;
import dumbmachine.improvement.Improvement;
import dumbmachine.learning.EvidenceStore;
import dumbmachine.oracle.*;
import dumbmachine.persistence.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/** Gate D2 — real corpus scope + criterion selection (spec §8/D2). Source-only and conversation-only
 *  learning must be usable even with NO legacy English TRAIN sentences, sampling must reach beyond the
 *  first file, source queries must use the selected criterion (never silently the natural-English prompt),
 *  distinct criteria must not reuse incompatible judgments, and TEST material must not be acquired.
 *  Deterministic offline injected author/evaluator; no paid inference. */
public final class GateD2ScopeTest {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}

    private static final class PermissiveOracle implements Oracle {
        public String version(){return "fake/gate-d2-v1";}
        public EvidenceStore.Observation judge(EvidenceStore.Query q){
            var j=q.candidate().isBlank()?EvidenceStore.Judgment.INVALID:EvidenceStore.Judgment.VALID;
            return new EvidenceStore.Observation(j,j.name(),version(),null,0,0,0L,0);
        }
    }

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-gate-d2-");
        try{
            // ---- tiny REAL Java source corpus, NO transcript: zero English TRAIN sentences ----
            Path src=Files.createDirectory(dir.resolve("src"));
            final String alpha="package shapes;\npublic class Alpha {\n  int size() { return 7; }\n}\n";
            final String beta ="package shapes;\npublic class Beta {\n  int size() { return 9; }\n}\n";
            Files.write(src.resolve("Alpha.java"),alpha.getBytes(StandardCharsets.UTF_8));
            Files.write(src.resolve("Beta.java"),beta.getBytes(StandardCharsets.UTF_8));

            // conversation corpus, separate database so English sentences stay out of the source test
            Path convDir=Files.createTempDirectory("dm-gate-d2-conv-");
            try(var c=Database.memory()){
                // ---- 1) source-only usable with no legacy English sentences ----
                new FolderImporter(c).importFolder(src,p->{});
                check(Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'")==0,
                    "source-only fixture must not seed any English TRAIN sentences");
                check(Sql.number(c,"SELECT COUNT(*) FROM source_files")==2,"two source files imported");
                check(Improvement.scopeTrainingCount(c,AuthorContext.Scope.SOURCE)==2,"source scope count");
                check(Improvement.scopeTrainingCount(c,AuthorContext.Scope.CONVERSATION)==0,"no conversation sources yet");

                // ---- 2) author context is scope-aware: source material, not English sentences ----
                long parent=Sql.insert(c,"INSERT INTO grammar_versions(label,sealed) VALUES('root',1) RETURNING id");
                String ctx=AuthorContext.build(c,999,parent,0,42,AuthorContext.Scope.SOURCE);
                check(ctx.contains("Corpus scope: SOURCE"),"scope not declared in author context");
                check(ctx.contains("package shapes")&&ctx.contains("public class"),"source material missing from SOURCE context");
                check(!ctx.contains("sentence "),"SOURCE context must not sample English sentence rows");

                // ---- 3) criterion selection flows to the experiment and queries ----
                var queue=new OracleQueue(c);
                long exp=queue.create(parent,List.of("int size() { return 7; }"),
                    new OracleQueue.Config("fake/gate-d2-v1",2,0,0,"RANDOM",2,Criteria.SOURCE),42,false);
                check(queue.config(exp).criterion().equals(Criteria.SOURCE),"selected criterion not persisted on the experiment");
                long qid=Sql.number(c,"SELECT id FROM queries WHERE kind='composition' AND candidate='int size() { return 7; }' AND criterion=?",Criteria.SOURCE);
                check(qid!=0,"query not created under the selected source criterion");
                check(Sql.number(c,"SELECT COUNT(*) FROM queries WHERE kind='composition' AND candidate='int size() { return 7; }' AND criterion=?",Criteria.ENGLISH)==0,
                    "a source query must never be silently recorded under the natural-English criterion");

                // ---- 4) distinct criteria never reuse incompatible judgments ----
                var evidence=new EvidenceStore(c);
                var qA=evidence.query(new EvidenceStore.Query("composition","red dogs run","",Criteria.ENGLISH,"fake/x"));
                var qB=evidence.query(new EvidenceStore.Query("composition","red dogs run","",Criteria.SOURCE,"fake/x"));
                check(qA!=qB,"the same surface under two criteria must be two distinct queries");
                check(evidence.record(qA,new EvidenceStore.Observation(EvidenceStore.Judgment.VALID,"ok","p",null,0,0,0L,0)),"record A");
                check(evidence.record(qB,new EvidenceStore.Observation(EvidenceStore.Judgment.INVALID,"no","p",null,0,0,0L,0)),"record B");
                check(evidence.judgment(qA).orElseThrow().equals(EvidenceStore.Judgment.VALID),"criterion A judgment lost");
                check(evidence.judgment(qB).orElseThrow().equals(EvidenceStore.Judgment.INVALID),"criterion B judgment must stay independent");

                // ---- 5) TEST material is never acquired ----
                Sql.update(c,"INSERT INTO sentences(surface,split) VALUES('heldout secret material','TEST')");
                check(dumbmachine.evaluation.Benchmark.heldoutMaterial(c,"heldout secret material"),"TEST English material must be held out");
                long heldExp=queue.create(parent,List.of("heldout secret material","red dogs run"),
                    new OracleQueue.Config("fake/gate-d2-v1",2,0,0,"RANDOM",2,Criteria.ENGLISH),42,false);
                check(Sql.number(c,"SELECT COUNT(*) FROM experiment_candidates ec JOIN queries q ON q.id=ec.query_id WHERE ec.experiment_id=? AND q.candidate='heldout secret material'",heldExp)==0,
                    "TEST material must never enter the acquisition queue");

                // ---- 6) conversation-only scope: author context samples conversations, not English ----
                Files.writeString(convDir.resolve("conv.txt"),"USER: hi\nASSISTANT: hello\n");
                new TranscriptImporter(c).importFile(convDir.resolve("conv.txt"),CorpusImporter.Split.TRAIN);
                check(Improvement.scopeTrainingCount(c,AuthorContext.Scope.CONVERSATION)==1,"conversation scope count");
                String cctx=AuthorContext.build(c,999,parent,0,7,AuthorContext.Scope.CONVERSATION);
                check(cctx.contains("Corpus scope: CONVERSATION"),"conversation scope not declared");
                check(cctx.contains("Conversation TRAIN contributions"),"conversation material missing from CONVERSATION context");
                check(!cctx.contains("package shapes"),"CONVERSATION context must not sample source files");

                // ---- 7) a full source-only learning session promotes with the selected criterion ----
                runSourceSession(c,parent,src);
            }
            System.out.println("PASS: D2 corpus scope + criterion selection — source/conversation usable with no English, criteria isolated, TEST held out");
        }finally{try(var paths=Files.walk(dir)){for(var path:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);}}
    }

    /** Scripted author discovery over the real source corpus in the SOURCE scope; must promote. The author
 *  is dispatched with the source-scope context and authors the canonical skeleton production over exact
 *  file byte spans (class-name and numeric-literal slots), mirroring Gate E. */
    private static void runSourceSession(Connection c,long parent,Path sourceDir)throws Exception{
        final String alpha="package shapes;\npublic class Alpha {\n  int size() { return 7; }\n}\n";
        final String beta ="package shapes;\npublic class Beta {\n  int size() { return 9; }\n}\n";
        long fa=Sql.number(c,"SELECT id FROM source_files WHERE rel_path='Alpha.java'");
        long fb=Sql.number(c,"SELECT id FROM source_files WHERE rel_path='Beta.java'");
        int aCls=alpha.indexOf("Alpha"),aNum=alpha.indexOf("7"),bCls=beta.indexOf("Beta"),bNum=beta.indexOf("9");
        int aClsEnd=aCls+"Alpha".length(),bClsEnd=bCls+"Beta".length();
        var loop=new Improvement(c);
        long session=loop.create(new Improvement.Config(parent,"offline/scripted","fake/gate-d2-v1",1,512,0,10,0,10,0,0,0,42,0),null,AuthorContext.Scope.SOURCE,Criteria.SOURCE);
        final String[] base={""};
        var calls=new AtomicInteger();
        Improvement.Author author=prompt->{
            check(calls.incrementAndGet()==1,"author dispatched "+calls.get()+" times");
            check(prompt.contains("Corpus scope: SOURCE"),"author prompt lost the scope");
            var ns=Pattern.compile("exp-r(\\d+)-").matcher(prompt);
            if(!ns.find())throw new AssertionError("experiment namespace missing from prompt");
            base[0]="exp-r"+ns.group(1)+"-";
            String clips="java-unit :: lit "+Json.quote("package shapes;\npublic class ")
                +", slot @classname, lit "+Json.quote(" {\n  int size() { return ")
                +", slot @literal, lit "+Json.quote("; }\n}\n")+" => @unit";
            String proposal="""
                {"explanation":"D2 source-scope hypothesis over exact file byte spans",
                 "colors":[{"alias":"classname","name":"%sclassname","description":"declared class name"},
                           {"alias":"literal","name":"%sliteral","description":"numeric literal"},
                           {"alias":"unit","name":"%sunit","description":"complete compilation unit"}],
                 "spans":[{"alias":"ca","file":%d,"start":%d,"end":%d},{"alias":"cb","file":%d,"start":%d,"end":%d},
                          {"alias":"na","file":%d,"start":%d,"end":%d},{"alias":"nb","file":%d,"start":%d,"end":%d}],
                 "memberships":[{"fragment":"ca","color":"classname"},{"fragment":"cb","color":"classname"},
                                {"fragment":"na","color":"literal"},{"fragment":"nb","color":"literal"}],
                 "rules":[{"name":"java-unit","clips":%s}],
                 "remove":[],"retract":[]}
                """.formatted(base[0],base[0],base[0],fa,aCls,aClsEnd,fb,bCls,bClsEnd,fa,aNum,aNum+1,fb,bNum,bNum+1,Json.quote(clips));
            return new OpenRouterAuthor.Reply(proposal,0,0,0L,null);
        };
        var result=loop.run(session,author,new PermissiveOracle(),()->false,p->{});
        check(result.state().equals("COMPLETE")&&result.finished()==1,"source-scope session did not complete: "+result);
        check(result.version()>parent,"no promotion in the selected scope");
        check(loop.cycles(session).stream().allMatch(x->x.outcome().equals("PROMOTED")),"cycle outcomes: "+loop.cycles(session));
        // every query raised during the promotion was judged under the selected source criterion
        check(Sql.number(c,"SELECT COUNT(*) FROM queries q JOIN oracle_attempts a ON a.query_id=q.id JOIN experiments e ON e.id=a.experiment_id WHERE q.criterion=?",Criteria.SOURCE)>0,
            "promoted source session must raise queries under the source criterion");
        check(Sql.number(c,"SELECT COUNT(*) FROM queries q JOIN oracle_attempts a ON a.query_id=q.id JOIN experiments e ON e.id=a.experiment_id WHERE q.criterion=?",Criteria.ENGLISH)==0,
            "source session must never raise queries under the natural-English criterion");
    }
}