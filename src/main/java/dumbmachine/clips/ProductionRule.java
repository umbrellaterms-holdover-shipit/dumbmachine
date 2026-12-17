package dumbmachine.clips;

import java.util.*;
import java.util.regex.Pattern;

/** Validated typed production rule over the restricted subset. The worker never parses author text:
 *  the host converts this record into safe worker descriptors. Form:
 *  (defrule NAME (item KIND ?a COLOR) (item KIND ?b COLOR) => (assert (item KIND [NAME|new] COLOR ?x ?y)) [(assert (link ?a ?b LABEL))])
 *  An optional literal NAME (e.g. main.py) labels the produced artifact meaningfully; new means unnamed.
 *  New item ids are placeholders; the host materializes durable typed fragments and derivations. */
public record ProductionRule(long id,String name,String leftKind,long leftColor,String rightKind,long rightColor,
                              String outKind,String outName,long outColor,String linkLabel){
    private static final Pattern RULENAME=Pattern.compile("[A-Za-z][A-Za-z0-9_-]{0,63}");
    private static final Pattern LITERAL=Pattern.compile("[A-Za-z0-9_][A-Za-z0-9_.-]{0,63}");
    private static final Pattern KIND=Pattern.compile("[A-Za-z][A-Za-z0-9_-]{0,63}");
    private static final Pattern LABEL=Pattern.compile("[A-Za-z][A-Za-z0-9_-]{0,63}");
    public ProductionRule{
        if(id<=0||!RULENAME.matcher(name).matches()||!KIND.matcher(leftKind).matches()||leftColor<=0
            ||!KIND.matcher(rightKind).matches()||rightColor<=0||!KIND.matcher(outKind).matches()||outColor<=0
            ||outName!=null&&!LITERAL.matcher(outName).matches()
            ||linkLabel!=null&&!LABEL.matcher(linkLabel).matches())
            throw new IllegalArgumentException("Invalid typed production rule");
    }
    public static ProductionRule parse(long id,String expectedName,String source){
        String s=source.strip().replaceAll("\\s+"," ").replaceAll("\\s*\\(\\s*","(").replaceAll("\\s*\\)\\s*",")");
        var m=Pattern.compile(
            "\\(defrule ([A-Za-z][A-Za-z0-9_-]{0,63})\\(item ([A-Za-z][A-Za-z0-9_-]{0,63}) \\?a ([1-9][0-9]*)\\)\\(item ([A-Za-z][A-Za-z0-9_-]{0,63}) \\?b ([1-9][0-9]*)\\)=>\\(assert\\(item ([A-Za-z][A-Za-z0-9_-]{0,63}) (new|[A-Za-z0-9_][A-Za-z0-9_.-]{0,63}) ([1-9][0-9]*) \\?a \\?b\\)\\)(?:\\(assert\\(link \\?a \\?b ([A-Za-z][A-Za-z0-9_-]{0,63})\\)\\))?\\)")
            .matcher(s);
        if(!m.matches()||!m.group(1).equals(expectedName))throw new IllegalArgumentException("Unsupported typed production: "+expectedName);
        String outName=m.group(7).equals("new")?null:m.group(7);
        String link=m.groupCount()>=9&&m.group(9)!=null?m.group(9):null;
        return new ProductionRule(id,expectedName,m.group(2),Long.parseLong(m.group(3)),m.group(4),Long.parseLong(m.group(5)),
            m.group(6),outName,Long.parseLong(m.group(8)),link);
    }
    /** Canonical CLIPS text stored in productions.clips_text. */
    public String clips(){
        String literal=outName==null?"new":outName;
        var lhs="(defrule "+name+" (item "+leftKind+" ?a "+leftColor+") (item "+rightKind+" ?b "+rightColor+") => (assert (item "+outKind+" "+literal+" "+outColor+" ?a ?b))";
        return linkLabel==null?lhs+")":lhs+" (assert (link ?a ?b "+linkLabel+"))"+")";
    }
}
