package dumbmachine;

import dumbmachine.corpus.*;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** Gate B — lossless corpus snapshots, exact arbitrary spans, reversible segmentation, ordered
 *  transcript ingestion and encoding/secret handling. Pure Java; no CLIPS or provider. */
public final class SourceCorpusTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static String textOf(byte[] bytes){return new String(bytes,StandardCharsets.UTF_8);}

    private static void folderLosslessAndSpans()throws Exception{
        Path root=Files.createTempDirectory("dm-src-");
        try{
            String alpha="class Alpha {\r\n  // \uD83D\uDE80 h\u00E9llo w\u00F6rld\r\n  static int total = 3 * 7;\t// tab\r\n  String  gap   = \"a  b\";  // repeated spaces\r\n}\r\n";
            String beta="public class Beta {\n\tint x = 1;\n}\n";
            String ws="\t  \r\n  ";
            Path alphaPath=root.resolve("src/Alpha.java"),betaPath=root.resolve("src/Beta.java"),
                blankPath=root.resolve("src/blank.txt"),wsPath=root.resolve("src/ws.txt"),
                utf16Path=root.resolve("src/utf16.txt"),malformedPath=root.resolve("src/malformed.bin");
            Files.createDirectories(root.resolve("src"));
            Files.write(alphaPath,alpha.getBytes(StandardCharsets.UTF_8));
            Files.write(betaPath,beta.getBytes(StandardCharsets.UTF_8));
            Files.write(blankPath,new byte[0]);
            Files.write(wsPath,ws.getBytes(StandardCharsets.UTF_8));
            byte[] utf16=concat(new byte[]{(byte)0xFF,(byte)0xFE},"h\u00E9llo w\u00F6rld\n".getBytes(StandardCharsets.UTF_16LE));
            Files.write(utf16Path,utf16);
            Files.write(malformedPath,new byte[]{0x63,0x6C,0x61,0x73,0x73,(byte)0xFF,(byte)0xFE,0x00});
            // Secret files must never be snapshotted or previewed.
            Files.write(root.resolve("src/.env"),"TOKEN=xx\n".getBytes(StandardCharsets.UTF_8));
            Files.write(root.resolve("src/id_rsa"),"PRIVATE\n".getBytes(StandardCharsets.UTF_8));
            Files.createDirectories(root.resolve("src/creds"));
            Files.write(root.resolve("src/creds/app.key"),"KEY\n".getBytes(StandardCharsets.UTF_8));
            // VCS/build contents are not material.
            Files.createDirectories(root.resolve("src/.git"));
            Files.write(root.resolve("src/.git/config"),"[core]\n".getBytes(StandardCharsets.UTF_8));
            Files.createDirectories(root.resolve("src/target"));
            Files.write(root.resolve("src/target/X.class"),new byte[]{(byte)0xCA,(byte)0xFE,(byte)0xBA,(byte)0xBE});

            try(var c=Database.memory()){
                var result=new FolderImporter(c).importFolder(root,p->{});
                check(!result.alreadyImported(),"fresh folder must import");
                check(result.progress().files()==6,"expected 6 importable files, got "+result.progress().files());
                check(result.progress().secretsSkipped()==3,"expected 3 secret files skipped, got "+result.progress().secretsSkipped());
                var files=new SourceFiles(c).files(result.sourceId());
                check(files.size()==6,"source_files count "+files.size());
                // Lossless: exact bytes survive.
                for(var f:files){
                    byte[] original;
                    if(f.relPath().equals("src/Alpha.java"))original=alpha.getBytes(StandardCharsets.UTF_8);
                    else if(f.relPath().equals("src/Beta.java"))original=beta.getBytes(StandardCharsets.UTF_8);
                    else if(f.relPath().equals("src/blank.txt"))original=new byte[0];
                    else if(f.relPath().equals("src/ws.txt"))original=ws.getBytes(StandardCharsets.UTF_8);
                    else if(f.relPath().equals("src/utf16.txt"))original=utf16;
                    else original=new byte[]{0x63,0x6C,0x61,0x73,0x73,(byte)0xFF,(byte)0xFE,0x00};
                    check(Arrays.equals(new SourceFiles(c).bytes(f.id()),original),"bytes not lossless for "+f.relPath());
                    check(f.size()==original.length,"size mismatch "+f.relPath());
                }
                // Encoding labels.
                Map<String,String> labels=new HashMap<>();
                for(var f:files)labels.put(f.relPath(),f.encoding());
                check(labels.get("src/Alpha.java").equals("UTF-8"),"alpha encoding "+labels.get("src/Alpha.java"));
                check(labels.get("src/utf16.txt").equals("UTF-16LE"),"utf16 encoding "+labels.get("src/utf16.txt"));
                check(labels.get("src/malformed.bin").equals("UNSUPPORTED"),"malformed encoding "+labels.get("src/malformed.bin"));
                // Exact text decode preserves CRLF/tabs/repeated spaces/Unicode.
                var sf=new SourceFiles(c);
                SourceFiles.FileRow alphaRow=byPath(files,"src/Alpha.java");
                check(sf.text(alphaRow.id()).equals(alpha),"exact alpha text lost:\n"+sf.text(alphaRow.id()).replace("\r","\\r").replace("\n","\\n"));
                var utf16Row=byPath(files,"src/utf16.txt");
                check(sf.text(utf16Row.id()).equals("h\u00E9llo w\u00F6rld\n"),"utf16 text "+sf.text(utf16Row.id()));
                SourceFiles.FileRow malformed=byPath(files,"src/malformed.bin");
                check(sf.text(malformed.id()).contains("class"),"unsupported preview missing text");
                // Reversible segmentation: contiguous, exact cover, exact rejoin.
                String kind=Sql.string(c,"SELECT kind FROM corpus_sources WHERE id=?",result.sourceId());
                check(kind.equals("FOLDER"),"folder kind "+kind);
                verifySegments(sf,files);
                // Exact arbitrary span across a child boundary (multiline incl. CRLF + Unicode).
                byte[] all=alpha.getBytes(StandardCharsets.UTF_8);
                String subA="  static int total = 3 * 7;\t// tab\r\n  String  gap";
                byte[] needle=subA.getBytes(StandardCharsets.UTF_8);
                int start=indexOf(all,needle),end=start+needle.length;
                long span=sf.registerSpan(alphaRow.id(),start,end);
                byte[] slice=sf.sliceBytes(alphaRow.id(),start,end);
                check(Arrays.equals(slice,Arrays.copyOfRange(all,start,end)),"arbitrary span slice mismatch");
                check(sf.sliceText(alphaRow.id(),start,end).equals(subA),"arbitrary span text mismatch: got <"+sf.sliceText(alphaRow.id(),start,end).replace("\r","\\r").replace("\n","\\n")+"> want <"+subA.replace("\r","\\r").replace("\n","\\n")+">");
                check(sf.span(span).start()==start&&sf.span(span).end()==end,"span offsets not exact");
                // Re-import identical folder.
                var again=new FolderImporter(c).importFolder(root,p->{});
                check(again.alreadyImported(),"identical folder must dedupe");
                long rows=Sql.number(c,"SELECT COUNT(*) FROM source_files");
                check(rows==6,"re-import duplicated files: "+rows);
            }
        }finally{deleteTree(root);}
    }
    private static void verifySegments(SourceFiles sf,List<SourceFiles.FileRow> files)throws SQLException{
        for(var f:files){
            byte[] all=sf.bytes(f.id());
            var segments=sf.segments(f.id());
            long cursor=0;
            byte[] rejoined=new byte[all.length];
            int at=0;
            for(var s:segments){
                check(s.start()==cursor,"segment not contiguous in "+f.relPath());
                check(s.end()>s.start()&&s.end()<=all.length,"segment outside bounds "+f.relPath());
                byte[] part=sf.sliceBytes(f.id(),s.start(),s.end());
                System.arraycopy(part,0,rejoined,at,part.length);at+=part.length;
                cursor=s.end();
            }
            check(cursor==all.length,"segments do not cover "+f.relPath()+" ("+cursor+"/"+all.length+")");
            check(Arrays.equals(rejoined,all),"rejoin not byte-exact for "+f.relPath());
        }
    }
    private static SourceFiles.FileRow byPath(List<SourceFiles.FileRow> files,String path){
        for(var f:files)if(f.relPath().equals(path))return f;
        throw new AssertionError("missing "+path);
    }

    private static void transcriptOrderingAndRoles()throws Exception{
        Path dir=Files.createTempDirectory("dm-tx-");
        try{
            Path tx=dir.resolve("chat.txt");
            Files.write(tx,List.of("USER: hello there","second line of user","ASSISTANT: hi back","USER: third"),StandardCharsets.UTF_8);
            try(var c=Database.memory()){
                var r=new TranscriptImporter(c).importFile(tx,CorpusImporter.Split.TRAIN);
                check(!r.alreadyImported(),"transcript must import");
                check(r.progress().messages()==3,"message count "+r.progress().messages());
                check(r.progress().duplicates()==0,"no duplicates expected");
                var rows=contributions(c,r.sourceId());
                check(rows.size()==3,"occurrence order rows "+rows.size());
                check(rows.get(0).equals(List.of("user","hello there\nsecond line of user")),"first contribution "+rows.get(0));
                check(rows.get(1).equals(List.of("assistant","hi back")),"second contribution "+rows.get(1));
                check(rows.get(2).equals(List.of("user","third")),"third contribution "+rows.get(2));
                // Stable order: ordinals strictly increasing.
                try(var p=Sql.prepare(c,"SELECT ordinal FROM archive_message_occurrences WHERE source_id=? ORDER BY ordinal",r.sourceId());var q=p.executeQuery()){
                    long prev=0;int n=0;
                    while(q.next()){long o=q.getLong(1);check(o>prev,"ordinal not increasing");prev=o;n++;}
                    check(n==3,"ordinal count "+n);
                }
                // Exact text stored (lossless).
                check(Sql.string(c,"SELECT text FROM archive_messages WHERE id=(SELECT message_id FROM archive_message_occurrences WHERE source_id=? AND ordinal=1)",r.sourceId()).equals("hello there\nsecond line of user"),"exact text lost");
                // Same file again: identical transcript dedupes.
                check(new TranscriptImporter(c).importFile(tx,CorpusImporter.Split.TRAIN).alreadyImported(),"transcript replay must dedupe");
                // Same content to a different split: cross-split rejection, rolled back.
                long before=Sql.number(c,"SELECT COUNT(*) FROM corpus_sources");
                try{new TranscriptImporter(c).importFile(tx,CorpusImporter.Split.TEST);throw new AssertionError("cross-split accepted");}
                catch(SQLException expected){check(expected.getMessage().contains("split"),"cross-split message "+expected.getMessage());}
                check(Sql.number(c,"SELECT COUNT(*) FROM corpus_sources")==before,"cross-split rollback failed");
                // Internal dedupe of repeated identical contributions.
                Path dup=dir.resolve("dup.txt");
                Files.write(dup,List.of("USER: same","ASSISTANT: reply","USER: same"),StandardCharsets.UTF_8);
                var d=new TranscriptImporter(c).importFile(dup,CorpusImporter.Split.TRAIN);
                check(d.progress().messages()==3&&d.progress().duplicates()==1,"duplicate message accounting "+d.progress());
                check(Sql.number(c,"SELECT COUNT(*) FROM archive_messages WHERE role='user' AND text='same'")==1,"dedupe identity");
                // Malformed transcript: must start with a role marker; nothing persisted.
                Path bad=dir.resolve("bad.txt");
                Files.write(bad,List.of("free text", "USER: nope"),StandardCharsets.UTF_8);
                long count=Sql.number(c,"SELECT COUNT(*) FROM corpus_sources WHERE kind='TRANSCRIPT'");
                try{new TranscriptImporter(c).importFile(bad,CorpusImporter.Split.TRAIN);throw new AssertionError("malformed accepted");}
                catch(IOException expected){check(expected.getMessage().contains("marker"),"marker error "+expected.getMessage());}
                check(Sql.number(c,"SELECT COUNT(*) FROM corpus_sources WHERE kind='TRANSCRIPT'")==count,"malformed transcript not rolled back");
            }
        }finally{deleteTree(dir);}
    }
    private static List<List<String>> contributions(Connection c,long sourceId)throws SQLException{
        var out=new ArrayList<List<String>>();
        try(var p=Sql.prepare(c,"SELECT am.role,am.text FROM archive_message_occurrences a JOIN archive_messages am ON am.id=a.message_id WHERE a.source_id=? ORDER BY a.ordinal",sourceId);var r=p.executeQuery()){
            while(r.next())out.add(List.of(r.getString(1),r.getString(2)));
        }
        return out;
    }

    private static void englishLinesAndSplits()throws Exception{
        Path dir=Files.createTempDirectory("dm-en-");
        try{
            Path lines=dir.resolve("lines.txt");
            Files.write(lines,"Hello world.\r\nFoo  bar.\r\n".getBytes(StandardCharsets.UTF_8));
            try(var c=Database.memory()){
                var r=new CorpusImporter(c).importFile(lines,CorpusImporter.Split.TRAIN);
                check(!r.alreadyImported()&&r.lines()==2&&r.newSentences()==2,"line corpus import "+r);
                check(Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'")==2,"two training sentences");
                check(Sql.number(c,"SELECT COUNT(*) FROM source_sentences")==2,"two source links");
                check(Sql.number(c,"SELECT COUNT(*) FROM sentence_tokens")>0,"training vocabulary seeded");
                // Identical text to TEST must be rejected and rolled back (splits stay correct).
                long before=Sql.number(c,"SELECT COUNT(*) FROM sentences");
                try{new CorpusImporter(c).importFile(lines,CorpusImporter.Split.TEST);throw new AssertionError("cross-split accepted");}
                catch(SQLException expected){check(expected.getMessage().contains("split"),"line cross-split "+expected.getMessage());}
                check(Sql.number(c,"SELECT COUNT(*) FROM sentences")==before,"line cross-split rollback failed");
            }
        }finally{deleteTree(dir);}
    }

    private static void tokenizerRoundTrip(){
        // The tokenizer is a canonical English surface renderer: whitespace collapses and Unicode
        // survives, and render(tokenize(...)) is idempotent. It is not a byte-inverse of arbitrary
        // punctuation spacing (source material reversibility is the byte-exact span machinery).
        for(String s:List.of("dogs  run   now!","h\u00E9llo\tw\u00F6rld  (again)","a\t\tb   c","(x) ; y - z")){
            String normalized=dumbmachine.corpus.Tokenizer.normalize(s);
            var tokens=dumbmachine.corpus.Tokenizer.tokenize(normalized).stream().map(dumbmachine.corpus.Tokenizer.Token::surface).toList();
            String rendered=dumbmachine.corpus.Tokenizer.render(tokens);
            String again=dumbmachine.corpus.Tokenizer.render(dumbmachine.corpus.Tokenizer.tokenize(rendered).stream().map(dumbmachine.corpus.Tokenizer.Token::surface).toList());
            check(again.equals(rendered),"tokenizer render not idempotent for "+s+" -> "+rendered);
            check(!rendered.isBlank(),"tokenizer lost all content for "+s);
        }
        check(dumbmachine.corpus.Tokenizer.render(dumbmachine.corpus.Tokenizer.tokenize("dogs  run   now!").stream().map(dumbmachine.corpus.Tokenizer.Token::surface).toList()).equals("dogs run now!"),"basic round trip");
        check(dumbmachine.corpus.Tokenizer.render(dumbmachine.corpus.Tokenizer.tokenize("h\u00E9llo\tw\u00F6rld  (again)").stream().map(dumbmachine.corpus.Tokenizer.Token::surface).toList()).equals("h\u00E9llo w\u00F6rld (again)"),"unicode round trip");
    }

    private static byte[] concat(byte[] a,byte[] b){byte[] out=new byte[a.length+b.length];System.arraycopy(a,0,out,0,a.length);System.arraycopy(b,0,out,a.length,b.length);return out;}
    private static int indexOf(byte[] hay,byte[] needle){
        outer:
        for(int i=0;i<=hay.length-needle.length;i++){
            for(int j=0;j<needle.length;j++)if(hay[i+j]!=needle[j])continue outer;
            return i;
        }
        return -1;
    }
    private static void deleteTree(Path root)throws IOException{
        try(var paths=Files.walk(root)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}
    }

    public static void main(String[] args)throws Exception{
        folderLosslessAndSpans();
        transcriptOrderingAndRoles();
        englishLinesAndSplits();
        tokenizerRoundTrip();
        System.out.println("PASS: Gate B lossless corpus, exact spans, transcripts, encoding and secrets");
    }
}