package dumbmachine.clips;

import net.sf.clipsrules.jni.Environment;
import java.nio.file.*;
import java.util.*;

/** Runs only fixed templates and validated composition rules lowered from {@link CompositionRule}.
 *  Rules arrive in canonical serialized form and are re-validated here; constant (zero-slot)
 *  productions have no CLIPS lowering and are skipped (the host applies them by material equality).
 */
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
            clips.build("(deftemplate candidate (multifield slots) (slot color) (slot production))");
            var facts=new ArrayList<long[]>();
            var rules=new HashMap<String,Long>();
            for(String line:lines.subList(1,lines.size())){
                String[] f=line.split("\\t",-1);
                if(f[0].equals("R")&&f.length==4){
                    var rule=CompositionRule.parse(Long.parseLong(f[1]),f[2],f[3]);
                    if(rules.putIfAbsent(rule.name(),rule.id())!=null)throw new IllegalArgumentException("Duplicate rule name");
                    if(rule.slotCount()>0)clips.build(rule.clips());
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
                long color=Long.parseLong(slot(clips,fact,"color"));
                Long rule=rules.get(slot(clips,fact,"production"));
                if(rule==null)throw new IllegalStateException("Unknown production");
                var sb=new StringBuilder("C\t").append(color).append('\t').append(rule);
                for(long b:slots(clips,fact,"slots"))sb.append('\t').append(b);
                System.out.println(sb);
            }
            System.out.println("DONE\t"+fired);
        }
    }
    private static String slot(Environment clips,String fact,String slotName) throws net.sf.clipsrules.jni.CLIPSException {
        return clips.eval("(fact-slot-value "+fact+" "+slotName+")").toString();
    }
    private static List<Long> slots(Environment clips,String fact,String slotName)throws Exception{
        String v=slot(clips,fact,slotName).strip();
        if(v.startsWith("(")&&v.endsWith(")"))v=v.substring(1,v.length()-1).strip();
        if(v.isEmpty())return List.of();
        var out=new ArrayList<Long>();
        for(String t:v.split("\\s+"))out.add(Long.parseLong(t));
        return List.copyOf(out);
    }
}