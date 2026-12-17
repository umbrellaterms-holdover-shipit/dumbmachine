package dumbmachine.clips;

import net.sf.clipsrules.jni.Environment;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;

/** Runs only host-validated typed production descriptors. Rule matching uses ordered item facts
 *  (arity 7: KIND ID COLOR PRODUCTION LEFT RIGHT) because this CLIPSJNI build rejects deftemplate
 *  patterns; result facts are asserted into deftemplates and read by named slots (as the legacy
 *  worker does). Nothing arbitrary is parsed: rule text is rebuilt purely from descriptor fields. */
public final class TypedWorker {
    private static final Pattern SYMBOL=Pattern.compile("[A-Za-z][A-Za-z0-9_-]{0,63}");
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("Request file required");
        var lines=Files.readAllLines(Path.of(args[0]));
        if(lines.isEmpty()||lines.size()>4096)throw new IllegalArgumentException("Invalid request size");
        int limit=Integer.parseInt(lines.get(0));
        if(limit<1||limit>1000)throw new IllegalArgumentException("Invalid firing cap");
        var clips=new Environment();
        var nameToId=new HashMap<String,String>();
        {
            clips.build("(deftemplate candidate (slot kind) (slot id) (slot color) (slot left) (slot right) (slot production))");
            clips.build("(deftemplate candlink (slot from) (slot to) (slot label))");
            for(String line:lines.subList(1,lines.size())){
                String[] f=line.split("\\t",-1);
                if(f[0].equals("R")&&(f.length==9||f.length==10)){
                    String ruleId=f[1];
                    Long.parseLong(ruleId);
                    String name=f[2],leftKind=f[3],rightKind=f[5],outKind=f[7];
                    long leftColor=Long.parseLong(f[4]),rightColor=Long.parseLong(f[6]),outColor=Long.parseLong(f[8]);
                    if(!SYMBOL.matcher(name).matches()||!SYMBOL.matcher(leftKind).matches()
                        ||!SYMBOL.matcher(rightKind).matches()||!SYMBOL.matcher(outKind).matches())
                        throw new IllegalArgumentException("Invalid typed descriptor symbol");
                    String body="(defrule "+name+
                        " (item "+leftKind+" ?a "+leftColor+" ?p1 ?c1 ?c2)"+
                        " (item "+rightKind+" ?b "+rightColor+" ?p2 ?c3 ?c4) => "+
                        "(assert (candidate (kind "+outKind+") (id 0) (color "+outColor+") (left ?a) (right ?b) (production "+name+")))";
                    if(f.length==10){
                        String label=f[9];
                        if(!SYMBOL.matcher(label).matches())throw new IllegalArgumentException("Invalid link label");
                        body+=" (assert (candlink (from ?a) (to ?b) (label "+label+")))";
                    }
                    body+=")";
                    clips.build(body);
                    nameToId.put(name,ruleId);
                }else if(f[0].equals("F")&&f.length==4){
                    Long.parseLong(f[1]);
                    Long.parseLong(f[3]);
                    if(!SYMBOL.matcher(f[2]).matches())throw new IllegalArgumentException("Invalid typed fact kind");
                }else throw new IllegalArgumentException("Invalid typed request row");
            }
            clips.reset();
            for(String line:lines.subList(1,lines.size())){
                String[] f=line.split("\\t",-1);
                if(f[0].equals("F")&&f.length==4)clips.assertString("(item "+f[2]+" "+f[1]+" "+f[3]+" nil 0 0)");
            }
            long fired=clips.run(limit);
            int candidates=0;
            String all="(find-all-facts ((?c candidate)) TRUE)";
            int size=Integer.parseInt(clips.eval("(length$ "+all+")").toString());
            if(size>limit||size<0)throw new IllegalStateException("Typed candidate count exceeds bound");
            for(int i=1;i<=size;i++){
                String fact="(nth$ "+i+" "+all+")";
                String production=slot(clips,fact,"production");
                String ruleId=nameToId.get(production);
                if(ruleId==null)throw new IllegalStateException("Candidate without a known production");
                if(candidates++>=limit)continue;
                System.out.println("C\t"+ruleId+"\t"+slot(clips,fact,"kind")+"\t"+slot(clips,fact,"left")+"\t"+slot(clips,fact,"right")+"\t"+slot(clips,fact,"color"));
            }
            String links="(find-all-facts ((?l candlink)) TRUE)";
            int linkSize=Integer.parseInt(clips.eval("(length$ "+links+")").toString());
            if(linkSize>limit||linkSize<0)throw new IllegalStateException("Typed link count exceeds bound");
            for(int i=1;i<=linkSize;i++){
                String fact="(nth$ "+i+" "+links+")";
                System.out.println("L\t"+slot(clips,fact,"from")+"\t"+slot(clips,fact,"to")+"\t"+slot(clips,fact,"label"));
            }
            System.out.println("DONE\t"+fired);
        }
    }
    private static String slot(Environment clips,String fact,String slotName) throws net.sf.clipsrules.jni.CLIPSException {
        return clips.eval("(fact-slot-value "+fact+" "+slotName+")").toString();
    }
}
