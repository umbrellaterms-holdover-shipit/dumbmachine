package dumbmachine;

import dumbmachine.author.AuthorContext;
import dumbmachine.author.AuthorStore;
import dumbmachine.author.OpenRouterAuthor;
import dumbmachine.author.Proposal;
import dumbmachine.corpus.*;
import dumbmachine.evaluation.Benchmark;
import dumbmachine.generation.Generator;
import dumbmachine.improvement.Improvement;
import dumbmachine.learning.EvidenceStore;
import dumbmachine.oracle.*;
import dumbmachine.persistence.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/** Gate D: learner proposals carry exact corpus spans (source-file byte ranges and conversation
 *  contributions) resolved to exact-material literal fragments, composed by the one canonical
 *  production machine, with heldout-safe matched experiments and no failed-hypothesis replay. */
public final class GateDLearningTest {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}

    /** Deterministic fixture oracle: a fixed promise set, no paid inference. */
    private static final class GateOracle implements Oracle {
        private final String version;
        private final Set<String> valid;
        GateOracle(Set<String> valid){this.version="fake/gate-d-v1";this.valid=valid;}
        public String version(){return version;}
        public EvidenceStore.Observation judge(EvidenceStore.Query q){
            var j=valid.contains(q.candidate())?EvidenceStore.Judgment.VALID:EvidenceStore.Judgment.INVALID;
            return new EvidenceStore.Observation(j,j.name(),version(),null,0,0,0L,0);
        }
    }

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-gate-d-");
        try{
            Path lines=dir.resolve("train.txt"),db=dir.resolve("fixture.db");
            Files.writeString(lines,"red dogs run\nblue cats sleep\n");
            Path src=Files.createDirectory(dir.resolve("src"));
            final String a="alpha 7\nbeta\n",b="alpha 9\ngamma\n";
            Files.writeString(src.resolve("a.txt"),a);
            Files.writeString(src.resolve("b.txt"),b);
            Path conv=dir.resolve("conv.txt");
            Files.writeString(conv,"USER: set left to 3\nASSISTANT: left is 3\nUSER: set right to 5\nASSISTANT: right is 5\n");
            long session;
            try(var c=Database.open(db)){
                new CorpusImporter(c).importFile(lines,CorpusImporter.Split.TRAIN);
                new FolderImporter(c).importFolder(src,p->{});
                new TranscriptImporter(c).importFile(conv,CorpusImporter.Split.TRAIN);
                check(Sql.number(c,"SELECT COUNT(*) FROM source_files")==2,"two source files expected");
                check(Sql.number(c,"SELECT COUNT(*) FROM archive_messages")==4,"four contributions expected");
                check(Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'")>0,"training sentences seeded by transcript");

                // Exact holdout material: a TEST-corpus source span whose decoded surface equals a
                // later generated composition (immutable final holdout; never sampled or queued).
                byte[] holdBytes="alpha 7".getBytes(StandardCharsets.UTF_8);
                long hold=Sql.insert(c,"INSERT INTO corpus_sources(name,digest,split,kind) VALUES('hold','hold-manifest','TEST','FOLDER') RETURNING id");
                long hf=Sql.insert(c,"INSERT INTO source_files(source_id,rel_path,digest,size,encoding,bytes) VALUES(?,'hold.txt','hold-bytes',?,?,?) RETURNING id",hold,holdBytes.length,"UTF-8",holdBytes);
                Sql.update(c,"INSERT INTO source_spans(file_id,start_offset,end_offset,surface) VALUES(?,?,?,?)",hf,0L,(long)holdBytes.length,"alpha 7");

                long fa=Sql.number(c,"SELECT id FROM source_files WHERE rel_path='a.txt'");
                long fb=Sql.number(c,"SELECT id FROM source_files WHERE rel_path='b.txt'");
                byte[] ab=a.getBytes(StandardCharsets.UTF_8),bb=b.getBytes(StandardCharsets.UTF_8);
                check(new String(ab,6,1,StandardCharsets.UTF_8).equals("7")&&new String(bb,6,1,StandardCharsets.UTF_8).equals("9"),"fixture byte offsets wrong");

                // ---- Proposal contract: file byte ranges and message contributions ----
                var forms=Proposal.parse("""
                    {"explanation":"x","colors":[{"alias":"c","name":"n","description":"d"}],"spans":[{"alias":"fa","file":7,"start":0,"end":5},{"alias":"mv","message":9}],"memberships":[{"fragment":"fa","color":"c"}],"rules":[],"remove":[]}""");
                check(forms.spans().get(0).isFile()&&forms.spans().get(1).isMessage(),"span forms not parsed");
                try{Proposal.parse("{\"explanation\":\"x\",\"colors\":[{\"alias\":\"c\",\"name\":\"n\",\"description\":\"d\"}],\"spans\":[{\"alias\":\"bad\",\"file\":7,\"start\":5,\"end\":5}],\"memberships\":[{\"fragment\":\"bad\",\"color\":\"c\"}],\"rules\":[],\"remove\":[]}");throw new AssertionError("empty source span accepted");}
                catch(IllegalArgumentException expected){}
                try{Proposal.parse("{\"explanation\":\"x\",\"colors\":[{\"alias\":\"c\",\"name\":\"n\",\"description\":\"d\"}],\"spans\":[{\"alias\":\"bad\",\"message\":-1}],\"memberships\":[{\"fragment\":\"bad\",\"color\":\"c\"}],\"rules\":[],\"remove\":[]}");throw new AssertionError("negative message id accepted");}
                catch(IllegalArgumentException expected){}

                // ---- stage() resolves file spans to exact source_spans and literal fragments ----
                long mLeft=Sql.number(c,"SELECT id FROM archive_messages WHERE text='set left to 3'");
                long mRight=Sql.number(c,"SELECT id FROM archive_messages WHERE text='set right to 5'");
                var store=new AuthorStore(c);
                long begin=store.begin(1,"offline",AuthorContext.build(c,1,0));
                String unitProposal="""
                    {"explanation":"Exact corpus spans: source byte ranges and conversation contributions on one production machine","colors":[
                      {"alias":"alpha","name":"exp-alpha","description":"leading keyword"},
                      {"alias":"num","name":"exp-num","description":"numeric literal"},
                      {"alias":"ask","name":"exp-ask","description":"user request"},
                      {"alias":"line","name":"exp-line","description":"composed output"}],
                     "spans":[
                      {"alias":"fa1","file":%d,"start":0,"end":5},{"alias":"fa2","file":%d,"start":0,"end":5},
                      {"alias":"n1","file":%d,"start":6,"end":7},{"alias":"n2","file":%d,"start":6,"end":7},
                      {"alias":"m1","message":%d},{"alias":"m2","message":%d}],
                     "memberships":[
                      {"fragment":"fa1","color":"alpha"},{"fragment":"fa2","color":"alpha"},
                      {"fragment":"n1","color":"num"},{"fragment":"n2","color":"num"},
                      {"fragment":"m1","color":"ask"},{"fragment":"m2","color":"ask"}],
                     "rules":[
                      {"name":"combine-file","clips":"combine-file :: slot @alpha, lit \\\" \\\", slot @num => @line"},
                      {"name":"combine-ask","clips":"combine-ask :: slot @ask, lit \\\" => \\\", slot @alpha => @line"}],
                     "remove":[],"retract":[]}
                    """.formatted(fa,fb,fa,fb,mLeft,mRight);
                store.complete(begin,unitProposal,0,0,0L,null);
                long trial=store.stage(begin);
                // Literal fragments dedupe by material: both 'alpha' spans resolve to one fragment,
                // so the six expressed memberships collapse to five distinct (fragment,color) rows.
                check(Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=?",trial)==5,"stage membership count wrong");
                check(Sql.number(c,"SELECT COUNT(*) FROM source_spans WHERE file_id=? AND start_offset=0 AND end_offset=5 AND surface='alpha'",fa)==1,"file span provenance missing");
                check(Sql.number(c,"SELECT COUNT(*) FROM source_spans WHERE file_id=? AND start_offset=6 AND end_offset=7 AND surface='7'",fa)==1,"numeric span provenance missing");
                check(Sql.number(c,"SELECT COUNT(*) FROM fragments f JOIN version_memberships vm ON vm.fragment_id=f.id WHERE vm.version_id=? AND f.surface='alpha'",trial)!=0,"file slice not carried as exact fragment material");
                check(Sql.number(c,"SELECT COUNT(*) FROM fragments f JOIN version_memberships vm ON vm.fragment_id=f.id WHERE vm.version_id=? AND f.surface='set left to 3'",trial)!=0,"message text not carried as exact fragment material");
                check(Sql.number(c,"SELECT COUNT(*) FROM version_productions vp JOIN productions p ON p.id=vp.production_id WHERE vp.version_id=?",trial)==2,"canonical rules not staged");

                // Reject out-of-range byte offsets and unknown messages with plain errors.
                long bad=store.begin(1,"offline","x");
                store.complete(bad,"{\"explanation\":\"x\",\"colors\":[],\"spans\":[{\"alias\":\"bad\",\"file\":"+fa+",\"start\":0,\"end\":999}],\"memberships\":[],\"rules\":[],\"remove\":[]}",0,0,0L,null);
                try{store.stage(bad);throw new AssertionError("out-of-range source span staged");}
                catch(IllegalArgumentException expected){}
                long missing=store.begin(1,"offline","x");
                store.complete(missing,"{\"explanation\":\"x\",\"colors\":[],\"spans\":[{\"alias\":\"mm\",\"message\":999999}],\"memberships\":[],\"rules\":[],\"remove\":[]}",0,0,0L,null);
                try{store.stage(missing);throw new AssertionError("unknown message staged");}
                catch(IllegalArgumentException expected){}

                // ---- Transcript serialization: stable, reversible, escaped collisions ----
                var ordered=new ArrayList<ConversationArchive.Message>();
                try(var q=Sql.prepare(c,"SELECT am.role,am.text FROM archive_message_occurrences ao JOIN archive_messages am ON am.id=ao.message_id JOIN corpus_sources cs ON cs.id=ao.source_id WHERE cs.kind='TRANSCRIPT' ORDER BY ao.ordinal");var r=q.executeQuery()){
                    while(r.next())ordered.add(new ConversationArchive.Message("t","c","0",r.getString(1),r.getString(2)));
                }
                check(ordered.size()==4,"ordered contributions expected");
                var restored=Transcripts.restore(Transcripts.serialize(ordered));
                check(restored.size()==4&&restored.get(0).equals(new Transcripts.Turn("user","set left to 3"))
                    &&restored.get(3).equals(new Transcripts.Turn("assistant","right is 5")),"serialize/restore mismatch");
                var tricky=Transcripts.serializeTurns(List.of(new Transcripts.Turn("user","pre\u0001U\u0001mid\u0001post"),new Transcripts.Turn("assistant","ok")));
                var back=Transcripts.restore(tricky);
                check(back.size()==2&&back.get(0).text().equals("pre\u0001U\u0001mid\u0001post"),"escaped contribution not restored exactly");
                try{Transcripts.restore("USER: raw text");throw new AssertionError("malformed transcript accepted");}
                catch(IllegalArgumentException expected){}

                // ---- Author context documents source and conversation corpora ----
                String context=AuthorContext.build(c,999,1,0,42);
                check(context.contains("source file "+fa)&&context.contains("msg "+mRight),"author context lacks source/conversation sampling");
                check(context.contains("BYTE offsets")&&context.contains("boundary material"),"author context lacks span documentation");

                // ---- Benchmark accepts exact material and treats TEST source spans as holdout ----
                var bench=new Benchmark(c);
                var bcfg=new Benchmark.Config(1,null,7,64,4,2,24,1000,200,10,Duration.ofSeconds(30),new OracleQueue.Config("fake/gate-d-v1",0,0,0,"RANDOM",4));
                long run=bench.register(bcfg,List.of("alpha 7","alpha 7\n\tbeta"),3,2,1,0,0,false);
                var m=bench.read(run);
                check(m.eligible()==1&&m.heldoutHits()==1&&m.heldoutTotal()==1,"holdout across source spans wrong: "+m);
                check(m.novelty()==1.0,"exact materials not marked novel: "+m);
                check(Sql.number(c,"SELECT COUNT(*) FROM queries WHERE kind='composition' AND candidate=?","alpha 7\n\tbeta")==1,"exact material not preserved byte-for-byte");
                check(Sql.number(c,"SELECT COUNT(*) FROM queries WHERE kind='composition' AND candidate=?","alpha 7")==0,"heldout surface entered the acquisition queue");
                try{bench.register(bcfg,List.of(" \t "),0,0,0,false);throw new AssertionError("blank surface accepted");}
                catch(SQLException expected){}
                try{bench.register(bcfg,List.of("x".repeat(4097)),0,0,0,false);throw new AssertionError("oversized surface accepted");}
                catch(SQLException expected){}

                // ---- Full learning loop: file-span discovery then conversation-span generalization ----
                var loop=new Improvement(c);
                session=loop.create(new Improvement.Config(1,"offline/scripted","fake/gate-d-v1",2,512,0,10,0,10,0,0,0,42,0));
                var calls=new AtomicInteger();
                long[] firstRunId={0};
                var oracle=new GateOracle(Set.of("alpha 7","alpha 9","set left to 3 => alpha","set right to 5 => alpha"));
                Improvement.Author author=prompt->{
                    int call=calls.incrementAndGet();
                    var ns=Pattern.compile("exp-r(\\d+)-").matcher(prompt);
                    if(!ns.find())throw new AssertionError("experiment namespace missing from prompt");
                    String n="exp-r"+ns.group(1)+"-";
                    if(call==1){
                        firstRunId[0]=Long.parseLong(ns.group(1));
                        String p1="""
                            {"explanation":"File-span hypothesis: leading keyword and numeric literal by exact byte offsets","colors":[
                              {"alias":"alpha","name":"%salpha","description":"leading keyword"},
                              {"alias":"num","name":"%snum","description":"numeric literal"},
                              {"alias":"line","name":"%sline","description":"complete line"}],
                             "spans":[
                              {"alias":"fa1","file":%d,"start":0,"end":5},{"alias":"fa2","file":%d,"start":0,"end":5},
                              {"alias":"n1","file":%d,"start":6,"end":7},{"alias":"n2","file":%d,"start":6,"end":7}],
                             "memberships":[{"fragment":"fa1","color":"alpha"},{"fragment":"fa2","color":"alpha"},{"fragment":"n1","color":"num"},{"fragment":"n2","color":"num"}],
                             "rules":[{"name":"combine-file","clips":"combine-file :: slot @alpha, lit \\\" \\\", slot @num => @line"}],
                             "remove":[],"retract":[]}
                            """.formatted(n,n,n,fa,fb,fa,fb);
                        return new OpenRouterAuthor.Reply(p1,0,0,0L,null);
                    }
                    // Second corpus kind: conversation contributions, composed with the file color of
                    // the first cycle by its numeric id (the prompt lists parent colors by ID).
                    long fileAlpha=Sql.number(c,"SELECT id FROM colors WHERE name=?",("exp-r"+firstRunId[0]+"-alpha"));
                    String p2="""
                        {"explanation":"Conversation-span hypothesis: user requests compose with the discovered file keyword","colors":[
                          {"alias":"ask","name":"%sask","description":"user request"},
                          {"alias":"answer","name":"%sanswer","description":"reply line"}],
                         "spans":[{"alias":"s1","message":%d},{"alias":"s2","message":%d}],
                         "memberships":[{"fragment":"s1","color":"ask"},{"fragment":"s2","color":"ask"}],
                         "rules":[{"name":"combine-msg","clips":"combine-msg :: slot @ask, lit \\\" => \\\", slot %d => @answer"}],
                         "remove":[],"retract":[]}
                        """.formatted(n,n,mLeft,mRight,fileAlpha);
                    return new OpenRouterAuthor.Reply(p2,0,0,0L,null);
                };
                var result=loop.run(session,author,oracle,()->false,p->{});
                check(result.state().equals("COMPLETE")&&result.finished()==2,"scripted learning did not complete: "+result);
                check(calls.get()==2,"author invoked "+calls.get()+" times");
                check(result.version()>1,"no promotion occurred");
                check(loop.cycles(session).stream().allMatch(x->x.outcome().equals("PROMOTED")),"cycle outcomes: "+loop.cycles(session));
                check(loop.progress(session).accounted()==0,"unexpected synthetic cost");
                // The promoted grammar reconstructs the exact compositions from the canonical machine.
                Set<String> outputs=new HashSet<>();
                var gen=new Generator(c).generate(new Generator.Request(result.version(),42,64,4,2,24,1000,200,0,List.of(),Map.of(),Duration.ofSeconds(30)),Set.of(),true);
                for(var o:gen.outputs())if(o.derivation()!=null)outputs.add(o.surface());
                check(outputs.containsAll(Set.of("alpha 7","alpha 9","set left to 3 => alpha","set right to 5 => alpha")),
                    "generated exact compositions missing: "+outputs);
            }
            try(var c=Database.open(db)){
                var loop=new Improvement(c);
                var p=loop.progress(session);
                check(p.state().equals("COMPLETE")&&p.finished()==2,"session not durable: "+p);
                check(loop.cycles(session).size()==2,"cycle history not durable");
                // No failed-hypothesis replay: a completed session refuses to resume.
                try{loop.run(session,x->{throw new AssertionError("author must not be re-dispatched");},new GateOracle(Set.of()),()->false,p2->{});throw new AssertionError("Completed session resumed");}
                catch(IllegalStateException expected){}
            }
        }finally{try(var paths=Files.walk(dir)){for(var path:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);}}
        System.out.println("PASS: exact source/conversation spans, canonical productions, heldout-safe matched learning, no failed-hypothesis replay");
    }
}
