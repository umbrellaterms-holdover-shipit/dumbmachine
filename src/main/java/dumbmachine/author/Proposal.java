package dumbmachine.author;

import dumbmachine.oracle.Json;
import java.util.*;
import java.util.regex.Pattern;

/** Strict, bounded author response. Actual CLIPS syntax is validated after resolving aliases.
 *  Spans are general immutable corpus references (spec §3.1/§5): a TRAIN sentence token range
 *  {@code {"sentence","start","length"}}, a source-file exact byte range {@code {"file","start","end"}}
 *  (start/end are byte offsets into the stored file bytes), or a conversation contribution
 *  {@code {"message"}} resolving to the exact stored message text. */
public record Proposal(String explanation,List<Color> colors,List<Span> spans,List<Membership> memberships,List<Rule> rules,List<Long> remove,List<Retraction> retract) {
    public record Color(String alias,String name,String description){}
    public record Span(String alias,Long sentence,Integer start,Integer length,
                       Long file,Long startOffset,Long endOffset,Long message){
        public static Span sentence(String alias,long sentence,int start,int length){
            return new Span(alias,sentence,start,length,null,null,null,null);
        }
        public static Span file(String alias,long file,long start,long end){
            return new Span(alias,null,null,null,file,start,end,null);
        }
        public static Span message(String alias,long message){
            return new Span(alias,null,null,null,null,null,null,message);
        }
        public boolean isSentence(){return sentence!=null;}
        public boolean isFile(){return file!=null;}
        public boolean isMessage(){return message!=null;}
    }
    public record Membership(String fragment,String color){}
    public record Rule(String name,String clips){}
    public record Retraction(long fragment,long color){}
    /** Folder importer caps single files at 16 MiB; any larger span would not fit a fragment. */
    static final long MAX_SOURCE_OFFSET=16L*1024*1024;
    static final Pattern ALIAS=Pattern.compile("[A-Za-z][A-Za-z0-9_-]{0,47}");
    public static Proposal parse(String raw){
        if(raw==null||raw.length()>64000)throw new IllegalArgumentException("Proposal too large");
        var root=Json.object(Json.parse(raw));
        if(root.containsKey("retract"))keys(root,"explanation","colors","spans","memberships","rules","remove","retract");
        else keys(root,"explanation","colors","spans","memberships","rules","remove"); // historical proposals
        var colors=new ArrayList<Color>();var spans=new ArrayList<Span>();var memberships=new ArrayList<Membership>();var rules=new ArrayList<Rule>();var remove=new ArrayList<Long>();
        var colorNames=new HashSet<String>();var fragmentNames=new HashSet<String>();var ruleNames=new HashSet<String>();
        for(var x:array(root,"colors",24)){
            var m=Json.object(x);keys(m,"alias","name","description");String a=alias(m,"alias");
            if(!colorNames.add(a))throw new IllegalArgumentException("Duplicate color alias");
            colors.add(new Color(a,string(m,"name",80),string(m,"description",500)));
        }
        for(var x:array(root,"spans",128)){
            var m=Json.object(x);String a=alias(m,"alias");
            if(!fragmentNames.add(a))throw new IllegalArgumentException("Duplicate fragment alias");
            if(m.containsKey("sentence")){
                keys(m,"alias","sentence","start","length");
                long sentence=positive(m.get("sentence"));int start=Math.toIntExact(positive(m.get("start"))),length=Math.toIntExact(positive(m.get("length")));
                if(start>4096||length>16)throw new IllegalArgumentException("Span bounds");
                spans.add(Span.sentence(a,sentence,start,length));
            }else if(m.containsKey("file")){
                keys(m,"alias","file","start","end");
                long file=positive(m.get("file")),start=nonnegative(m.get("start")),end=positive(m.get("end"));
                if(end>MAX_SOURCE_OFFSET||start>=end)throw new IllegalArgumentException("Source span bounds");
                spans.add(Span.file(a,file,start,end));
            }else if(m.containsKey("message")){
                keys(m,"alias","message");
                spans.add(Span.message(a,positive(m.get("message"))));
            }else throw new IllegalArgumentException("Span must be sentence, file or message");
        }
        for(var x:array(root,"memberships",256)){
            var m=Json.object(x);keys(m,"fragment","color");
            memberships.add(new Membership(reference(m,"fragment"),reference(m,"color")));
        }
        for(var x:array(root,"rules",32)){
            var m=Json.object(x);keys(m,"name","clips");String name=alias(m,"name");
            if(!ruleNames.add(name))throw new IllegalArgumentException("Duplicate rule name");
            rules.add(new Rule(name,string(m,"clips",2048)));
        }
        for(var x:array(root,"remove",32))remove.add(positive(x));
        var retract=new ArrayList<Retraction>();
        var seenRetractions=new HashSet<Retraction>();
        if(root.containsKey("retract"))for(var x:array(root,"retract",256)){
            var m=Json.object(x);keys(m,"fragment","color");
            var pair=new Retraction(positive(m.get("fragment")),positive(m.get("color")));
            if(!seenRetractions.add(pair))throw new IllegalArgumentException("Duplicate membership retraction");
            retract.add(pair);
        }
        if(rules.isEmpty()&&memberships.isEmpty()&&remove.isEmpty()&&retract.isEmpty())throw new IllegalArgumentException("No grammatical change proposed");
        return new Proposal(string(root,"explanation",4000),List.copyOf(colors),List.copyOf(spans),List.copyOf(memberships),List.copyOf(rules),List.copyOf(remove),List.copyOf(retract));
    }
    private static void keys(Map<?,?> m,String... expected){
        if(!m.keySet().equals(Set.of(expected)))throw new IllegalArgumentException("Expected fields "+String.join(", ",expected));
    }
    private static List<?> array(Map<?,?> m,String name,int max){
        if(!(m.get(name) instanceof List<?> a)||a.size()>max)throw new IllegalArgumentException("Invalid array "+name);
        return a;
    }
    private static String string(Map<?,?> m,String name,int max){
        String s=Json.text(m.get(name)).strip();if(s.isEmpty()||s.length()>max)throw new IllegalArgumentException("Invalid "+name);return s;
    }
    private static String alias(Map<?,?> m,String name){String s=string(m,name,48);if(!ALIAS.matcher(s).matches())throw new IllegalArgumentException("Invalid alias "+s);return s;}
    private static String reference(Map<?,?> m,String name){
        Object value=m.get(name);
        if(value instanceof java.math.BigDecimal number){
            try{long id=number.longValueExact();if(id>0)return Long.toString(id);}
            catch(ArithmeticException ignored){}
            throw new IllegalArgumentException("Invalid numeric reference");
        }
        String s=Json.text(value).strip();if(s.isEmpty()||s.length()>64||!s.matches("[1-9][0-9]*")&&!ALIAS.matcher(s).matches())throw new IllegalArgumentException("Invalid reference");return s;
    }
    private static long positive(Object v){long n=Json.number(v).longValueExact();if(n<=0)throw new IllegalArgumentException("Positive ID required");return n;}
    private static long nonnegative(Object v){long n=Json.number(v).longValueExact();if(n<0)throw new IllegalArgumentException("Non-negative offset required");return n;}
}
