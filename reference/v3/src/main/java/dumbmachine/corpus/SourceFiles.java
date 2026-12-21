package dumbmachine.corpus;

import dumbmachine.persistence.Sql;
import java.nio.charset.*;
import java.security.*;
import java.sql.*;
import java.util.*;

/** Lossless source material: exact file bytes, detected encoding, and exact byte-offset spans.
 *  Offsets are byte offsets into the stored bytes; slicing a span and decoding it with the file's
 *  charset reconstructs the exact material. Segmentation is reversible: the ordered line spans of a
 *  file cover [0,size) contiguously and rejoin to the exact bytes. */
public final class SourceFiles {
    public record FileRow(long id,long sourceId,String relPath,String digest,long size,String encoding){}
    public record Span(long id,long fileId,long start,long end,String surface){}
    public record Decoded(String label,Charset charset,boolean bom,String text,boolean strict){}

    private final Connection c;
    public SourceFiles(Connection c){this.c=c;}

    // ---- encoding detection (exact bytes are always preserved regardless of label) ----
    public static Decoded decode(byte[] bytes){
        if(bytes.length>=3 && (bytes[0]&0xFF)==0xEF && (bytes[1]&0xFF)==0xBB && (bytes[2]&0xFF)==0xBF)
            return decodeStrictOr(bytes,3,StandardCharsets.UTF_8,"UTF-8-BOM",true);
        if(bytes.length>=2 && (bytes[0]&0xFF)==0xFE && (bytes[1]&0xFF)==0xFF)
            return decodeStrictOr(bytes,2,StandardCharsets.UTF_16BE,"UTF-16BE",true);
        if(bytes.length>=2 && (bytes[0]&0xFF)==0xFF && (bytes[1]&0xFF)==0xFE)
            return decodeStrictOr(bytes,2,StandardCharsets.UTF_16LE,"UTF-16LE",true);
        return decodeStrictOr(bytes,0,StandardCharsets.UTF_8,"UTF-8",false);
    }
    private static Decoded decodeStrictOr(byte[] bytes,int offset,Charset charset,String label,boolean bom){
        byte[] body=Arrays.copyOfRange(bytes,offset,bytes.length);
        String text=new String(body,charset); // silently replaces malformed sequences
        boolean strict=Arrays.equals(text.getBytes(charset),body);
        return new Decoded(strict?label:"UNSUPPORTED",charset,bom,text,strict);
    }
    static String sha256(byte[] bytes){
        try{
            var md=MessageDigest.getInstance("SHA-256");
            return java.util.HexFormat.of().formatHex(md.digest(bytes));
        }catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }

    /** A file row for a source (does not load the content BLOB). */
    public FileRow file(long id)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT id,source_id,rel_path,digest,size,encoding FROM source_files WHERE id=?",id);var r=p.executeQuery()){
            if(!r.next())throw new IllegalArgumentException("Unknown source file "+id);
            return new FileRow(r.getLong(1),r.getLong(2),r.getString(3),r.getString(4),r.getLong(5),r.getString(6));
        }
    }
    public List<FileRow> files(long sourceId)throws SQLException{
        var out=new ArrayList<FileRow>();
        try(var p=Sql.prepare(c,"SELECT id,source_id,rel_path,digest,size,encoding FROM source_files WHERE source_id=? ORDER BY rel_path",sourceId);var r=p.executeQuery()){
            while(r.next())out.add(new FileRow(r.getLong(1),r.getLong(2),r.getString(3),r.getString(4),r.getLong(5),r.getString(6)));
        }
        return List.copyOf(out);
    }
    /** Exact original bytes (lossless snapshot). */
    public byte[] bytes(long fileId)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT bytes FROM source_files WHERE id=?",fileId);var r=p.executeQuery()){
            if(!r.next())throw new IllegalArgumentException("Unknown source file "+fileId);
            return r.getBytes(1);
        }
    }
    /** Exact text of the file decoded with its detected charset (REPLACE for unsupported encodings). */
    public String text(long fileId)throws SQLException{return decodeText(bytes(fileId));}
    static String decodeText(byte[] bytes){return decode(bytes).text();}
    public Span span(long id)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT id,file_id,start_offset,end_offset,surface FROM source_spans WHERE id=?",id);var r=p.executeQuery()){
            if(!r.next())throw new IllegalArgumentException("Unknown span "+id);
            return new Span(r.getLong(1),r.getLong(2),r.getLong(3),r.getLong(4),r.getString(5));
        }
    }
    /** Ordered line spans; contiguous and covering [0,size) exactly (reversible segmentation). */
    public List<Span> segments(long fileId)throws SQLException{
        var out=new ArrayList<Span>();
        try(var p=Sql.prepare(c,"SELECT id,file_id,start_offset,end_offset,surface FROM source_spans WHERE file_id=? ORDER BY start_offset",fileId);var r=p.executeQuery()){
            while(r.next())out.add(new Span(r.getLong(1),r.getLong(2),r.getLong(3),r.getLong(4),r.getString(5)));
        }
        return List.copyOf(out);
    }
    /** Exact byte slice of a file. */
    public byte[] sliceBytes(long fileId,long start,long end)throws SQLException{
        byte[] all=bytes(fileId);
        if(start<0||end<start||end>all.length)throw new IllegalArgumentException("Span outside file bounds "+start+".."+end);
        return Arrays.copyOfRange(all,(int)start,(int)end);
    }
    /** Exact slice decoded with the file's charset (validated like {@link #sliceBytes}). */
    public String sliceText(long fileId,long start,long end)throws SQLException{
        Decoded d=decode(bytes(fileId));
        return new String(sliceBytes(fileId,start,end),d.charset());
    }
    /** Register an exact arbitrary span; returns its id (existing span reused). */
    public long registerSpan(long fileId,long start,long end)throws SQLException{
        byte[] all=bytes(fileId);
        if(start<0||end<start||end>all.length)throw new IllegalArgumentException("Span outside file bounds "+start+".."+end);
        if(start==end)throw new IllegalArgumentException("Empty spans not allowed");
        Decoded d=decode(all);
        String surface=new String(Arrays.copyOfRange(all,(int)start,(int)end),d.charset());
        return registerSpan(fileId,start,end,surface);
    }
    public long registerSpanInTransaction(long fileId,long start,long end,String surface)throws SQLException{
        Sql.update(c,"INSERT OR IGNORE INTO source_spans(file_id,start_offset,end_offset,surface) VALUES(?,?,?,?)",fileId,start,end,surface);
        return Sql.number(c,"SELECT id FROM source_spans WHERE file_id=? AND start_offset=? AND end_offset=?",fileId,start,end);
    }
    private long registerSpan(long fileId,long start,long end,String surface)throws SQLException{
        return Sql.transaction(c,()->registerSpanInTransaction(fileId,start,end,surface));
    }

    /** Byte ranges of consecutive lines (each line includes its terminator run). Charset must round-trip.
     *  Unsupported encodings are registered as a single whole-file span instead. */
    static List<long[]> lineRanges(String text,Charset charset){
        var out=new ArrayList<long[]>();
        long lineStart=0,pos=0;
        int n=text.length(),i=0;
        while(i<n){
            int cp=text.codePointAt(i);
            int charCount=Character.charCount(cp);
            if(cp=='\r'||cp=='\n'){
                long runEnd=pos;
                while(i<n&&((text.codePointAt(i)=='\r')||(text.codePointAt(i)=='\n'))){
                    runEnd+=len(text.codePointAt(i),charset);i+=Character.charCount(text.codePointAt(i));
                }
                out.add(new long[]{lineStart,runEnd});
                pos=runEnd;lineStart=pos;
            }else{
                pos+=len(cp,charset);i+=charCount;
            }
        }
        if(pos>lineStart)out.add(new long[]{lineStart,pos});
        return out;
    }
    private static long len(int cp,Charset charset){
        return new String(Character.toChars(cp)).getBytes(charset).length;
    }
}