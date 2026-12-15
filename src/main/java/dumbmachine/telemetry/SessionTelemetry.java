package dumbmachine.telemetry;

import dumbmachine.oracle.Json;
import dumbmachine.settings.ModelSettings;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

/** Local append-only process journal. Model transcripts are separate and optional in exports. */
public final class SessionTelemetry {
    private static final long EVENT_LIMIT=8L*1024*1024, EXCHANGE_LIMIT=32L*1024*1024;
    private static final Pattern SECRET=Pattern.compile("(?i)sk-or-v1-[a-z0-9_-]+|sk-[a-z0-9_-]{12,}|Bearer\\s+[a-z0-9._~+/=-]+");
    private static final String[] COLORS={"Purple","Amber","Jade","Blue","Silver","Crimson","Copper","Indigo","Ivory","Teal","Golden","Rose"};
    private static final String[] ANIMALS={"Unicorn","Otter","Fox","Moth","Raven","Axolotl","Owl","Lynx","Heron","Panda","Gecko","Badger"};
    private static Path folder,events,exchanges;
    private static long sequence,started,eventBytes,exchangeBytes,dropped;
    private static String failure="";
    private SessionTelemetry(){}
    public static synchronized void start(Path root)throws IOException{
        if(events!=null)return;
        Files.createDirectories(root);
        var random=new Random();
        String name=LocalDateTime.now().format(DateTimeFormatter.ofPattern("uuuu-MM-dd h.mma",Locale.US))+" "+COLORS[random.nextInt(COLORS.length)]+" "+ANIMALS[random.nextInt(ANIMALS.length)];
        folder=Files.createTempDirectory(root,name+" ");
        events=Files.createFile(folder.resolve("events.jsonl"));exchanges=Files.createFile(folder.resolve("model-exchanges.jsonl"));
        started=System.nanoTime();
        event("session.start",Map.of("schema",1,"java",System.getProperty("java.version",""),"os",System.getProperty("os.name",""),"arch",System.getProperty("os.arch",""),"processors",Runtime.getRuntime().availableProcessors(),"maxHeapBytes",Runtime.getRuntime().maxMemory()));
    }
    public static synchronized Path folder(){return folder;}
    public static synchronized String failure(){return failure;}
    public static String redact(String text,String credential){
        String s=Objects.toString(text,"");
        if(credential!=null&&!credential.isBlank())s=s.replace(credential,"[redacted]");
        return SECRET.matcher(s).replaceAll("[redacted]");
    }
    public static String redact(String text){return redact(text,ModelSettings.credential());}
    public static String json(Object v){
        if(v==null)return "null";
        if(v instanceof Number n)return Double.isFinite(n.doubleValue())?n.toString():"null";
        if(v instanceof Boolean)return v.toString();
        if(v instanceof Map<?,?> m){
            var join=new StringJoiner(",","{","}");
            m.forEach((k,x)->join.add(Json.quote(String.valueOf(k))+":"+json(x)));return join.toString();
        }
        if(v instanceof Iterable<?> values){var join=new StringJoiner(",","[","]");for(var x:values)join.add(json(x));return join.toString();}
        return Json.quote(v.toString());
    }
    public static synchronized void event(String name,Map<String,?> data){
        if(events==null)return;
        // Only explicit metadata supplied by call sites; no raw request/response bodies here.
        append(events,name,data,false);
    }
    public static synchronized void exchange(String actor,String phase,String ticket,String content,String credential){
        if(exchanges==null)return;
        String safe=redact(content,credential);
        if(safe.length()>256_000)safe=safe.substring(0,256_000)+" [truncated]";
        append(exchanges,"model.exchange",Map.of("actor",actor,"phase",phase,"ticket",ticket,"text",safe),true);
    }
    public static void error(String area,Throwable failure){
        // Exception messages may contain private corpus text; retain type and source locations.
        var chain=new ArrayList<Object>();var seen=Collections.newSetFromMap(new IdentityHashMap<Throwable,Boolean>());
        for(Throwable t=failure;t!=null&&chain.size()<5&&seen.add(t);t=t.getCause()){
            chain.add(Map.of("type",t.getClass().getName(),"stack",Arrays.stream(t.getStackTrace()).limit(30).map(StackTraceElement::toString).toList()));
        }
        event("error",Map.of("area",area,"causes",chain));
    }
    private static void append(Path file,String name,Map<String,?> data,boolean transcript){
        try{
            var row=new LinkedHashMap<String,Object>();
            row.put("seq",++sequence);row.put("time",Instant.now().toString());row.put("elapsedMs",(System.nanoTime()-started)/1_000_000);row.put("event",name);row.put("thread",Thread.currentThread().getName());row.put("data",data);
            byte[] bytes=(redact(json(row),"")+"\n").getBytes(StandardCharsets.UTF_8);
            if((transcript?exchangeBytes:eventBytes)+bytes.length>(transcript?EXCHANGE_LIMIT:EVENT_LIMIT)){dropped++;return;}
            Files.write(file,bytes,StandardOpenOption.APPEND);
            if(transcript)exchangeBytes+=bytes.length;else eventBytes+=bytes.length;
        }catch(IOException|RuntimeException ex){failure=ex.getClass().getSimpleName();}
    }
    public static synchronized void stop(){event("session.end",Map.of("dropped",dropped,"recordingError",failure));}
    /** Capture both files consistently while dispatch threads append. */
    static synchronized void copyJournal(BufferedWriter out,boolean detailed)throws IOException{
        if(events==null)return;
        for(Path p:detailed?List.of(events,exchanges):List.of(events)){
            try(var reader=Files.newBufferedReader(p,StandardCharsets.UTF_8)){
                String line;while((line=reader.readLine())!=null){
                    out.write(line);out.newLine();
                }
            }
        }
        TelemetryExport.entry(out,"journal-status",Map.of("dropped",dropped,"recordingError",failure));
    }
}
