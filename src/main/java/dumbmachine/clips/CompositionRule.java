package dumbmachine.clips;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * ONE validated authoring surface for the fragment/color/rule machine.
 *
 * <p>The canonical semantic production (spec §3.3) is an ordered sequence of elements — a colored
 * {@link Slot} or fixed {@link Literal} material — with an output color. The original binary color
 * combination is preserved as the exact special case: two slots and no literals
 * ({@link #binary()}), whose legacy CLIPS persistence encoding and token-surface rendering remain
 * byte-identical.
 *
 * <p>Two rule kinds share this surface (plan Section 3.1):
 * <ul>
 *   <li><b>COMPOSE</b> (unchanged): {@code name :: slot C, lit "text" => color} — consumes colored
 *       slots and fixed material, derives a new material/color fact.</li>
 *   <li><b>CLASSIFY</b> (new): {@code name :: <predicate atoms> => color} — a deterministic,
 *       bounded predicate over a single fragment, deriving a color fact for that fragment,
 *       including dependencies on existing colors. The capability surface is fixed; arbitrary
 *       predicates, function calls and lookup tables are rejected by {@link #parse}.</li>
 * </ul>
 *
 * <p>Three serialized forms are accepted by {@link #parse}:
 * <ol>
 *   <li>the legacy binary CLIPS defrule text (kept readable in sealed versions, unchanged),</li>
 *   <li>the canonical COMPOSE text {@code name :: slot C, lit "text" => color}, and</li>
 *   <li>the canonical CLASSIFY text {@code name :: and(suffix "ing", has-color 7) => color}.</li>
 * </ol>
 * Arbitrary CLIPS never reaches the worker: {@link #clips()} lowers COMPOSE rules and
 * {@link #classifyClips()} lowers CLASSIFY rules to the one shared flat-fact worker protocol
 * (ordered {@code has-color}/{@code struct}/{@code token}/{@code derived} facts in, ordered
 * {@code derive} facts and {@code candidate} facts out; the vendored CLIPSJNI build has no
 * deftemplate LHS patterns). Material/token predicates are evaluated by the host against the
 * candidate's exact material and supplied lazily as facts; CLIPS performs only bounded logical
 * inference and color derivation.
 */
public record CompositionRule(long id, String name, Kind kind, List<Element> elements, Predicate predicate, long output) {
    public enum Kind { COMPOSE, CLASSIFY }

    /** An ordered production element: a colored slot or fixed literal material. */
    public sealed interface Element {}
    public record Slot(long color) implements Element {
        public Slot { if(color<=0) throw new IllegalArgumentException("Invalid slot color"); }
    }
    public record Literal(String material) implements Element {
        public Literal {
            if(material==null||material.isEmpty()||material.length()>4096) throw new IllegalArgumentException("Invalid literal material");
        }
    }

    /** A deterministic classification predicate over a single fragment (plan Section 3.1).
     *  Structural atoms (material/window) are evaluated lazily by the host against the exact
     *  material and supplied as facts; {@code has-color}/{@code derived-by} are CLIPS facts;
     *  {@code and}/{@code or} combine with bounded depth. There is no fragment-id atom and no
     *  way to enumerate members: the grammar cannot express lookup tables. */
    public sealed interface Predicate {}
    public record Exact(String material) implements Predicate {
        public Exact { if(material==null||material.isEmpty()||material.length()>4096) throw new IllegalArgumentException("Invalid exact material"); }
    }
    public record Prefix(String material) implements Predicate {
        public Prefix { if(material==null||material.isEmpty()||material.length()>4096) throw new IllegalArgumentException("Invalid prefix material"); }
    }
    public record Suffix(String material) implements Predicate {
        public Suffix { if(material==null||material.isEmpty()||material.length()>4096) throw new IllegalArgumentException("Invalid suffix material"); }
    }
    public record Substr(String material) implements Predicate {
        public Substr { if(material==null||material.isEmpty()||material.length()>4096) throw new IllegalArgumentException("Invalid substring material"); }
    }
    public record LenAtMost(long n) implements Predicate { public LenAtMost { if(n<0||n>1_000_000) throw new IllegalArgumentException("Invalid length bound"); } }
    public record LenAtLeast(long n) implements Predicate { public LenAtLeast { if(n<0||n>1_000_000) throw new IllegalArgumentException("Invalid length bound"); } }
    public record WordsAtMost(long n) implements Predicate { public WordsAtMost { if(n<0||n>1_000_000) throw new IllegalArgumentException("Invalid word bound"); } }
    public record WordsAtLeast(long n) implements Predicate { public WordsAtLeast { if(n<0||n>1_000_000) throw new IllegalArgumentException("Invalid word bound"); } }
    public record TokenAt(long position, String surface) implements Predicate {
        public TokenAt { if(position<1) throw new IllegalArgumentException("Invalid token position"); if(surface==null||surface.isEmpty()) throw new IllegalArgumentException("Invalid token surface"); }
    }
    public record HasToken(String surface) implements Predicate {
        public HasToken { if(surface==null||surface.isEmpty()) throw new IllegalArgumentException("Invalid token surface"); }
    }
    public record HasColor(long color) implements Predicate { public HasColor { if(color<=0) throw new IllegalArgumentException("Invalid color reference"); } }
    public record DerivedBy(long production) implements Predicate { public DerivedBy { if(production<=0) throw new IllegalArgumentException("Invalid production reference"); } }
    public record And(List<Predicate> parts) implements Predicate {
        public And { parts=List.copyOf(parts); if(parts.size()<2||parts.size()>16) throw new IllegalArgumentException("and() needs 2..16 parts"); }
    }
    public record Or(List<Predicate> parts) implements Predicate {
        public Or { parts=List.copyOf(parts); if(parts.size()<2||parts.size()>16) throw new IllegalArgumentException("or() needs 2..16 parts"); }
    }

    /** A structural predicate referenced by a CLASSIFY rule, with its rule-local deterministic id
     *  used in the flat-fact protocol ({@code struct <rule> <handle> <id>}). */
    public record StructRef(int id, Predicate atom) {}

    private static final Pattern NAME=Pattern.compile("[A-Za-z][A-Za-z0-9_-]{0,63}");
    private static final Pattern LEGACY=Pattern.compile(
        "\\(defrule ([A-Za-z][A-Za-z0-9_-]{0,63}) \\(has-color \\?a ([1-9][0-9]*)\\) \\(has-color \\?b ([1-9][0-9]*)\\) => \\(assert \\(candidate \\(left \\?a\\) \\(right \\?b\\) \\(color ([1-9][0-9]*)\\) \\(production \\1\\)\\)\\)\\)");
    private static final String ELEM="(?:slot [1-9][0-9]*|lit \"(?:\\\\.|[^\"\\\\])*\")";
    private static final Pattern CANONICAL=Pattern.compile(
        "^([A-Za-z][A-Za-z0-9_-]{0,63}) :: "+ELEM+"(?:, "+ELEM+")* => ([1-9][0-9]*)$");
    private static final int MAX_ATOMS=16, MAX_DEPTH=4;

    public CompositionRule {
        if(id<=0||!NAME.matcher(name).matches()||output<=0) throw new IllegalArgumentException("Invalid rule");
        if(kind==Kind.COMPOSE){
            if(elements==null||elements.isEmpty()||elements.size()>64||predicate!=null) throw new IllegalArgumentException("Invalid compose rule");
            elements=List.copyOf(elements);
            for(var e:elements){
                if(e instanceof Slot s){if(s.color()<=0)throw new IllegalArgumentException("Invalid slot color");}
                else if(e instanceof Literal l){if(l.material().isEmpty()||l.material().length()>4096)throw new IllegalArgumentException("Invalid literal material");}
                else throw new IllegalArgumentException("Unknown production element");
            }
        }else{
            if(predicate==null||(elements!=null&&!elements.isEmpty())) throw new IllegalArgumentException("Invalid classify rule");
            elements=List.of();
            int[] atoms={0};
            validatePredicate(predicate,0,atoms);
        }
    }
    private static void validatePredicate(Predicate p,int depth,int[] atoms){
        if(depth>MAX_DEPTH) throw new IllegalArgumentException("Predicate nesting exceeds "+MAX_DEPTH);
        if(p instanceof And a){ for(var q:a.parts())validatePredicate(q,depth+1,atoms); }
        else if(p instanceof Or o){ for(var q:o.parts())validatePredicate(q,depth+1,atoms); }
        else if(++atoms[0]>MAX_ATOMS) throw new IllegalArgumentException("More than "+MAX_ATOMS+" predicate atoms");
    }

    // ---- COMPOSE accessors (unchanged semantics) ----
    /** The original binary color combination as an exact special case. */
    public boolean binary(){ return kind==Kind.COMPOSE && elements.size()==2 && elements.get(0) instanceof Slot && elements.get(1) instanceof Slot; }
    public long left(){ if(!binary())throw new IllegalStateException("Not the binary special case"); return ((Slot)elements.get(0)).color(); }
    public long right(){ if(!binary())throw new IllegalStateException("Not the binary special case"); return ((Slot)elements.get(1)).color(); }
    public int slotCount(){ if(kind!=Kind.COMPOSE)return 0; int n=0; for(var e:elements) if(e instanceof Slot)n++; return n; }
    public List<Long> slotColors(){ if(kind!=Kind.COMPOSE)return List.of(); var out=new ArrayList<Long>(); for(var e:elements) if(e instanceof Slot s)out.add(s.color()); return List.copyOf(out); }
    public Set<Long> colors(){
        var out=new HashSet<Long>(); out.add(output);
        if(kind==Kind.COMPOSE)out.addAll(slotColors());
        else collectColorRefs(predicate,out);
        return Set.copyOf(out);
    }
    private static void collectColorRefs(Predicate p,Set<Long> out){
        if(p instanceof And a){ for(var q:a.parts())collectColorRefs(q,out); }
        else if(p instanceof Or o){ for(var q:o.parts())collectColorRefs(q,out); }
        else if(p instanceof HasColor c)out.add(c.color());
    }

    /** Canonical serialized rule text (the form newly authored rules are stored in). */
    public String encode(){
        return kind==Kind.COMPOSE ? source(name,elements,output) : name+" :: "+predicateText(predicate)+" => "+output;
    }
    public static String source(String name,List<Element> elements,long output){
        if(!NAME.matcher(name).matches()||elements==null||elements.isEmpty()||elements.size()>64||output<=0)throw new IllegalArgumentException("Invalid rule");
        String body=elements.stream().map(e->e instanceof Slot s?"slot "+s.color():"lit "+quote(((Literal)e).material())).collect(Collectors.joining(", "));
        return name+" :: "+body+" => "+output;
    }
    /** Legacy binary CLIPS text, preserved byte-for-byte for sealed versions and the exact special case. */
    public static String source(String name,long left,long right,long output){
        if(!NAME.matcher(name).matches()||left<=0||right<=0||output<=0)throw new IllegalArgumentException("Invalid rule");
        return "(defrule "+name+" (has-color ?a "+left+") (has-color ?b "+right+") => (assert (candidate (left ?a) (right ?b) (color "+output+") (production "+name+"))))";
    }
    /** Canonical CLASSIFY text {@code name :: <predicate> => color}. */
    public static String classifySource(String name,Predicate predicate,long output){
        if(!NAME.matcher(name).matches()||predicate==null||output<=0)throw new IllegalArgumentException("Invalid classify rule");
        return name+" :: "+predicateText(predicate)+" => "+output;
    }

    /** Accepts the legacy binary CLIPS form, the canonical COMPOSE form and the canonical CLASSIFY
     *  form. Rejects arbitrary CLIPS, free-form predicates, function calls and lookup tables. */
    public static CompositionRule parse(long id,String expectedName,String text){
        String t=text.strip();
        if(t.startsWith("(defrule")){
            var m=LEGACY.matcher(t.replaceAll("\\s+"," "));
            if(!m.matches()||!m.group(1).equals(expectedName))throw new IllegalArgumentException("Unsupported CLIPS production: "+expectedName);
            return new CompositionRule(id,expectedName,Kind.COMPOSE,List.of(new Slot(Long.parseLong(m.group(2))),new Slot(Long.parseLong(m.group(3)))),null,Long.parseLong(m.group(4)));
        }
        var m=CANONICAL.matcher(t);
        if(m.matches()&&m.group(1).equals(expectedName)){
            int sep=t.indexOf("::");
            var elements=scanElements(t,sep+2);
            return new CompositionRule(id,expectedName,Kind.COMPOSE,elements,null,Long.parseLong(m.group(2)));
        }
        return parseClassify(id,expectedName,t);
    }

    // ---- COMPOSE CLIPS lowering (unchanged) ----
    /** Worker-safe CLIPS lowering of one validated COMPOSE rule (no deftemplate LHS patterns). */
    public String clips(){
        if(slotCount()==0)throw new IllegalStateException("Constant production has no CLIPS lowering");
        var sb=new StringBuilder("(defrule ").append(name);
        int i=0;
        for(var e:elements)if(e instanceof Slot s)sb.append(" (has-color ?b").append(i++).append(' ').append(s.color()).append(')');
        sb.append(" => (assert (candidate (slots");
        i=0;
        for(var e:elements)if(e instanceof Slot s)sb.append(" ?b").append(i++);
        sb.append(") (color ").append(output).append(") (production ").append(name).append("))))");
        return sb.toString();
    }

    // ---- CLASSIFY surface ----
    /** Rule-local deterministic ids of the structural predicates referenced by this CLASSIFY rule,
     *  in pre-order. The host evaluates these against the candidate's exact material and supplies
     *  {@code struct <rule> <handle> <id>} facts lazily (plan correction 12). */
    public List<StructRef> structPredicateRefs(){
        var out=new ArrayList<StructRef>(); int[] counter={0};
        collectStruct(predicate,out,counter);
        return List.copyOf(out);
    }
    private static void collectStruct(Predicate p,List<StructRef> out,int[] counter){
        if(p instanceof And a){ for(var q:a.parts())collectStruct(q,out,counter); }
        else if(p instanceof Or o){ for(var q:o.parts())collectStruct(q,out,counter); }
        else if(isStructural(p)) out.add(new StructRef(++counter[0],p));
    }
    private static boolean isStructural(Predicate p){
        return p instanceof Exact||p instanceof Prefix||p instanceof Suffix||p instanceof Substr
            ||p instanceof LenAtMost||p instanceof LenAtLeast||p instanceof WordsAtMost||p instanceof WordsAtLeast;
    }

    /** Worker-safe CLIPS lowering of one validated CLASSIFY rule. The LHS matches the flat
     *  structural/token/color/dependency facts (named-slot syntax for deftemplate facts, like the
     *  COMPOSE path); the RHS asserts a {@code derive} fact
     *  {@code (derive (handle <h>) (color <c>) (production <name>))}. Bounded, deterministic,
     *  no deftemplate LHS ordered patterns. */
    public String classifyClips(){
        if(kind!=Kind.CLASSIFY)throw new IllegalStateException("Not a classify rule");
        Map<Predicate,Integer> idByAtom=new HashMap<>();
        for(var r:structPredicateRefs())idByAtom.put(r.atom(),r.id());
        var sb=new StringBuilder("(defrule ").append(name).append(' ');
        classifyCe(name,predicate,sb,idByAtom);
        return sb.append(" => (assert (derive (handle ?h) (color ").append(output).append(") (production ").append(name).append("))))").toString();
    }
    private static void classifyCe(String ruleName,Predicate p,StringBuilder sb,Map<Predicate,Integer> idByAtom){
        if(p instanceof And a){ sb.append("(and"); for(var q:a.parts()){sb.append(' ');classifyCe(ruleName,q,sb,idByAtom);} sb.append(')'); }
        else if(p instanceof Or o){ sb.append("(or"); for(var q:o.parts()){sb.append(' ');classifyCe(ruleName,q,sb,idByAtom);} sb.append(')'); }
        else if(isStructural(p)) sb.append("(struct (rule ").append(ruleName).append(") (handle ?h) (predicate ").append(idByAtom.get(p)).append("))");
        else if(p instanceof TokenAt t) sb.append("(token (handle ?h) (position ").append(t.position()).append(") (surface ").append(quote(t.surface())).append("))");
        else if(p instanceof HasToken t) sb.append("(token (handle ?h) (position ?pos) (surface ").append(quote(t.surface())).append("))");
        else if(p instanceof HasColor c) sb.append("(has-color ?h ").append(c.color()).append(')');
        else if(p instanceof DerivedBy d) sb.append("(derived (handle ?h) (production ").append(d.production()).append("))");
        else throw new IllegalArgumentException("Unknown predicate atom");
    }

    static String predicateText(Predicate p){
        if(p instanceof Exact e) return "exact "+quote(e.material());
        if(p instanceof Prefix e) return "prefix "+quote(e.material());
        if(p instanceof Suffix e) return "suffix "+quote(e.material());
        if(p instanceof Substr e) return "substr "+quote(e.material());
        if(p instanceof LenAtMost e) return "len <= "+e.n();
        if(p instanceof LenAtLeast e) return "len >= "+e.n();
        if(p instanceof WordsAtMost e) return "words <= "+e.n();
        if(p instanceof WordsAtLeast e) return "words >= "+e.n();
        if(p instanceof TokenAt e) return "token "+e.position()+" "+quote(e.surface());
        if(p instanceof HasToken e) return "has-token "+quote(e.surface());
        if(p instanceof HasColor e) return "has-color "+e.color();
        if(p instanceof DerivedBy e) return "derived-by "+e.production();
        if(p instanceof And e) return "and("+e.parts().stream().map(CompositionRule::predicateText).collect(Collectors.joining(", "))+")";
        if(p instanceof Or e) return "or("+e.parts().stream().map(CompositionRule::predicateText).collect(Collectors.joining(", "))+")";
        throw new IllegalArgumentException("Unknown predicate");
    }

    private static CompositionRule parseClassify(long id,String expectedName,String t){
        int sep=t.indexOf("::");
        if(sep<0)throw new IllegalArgumentException("Invalid classify production: "+expectedName);
        String name=t.substring(0,sep).strip();
        if(!NAME.matcher(name).matches()||!name.equals(expectedName))throw new IllegalArgumentException("Invalid classify production: "+expectedName);
        var p=new PredicateParser(t,sep+2);
        Predicate pred=p.parseExpr(0);
        p.skipWs();
        p.expect("=>");
        p.skipWs();
        long output=p.parseLong();
        p.skipWs();
        if(p.hasMore())throw new IllegalArgumentException("Trailing text after classify production: "+expectedName);
        return new CompositionRule(id,expectedName,Kind.CLASSIFY,List.of(),pred,output);
    }

    /** Recursive-descent parser for the bounded CLASSIFY predicate language. Rejects unknown
     *  keywords, unbalanced combinators, excessive nesting, excessive atom counts and any free
     *  text. Material strings use the same escape rules as COMPOSE literals. */
    private static final class PredicateParser {
        private final String s; private int i; private int atoms;
        PredicateParser(String s,int from){ this.s=s; this.i=from; }
        void skipWs(){ while(i<s.length()&&Character.isWhitespace(s.charAt(i)))i++; }
        boolean hasMore(){ return i<s.length(); }
        void expect(String w){
            if(!s.startsWith(w,i))throw new IllegalArgumentException("Expected '"+w+"' at position "+i+" in: "+s);
            i+=w.length();
        }
        long parseLong(){
            skipWs(); int k=i;
            while(k<s.length()&&Character.isDigit(s.charAt(k)))k++;
            if(k==i)throw new IllegalArgumentException("Expected a number at position "+i+" in: "+s);
            long v=Long.parseLong(s.substring(i,k)); i=k; return v;
        }
        String parseString(){
            skipWs();
            if(i>=s.length()||s.charAt(i)!='"')throw new IllegalArgumentException("Expected quoted material at position "+i+" in: "+s);
            i++;
            StringBuilder raw=new StringBuilder();
            while(true){
                if(i>=s.length())throw new IllegalArgumentException("Unterminated quoted material in: "+s);
                char ch=s.charAt(i);
                if(ch=='\\'){ if(i+1>=s.length())throw new IllegalArgumentException("Bad escape in: "+s); raw.append(ch).append(s.charAt(i+1)); i+=2; }
                else if(ch=='"'){ i++; break; }
                else{ raw.append(ch); i++; }
            }
            return unquote(raw.toString());
        }
        Predicate parseExpr(int depth){
            if(depth>MAX_DEPTH)throw new IllegalArgumentException("Predicate nesting exceeds "+MAX_DEPTH);
            skipWs();
            if(i>=s.length())throw new IllegalArgumentException("Missing predicate in: "+s);
            if(s.startsWith("and(",i)){ i+=4; return parseCombiner(depth,true); }
            if(s.startsWith("or(",i)){ i+=3; return parseCombiner(depth,false); }
            return parseAtom();
        }
        Predicate parseCombiner(int depth,boolean isAnd){
            var parts=new ArrayList<Predicate>();
            while(true){
                parts.add(parseExpr(depth+1));
                skipWs();
                if(i>=s.length())throw new IllegalArgumentException("Unterminated combinator in: "+s);
                if(s.charAt(i)==','){ i++; continue; }
                if(s.charAt(i)==')'){ i++; break; }
                throw new IllegalArgumentException("Expected ',' or ')' at position "+i+" in: "+s);
            }
            return isAnd?new And(List.copyOf(parts)):new Or(List.copyOf(parts));
        }
        Predicate parseAtom(){
            int start=i;
            while(i<s.length()&&(Character.isLowerCase(s.charAt(i))||s.charAt(i)=='-'))i++;
            String kw=s.substring(start,i);
            if(kw.isEmpty())throw new IllegalArgumentException("Unknown predicate at position "+start+" in: "+s);
            if(++atoms>MAX_ATOMS)throw new IllegalArgumentException("More than "+MAX_ATOMS+" predicate atoms");
            return switch(kw){
                case "exact"->new Exact(parseString());
                case "prefix"->new Prefix(parseString());
                case "suffix"->new Suffix(parseString());
                case "substr"->new Substr(parseString());
                case "len"->parseLenOrWords(true);
                case "words"->parseLenOrWords(false);
                case "token"->new TokenAt(parseLong(),parseString());
                case "has-token"->new HasToken(parseString());
                case "has-color"->new HasColor(parseLong());
                case "derived-by"->new DerivedBy(parseLong());
                default->throw new IllegalArgumentException("Unknown predicate atom '"+kw+"' in: "+s);
            };
        }
        Predicate parseLenOrWords(boolean len){
            boolean atMost=parseBoundOp();
            long n=parseBound();
            return len?(atMost?new LenAtMost(n):new LenAtLeast(n)):(atMost?new WordsAtMost(n):new WordsAtLeast(n));
        }
        /** Parses {@code <=} (returns true) or {@code >=} (returns false). */
        boolean parseBoundOp(){
            skipWs();
            if(i+1>=s.length()||(s.charAt(i)!='<'&&s.charAt(i)!='>')||s.charAt(i+1)!='=')throw new IllegalArgumentException("Expected '<=' or '>=' in: "+s);
            boolean atMost=s.charAt(i)=='<'; i+=2; return atMost;
        }
        /** Parses and validates a length/word bound. */
        long parseBound(){
            skipWs();
            int k=i; while(k<s.length()&&Character.isDigit(s.charAt(k)))k++;
            if(k==i)throw new IllegalArgumentException("Expected a bound number in: "+s);
            long n=Long.parseLong(s.substring(i,k)); i=k;
            if(n<0||n>1_000_000)throw new IllegalArgumentException("Length/word bound out of range in: "+s);
            return n;
        }
    }

    // ---- canonical text scanning (validated by the CANONICAL pattern; still strict about escapes) ----
    private static List<Element> scanElements(String t,int from){
        var out=new ArrayList<Element>();
        int i=from,n=t.length();
        while(true){
            while(i<n&&Character.isWhitespace(t.charAt(i)))i++;
            if(i>=n)throw new IllegalArgumentException("Bad canonical production");
            if(t.startsWith("slot",i)){
                i+=4;
                while(i<n&&Character.isWhitespace(t.charAt(i)))i++;
                int k=i;while(k<n&&Character.isDigit(t.charAt(k)))k++;
                if(k==i)throw new IllegalArgumentException("Bad canonical slot");
                out.add(new Slot(Long.parseLong(t.substring(i,k))));i=k;
            }else if(t.startsWith("lit",i)){
                i+=3;
                while(i<n&&Character.isWhitespace(t.charAt(i)))i++;
                if(i>=n||t.charAt(i)!='"')throw new IllegalArgumentException("Bad canonical literal");
                StringBuilder raw=new StringBuilder();i++;
                while(true){
                    if(i>=n)throw new IllegalArgumentException("Unterminated literal");
                    char ch=t.charAt(i);
                    if(ch=='\\'){if(i+1>=n)throw new IllegalArgumentException("Bad escape");raw.append(ch).append(t.charAt(i+1));i+=2;}
                    else if(ch=='"'){i++;break;}
                    else{raw.append(ch);i++;}
                }
                out.add(new Literal(unquote(raw.toString())));
            }else throw new IllegalArgumentException("Bad canonical production element");
            while(i<n&&Character.isWhitespace(t.charAt(i)))i++;
            if(i<n){
                if(t.charAt(i)==','){i++;continue;}
                if(t.charAt(i)=='='){break;} // the "=>" output separator
                throw new IllegalArgumentException("Expected ',' between elements");
            }
        }
        if(out.isEmpty())throw new IllegalArgumentException("Empty canonical production");
        return List.copyOf(out);
    }
    private static String quote(String s){
        var b=new StringBuilder("\"");
        for(int i=0;i<s.length();i++){
            char ch=s.charAt(i);
            switch(ch){
                case '\\'->b.append("\\\\");
                case '"'->b.append("\\\"");
                case '\t'->b.append("\\t");
                case '\n'->b.append("\\n");
                case '\r'->b.append("\\r");
                default->{if(ch<0x20)b.append(String.format("\\u%04x",(int)ch));else b.append(ch);}
            }
        }
        return b.append('"').toString();
    }
    private static String unquote(String s){
        var b=new StringBuilder();
        for(int i=0;i<s.length();i++){
            char ch=s.charAt(i);
            if(ch!='\\'){b.append(ch);continue;}
            if(i+1>=s.length())throw new IllegalArgumentException("Bad escape");
            char e=s.charAt(i+1);
            switch(e){
                case '\\'->b.append('\\');
                case '"'->b.append('"');
                case 't'->b.append('\t');
                case 'n'->b.append('\n');
                case 'r'->b.append('\r');
                case 'u'->{
                    if(i+6>s.length())throw new IllegalArgumentException("Bad \\u escape");
                    try{b.append((char)Integer.parseInt(s.substring(i+2,i+6),16));}
                    catch(NumberFormatException nfe){throw new IllegalArgumentException("Bad \\u escape");}
                    i+=4;
                }
                default->throw new IllegalArgumentException("Unknown escape \\"+e);
            }
            i++; // the escaped character itself, so an escape pair is consumed as one unit
        }
        return b.toString();
    }
}
