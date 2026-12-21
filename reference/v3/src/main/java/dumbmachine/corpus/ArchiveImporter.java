package dumbmachine.corpus;

import dumbmachine.persistence.Sql;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.sql.*;
import java.util.*;
import java.util.function.Consumer;

/** Content-addressed messages, source occurrences, sentence-level deduplication and ordered
 *  transcript/archive ingestion. The exact contribution text is retained (lossless); role and
 *  occurrence order are stable per source. */
public final class ArchiveImporter {
    public record Progress(long messages,long duplicates,long utterances,long newSentences){}
    public record Result(long sourceId,Progress progress,boolean alreadyImported){}
    private final Connection c;
    public ArchiveImporter(Connection c){this.c=c;}

    public Result importFile(Path source,CorpusImporter.Split split,Consumer<Progress> progress)throws IOException,SQLException{
        Path snapshot=Files.createTempFile("dumbmachine-archive-", ".zip");
        try{
            Files.copy(source,snapshot,StandardCopyOption.REPLACE_EXISTING);
            String digest=fileHash(snapshot);
            var messages=new ArrayList<ConversationArchive.Message>();
            try{ConversationArchive.read(snapshot,messages::add);}
            catch(IOException e){throw new SQLException("Archive import: "+e.getMessage(),e);}
            return importMessages(source.getFileName().toString(),messages,digest,split,"ARCHIVE",progress);
        }finally{Files.deleteIfExists(snapshot);}
    }
    /** Ordered message sequence with stable role delimiters; shared by ZIP archives and transcripts. */
    public Result importMessages(String name,List<ConversationArchive.Message> messages,String digest,
                                 CorpusImporter.Split split,String kind,Consumer<Progress> progress)throws SQLException{
        if(name==null||name.isBlank())throw new IllegalArgumentException("Source name required");
        if(messages.isEmpty())throw new IllegalArgumentException("No messages to import");
        return Sql.transaction(c,()->{
            try(var p=Sql.prepare(c,"SELECT id,split FROM corpus_sources WHERE digest=?",digest);var r=p.executeQuery()){
                if(r.next()){
                    if(!r.getString(2).equals(split.name()))throw new SQLException("Identical conversation already belongs to another split");
                    return new Result(r.getLong(1),new Progress(0,0,0,0),true);
                }
            }
            long sourceId=Sql.insert(c,"INSERT INTO corpus_sources(name,digest,split,kind) VALUES(?,?,?,?) RETURNING id",name,digest,split.name(),kind);
            var state=new State(sourceId,split,progress);
            try(var writer=new SentenceWriter(c,split)){
                for(var m:messages)state.message(m,writer);
            }
            progress.accept(state.progress());
            return new Result(sourceId,state.progress(),false);
        });
    }
    private final class State {
        final long source;final CorpusImporter.Split split;final Consumer<Progress> report;
        long messages,duplicates,utterances,added;
        State(long source,CorpusImporter.Split split,Consumer<Progress> report){this.source=source;this.split=split;this.report=report;}
        Progress progress(){return new Progress(messages,duplicates,utterances,added);}
        void message(ConversationArchive.Message m,SentenceWriter writer)throws SQLException{
            messages++;
            String digest=sha(m.text().replace("\r\n","\n").replace('\r','\n').strip());
            long id=0;String prior=null;
            try(var p=Sql.prepare(c,"SELECT id,split FROM archive_messages WHERE role=? AND digest=?",m.role(),digest);var r=p.executeQuery()){
                if(r.next()){id=r.getLong(1);prior=r.getString(2);}
            }
            if(prior!=null&&!prior.equals(split.name()))throw new SQLException("Archive message overlaps another corpus split; import rolled back");
            List<Long> sentenceIds=new ArrayList<>();
            if(id==0){
                id=Sql.insert(c,"INSERT INTO archive_messages(role,digest,split,text) VALUES(?,?,?,?) RETURNING id",m.role(),digest,split.name(),m.text());
                int position=0;
                for(String surface:Utterances.fromMessage(m.text())){
                    var sentence=writer.write(surface);
                    if(sentence.created())added++;
                    sentenceIds.add(sentence.id());
                    Sql.update(c,"INSERT INTO archive_message_sentences VALUES(?,?,?)",id,position++,sentence.id());
                }
            }else{
                duplicates++;
                try(var p=Sql.prepare(c,"SELECT sentence_id FROM archive_message_sentences WHERE message_id=? ORDER BY position",id);var r=p.executeQuery()){
                    while(r.next())sentenceIds.add(r.getLong(1));
                }
            }
            Sql.update(c,"INSERT INTO archive_message_occurrences VALUES(?,?,?,?,?,?)",source,messages,id,m.entry(),m.conversation(),m.id());
            for(long sentence:sentenceIds)Sql.update(c,"INSERT INTO source_sentences VALUES(?,?,?)",source,++utterances,sentence);
            if(messages%100==0)report.accept(progress());
        }
    }
    private record Sentence(long id,boolean created){}
    /** Reused prepared statements and bounded lexical cache avoid per-token SQL preparation. */
    private static final class SentenceWriter implements AutoCloseable{
        private final CorpusImporter.Split split;
        private final PreparedStatement lookup,insert,addToken,getToken,addAtom,link;
        private final Map<String,Long> cache=new LinkedHashMap<>(16384,.75f,true){
            @Override protected boolean removeEldestEntry(Map.Entry<String,Long> e){return size()>50000;}
        };
        SentenceWriter(Connection c,CorpusImporter.Split split)throws SQLException{
            this.split=split;
            lookup=c.prepareStatement("SELECT id,split FROM sentences WHERE surface=?");
            insert=c.prepareStatement("INSERT INTO sentences(surface,split) VALUES(?,?) RETURNING id");
            addToken=c.prepareStatement("INSERT OR IGNORE INTO tokens(surface,kind) VALUES(?,?)");
            getToken=c.prepareStatement("SELECT id FROM tokens WHERE surface=?");
            addAtom=c.prepareStatement("INSERT OR IGNORE INTO fragments(structural_key,surface,token_id,token_count,depth) VALUES(?,?,?,1,0)");
            link=c.prepareStatement("INSERT INTO sentence_tokens VALUES(?,?,?)");
        }
        Sentence write(String surface)throws SQLException{
            lookup.setString(1,surface);
            try(var r=lookup.executeQuery()){
                if(r.next()){
                    if(!r.getString(2).equals(split.name()))throw new SQLException("Archive sentence overlaps another corpus split; import rolled back");
                    return new Sentence(r.getLong(1),false);
                }
            }
            insert.setString(1,surface);insert.setString(2,split.name());
            long id;try(var r=insert.executeQuery()){if(!r.next())throw new SQLException("Sentence insert failed");id=r.getLong(1);}
            if(split==CorpusImporter.Split.TRAIN){
                int i=0;
                for(var token:Tokenizer.tokenize(surface)){
                    long tid=token(token);
                    link.setLong(1,id);link.setInt(2,i++);link.setLong(3,tid);link.addBatch();
                }
                link.executeBatch();link.clearBatch();
            }
            return new Sentence(id,true);
        }
        long token(Tokenizer.Token token)throws SQLException{
            Long id=cache.get(token.surface());if(id!=null)return id;
            addToken.setString(1,token.surface());addToken.setString(2,token.word()?"WORD":"PUNCT");addToken.executeUpdate();
            getToken.setString(1,token.surface());
            try(var r=getToken.executeQuery()){if(!r.next())throw new SQLException("Token missing");id=r.getLong(1);}
            addAtom.setString(1,"t:"+id);addAtom.setString(2,token.surface());addAtom.setLong(3,id);addAtom.executeUpdate();
            cache.put(token.surface(),id);return id;
        }
        @Override public void close()throws SQLException{
            SQLException error=null;
            for(var p:List.of(lookup,insert,addToken,getToken,addAtom,link))try{p.close();}catch(SQLException e){if(error==null)error=e;else error.addSuppressed(e);}
            if(error!=null)throw error;
        }
    }
    private static MessageDigest digest(){
        try{return MessageDigest.getInstance("SHA-256");}catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    static String sha(String text){return HexFormat.of().formatHex(digest().digest(text.getBytes(StandardCharsets.UTF_8)));}
    private static String fileHash(Path p)throws IOException{
        var md=digest();
        try(var in=Files.newInputStream(p)){byte[] buffer=new byte[65536];int n;while((n=in.read(buffer))!=-1)md.update(buffer,0,n);}
        return HexFormat.of().formatHex(md.digest());
    }
    /** Ordered transcript manifest digest: name plus the ordered role/normalized-text sequence. */
    public static String transcriptHash(String name,List<ConversationArchive.Message> messages){
        var md=digest();
        md.update(name.getBytes(StandardCharsets.UTF_8));md.update((byte)0);
        for(var m:messages){
            md.update(m.role().getBytes(StandardCharsets.UTF_8));md.update((byte)0);
            md.update(m.text().replace("\r\n","\n").replace('\r','\n').strip().getBytes(StandardCharsets.UTF_8));md.update((byte)0);
        }
        return HexFormat.of().formatHex(md.digest());
    }
}