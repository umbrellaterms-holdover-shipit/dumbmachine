package dumbmachine.clips;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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
 * <p>Two serialized forms are accepted by {@link #parse}:
 * <ol>
 *   <li>the legacy binary CLIPS defrule text (kept readable in sealed versions, unchanged), and</li>
 *   <li>the canonical sequence text {@code name :: slot C, lit "text" => color}, used for all newly
 *       authored rules (including the pen-and-paper fixture for Gate C).</li>
 * </ol>
 * Arbitrary CLIPS never reaches the worker: {@link #clips()} lowers the validated rule to the one
 * shared worker protocol (ordered {@code has-color} facts in, {@code candidate} facts out; the
 * vendored CLIPSJNI build has no deftemplate LHS patterns). Literal material is compared and
 * assembled byte-exactly by the host; slot matching is executed by CLIPS.
 */
public record CompositionRule(long id, String name, List<Element> elements, long output) {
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

    private static final Pattern NAME=Pattern.compile("[A-Za-z][A-Za-z0-9_-]{0,63}");
    private static final Pattern LEGACY=Pattern.compile(
        "\\(defrule ([A-Za-z][A-Za-z0-9_-]{0,63}) \\(has-color \\?a ([1-9][0-9]*)\\) \\(has-color \\?b ([1-9][0-9]*)\\) => \\(assert \\(candidate \\(left \\?a\\) \\(right \\?b\\) \\(color ([1-9][0-9]*)\\) \\(production \\1\\)\\)\\)\\)");
    private static final String ELEM="(?:slot [1-9][0-9]*|lit \"(?:\\\\.|[^\"\\\\])*\")";
    private static final Pattern CANONICAL=Pattern.compile(
        "^([A-Za-z][A-Za-z0-9_-]{0,63}) :: "+ELEM+"(?:, "+ELEM+")* => ([1-9][0-9]*)$");

    public CompositionRule {
        if(id<=0||!NAME.matcher(name).matches()||elements==null||elements.isEmpty()||elements.size()>64||output<=0)
            throw new IllegalArgumentException("Invalid composition rule");
        elements=List.copyOf(elements);
        for(var e:elements){
            if(e instanceof Slot s){if(s.color()<=0)throw new IllegalArgumentException("Invalid slot color");}
            else if(e instanceof Literal l){if(l.material().isEmpty()||l.material().length()>4096)throw new IllegalArgumentException("Invalid literal material");}
            else throw new IllegalArgumentException("Unknown production element");
        }
    }

    /** The original binary color combination as an exact special case. */
    public boolean binary(){ return elements.size()==2 && elements.get(0) instanceof Slot && elements.get(1) instanceof Slot; }
    public long left(){ if(!binary())throw new IllegalStateException("Not the binary special case"); return ((Slot)elements.get(0)).color(); }
    public long right(){ if(!binary())throw new IllegalStateException("Not the binary special case"); return ((Slot)elements.get(1)).color(); }
    public int slotCount(){ int n=0; for(var e:elements) if(e instanceof Slot)n++; return n; }
    public List<Long> slotColors(){ var out=new ArrayList<Long>(); for(var e:elements) if(e instanceof Slot s)out.add(s.color()); return List.copyOf(out); }
    public Set<Long> colors(){ var out=new HashSet<Long>(slotColors()); out.add(output); return Set.copyOf(out); }

    /** Canonical serialized rule text (the form newly authored rules are stored in). */
    public String encode(){ return source(name,elements,output); }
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

    /** Accepts the legacy binary CLIPS form and the canonical sequence form. Rejects arbitrary CLIPS. */
    public static CompositionRule parse(long id,String expectedName,String text){
        String t=text.strip();
        if(t.startsWith("(defrule")){
            var m=LEGACY.matcher(t.replaceAll("\\s+"," "));
            if(!m.matches()||!m.group(1).equals(expectedName))throw new IllegalArgumentException("Unsupported CLIPS production: "+expectedName);
            return new CompositionRule(id,expectedName,List.of(new Slot(Long.parseLong(m.group(2))),new Slot(Long.parseLong(m.group(3)))),Long.parseLong(m.group(4)));
        }
        var m=CANONICAL.matcher(t);
        if(!m.matches()||!m.group(1).equals(expectedName))throw new IllegalArgumentException("Invalid canonical production: "+expectedName);
        int sep=t.indexOf("::");
        var elements=scanElements(t,sep+2);
        return new CompositionRule(id,expectedName,elements,Long.parseLong(m.group(2)));
    }

    /** Worker-safe CLIPS lowering of one validated rule (no deftemplate LHS patterns). */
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