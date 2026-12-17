package dumbmachine.clips;

import java.nio.file.*;
import java.io.IOException;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Forks one quarantined worker JVM per typed round. Protocol v2; worker never parses author text. */
public final class TypedRunner {
    public record Fact(long id,String kind,String name,long color){}
    public record Candidate(long ruleId,String outKind,String outName,long left,long right,long color){}
    public record Link(long from,long to,String label){}
    public record Round(List<Candidate> candidates,List<Link> links,long firings,boolean capped){}
    private TypedRunner(){}
    public static Round run(List<ProductionRule> rules,List<Fact> facts,int cap,Duration timeout)throws IOException,InterruptedException{
        if(rules.size()>128||facts.size()>3000||cap<1||cap>1000||timeout.isNegative()||timeout.isZero())
            throw new IllegalArgumentException("Worker bounds");
        Path input=Files.createTempFile("dm-typed-", ".txt"),log=null;
        Process process=null;
        try{
            log=Files.createTempFile("dm-typed-", ".log");
            var lines=new ArrayList<String>();lines.add(Integer.toString(cap));
            for(var r:rules){
                var row=new StringBuilder("R\t").append(r.id()).append('\t').append(r.name()).append('\t')
                    .append(r.leftKind()).append('\t').append(r.leftColor()).append('\t')
                    .append(r.rightKind()).append('\t').append(r.rightColor()).append('\t')
                    .append(r.outKind()).append('\t').append(r.outColor());
                row.append('\t').append(r.outName()==null?"-":r.outName());
                if(r.linkLabel()!=null)row.append('\t').append(r.linkLabel());
                lines.add(row.toString());
            }
            for(var f:facts)lines.add("F\t"+f.id()+"\t"+f.kind()+"\t"+(f.name()==null?"-":f.name())+"\t"+f.color());
            Files.write(input,lines);
            String java=Path.of(System.getProperty("java.home"),"bin",System.getProperty("os.name").startsWith("Windows")?"java.exe":"java").toString();
            process=new ProcessBuilder(java,"-Xmx128m","--enable-native-access=ALL-UNNAMED","-Djava.library.path="+System.getProperty("java.library.path"),"-cp",System.getProperty("java.class.path"),TypedWorker.class.getName(),input.toString())
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
            if(!process.waitFor(Math.max(1,timeout.toMillis()),TimeUnit.MILLISECONDS))throw new IOException("CLIPS typed worker timed out");
            var output=Files.readAllLines(log);
            if(process.exitValue()!=0)throw new IOException("CLIPS typed worker failed: "+String.join("\n",output));
            var candidates=new ArrayList<Candidate>();var links=new ArrayList<Link>();long fired=-1;
            for(String line:output){
                var fields=line.split("\t",-1);
                if(fields[0].equals("C")&&fields.length==7)
                    candidates.add(new Candidate(Long.parseLong(fields[1]),fields[2],fields[3],
                        Long.parseLong(fields[4]),Long.parseLong(fields[5]),Long.parseLong(fields[6])));
                else if(fields[0].equals("L")&&fields.length==4)links.add(new Link(Long.parseLong(fields[1]),Long.parseLong(fields[2]),fields[3]));
                else if(fields[0].equals("DONE")&&fields.length==2)fired=Long.parseLong(fields[1]);
            }
            if(fired<0||fired>cap||candidates.size()>fired)throw new IOException("Invalid typed CLIPS response");
            for(var cd:candidates)if(cd.left()<=0||cd.right()<=0||cd.color()<=0||cd.ruleId()<=0)throw new IOException("Invalid typed candidate ids");
            return new Round(List.copyOf(candidates),List.copyOf(links),fired,fired==cap);
        }finally{
            if(process!=null&&process.isAlive()){
                process.destroyForcibly();
                process.waitFor(2,TimeUnit.SECONDS);
            }
            Files.deleteIfExists(input);if(log!=null)Files.deleteIfExists(log);
        }
    }
}
