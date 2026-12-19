package dumbmachine;

import dumbmachine.author.OpenRouterAuthor;
import dumbmachine.corpus.*;
import dumbmachine.generation.Generator;
import dumbmachine.generation.SourceExport;
import dumbmachine.improvement.Improvement;
import dumbmachine.learning.EvidenceStore;
import dumbmachine.oracle.*;
import dumbmachine.persistence.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/** Gate E — source output (spec §7): a tiny REAL Java corpus (two class files sharing a skeleton,
 *  differing only in class-name and numeric-literal spans), scripted author discovery on the one
 *  canonical fragment/color/rule machine, generation of a NOVEL supported combination absent from
 *  the corpus, export of exact .java bytes reconstructed from the persisted derivation, and
 *  compilation of that known safe fixture with the locally available JDK. No domain-specific
 *  engine, no hard-coded results, no generated-program execution. */
public final class GateESourceTest {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}

    /** Deterministic fixture oracle: non-blank candidate material is valid. No paid inference. */
    private static final class PermissiveOracle implements Oracle {
        public String version(){return "fake/gate-e-v1";}
        public EvidenceStore.Observation judge(EvidenceStore.Query q){
            var j=q.candidate().isBlank()?EvidenceStore.Judgment.INVALID:EvidenceStore.Judgment.VALID;
            return new EvidenceStore.Observation(j,j.name(),version(),null,0,0,0L,0);
        }
    }

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-gate-e-");
        try{
            // ---- tiny real Java source corpus: shared skeleton, differing spans ----
            Path src=Files.createDirectory(dir.resolve("src"));
            final String alpha="package shapes;\npublic class Alpha {\n  int size() { return 7; }\n}\n";
            final String beta ="package shapes;\npublic class Beta {\n  int size() { return 9; }\n}\n";
            final byte[] aBytes=alpha.getBytes(StandardCharsets.UTF_8),bBytes=beta.getBytes(StandardCharsets.UTF_8);
            Files.write(src.resolve("Alpha.java"),aBytes);
            Files.write(src.resolve("Beta.java"),bBytes);
            Path conv=dir.resolve("conv.txt");
            Files.writeString(conv,"USER: hi\nASSISTANT: hello\n");
            long session;long unitColor;String novelAlpha,novelBeta;String[] base={""};
            try(var c=Database.open(dir.resolve("fixture.db"))){
                new FolderImporter(c).importFolder(src,p->{});
                new TranscriptImporter(c).importFile(conv,CorpusImporter.Split.TRAIN);
                check(Sql.number(c,"SELECT COUNT(*) FROM source_files")==2,"two Java source files expected");
                check(Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'")>0,"training sentences seeded by transcript");
                long fa=Sql.number(c,"SELECT id FROM source_files WHERE rel_path='Alpha.java'");
                long fb=Sql.number(c,"SELECT id FROM source_files WHERE rel_path='Beta.java'");
                int aCls=alpha.indexOf("Alpha"),aNum=alpha.indexOf("7"),bCls=beta.indexOf("Beta"),bNum=beta.indexOf("9");
                check(aCls>=0&&aNum>=0&&bCls>=0&&bNum>=0,"fixture spans not found");
                // Exact byte spans: "Alpha" (5) and "Beta" (4) are different class names; ends are
                // computed from the actual identifier lengths so the slice is byte-exact.
                int aClsEnd=aCls+"Alpha".length(),bClsEnd=bCls+"Beta".length();

                // ---- scripted discovery: one learning cycle over exact file byte spans ----
                var loop=new Improvement(c);
                session=loop.create(new Improvement.Config(1,"offline/scripted","fake/gate-e-v1",1,512,0,10,0,10,0,0,0,42,0));
                var calls=new AtomicInteger();
                var oracle=new PermissiveOracle();
                Improvement.Author author=prompt->{
                    check(calls.incrementAndGet()==1,"author dispatched "+calls.get()+" times");
                    var ns=Pattern.compile("exp-r(\\d+)-").matcher(prompt);
                    if(!ns.find())throw new AssertionError("experiment namespace missing from prompt");
                    base[0]="exp-r"+ns.group(1)+"-";
                    // Canonical production over exact shared literal material and two colored slots
                    // (class-name span, numeric-literal span), authored as JSON with escaped literals.
                    String clips="java-unit :: lit "+Json.quote("package shapes;\npublic class ")
                        +", slot @classname, lit "+Json.quote(" {\n  int size() { return ")
                        +", slot @literal, lit "+Json.quote("; }\n}\n")+" => @unit";
                    String proposal="""
                        {"explanation":"Source-span hypothesis: shared class skeleton with class-name and numeric-literal slots by exact byte offsets",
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
                var result=loop.run(session,author,oracle,()->false,p->{});
                check(result.state().equals("COMPLETE")&&result.finished()==1,"scripted learning did not complete: "+result);
                check(result.version()>1,"no promotion occurred");
                check(loop.cycles(session).stream().allMatch(x->x.outcome().equals("PROMOTED")),"cycle outcomes: "+loop.cycles(session));
                check(loop.progress(session).accounted()==0,"unexpected synthetic cost");
                unitColor=Sql.number(c,"SELECT id FROM colors WHERE name=?",base[0]+"unit");

                // ---- generation: novel supported combinations not present in the corpus ----
                novelAlpha=alpha.replace("return 7","return 9");
                novelBeta=beta.replace("return 9","return 7");
                check(!alpha.contains(novelAlpha.substring(novelAlpha.indexOf("return"))),"fixture already contains novel text");
                var gen=new Generator(c).generate(new Generator.Request(result.version(),42,64,4,1,24,1000,200,unitColor,List.of(),Map.of(),Duration.ofSeconds(30)));
                Set<String> units=new HashSet<>();Generator.Output novel=null;
                for(var o:gen.outputs()){
                    if(o.derivation()==null)continue;
                    String rec=SourceExport.reconstruct(c,o.derivation());
                    check(rec.equals(o.surface()),"derivation must reconstruct output byte-for-byte: "+o.surface());
                    units.add(o.surface());
                    if(o.surface().equals(novelAlpha))novel=o;
                }
                check(units.containsAll(Set.of(alpha,beta,novelAlpha,novelBeta)),
                    "canonical machine did not mix corpus spans into all four units: "+units.stream().map(x->x.replace("\n","\\n")).toList());
                check(novel!=null,"novel combination (Alpha class with the 9 literal) not generated");
                long prod=Sql.number(c,"SELECT id FROM productions WHERE name='java-unit'");
                check(Sql.number(c,"SELECT COUNT(*) FROM derivations WHERE version_id=? AND production_id=? AND fragment_id=?",result.version(),prod,novel.fragment())==1,
                    "novel output not produced by the canonical production");

                // ---- export the exact source bytes, then compile the known safe fixture ----
                Path out=Files.createDirectory(dir.resolve("export"));
                check(SourceExport.fileName(novel.surface()).equals("Alpha.java"),"file name not derived from class name");
                Path file=SourceExport.write(c,out,"Alpha.java",novel.derivation(),novel.surface());
                check(Arrays.equals(Files.readAllBytes(file),novelAlpha.getBytes(StandardCharsets.UTF_8)),
                    "exported .java bytes differ from the reconstructed source");

                // ---- E2 safe overwrite + encoding validation: refuse to silently clobber; re-export with authorization ----
                try{SourceExport.write(c,out,"Alpha.java",novel.derivation(),novel.surface());throw new AssertionError("unsafe overwrite allowed");}
                catch(IllegalStateException expectedOverwrite){check(expectedOverwrite.getMessage().contains("overwrite"),"overwrite refusal must be explicit: "+expectedOverwrite.getMessage());}
                check(Files.readAllBytes(file).length==novelAlpha.getBytes(StandardCharsets.UTF_8).length,
                    "refused overwrite must leave the existing file untouched");
                Path again=SourceExport.write(c,out,"Alpha.java",novel.derivation(),novel.surface(),true);
                check(Arrays.equals(Files.readAllBytes(again),novelAlpha.getBytes(StandardCharsets.UTF_8)),
                    "authorized overwrite must produce the exact source bytes");
                Path classes=Files.createDirectory(dir.resolve("classes"));
                compile(file,classes);
                check(Files.exists(classes.resolve("shapes").resolve("Alpha.class")),""); // path check fused in compile
                check(Files.readAllBytes(src.resolve("Alpha.java")).length==aBytes.length,"corpus file mutated at export time");
            }
            // ---- durability and no failed-hypothesis replay ----
            try(var c=Database.open(dir.resolve("fixture.db"))){
                var loop=new Improvement(c);
                var p=loop.progress(session);
                check(p.state().equals("COMPLETE")&&p.finished()==1,"session not durable: "+p);
                try{loop.run(session,x->{throw new AssertionError("author must not be re-dispatched");},new PermissiveOracle(),()->false,q->{});throw new AssertionError("completed session resumed");}
                catch(IllegalStateException expected){}
            }
        }finally{try(var paths=Files.walk(dir)){for(var path:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);}}
        System.out.println("PASS: real Java corpus, scripted discovery, novel generation, derivation-exact export, local JDK compile");
    }

    /** Compile one known safe .java fixture with the locally available JDK. Never run it. */
    private static void compile(Path source,Path outDir)throws Exception{
        Path javac=Path.of(System.getProperty("java.home"),"bin","javac");
        if(!Files.exists(javac))javac=Path.of(System.getProperty("java.home"),"..","bin","javac");
        if(!Files.exists(javac))javac=Path.of(System.getProperty("java.home"),"bin","javac.exe");
        if(!Files.exists(javac))throw new AssertionError("No local javac at JAVA_HOME");
        var pb=new ProcessBuilder(javac.toString(),"-encoding","UTF-8","-d",outDir.toString(),source.toString());
        pb.redirectErrorStream(true);
        var p=pb.start();
        String log=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8);
        check(p.waitFor()==0,"javac rejected the generated fixture:\n"+log+"\n---\n"+Files.readString(source));
        check(Files.exists(outDir.resolve("shapes").resolve("Alpha.class")),"javac produced no class file");
    }
}
