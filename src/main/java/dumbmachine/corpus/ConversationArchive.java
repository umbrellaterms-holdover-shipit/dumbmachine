package dumbmachine.corpus;

import dumbmachine.oracle.Json;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.*;

/** Read only visible chat text from supported exports, never extract entries onto disk. */
public final class ConversationArchive {
    public record Message(String entry,String conversation,String id,String role,String text){}
    @FunctionalInterface public interface Sink { void accept(Message message) throws IOException, java.sql.SQLException; }
    private static final int MAX_RECORD=16*1024*1024;
    private static final long MAX_ENTRY=256L*1024*1024, MAX_TOTAL=1024L*1024*1024;
    private ConversationArchive(){}
    public static long read(Path archive,Sink sink)throws IOException,java.sql.SQLException{
        long count=0,total=0;
        try(var zip=new ZipFile(archive.toFile(),StandardCharsets.UTF_8)){
            var entries=zip.stream().filter(e->!e.isDirectory()&&recognized(e.getName())).sorted(Comparator.comparing(ZipEntry::getName)).toList();
            if(entries.isEmpty())throw new IOException("No supported conversation JSON or canonical_corpus/messages.jsonl in ZIP");
            if(entries.size()>256)throw new IOException("Too many conversation entries");
            for(var entry:entries){
                long size=entry.getSize();
                if(size<0||size>MAX_ENTRY||size>MAX_TOTAL-total)throw new IOException("Conversation archive exceeds import bounds");
                total+=size;
                try(var reader=new BufferedReader(new InputStreamReader(new BoundedInput(zip.getInputStream(entry),size),StandardCharsets.UTF_8),65536)){
                    if(entry.getName().endsWith(".jsonl")){
                        String line;
                        while((line=reader.readLine())!=null){
                            interrupt();
                            if(line.isBlank())continue;
                            if(line.length()>MAX_RECORD)throw new IOException("Oversized JSONL record");
                            var row=object(Json.parse(line));String role=text(row.get("role")),body=text(row.get("text"));
                            if(visible(role)&&!body.isBlank()){
                                sink.accept(new Message(entry.getName(),text(row.get("conversation_id")),text(row.get("message_id")),role,body));count++;
                            }
                        }
                    }else{
                        int next=nonspace(reader);
                        if(next!='[')throw new IOException("Expected conversation JSON array");
                        next=nonspace(reader);
                        if(next!=']'){
                            for(;;){
                                interrupt();
                                if(next!='{')throw new IOException("Expected conversation object");
                                var conversation=object(Json.parse(readObject(reader)));
                                String cid=text(conversation.get("conversation_id"));
                                if(cid.isEmpty())cid=text(conversation.get("id"));
                                var mapping=object(conversation.get("mapping"));
                                for(var node:mapping.values()){
                                    var message=object(object(node).get("message"));
                                    String role=text(object(message.get("author")).get("role"));
                                    if(!visible(role))continue;
                                    if(Boolean.TRUE.equals(object(message.get("metadata")).get("is_visually_hidden_from_conversation")))continue;
                                    String recipient=text(message.get("recipient"));
                                    if(!recipient.isEmpty()&&!recipient.equals("all"))continue;
                                    var content=object(message.get("content"));String type=text(content.get("content_type"));
                                    if(!type.equals("text")&&!type.equals("multimodal_text"))continue;
                                    var parts=content.get("parts");
                                    if(!(parts instanceof List<?> list))continue;
                                    var body=new StringBuilder();
                                    for(Object part:list)if(part instanceof String s){if(body.length()>0)body.append('\n');body.append(s);}
                                    if(!body.toString().isBlank()){
                                        sink.accept(new Message(entry.getName(),cid,text(message.get("id")),role,body.toString()));count++;
                                    }
                                }
                                next=nonspace(reader);
                                if(next==']')break;
                                if(next!=',')throw new IOException("Expected conversation delimiter");
                                next=nonspace(reader);
                            }
                        }
                        if(nonspace(reader)!=-1)throw new IOException("Trailing conversation JSON");
                    }
                }catch(IllegalArgumentException failure){throw new IOException("Invalid JSON in "+entry.getName(),failure);}
            }
        }
        if(count==0)throw new IOException("No visible user/assistant text messages in archive");
        return count;
    }
    private static boolean recognized(String path){
        String name=path.substring(path.lastIndexOf('/')+1);
        return name.matches("conversations(?:-[0-9]+)?\\.json")||
            path.equals("canonical_corpus/messages.jsonl")||path.endsWith("/canonical_corpus/messages.jsonl");
    }
    private static boolean visible(String role){return role.equals("user")||role.equals("assistant");}
    private static Map<?,?> object(Object value){return value instanceof Map<?,?> m?m:Map.of();}
    private static String text(Object value){return value instanceof String s?s:"";}
    private static void interrupt()throws IOException{if(Thread.currentThread().isInterrupted())throw new IOException("Import cancelled");}
    private static int nonspace(Reader r)throws IOException{
        int c;do{c=r.read();}while(c!=-1&&(Character.isWhitespace(c)||c==0xfeff));return c;
    }
    /** Stream one top-level object at a time (opening brace already consumed). */
    private static String readObject(Reader r)throws IOException{
        var out=new StringBuilder("{");int depth=1;boolean string=false,escaped=false;
        while(depth>0){
            int ch=r.read();if(ch<0)throw new IOException("Truncated conversation JSON");
            char c=(char)ch;out.append(c);
            if(out.length()>MAX_RECORD)throw new IOException("Oversized conversation object");
            if(string){
                if(escaped)escaped=false;else if(c=='\\')escaped=true;else if(c=='"')string=false;
            }else if(c=='"')string=true;else if(c=='{'||c=='[')depth++;else if(c=='}'||c==']')depth--;
        }
        return out.toString();
    }
    private static final class BoundedInput extends FilterInputStream {
        private long remaining;
        BoundedInput(InputStream in,long size){super(in);remaining=size;}
        @Override public int read()throws IOException{
            int ch=super.read();if(ch>=0&&--remaining<0)throw new IOException("ZIP size mismatch");return ch;
        }
        @Override public int read(byte[] b,int off,int len)throws IOException{
            int n=super.read(b,off,len);if(n>0&&(remaining-=n)<0)throw new IOException("ZIP size mismatch");return n;
        }
    }
}
