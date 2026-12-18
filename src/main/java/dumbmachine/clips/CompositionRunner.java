package dumbmachine.clips;

import java.nio.file.*;
import java.io.IOException;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Bounded native CLIPS execution in a quarantined worker JVM. Runs one validated rule set
 *  (canonical elements, any arity; constant zero-slot rules have no firing here) against
 *  color-membership facts and returns fired candidates with ordered slot bindings. */
public final class CompositionRunner {
    public record Fact(long handle,long color){}
    public record Candidate(long color,long production,List<Long> slots){
        public long left(){ if(slots.size()!=2)throw new IllegalStateException("Not a binary candidate"); return slots.get(0); }
        public long right(){ if(slots.size()!=2)throw new IllegalStateException("Not a binary candidate"); return slots.get(1); }
    }
    public record Round(List<Candidate> candidates,long firings,boolean capped){}
    private CompositionRunner(){}
    public static Round run(List<CompositionRule> rules,List<Fact> facts,int cap,Duration timeout)throws IOException,InterruptedException{
        if(rules.size()>128||facts.size()>3000||cap<1||cap>1000||timeout.isNegative()||timeout.isZero())throw new IllegalArgumentException("Worker bounds");
        Path input=Files.createTempFile("dm-compose-", ".txt"),log=null;
        Process process=null;
        try{
            log=Files.createTempFile("dm-compose-", ".log");
            var lines=new ArrayList<String>();lines.add(Integer.toString(cap));
            for(var r:rules)if(r.slotCount()>0)lines.add("R\t"+r.id()+"\t"+r.name()+"\t"+r.encode());
            for(var f:facts)lines.add("F\t"+f.handle()+"\t"+f.color());
            Files.write(input,lines);
            String java=Path.of(System.getProperty("java.home"),"bin",System.getProperty("os.name").startsWith("Windows")?"java.exe":"java").toString();
            process=new ProcessBuilder(java,"-Xmx128m","--enable-native-access=ALL-UNNAMED","-Djava.library.path="+System.getProperty("java.library.path"),"-cp",System.getProperty("java.class.path"),CompositionWorker.class.getName(),input.toString())
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
            if(!process.waitFor(Math.max(1,timeout.toMillis()),TimeUnit.MILLISECONDS))throw new IOException("CLIPS composition timed out");
            var output=Files.readAllLines(log);
            if(process.exitValue()!=0)throw new IOException("CLIPS worker failed: "+String.join("\n",output));
            var candidates=new ArrayList<Candidate>();long fired=-1;
            for(String line:output){
                var fields=line.split("\t",-1);
                if(fields[0].equals("C")&&fields.length>=3){
                    var slots=new ArrayList<Long>();
                    for(int i=3;i<fields.length;i++)slots.add(Long.parseLong(fields[i]));
                    candidates.add(new Candidate(Long.parseLong(fields[1]),Long.parseLong(fields[2]),List.copyOf(slots)));
                }
                else if(fields[0].equals("DONE")&&fields.length==2)fired=Long.parseLong(fields[1]);
            }
            if(fired<0||fired>cap||candidates.size()>fired)throw new IOException("Invalid CLIPS response");
            return new Round(List.copyOf(candidates),fired,fired==cap);
        }finally{
            if(process!=null&&process.isAlive()){
                process.destroyForcibly();
                process.waitFor(2,TimeUnit.SECONDS);
            }
            Files.deleteIfExists(input);if(log!=null)Files.deleteIfExists(log);
        }
    }
}