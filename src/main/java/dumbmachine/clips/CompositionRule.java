package dumbmachine.clips;

import java.util.regex.Pattern;

/**
 * Initial deliberately narrow CLIPS authoring surface. Only the exact binary
 * composition form is accepted; arbitrary CLIPS must not reach the worker.
 */
public record CompositionRule(long id,String name,long left,long right,long output) {
    private static final Pattern NAME=Pattern.compile("[A-Za-z][A-Za-z0-9_-]{0,63}");
    private static final Pattern FORM=Pattern.compile(
        "\\(defrule ([A-Za-z][A-Za-z0-9_-]{0,63}) \\(has-color \\?a ([1-9][0-9]*)\\) \\(has-color \\?b ([1-9][0-9]*)\\) => \\(assert \\(candidate \\(left \\?a\\) \\(right \\?b\\) \\(color ([1-9][0-9]*)\\) \\(production \\1\\)\\)\\)\\)");
    public CompositionRule {
        if(id<=0||!NAME.matcher(name).matches()||left<=0||right<=0||output<=0)
            throw new IllegalArgumentException("Invalid composition rule");
    }
    public static String source(String name,long left,long right,long output) {
        if(!NAME.matcher(name).matches()||left<=0||right<=0||output<=0)throw new IllegalArgumentException("Invalid rule");
        return "(defrule "+name+" (has-color ?a "+left+") (has-color ?b "+right+") => (assert (candidate (left ?a) (right ?b) (color "+output+") (production "+name+"))))";
    }
    public static CompositionRule parse(long id,String expectedName,String source) {
        var m=FORM.matcher(source.strip().replaceAll("\\s+"," "));
        if(!m.matches()||!m.group(1).equals(expectedName))throw new IllegalArgumentException("Unsupported CLIPS production: "+expectedName);
        return new CompositionRule(id,expectedName,Long.parseLong(m.group(2)),Long.parseLong(m.group(3)),Long.parseLong(m.group(4)));
    }
    public String clips() {return source(name,left,right,output);}
}
