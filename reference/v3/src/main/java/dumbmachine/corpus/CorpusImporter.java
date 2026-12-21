package dumbmachine.corpus;

import dumbmachine.fragments.Fragments;
import dumbmachine.persistence.Sql;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.sql.*;
import java.util.HexFormat;

/** UTF-8, one utterance per nonblank line. Holdouts never populate the lexicon. */
public final class CorpusImporter {
    public enum Split { TRAIN, DEV, TEST }
    public record Result(long sourceId,long lines,long newSentences,boolean alreadyImported) {}
    private final Connection c;
    public CorpusImporter(Connection c){this.c=c;}
    public Result importFile(Path source,Split split)throws IOException,SQLException{
        if(source.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".zip")){
            var archive=new ArchiveImporter(c).importFile(source,split,p->{});
            return new Result(archive.sourceId(),archive.progress().utterances(),archive.progress().newSentences(),archive.alreadyImported());
        }
        // Snapshot while hashing: the file can change externally between reads.
        Path snapshot=Files.createTempFile("dumbmachine-corpus-", ".txt");
        try{
            Files.copy(source,snapshot,StandardCopyOption.REPLACE_EXISTING);
            var digest=hash(snapshot);
            return Sql.transaction(c,()->{
                try(var p=Sql.prepare(c,"SELECT id,split FROM corpus_sources WHERE digest=?",digest);var r=p.executeQuery()){
                    if(r.next()){
                        if(!r.getString(2).equals(split.name()))throw new SQLException("Identical source already belongs to another split");
                        return new Result(r.getLong(1),0,0,true);
                    }
                }
                long sourceId=Sql.insert(c,"INSERT INTO corpus_sources(name,digest,split) VALUES(?,?,?) RETURNING id",source.getFileName().toString(),digest,split.name());
                long lines=0,added=0,position=0;
                var fragments=new Fragments(c);
                try(var reader=Files.newBufferedReader(snapshot,StandardCharsets.UTF_8)){
                    String line;
                    while((line=reader.readLine())!=null){
                        if(Thread.currentThread().isInterrupted())throw new SQLException("Import cancelled");
                        position++;
                        if(position==1 && line.startsWith("\uFEFF"))line=line.substring(1);
                        String surface=Tokenizer.normalize(line);
                        if(surface.isEmpty())continue;
                        lines++;
                        long id;
                        String previous=null;
                        try(var p=Sql.prepare(c,"SELECT id,split FROM sentences WHERE surface=?",surface);var r=p.executeQuery()){
                            if(r.next()){id=r.getLong(1);previous=r.getString(2);}else{id=0;}
                        }
                        if(previous!=null&&!previous.equals(split.name()))throw new SQLException("Cross-split duplicate at line "+position+"; import rolled back");
                        if(id==0){
                            id=Sql.insert(c,"INSERT INTO sentences(surface,split) VALUES(?,?) RETURNING id",surface,split.name());
                            added++;
                            if(split==Split.TRAIN){
                                int i=0;
                                for(var token:Tokenizer.tokenize(surface)){
                                    long atom=fragments.atomInTransaction(token);
                                    long tid=Sql.number(c,"SELECT token_id FROM fragments WHERE id=?",atom);
                                    Sql.update(c,"INSERT INTO sentence_tokens VALUES(?,?,?)",id,i++,tid);
                                }
                            }
                        }
                        Sql.update(c,"INSERT INTO source_sentences VALUES(?,?,?)",sourceId,position,id);
                    }
                }catch(IOException e){throw new SQLException("Read corpus",e);}
                return new Result(sourceId,lines,added,false);
            });
        }finally{Files.deleteIfExists(snapshot);}
    }
    private static String hash(Path path)throws IOException{
        try{
            var md=MessageDigest.getInstance("SHA-256");
            try(var in=Files.newInputStream(path)){
                byte[] buffer=new byte[65536];int n;
                while((n=in.read(buffer))!=-1)md.update(buffer,0,n);
            }
            return HexFormat.of().formatHex(md.digest());
        }catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
}
