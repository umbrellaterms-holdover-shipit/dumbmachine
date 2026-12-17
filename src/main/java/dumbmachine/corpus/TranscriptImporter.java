package dumbmachine.corpus;

import dumbmachine.persistence.Sql;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/** Ordered transcript ingestion with explicit role delimiters. Format (one contribution per marker):
 *  a line starting with {@code USER: } or {@code ASSISTANT: } opens a contribution (optional inline
 *  first line after a single space); every following non-marker line appends to the current
 *  contribution (joined by exact newlines). A transcript must begin with a role marker; empty
 *  contributions are formatting and are not stored. Role delimiters are unambiguous and never leak
 *  into stored message text. Contributions are stored in file order with stable ordinals. */
public final class TranscriptImporter {
    private static final Pattern DELIMITER=Pattern.compile("^(USER|ASSISTANT): ?(.*)$");
    private final Connection c;
    public TranscriptImporter(Connection c){this.c=c;}

    public static List<ConversationArchive.Message> parse(String name,Path file)throws IOException{
        List<String> lines;
        try{lines=Files.readAllLines(file,StandardCharsets.UTF_8);}
        catch(java.nio.charset.CharacterCodingException e){
            throw new IOException("Transcript must be UTF-8 text: "+file,e);
        }
        var out=new ArrayList<ConversationArchive.Message>();
        String role=null;StringBuilder body=new StringBuilder();int ordinal=0,lineNo=0;
        for(String raw:lines){
            lineNo++;
            var m=DELIMITER.matcher(raw);
            if(m.matches()){
                if(role!=null&&!body.toString().strip().isEmpty()){
                    ordinal++;
                    out.add(new ConversationArchive.Message(name,"transcript",String.valueOf(ordinal),role,body.toString()));
                }
                role=m.group(1).toLowerCase(Locale.ROOT);
                body=new StringBuilder(m.group(2));
            }else{
                if(role==null)throw new IOException("Transcript must begin with a USER: or ASSISTANT: marker (line "+lineNo+")");
                if(body.length()>0)body.append('\n');
                body.append(raw);
            }
        }
        if(role!=null&&!body.toString().strip().isEmpty()){
            ordinal++;
            out.add(new ConversationArchive.Message(name,"transcript",String.valueOf(ordinal),role,body.toString()));
        }
        if(out.isEmpty())throw new IOException("No USER:/ASSISTANT: contributions found in "+file);
        return List.copyOf(out);
    }

    /** Import an ordered role-delimited transcript into the archive pipeline (dedupe + sentence links). */
    public ArchiveImporter.Result importFile(Path file,CorpusImporter.Split split)throws IOException,SQLException{
        return importFile(file,split,p->{});
    }
    public ArchiveImporter.Result importFile(Path file,CorpusImporter.Split split,Consumer<ArchiveImporter.Progress> progress)throws IOException,SQLException{
        String name=file.getFileName()==null?"transcript":file.getFileName().toString();
        List<ConversationArchive.Message> messages=parse(name,file);
        String digest=ArchiveImporter.transcriptHash(name,messages);
        return new ArchiveImporter(c).importMessages(name,messages,digest,split,"TRANSCRIPT",progress);
    }
}