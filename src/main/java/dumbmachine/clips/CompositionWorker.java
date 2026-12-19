package dumbmachine.clips;

import net.sf.clipsrules.jni.Environment;
import java.nio.file.*;
import java.util.*;

/** Runs only fixed templates and validated rules lowered from {@link CompositionRule}
 *  (COMPOSE and CLASSIFY kinds; protocol v2, plan Section 3.2). Rules arrive in canonical
 *  serialized form and are re-validated here; constant (zero-slot) productions have no CLIPS
 *  lowering and are skipped (the host applies them by material equality).
 *
 *  <p>Request rows: {@code R <id> <name> <kind> <encoded>}, {@code K <rule-id> <confidence>},
 *  {@code F <handle> <color>} (observed color facts), {@code M <handle> <escaped-material>},
 *  {@code T <handle> <pos> <escaped-surface>} (lazy token facts), {@code S <rule> <handle> <pred-id>}
 *  (host-evaluated structural facts), {@code Y <handle> <production>} (derived-by facts).
 *  The bridge rule turns every derived color into a {@code has-color} fact, so CLASSIFY rules
 *  with {@code has-color} dependencies fire on already-derived colors and COMPOSE rules consume
 *  them (positive dependency, bounded agenda within one {@code run}). Response rows:
 *  {@code D <handle> <color> <production> <basis> <confidence>} derived facts,
 *  {@code C ...} composition candidates and {@code DONE <firings>}.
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
            clips.build("(deftemplate derive (slot handle) (slot color) (slot production))");
            clips.build("(deftemplate struct (slot rule) (slot handle) (slot predicate))");
            clips.build("(deftemplate token (slot handle) (slot position) (slot surface))");
            clips.build("(deftemplate derived (slot handle) (slot production))");
            var facts=new ArrayList<long[]>();
            var lazyFacts=new ArrayList<String>();
            var rules=new HashMap<String,Long>();
            var confidence=new HashMap<Long,Double>();
            var classifyRules=new ArrayList<CompositionRule>();
            var refsByRule=new HashMap<Long,Set<Long>>();
            boolean hasClassify=false;
            for(String line:lines.subList(1,lines.size())){
                String[] f=line.split("\\t",-1);
                switch(f[0]){
                    case "R"->{
                        if(f.length!=5)throw new IllegalArgumentException("Invalid rule row");
                        var kind=CompositionRule.Kind.valueOf(f[3]);
                        var rule=CompositionRule.parse(Long.parseLong(f[1]),f[2],f[4]);
                        if(rule.kind()!=kind)throw new IllegalArgumentException("Rule kind mismatch for "+f[2]);
                        if(rules.putIfAbsent(rule.name(),rule.id())!=null)throw new IllegalArgumentException("Duplicate rule name");
                        if(rule.kind()==CompositionRule.Kind.CLASSIFY){ classifyRules.add(rule); hasClassify=true; }
                        else if(rule.slotCount()>0)clips.build(rule.clips());
                        if(rule.kind()==CompositionRule.Kind.CLASSIFY){
                            var refs=new HashSet<>(rule.colors());refs.remove(rule.output());
                            refsByRule.put(rule.id(),Set.copyOf(refs));
                        }
                    }
                    case "K"->{
                        if(f.length!=3)throw new IllegalArgumentException("Invalid confidence row");
                        double p=Double.parseDouble(f[2]);
                        if(!Double.isFinite(p)||p<=0||p>1)throw new IllegalArgumentException("Invalid rule confidence");
                        confidence.put(Long.parseLong(f[1]),p);
                    }
                    case "F"->{
                        if(f.length!=3)throw new IllegalArgumentException("Invalid fact row");
                        long handle=Long.parseLong(f[1]),color=Long.parseLong(f[2]);
                        if(handle<=0||color<=0)throw new IllegalArgumentException("Invalid fact");
                        facts.add(new long[]{handle,color});
                    }
                    case "M"->{
                        if(f.length!=3)throw new IllegalArgumentException("Invalid material row");
                        // Authoritative material per handle; escaping must round-trip. Predicate
                        // evaluation happens host-side (lazy structural facts), so the worker
                        // only validates the row here.
                        if(unescape(f[2]).isEmpty())throw new IllegalArgumentException("Empty material");
                    }
                    case "T"->{
                        if(f.length!=4)throw new IllegalArgumentException("Invalid token row");
                        long handle=Long.parseLong(f[1]),pos=Long.parseLong(f[2]);
                        if(handle<=0||pos<1)throw new IllegalArgumentException("Invalid token row");
                        lazyFacts.add("(token (handle "+handle+") (position "+pos+") (surface "+quote(unescape(f[3]))+"))");
                    }
                    case "S"->{
                        if(f.length!=4)throw new IllegalArgumentException("Invalid struct row");
                        long handle=Long.parseLong(f[2]),pred=Long.parseLong(f[3]);
                        if(handle<=0||pred<1)throw new IllegalArgumentException("Invalid struct row");
                        lazyFacts.add("(struct (rule "+f[1]+") (handle "+handle+") (predicate "+pred+"))");
                    }
                    case "Y"->{
                        if(f.length!=3)throw new IllegalArgumentException("Invalid derived-by row");
                        long handle=Long.parseLong(f[1]),production=Long.parseLong(f[2]);
                        if(handle<=0||production<=0)throw new IllegalArgumentException("Invalid derived-by row");
                        lazyFacts.add("(derived (handle "+handle+") (production "+production+"))");
                    }
                    default->throw new IllegalArgumentException("Invalid request row");
                }
            }
            for(var cr:classifyRules)clips.build(cr.classifyClips());
            // Derived colors become has-color facts so has-color dependencies and COMPOSE rules
            // consume them (positive dependency within the bounded agenda).
            if(hasClassify)clips.build("(defrule dm-derive-bridge (derive (handle ?h) (color ?c) (production ?p)) => (assert (has-color ?h ?c)))");
            clips.reset();
            for(var f:facts)clips.assertString("(has-color "+f[0]+" "+f[1]+")");
            for(String f:lazyFacts)clips.assertString(f);
            long fired=clips.run(limit);
            emitDerived(clips,rules,confidence,refsByRule);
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

    /** Reads derived color facts and emits D rows with conflict/alternative semantics
     *  (plan Section 3.2, correction 9): same color from multiple productions is RULE_ALTERNATIVE
     *  (confidence 1 - PI(1-pi)); colors for one handle that are NOT linked by a has-color
     *  dependency chain are incompatible derivations -> RULE_CONFLICT (reduced confidence,
     *  retained). A dependency chain (verb -> action) is an extension, not a contradiction.
     *  EVIDENCE_CONFLICT is host-side (observed evidence), never here. */
    private static void emitDerived(Environment clips,Map<String,Long> rules,Map<Long,Double> confidence,
                                    Map<Long,Set<Long>> refsByRule)throws Exception{
        String all="(find-all-facts ((?d derive)) TRUE)";
        int size=Integer.parseInt(clips.eval("(length$ "+all+")").toString());
        if(size<0||size>1000)throw new IllegalStateException("Derived fact count exceeds bound");
        var byHandle=new LinkedHashMap<Long,LinkedHashMap<Long,LinkedHashSet<String>>>();
        for(int i=1;i<=size;i++){
            String fact="(nth$ "+i+" "+all+")";
            long handle=Long.parseLong(slot(clips,fact,"handle"));
            long color=Long.parseLong(slot(clips,fact,"color"));
            String production=slot(clips,fact,"production");
            byHandle.computeIfAbsent(handle,k->new LinkedHashMap<>())
                .computeIfAbsent(color,k->new LinkedHashSet<>()).add(production);
        }
        for(var h:byHandle.entrySet()){
            long handle=h.getKey();
            boolean conflict=hasConflict(h.getValue(),rules,refsByRule);
            for(var c:h.getValue().entrySet()){
                long color=c.getKey();
                double combined=1.0;
                for(String p:c.getValue())combined*=1.0-confidence(p,rules,confidence);
                double conf=1.0-combined;
                CompositionRunner.Basis basis=conflict?CompositionRunner.Basis.RULE_CONFLICT
                    :(c.getValue().size()==1?CompositionRunner.Basis.RULE:CompositionRunner.Basis.RULE_ALTERNATIVE);
                if(conflict)conf*=0.5; // reduced confidence, retained (never dropped)
                if(conf<0)conf=0;
                for(String p:c.getValue()){
                    Long id=rules.get(p);
                    if(id==null)throw new IllegalStateException("Unknown deriving production");
                    System.out.println("D\t"+handle+'\t'+color+'\t'+id+'\t'+basis.name()+'\t'+String.format(Locale.ROOT,"%.6f",conf));
                }
            }
        }
    }
    /** True when some pair of derived colors for the handle has no has-color dependency link in
     *  either direction: the deriving rules state incompatible color facts for the fragment. */
    private static boolean hasConflict(LinkedHashMap<Long,LinkedHashSet<String>> byColor,Map<String,Long> rules,
                                       Map<Long,Set<Long>> refsByRule){
        var colors=new ArrayList<>(byColor.keySet());
        for(int i=0;i<colors.size();i++){
            for(int j=i+1;j<colors.size();j++){
                long a=colors.get(i),b=colors.get(j);
                if(!linked(a,b,byColor,rules,refsByRule))return true;
            }
        }
        return false;
    }
    private static boolean linked(long a,long b,LinkedHashMap<Long,LinkedHashSet<String>> byColor,Map<String,Long> rules,
                                  Map<Long,Set<Long>> refsByRule){
        for(String p:byColor.get(a)){
            Long id=rules.get(p);
            if(id!=null&&refsByRule.getOrDefault(id,Set.of()).contains(b))return true;
        }
        for(String p:byColor.get(b)){
            Long id=rules.get(p);
            if(id!=null&&refsByRule.getOrDefault(id,Set.of()).contains(a))return true;
        }
        return false;
    }
    private static double confidence(String production,Map<String,Long> rules,Map<Long,Double> confidence){
        Long id=rules.get(production);
        if(id==null)throw new IllegalStateException("Unknown production");
        return confidence.getOrDefault(id,0.9);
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
    static String quote(String s){
        var b=new StringBuilder("\"");
        for(int i=0;i<s.length();i++){
            char ch=s.charAt(i);
            if(ch=='"'||ch=='\\')b.append('\\').append(ch);
            else b.append(ch);
        }
        return b.append('"').toString();
    }
    static String escape(String s){
        var b=new StringBuilder(s.length()+8);
        for(int i=0;i<s.length();i++){
            char ch=s.charAt(i);
            switch(ch){
                case '\\'->b.append("\\\\");
                case '\t'->b.append("\\t");
                case '\n'->b.append("\\n");
                case '\r'->b.append("\\r");
                default->b.append(ch);
            }
        }
        return b.toString();
    }
    static String unescape(String s){
        var b=new StringBuilder(s.length());
        for(int i=0;i<s.length();i++){
            char ch=s.charAt(i);
            if(ch!='\\'){b.append(ch);continue;}
            if(i+1>=s.length())throw new IllegalArgumentException("Bad escape in material");
            char e=s.charAt(++i);
            switch(e){
                case '\\'->b.append('\\');
                case 't'->b.append('\t');
                case 'n'->b.append('\n');
                case 'r'->b.append('\r');
                default->throw new IllegalArgumentException("Bad escape in material");
            }
        }
        return b.toString();
    }
}
