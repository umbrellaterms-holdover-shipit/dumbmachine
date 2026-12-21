package dumbmachine.clips;

import dumbmachine.corpus.Tokenizer;
import java.nio.file.*;
import java.io.IOException;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Bounded native CLIPS execution in a quarantined worker JVM. Runs one validated rule set
 *  (canonical elements, any arity; constant zero-slot rules have no firing here) against
 *  color-membership facts and returns fired candidates with ordered slot bindings.
 *  <p>Protocol v2 (plan Section 3.2) additionally supports CLASSIFY rules: the host evaluates
 *  the referenced structural predicates lazily against each candidate's exact material and
 *  supplies material/token/struct facts; the worker derives color facts with conflict and
 *  alternative semantics. The classic {@link #run} path is unchanged for COMPOSE-only rule sets. */
public final class CompositionRunner {
    /** Prediction basis of a derived color fact (plan Section 3.2 correction 9).
     *  EVIDENCE_CONFLICT is assigned host-side when observed evidence contradicts a derivation. */
    public enum Basis { RULE, RULE_ALTERNATIVE, RULE_CONFLICT, EVIDENCE_CONFLICT }

    public record Fact(long handle,long color){}
    public record Candidate(long color,long production,List<Long> slots){
        public long left(){ if(slots.size()!=2)throw new IllegalStateException("Not a binary candidate"); return slots.get(0); }
        public long right(){ if(slots.size()!=2)throw new IllegalStateException("Not a binary candidate"); return slots.get(1); }
    }
    public record Round(List<Candidate> candidates,long firings,boolean capped){}
    public record Derived(long handle,long color,long production,Basis basis,double confidence){}
    public record ClassifyRound(Round round,List<Derived> derived){}
    private CompositionRunner(){}

    /** COMPOSE-only run, unchanged semantics (no materials: CLASSIFY rules are skipped). */
    public static Round run(List<CompositionRule> rules,List<Fact> facts,int cap,Duration timeout)throws IOException,InterruptedException{
        var cr=classify(rules,facts,Map.of(),Map.of(),Map.of(),cap,timeout);
        return cr.round();
    }

    /** Classification run: derives color facts from CLASSIFY rules over the given fragment
     *  materials, plus COMPOSE candidates consuming derived colors. {@code ruleConfidence}
     *  overrides the nominal per-rule confidence (default 0.9); {@code derivedBy} supplies
     *  derived-by production facts per handle. */
    public static ClassifyRound classify(List<CompositionRule> rules,List<Fact> facts,Map<Long,String> materials,
                                         int cap,Duration timeout)throws IOException,InterruptedException{
        return classify(rules,facts,materials,Map.of(),Map.of(),cap,timeout);
    }
    public static ClassifyRound classify(List<CompositionRule> rules,List<Fact> facts,Map<Long,String> materials,
                                         Map<Long,Double> ruleConfidence,Map<Long,List<Long>> derivedBy,
                                         int cap,Duration timeout)throws IOException,InterruptedException{
        if(rules.size()>128||facts.size()>3000||materials.size()>512||cap<1||cap>1000
            ||timeout.isNegative()||timeout.isZero())throw new IllegalArgumentException("Worker bounds");
        for(long handle:materials.keySet())if(handle<=0)throw new IllegalArgumentException("Invalid material handle");
        Path input=Files.createTempFile("dm-compose-", ".txt"),log=null;
        Process process=null;
        try{
            log=Files.createTempFile("dm-compose-", ".log");
            var lines=new ArrayList<String>();lines.add(Integer.toString(cap));
            for(var r:rules){
                if(r.kind()==CompositionRule.Kind.CLASSIFY)lines.add("R\t"+r.id()+"\t"+r.name()+"\tCLASSIFY\t"+r.encode());
                else if(r.slotCount()>0)lines.add("R\t"+r.id()+"\t"+r.name()+"\tCOMPOSE\t"+r.encode());
            }
            for(var e:ruleConfidence.entrySet())lines.add("K\t"+e.getKey()+"\t"+e.getValue());
            for(var f:facts)lines.add("F\t"+f.handle()+"\t"+f.color());
            for(var e:derivedBy.entrySet())for(long p:e.getValue())lines.add("Y\t"+e.getKey()+"\t"+p);
            // Lazily computed host-side structural facts (plan correction 12): only the
            // predicates actually referenced by the applicable CLASSIFY rules are evaluated,
            // and only for the candidate materials in this request (never the whole corpus).
            for(var m:materials.entrySet()){
                long handle=m.getKey(); String material=m.getValue();
                lines.add("M\t"+handle+"\t"+CompositionWorker.escape(material));
                var tokens=Tokenizer.tokenize(material);
                int pos=1;
                for(var t:tokens)lines.add("T\t"+handle+"\t"+(pos++)+"\t"+CompositionWorker.escape(t.surface()));
                for(var r:rules)if(r.kind()==CompositionRule.Kind.CLASSIFY){
                    for(var ref:r.structPredicateRefs()){
                        if(structuralHolds(ref.atom(),material,tokens))lines.add("S\t"+r.name()+"\t"+handle+"\t"+ref.id());
                    }
                }
            }
            if(lines.size()>4096)throw new IllegalArgumentException("Request too large");
            Files.write(input,lines);
            String java=Path.of(System.getProperty("java.home"),"bin",System.getProperty("os.name").startsWith("Windows")?"java.exe":"java").toString();
            process=new ProcessBuilder(java,"-Xmx128m","--enable-native-access=ALL-UNNAMED","-Djava.library.path="+System.getProperty("java.library.path"),"-cp",System.getProperty("java.class.path"),CompositionWorker.class.getName(),input.toString())
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
            if(!process.waitFor(Math.max(1,timeout.toMillis()),TimeUnit.MILLISECONDS))throw new IOException("CLIPS composition timed out");
            var output=Files.readAllLines(log);
            if(process.exitValue()!=0)throw new IOException("CLIPS worker failed: "+String.join("\n",output));
            var candidates=new ArrayList<Candidate>();var derived=new ArrayList<Derived>();long fired=-1;
            for(String line:output){
                var fields=line.split("\t",-1);
                if(fields[0].equals("C")&&fields.length>=3){
                    var slots=new ArrayList<Long>();
                    for(int i=3;i<fields.length;i++)slots.add(Long.parseLong(fields[i]));
                    candidates.add(new Candidate(Long.parseLong(fields[1]),Long.parseLong(fields[2]),List.copyOf(slots)));
                }
                else if(fields[0].equals("D")&&fields.length==6){
                    double conf=Double.parseDouble(fields[5]);
                    if(!Double.isFinite(conf)||conf<0||conf>1)throw new IOException("Invalid derived confidence");
                    derived.add(new Derived(Long.parseLong(fields[1]),Long.parseLong(fields[2]),Long.parseLong(fields[3]),
                        Basis.valueOf(fields[4]),conf));
                }
                else if(fields[0].equals("DONE")&&fields.length==2)fired=Long.parseLong(fields[1]);
            }
            if(fired<0||fired>cap||candidates.size()>fired)throw new IOException("Invalid CLIPS response");
            return new ClassifyRound(new Round(List.copyOf(candidates),fired,fired==cap),List.copyOf(derived));
        }finally{
            if(process!=null&&process.isAlive()){
                process.destroyForcibly();
                process.waitFor(2,TimeUnit.SECONDS);
            }
            Files.deleteIfExists(input);if(log!=null)Files.deleteIfExists(log);
        }
    }

    /** Host-side evaluation of one structural predicate against the candidate's exact material
     *  (lazy; the only predicates evaluated are those referenced by applicable rules). */
    private static boolean structuralHolds(CompositionRule.Predicate p,String material,List<Tokenizer.Token> tokens){
        if(p instanceof CompositionRule.Exact e)return material.equals(e.material());
        if(p instanceof CompositionRule.Prefix e)return material.startsWith(e.material());
        if(p instanceof CompositionRule.Suffix e)return material.endsWith(e.material());
        if(p instanceof CompositionRule.Substr e)return material.contains(e.material());
        if(p instanceof CompositionRule.LenAtMost e)return material.length()<=e.n();
        if(p instanceof CompositionRule.LenAtLeast e)return material.length()>=e.n();
        if(p instanceof CompositionRule.WordsAtMost e)return tokens.size()<=e.n();
        if(p instanceof CompositionRule.WordsAtLeast e)return tokens.size()>=e.n();
        throw new IllegalArgumentException("Not a structural predicate");
    }
}
