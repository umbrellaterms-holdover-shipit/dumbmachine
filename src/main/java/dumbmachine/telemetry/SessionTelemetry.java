package dumbmachine.telemetry;

import dumbmachine.oracle.Json;
import dumbmachine.settings.ModelSettings;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;

/** AnaCat-style, always detailed, append-only JSONL for one application process.
 * Bounded asynchronous disk writer; model exchange text is chunked, not summarized. */
public final class SessionTelemetry {
    private static final long EVENT_LIMIT=32L*1024*1024, EXCHANGE_LIMIT=256L*1024*1024;
    private static final int CHUNK=12000;
    private static final Pattern SECRET=Pattern.compile("(?i)sk-or-v1-[a-z0-9_-]+|sk-[a-z0-9_-]{12,}|Bearer\\s+[a-z0-9._~+/=-]+|(?:api[_ -]?key|password|access[_ -]?token|refresh[_ -]?token|authorization|cookie)\\s*[:=]\\s*[^\\s,;\"}]+");
    private static final Set<String> SECRET_FIELDS=Set.of("authorization","apikey","key","password","cookie","cookies","token","accesstoken","refreshtoken","secret","headers","requestheaders","responseheaders");
    private static final String[] COLORS={"Purple","Amber","Jade","Blue","Silver","Crimson","Copper","Indigo","Ivory","Teal","Golden","Rose"};
    private static final String[] ANIMALS={"Unicorn","Otter","Fox","Moth","Raven","Axolotl","Owl","Lynx","Heron","Panda","Gecko","Badger"};
    private static final ArrayBlockingQueue<Object> queue=new ArrayBlockingQueue<>(512);
    private static final Map<String,Long> counts=new TreeMap<>();
    private static volatile Path path;
    private static String stem;
    private static int segment=1;
    private static Thread disk;
    private static String session,credential="";
    private static long sequence,started,eventBytes,exchangeBytes,dropped,transcriptDropped;
    private static volatile boolean finishing;
    private static volatile String failure="";
    private SessionTelemetry(){}
    public static synchronized void start(Path root)throws IOException{
        if(path!=null)return;
        Files.createDirectories(root);
        var random=new Random();
        String stem=LocalDateTime.now().format(DateTimeFormatter.ofPattern("uuuu-MM-dd h.mma",Locale.US))+" "+COLORS[random.nextInt(COLORS.length)]+" "+ANIMALS[random.nextInt(ANIMALS.length)];
        BufferedWriter writer;Path candidate=root.resolve(stem+".jsonl");int n=2;
        while(true){
            try{writer=Files.newBufferedWriter(candidate,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE);break;}
            catch(FileAlreadyExistsException ex){candidate=root.resolve(stem+" "+n++ +".jsonl");}
        }
        path=candidate;SessionTelemetry.stem=candidate.getFileName().toString().replaceFirst("\\.jsonl$","");session=UUID.randomUUID().toString();credential=ModelSettings.credential();started=System.nanoTime();
        BufferedWriter output=writer;
        disk=new Thread(()->drain(output),"dumbmachine-telemetry-disk");disk.setDaemon(true);disk.start();
        Runtime.getRuntime().addShutdownHook(new Thread(SessionTelemetry::stop,"dumbmachine-telemetry-close"));
        var runtime=Runtime.getRuntime();
        event("session.start",Map.of("schema",2,"label",path.getFileName().toString(),"java",System.getProperty("java.version",""),"javafx",System.getProperty("javafx.runtime.version",""),"os",System.getProperty("os.name",""),"arch",System.getProperty("os.arch",""),"processors",runtime.availableProcessors(),"maxHeapBytes",runtime.maxMemory(),"zone",ZoneId.systemDefault().getId()));
    }
    public static synchronized Path path(){return path;}
    public static synchronized Path folder(){return path==null?null:path.getParent();}
    public static String failure(){return failure;}
    public static synchronized long droppedEvents(){return dropped;}

    /** Application-wide telemetry bootstrap, idempotent and order-safe: durable journal, console/
     *  JUL capture, uncaught-exception recording, launch event and the independent heartbeat —
     *  callable from BOTH entry points (Launcher.main before JavaFX, CorpusApp.start for direct
     *  Maven launch) with a single start. Safe to call again after a failed start. */
    public static synchronized Path boot(Path root){
        try{
            start(root);
            installConsoleCapture();
            var prior=Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler((t,ex)->{
                error("uncaught/"+t.getName(),ex);
                if(prior!=null)prior.uncaughtException(t,ex);
            });
            event("app.launch",Map.of("pid",ProcessHandle.current().pid(),
                "cwd",System.getProperty("user.dir",""),
                "args",Objects.toString(System.getProperty("dumbmachine.launch.args"),""),
                "journal",path.getFileName().toString()));
            LiveTelemetry.start();
        }catch(Exception failure){
            System.err.println("Telemetry bootstrap failed: "+failure);
        }
        return path;
    }

    public static String redact(String text,String key){
        String s=Objects.toString(text,"");
        if(key!=null&&!key.isBlank())s=s.replace(key,"[redacted]");
        return SECRET.matcher(s).replaceAll("[redacted]");
    }
    public static String redact(String text){return redact(text,credential);}
    private static Object clean(Object v,String key,int depth){
        if(depth>64)return "[depth limit]";
        if(v instanceof Map<?,?> map){
            var out=new LinkedHashMap<String,Object>();
            for(var e:map.entrySet()){
                String name=Objects.toString(e.getKey(),"");String normalized=name.toLowerCase(Locale.ROOT).replaceAll("[^a-z]","");
                out.put(redact(name,key),SECRET_FIELDS.contains(normalized)||normalized.endsWith("apikey")||normalized.endsWith("password")?"[redacted]":clean(e.getValue(),key,depth+1));
            }
            return out;
        }
        if(v instanceof Iterable<?> list){var out=new ArrayList<Object>();for(var x:list)out.add(clean(x,key,depth+1));return out;}
        if(v instanceof String s){
            String trimmed=s.strip();
            if(trimmed.startsWith("{")&&trimmed.endsWith("}"))try{return json(clean(Json.parse(trimmed),key,depth+1));}catch(RuntimeException ignored){}
            return redact(s,key);
        }
        return v;
    }
    public static String json(Object v){
        if(v==null)return "null";
        if(v instanceof Number n)return Double.isFinite(n.doubleValue())?n.toString():"null";
        if(v instanceof Boolean)return v.toString();
        if(v instanceof Map<?,?> m){var join=new StringJoiner(",","{","}");m.forEach((k,x)->join.add(Json.quote(String.valueOf(k))+":"+json(x)));return join.toString();}
        if(v instanceof Iterable<?> list){var join=new StringJoiner(",","[","]");for(var x:list)join.add(json(x));return join.toString();}
        return Json.quote(v.toString());
    }
    public static synchronized void event(String name,Map<String,?> data){
        if(path==null||finishing||!failure.isEmpty())return;
        append(name,clean(data,credential,0),false);
    }
    public static synchronized void exchange(String actor,String phase,String ticket,String content,String key){
        if(path==null||finishing||!failure.isEmpty())return;
        String safe;
        try{safe=json(clean(Json.parse(content),key,0));}catch(RuntimeException malformed){safe=redact(content,key);}
        var chunks=new ArrayList<String>();
        for(int start=0;start<safe.length();){
            int end=Math.min(safe.length(),start+CHUNK);
            if(end<safe.length()&&Character.isHighSurrogate(safe.charAt(end-1)))end--;
            chunks.add(safe.substring(start,end));start=end;
        }
        if(chunks.isEmpty())chunks.add("");
        for(int i=0;i<chunks.size();i++)
            append("model.exchange",Map.of("actor",actor,"phase",phase,"ticket",ticket,"part",i+1,"parts",chunks.size(),"characters",safe.length(),"text",chunks.get(i)),true);
    }
    public static void error(String area,Throwable error){
        var chain=new ArrayList<Object>();var seen=Collections.newSetFromMap(new IdentityHashMap<Throwable,Boolean>());
        for(Throwable t=error;t!=null&&chain.size()<5&&seen.add(t);t=t.getCause())
            chain.add(Map.of("type",t.getClass().getName(),"message",redact(Objects.toString(t.getMessage(),"")),"stack",Arrays.stream(t.getStackTrace()).limit(40).map(StackTraceElement::toString).toList()));
        event("error",Map.of("area",area,"causes",chain));
    }
    private static String line(String name,Object data){
        var row=new LinkedHashMap<String,Object>();
        row.put("seq",++sequence);row.put("time",Instant.now().toString());row.put("elapsedMs",(System.nanoTime()-started)/1_000_000);row.put("session",session);row.put("event",name);row.put("thread",Thread.currentThread().getName());row.put("data",data);
        return json(row)+"\n";
    }
    private static void append(String name,Object data,boolean transcript){
        counts.merge(name,1L,Long::sum);
        String value=line(name,data);long size=value.getBytes(StandardCharsets.UTF_8).length;
        if((transcript?exchangeBytes:eventBytes)+size>(transcript?EXCHANGE_LIMIT:EVENT_LIMIT)||!queue.offer(value)){
            if(transcript)transcriptDropped++;else dropped++;return;
        }
        if(transcript)exchangeBytes+=size;else eventBytes+=size;
    }
    private record Barrier(CompletableFuture<Long> length){}
    private record Seal(CompletableFuture<Path> sealed){}
    private static void drain(BufferedWriter writer){
        Object item=null;
        try{
            while(!finishing||!queue.isEmpty()){
                item=queue.poll(200,TimeUnit.MILLISECONDS);
                if(item instanceof String s){
                    if(writer==null)writer=Files.newBufferedWriter(path,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE);
                    writer.write(s);writer.flush();
                }else if(item instanceof Barrier b){
                    if(writer!=null)writer.flush();
                    b.length().complete(Files.exists(path)?Files.size(path):0L);
                }else if(item instanceof Seal seal){
                    Path old=path;
                    if(writer!=null){writer.close();writer=null;}
                    if(Files.exists(old)){
                        Path next;
                        do{next=old.getParent().resolve(stem+" part "+(++segment)+".jsonl");}
                        while(Files.exists(next)||Files.exists(next.resolveSibling(next.getFileName().toString().replaceFirst("\\.jsonl$",".7z"))));
                        path=next;
                        seal.sealed().complete(old);
                    }else seal.sealed().complete(null);
                }
                item=null;
            }
        }catch(IOException|InterruptedException ex){
            failure=ex.getClass().getSimpleName();System.err.println("Telemetry disk writer: "+failure);
        }finally{
            if(writer!=null)try{writer.close();}catch(IOException ignored){}
            var error=new IOException("Telemetry writer stopped");
            if(item instanceof Seal seal)seal.sealed().completeExceptionally(error);
            if(item instanceof Barrier barrier)barrier.length().completeExceptionally(error);
            for(Object x:queue){
                if(x instanceof Barrier barrier)barrier.length().completeExceptionally(error);
                if(x instanceof Seal seal)seal.sealed().completeExceptionally(error);
            }
        }
    }
    /** Close the current part before compression; queued and subsequent events are not lost.
     * The next part is only created when there is something new to record. */
    public static synchronized Path sealForPacking()throws Exception{
        if(path==null)throw new IOException("No session journal");
        if(!failure.isEmpty())throw new IOException("Telemetry writer failed: "+failure);
        if(finishing){
            if(disk!=null)disk.join(5000);
            if(disk!=null&&disk.isAlive())throw new IOException("Telemetry still closing");
            return Files.exists(path)?path:null;
        }
        var sealed=new CompletableFuture<Path>();
        if(!queue.offer(new Seal(sealed),5,TimeUnit.SECONDS))throw new IOException("Telemetry queue busy");
        return sealed.get(10,TimeUnit.SECONDS);
    }
    public static void sample(){
        var r=Runtime.getRuntime();long count=0,millis=0;
        for(var gc:java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()){
            if(gc.getCollectionCount()>=0)count+=gc.getCollectionCount();if(gc.getCollectionTime()>=0)millis+=gc.getCollectionTime();
        }
        event("runtime.sample",Map.of("heapUsedBytes",r.totalMemory()-r.freeMemory(),"heapCommittedBytes",r.totalMemory(),"heapMaxBytes",r.maxMemory(),"threads",java.lang.management.ManagementFactory.getThreadMXBean().getThreadCount(),"gcCount",count,"gcMillis",millis));
    }
    /** A consistent prefix of the current process journal, including queued records. */
    public static void snapshot(Path target)throws Exception{
        Path source;long length;CompletableFuture<Long> barrier=null;
        synchronized(SessionTelemetry.class){
            if(path==null)throw new IOException("No session journal");
            source=path;
            if(!finishing){
                if(!failure.isEmpty())throw new IOException("Telemetry writer failed: "+failure);
                barrier=new CompletableFuture<>();
                if(!queue.offer(new Barrier(barrier),5,TimeUnit.SECONDS))throw new IOException("Telemetry queue busy");
            }
        }
        if(barrier!=null)length=barrier.get(10,TimeUnit.SECONDS);
        else{if(disk!=null)disk.join(5000);if(disk!=null&&disk.isAlive())throw new IOException("Telemetry still closing");length=Files.size(source);}
        if(source.toAbsolutePath().normalize().equals(target.toAbsolutePath().normalize()))throw new IOException("Cannot overwrite the live journal");
        if(length==0){Files.createFile(target);return;}
        try(var in=Files.newInputStream(source);var out=Files.newOutputStream(target,StandardOpenOption.CREATE_NEW)){
            byte[] buf=new byte[8192];long remaining=length;
            while(remaining>0){int n=in.read(buf,0,(int)Math.min(buf.length,remaining));if(n<0)throw new EOFException("Journal shortened");out.write(buf,0,n);remaining-=n;}
        }
    }
    // ------------------------------------------------------------------ operation spans

    /** A correlated, concurrent-safe operation span: {@code op.begin}/{@code op.end} JSONL events
     *  sharing one span id, with wall duration and explicit outcome. Nesting/concurrency are
     *  supported by construction (events keyed by span id, never a single "current" slot). */
    public static Span span(String component,String operation){return span(component,operation,Map.of());}
    public static Span span(String component,String operation,Map<String,?> attributes){
        String id=UUID.randomUUID().toString();
        if(path==null||finishing||!failure.isEmpty())return new Span(id,component,operation,false);
        ACTIVE.put(id,System.nanoTime());
        var data=new LinkedHashMap<String,Object>();
        data.put("spanId",id);data.put("component",component);data.put("operation",operation);
        data.put("thread",Thread.currentThread().getName());
        if(attributes!=null&&!attributes.isEmpty())data.putAll((Map<String,Object>)clean(attributes,credential,0));
        event("op.begin",data);
        return new Span(id,component,operation,true);
    }

    public static final class Span implements AutoCloseable {
        private final String id,component,operation;
        private final boolean recording;
        private volatile boolean closed;
        private Span(String id,String component,String operation,boolean recording){
            this.id=id;this.component=component;this.operation=operation;this.recording=recording;
        }
        /** Ends the span with outcome {@code ok|failed|cancelled}; idempotent (balanced spans). */
        public void end(String outcome){end(outcome,null);}
        public void end(String outcome,Map<String,?> attributes){
            if(!recording||closed||outcome==null)return;
            closed=true;
            Long start=ACTIVE.remove(id);
            var data=new LinkedHashMap<String,Object>();
            data.put("spanId",id);data.put("component",component);data.put("operation",operation);
            data.put("outcome",outcome);
            data.put("durationMs",start==null?0:(System.nanoTime()-start)/1_000_000);
            if(attributes!=null&&!attributes.isEmpty())data.putAll((Map<String,Object>)clean(attributes,credential,0));
            event("op.end",data);
        }
        @Override public void close(){end(LiveTelemetry.OK);}
        /** Records the throwable and ends the span FAILED. */
        public void fail(Throwable error){
            if(recording&&!closed)SessionTelemetry.error(component+"/"+operation,error);
            end(LiveTelemetry.FAILED);
        }
    }

    /** Open-span ids with age, for the heartbeat and diagnostics surface. */
    public static List<String> activeSpans(){
        long now=System.nanoTime();
        var out=new ArrayList<String>();
        for(var e:ACTIVE.entrySet())
            out.add(e.getKey().substring(0,8)+" "+((now-e.getValue())/1_000_000)+"ms");
        return out;
    }
    private static final java.util.concurrent.ConcurrentMap<String,Long> ACTIVE=new java.util.concurrent.ConcurrentHashMap<>();

    // ------------------------------------------------------------------ console + JUL capture

    /** Captures JUL records (INFO+) and stderr/stdout lines into the journal (redacted, bounded
     *  line length) while writing through untouched — diagnostics never swallow console output.
     *  The failure path cannot recurse: the disk writer prints only when recording already failed,
     *  and event() drops further events then. */
    public static synchronized void installConsoleCapture(){
        if(consoleCaptured)return;
        consoleCaptured=true;
        var root=java.util.logging.LogManager.getLogManager().getLogger("");
        if(root!=null){
            var handler=new java.util.logging.Handler(){
                @Override public void publish(java.util.logging.LogRecord record){
                    if(record.getLevel().intValue()<java.util.logging.Level.INFO.intValue())return;
                    var data=new LinkedHashMap<String,Object>();
                    data.put("level",record.getLevel().getName());
                    data.put("logger",record.getLoggerName());
                    data.put("message",redact(getLogMessage(record)));
                    if(record.getThrown()!=null)
                        data.put("throwable",record.getThrown().getClass().getName()+": "+record.getThrown().getMessage());
                    event("log.jul",data);
                }
                private String getLogMessage(java.util.logging.LogRecord record){
                    try{return java.text.MessageFormat.format(record.getMessage(),record.getParameters());}
                    catch(RuntimeException malformed){return record.getMessage();}
                }
                @Override public void flush(){}
                @Override public void close(){}
            };
            root.addHandler(handler);
        }
        System.setErr(tee(System.err,"console.stderr"));
        System.setOut(tee(System.out,"console.stdout"));
    }
    private static boolean consoleCaptured;

    private static PrintStream tee(PrintStream real,String eventName){
        var buffer=new StringBuilder();
        var sink=new java.io.OutputStream(){
            @Override public void write(int b){
                real.write(b);
                accept((char)(b&0xFF));
            }
            @Override public void write(byte[] buf,int off,int len){
                real.write(buf,off,len);
                for(int i=off;i<off+len;i++)accept((char)(buf[i]&0xFF));
            }
            private void accept(char c){
                if(c=='\n'){String text=buffer.toString().strip();buffer.setLength(0);
                    if(!text.isEmpty())event(eventName,Map.of("line",redact(text)));}
                else if(c!='\r'&&buffer.length()<8000)buffer.append(c);
            }
            @Override public void flush(){real.flush();}
        };
        return new PrintStream(sink,false,StandardCharsets.UTF_8);
    }

    public static void stop(){
        synchronized(SessionTelemetry.class){
            if(path==null||finishing)return;
            try{
                String end=line("session.end",Map.of("eventCounts",counts,"droppedEvents",dropped,"droppedTranscriptParts",transcriptDropped,"transcriptBytes",exchangeBytes,"recordingError",failure));
                if(!queue.offer(end,500,TimeUnit.MILLISECONDS))System.err.println("Telemetry summary queue full");
            }catch(InterruptedException ex){Thread.currentThread().interrupt();}
            finally{finishing=true;}
        }
        try{if(disk!=null)disk.join(2000);}catch(InterruptedException ex){Thread.currentThread().interrupt();}
        // Reset to a pristine state so a later start() opens a fresh journal (tests start/stop
        // several sessions in one JVM; production stops once at exit — both get clean semantics).
        synchronized(SessionTelemetry.class){
            path=null;stem=null;disk=null;finishing=false;failure="";
            counts.clear();sequence=0;eventBytes=0;exchangeBytes=0;dropped=0;transcriptDropped=0;
            ACTIVE.clear();
        }
    }
}
