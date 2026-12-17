package dumbmachine.clips;

import java.util.*;
import java.util.regex.Pattern;

/** Validated typed production rule over the restricted subset. The worker never parses author text:
 *  the host converts this record into safe worker descriptors. Form:
 *  (defrule NAME (item KIND ?a COLOR) (item KIND ?b COLOR) => (assert (item KIND new COLOR ?x ?y)) [(assert (link ?a ?b LABEL))])
 *  New item ids are placeholders (new); the host materializes durable typed fragments and derivations. */
public record ProductionRule(long id,String name,String leftKind,long leftColor,String rightKind,long rightColor,
                              String outKind,long outColor,String linkLabel){
    private static final Pattern NAME=Pattern.compile("[A-Za-z][A-Za-z0-9_-]{0,63}");
    private static final Pattern KIND=Pattern.compile("[A-Za-z][A-Za-z0-9_-]{0,63}");
    private static final Pattern LABEL=Pattern.compile("[A-Za-z][A-Za-z0-9_-]{0,63}");
    public ProductionRule{
        if(id<=0||!NAME.matcher(name).matches()||!KIND.matcher(leftKind).matches()||leftColor<=0
            ||!KIND.matcher(rightKind).matches()||rightColor<=0||!KIND.matcher(outKind).matches()||outColor<=0
            ||linkLabel!=null&&!LABEL.matcher(linkLabel).matches())
            throw new IllegalArgumentException("Invalid typed production rule");
    }
    public static ProductionRule parse(long id,String expectedName,String source){
        String s=source.strip().replaceAll("\\s+"," ").replaceAll("\\s*\\(\\s*","(").replaceAll("\\s*\\)\\s*",")");
        // expected: (defrule NAME (item K ?a C) (item K ?b C) => (assert (item K new C ?a ?b)) [ (assert (link ?a ?b L)) ] )
        var m=Pattern.compile(
            "\\(defrule ([A-Za-z][A-Za-z0-9_-]{0,63})\\(item ([A-Za-z][A-Za-z0-9_-]{0,63}) \\?a ([1-9][0-9]*)\\)\\(item ([A-Za-z][A-Za-z0-9_-]{0,63}) \\?b ([1-9][0-9]*)\\)=>\\(assert\\(item ([A-Za-z][A-Za-z0-9_-]{0,63}) new ([1-9][0-9]*) \\?a \\?b\\)\\)(?:\\(assert\\(link \\?a \\?b ([A-Za-z][A-Za-z0-9_-]{0,63})\\)\\))?\\)")
            .matcher(s);
        if(!m.matches()||!m.group(1).equals(expectedName))throw new IllegalArgumentException("Unsupported typed production: "+expectedName);
        String link=m.groupCount()>=8&&m.group(8)!=null?m.group(8):null;
        return new ProductionRule(id,expectedName,m.group(2),Long.parseLong(m.group(3)),m.group(4),Long.parseLong(m.group(5)),
            m.group(6),Long.parseLong(m.group(7)),link);
    }
    /** Canonical CLIPS text stored in productions.clips_text. */
    public String clips(){
        var lhs="(defrule "+name+" (item "+leftKind+" ?a "+leftColor+") (item "+rightKind+" ?b "+rightColor+") => (assert (item "+outKind+" new "+outColor+" ?a ?b))";
        return linkLabel==null?lhs+")":lhs+" (assert (link ?a ?b "+linkLabel+"))"+")";
    }
}
