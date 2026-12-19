package dumbmachine.generation;

import dumbmachine.clips.CompositionRule;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.time.Duration;
import java.util.*;

/** Sentence-level generation (plan Section 7, mandate Section 6). The simple Generate screen must
 *  produce bona fide complete corpus-derived sentence compositions from the learned grammar, never
 *  arbitrary seed/intermediate fragments. A sentence color is a color that is the output of at least
 *  one COMPOSE production whose concatenated literal material ends with learned terminal punctuation
 *  (period/question/exclamation). The generator then admits ONLY outputs at that sentence color whose
 *  derivation is a complete composition (derivation != null, never a bare seed) whose material ends
 *  with the learned terminal punctuation and is capitalized when the grammar requires it. Each output
 *  carries its slot basis (observed vs predicted INFERRED slots) honestly. Bounded, local, zero oracle
 *  calls; honest shortfall when the grammar cannot produce the requested count. */
public final class SentenceGenerator {
    private static final String TERMINAL=".!?…";
    private static final char[] TERMINAL_CHARS={'.','!','?','…'};

    private final Connection c;
    public SentenceGenerator(Connection c){this.c=c;}

    public record SentenceColor(long color,List<String> terminalMaterials,boolean capitalize){}

    /** Identify the sentence color(s) of a sealed version from its COMPOSE productions. A production
     *  contributes a terminal-punctuation material when its literal elements, concatenated, end with
     *  one of the terminal punctuation marks as learned literal material. Capitalization is required
     *  when the version carries at least one such sentence production whose first literal begins with
     *  an uppercase letter. */
    public Optional<SentenceColor> sentenceColor(long version)throws SQLException{
        var bank=RuleBank.load(c,version,Set.of());
        var byOutput=new LinkedHashMap<Long,List<String>>();
        boolean anyUpper=false;
        for(var rule:bank.rules()){
            if(rule.kind()!=CompositionRule.Kind.COMPOSE)continue;
            var lits=new ArrayList<String>();
            for(var e:rule.elements())if(e instanceof CompositionRule.Literal lit)lits.add(lit.material());
            if(lits.isEmpty())continue;
            String tail=lits.get(lits.size()-1);
            if(!endsTerminal(tail))continue;
            byOutput.computeIfAbsent(rule.output(),k->new ArrayList<>()).add(tail);
            String first=lits.get(0);
            if(!first.isEmpty()&&Character.isUpperCase(first.charAt(0)))anyUpper=true;
        }
        if(byOutput.isEmpty())return Optional.empty();
        var entry=byOutput.entrySet().iterator().next();
        return Optional.of(new SentenceColor(entry.getKey(),List.copyOf(entry.getValue()),anyUpper));
    }

    /** Smallest complete-sentence token length among the version's terminal productions (the minTokens
     *  floor for the sentence path). Returns {@code -1} when no sentence color exists. */
    public int minSentenceTokens(long version)throws SQLException{
        var bank=RuleBank.load(c,version,Set.of());
        int min=Integer.MAX_VALUE;boolean any=false;
        for(var rule:bank.rules()){
            if(rule.kind()!=CompositionRule.Kind.COMPOSE)continue;
            var lits=new ArrayList<String>();
            for(var e:rule.elements())if(e instanceof CompositionRule.Literal lit)lits.add(lit.material());
            if(lits.isEmpty()||!endsTerminal(lits.get(lits.size()-1)))continue;
            any=true;
            int slots=rule.slotCount();
            int litWords=0;for(var m:lits)litWords+=tokenizeCount(m);
            min=Math.min(min,Math.max(1,litWords+slots));
        }
        return any?min:-1;
    }

    public record Request(long version,long seed,int pool,int count,Duration timeout){
        public Request{
            if(version<=0||pool<2||pool>96||count<1||count>500||timeout.isZero()||timeout.isNegative()||timeout.compareTo(Duration.ofMinutes(2))>0)
                throw new IllegalArgumentException("Invalid sentence generation request");
        }
    }
    public record Output(String surface,long fragment,long derivation,int observedSlots,int predictedSlots,String trace){}
    public record Result(List<Output> outputs,long firings,int candidates,int uniqueSurfaces,boolean truncated,int requested,int produced,String status){
        public Result{outputs=List.copyOf(outputs);}
    }

    /** Run the sentence path: target the sentence color, admit only complete compositions ending in
     *  the learned terminal punctuation (capitalized when required), never bare seeds, carry slot
     *  basis, and report honest shortfall/repeats. Zero oracle calls. */
    public Result generate(Request req)throws Exception{
        var sc=sentenceColor(req.version());
        if(sc.isEmpty())return new Result(List.of(),0,0,0,false,req.count(),0,
            "No complete-sentence grammar available under this version (not evidence of invalidity)");
        var color=sc.get();
        int minFloor=minSentenceTokens(req.version());
        int min=Math.max(1,minFloor<0?2:minFloor);
        // Run the bounded generator with a generous result cap to collect complete compositions.
        var gen=new Generator(c);
        int resultCap=Math.max(req.count()*8,32);
        var g=gen.generate(new Generator.Request(req.version(),req.seed(),req.pool(),6,min,64,1000,Math.min(resultCap,500),color.color(),List.of(),Map.of(),req.timeout()));
        var admitted=new ArrayList<Output>();
        for(var o:g.outputs()){
            if(o.derivation()==null)continue;                     // never a bare seed fragment
            if(!o.surface().trim().isEmpty()&&!endsTerminal(o.surface().trim()))continue; // learned terminal punctuation as material
            if(color.capitalize()&&!o.surface().isEmpty()&&!Character.isUpperCase(o.surface().charAt(0)))continue;
            admitted.add(new Output(o.surface(),o.fragment(),o.derivation(),o.observedSlots(),o.predictedSlots(),o.trace()));
        }
        admitted.sort(Comparator.comparing(Output::surface));
        boolean truncated=g.truncated()||admitted.size()>req.count();
        var produced=new ArrayList<>(admitted);
        if(produced.size()>req.count())produced=new ArrayList<>(produced.subList(0,req.count()));
        String status;
        if(produced.isEmpty())status="No complete sentence produced under version "+req.version()+" within the bounded search (not evidence of invalidity)";
        else if(produced.size()<req.count())status="HONEST SHORTFALL: requested "+req.count()+", produced only "+produced.size()+" distinct complete sentences under version "+req.version()+" (no canned text substituted)";
        else status="Generated exactly "+produced.size()+" complete sentences under version "+req.version()+".";
        return new Result(List.copyOf(produced),g.firings(),g.candidates(),admitted.size(),truncated,req.count(),produced.size(),status);
    }

    private static boolean endsTerminal(String s){
        if(s.isEmpty())return false;
        char last=s.charAt(s.length()-1);
        for(char t:TERMINAL_CHARS)if(last==t)return true;
        return false;
    }
    private static int tokenizeCount(String m){
        if(m==null||m.isBlank())return 0;
        int n=0;boolean in=false;
        for(int i=0;i<m.length();i++){char ch=m.charAt(i);if(!Character.isWhitespace(ch)){if(!in){n++;in=true;}}else in=false;}
        return n;
    }
}