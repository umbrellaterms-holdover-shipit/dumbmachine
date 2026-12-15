package dumbmachine.clips;

import net.sf.clipsrules.jni.Environment;
import java.nio.file.*;
import java.util.*;

/** Runs only fixed templates and validated binary composition rules. */
public final class CompositionWorker {
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("Request file required");
        var lines=Files.readAllLines(Path.of(args[0]));
        if(lines.isEmpty()||lines.size()>4096)throw new IllegalArgumentException("Invalid request size");
        int limit=Integer.parseInt(lines.get(0));
        if(limit<1||limit>1000)throw new IllegalArgumentException("Invalid firing cap");
        var clips=new Environment();
        // This JVM owns exactly one native environment. OS process teardown reclaims it.
        // CLIPSJNI destroy() can throw while deleting its internal BaseRouter.
        // Do not let teardown obscure a rule or assertion failure.
        {
            clips.build("(deftemplate candidate (slot left) (slot right) (slot color) (slot production))");
            var facts=new ArrayList<long[]>();
            var rules=new HashMap<String,Long>();
            for(String line:lines.subList(1,lines.size())){
                String[] f=line.split("\\t",-1);
                if(f[0].equals("R")&&f.length==6){
                    var rule=new CompositionRule(Long.parseLong(f[1]),f[2],Long.parseLong(f[3]),Long.parseLong(f[4]),Long.parseLong(f[5]));
                    if(rules.putIfAbsent(rule.name(),rule.id())!=null)throw new IllegalArgumentException("Duplicate rule name");
                    clips.build(rule.clips());
                }else if(f[0].equals("F")&&f.length==3){
                    long handle=Long.parseLong(f[1]),color=Long.parseLong(f[2]);
                    if(handle<=0||color<=0)throw new IllegalArgumentException("Invalid fact");
                    facts.add(new long[]{handle,color});
                }else throw new IllegalArgumentException("Invalid request row");
            }
            clips.reset();
            for(var f:facts)clips.assertString("(has-color "+f[0]+" "+f[1]+")");
            long fired=clips.run(limit);
            String all="(find-all-facts ((?c candidate)) TRUE)";
            int size=Integer.parseInt(clips.eval("(length$ "+all+")").toString());
            if(size>limit||size<0)throw new IllegalStateException("Candidate count exceeds bound");
            for(int i=1;i<=size;i++){
                String fact="(nth$ "+i+" "+all+")";
                String a=slot(clips,fact,"left"),b=slot(clips,fact,"right"),color=slot(clips,fact,"color");
                Long rule=rules.get(slot(clips,fact,"production"));
                if(rule==null)throw new IllegalStateException("Unknown production");
                System.out.println("C\t"+a+"\t"+b+"\t"+color+"\t"+rule);
            }
            System.out.println("DONE\t"+fired);
        }
    }
    private static String slot(Environment clips,String fact,String slot) throws net.sf.clipsrules.jni.CLIPSException {
        return clips.eval("(fact-slot-value "+fact+" "+slot+")").toString();
    }
}
