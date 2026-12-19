package dumbmachine;

import dumbmachine.generation.Prose;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Headless tests for the simple Generate screen's paragraph-division helper ({@link Prose}). */
public final class GenerateProseTest {
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}

    public static void main(String[] args){
        // For every requested count in [1,200] and many seeds, paragraph sizes must be valid.
        for(int total=1;total<=200;total++){
            for(int seed=0;seed<40;seed++){
                var rnd=new Random(seed*1000L+total);
                var sizes=Prose.paragraphSizes(total,rnd);
                int sum=sizes.stream().mapToInt(Integer::intValue).sum();
                check(sum==total,"Count "+total+" sizes sum to "+sum+" != "+total+" (seed "+seed+")");
                for(int s:sizes){
                    check(s>=1,"size "+s+" below 1 for count "+total);
                    check(total>=5?s>=Prose.MIN_PARAGRAPH&&s<=Prose.MAX_PARAGRAPH:s==total,
                        "size "+s+" out of [5,9] for count "+total);
                }
            }
        }
        // Layout preserves every sentence exactly once, in order, with single spaces within a
        // paragraph and a blank line between paragraphs.
        for(int total:new int[]{1,4,5,9,10,11,16,23,100}){
            var sentences=new ArrayList<String>();
            for(int i=0;i<total;i++)sentences.add("S"+(i+1));
            var prose=Prose.layout(sentences,new Random(7));
            String flat=prose.replaceAll("\n\n"," ").replace(' ','\n'); // token stream, blank lines -> spaces
            String[] toks=flat.split("\\s+");
            check(toks.length==total,"layout produced "+toks.length+" tokens for count "+total);
            for(int i=0;i<total;i++)check(("S"+(i+1)).equals(toks[i]),"layout dropped/reordered S"+(i+1)+" (count "+total+"): got "+toks[i]);
            String[] paragraphs=prose.split("\n\n",-1);
            for(String p:paragraphs){
                String[] words=p.trim().isEmpty()?new String[0]:p.trim().split("\\s+");
                check(words.length>=1&&words.length<=Prose.MAX_PARAGRAPH,"paragraph has "+words.length+" sentences for count "+total);
            }
        }
        // Empty and null inputs produce empty output; a sub-5 request is a single short paragraph.
        check(Prose.layout(null,new Random(1)).isEmpty(),"null layout should be empty");
        check(Prose.layout(List.of(),new Random(1)).isEmpty(),"empty layout should be empty");
        check(Prose.paragraphSizes(4,new Random(1)).equals(List.of(4)),"count 4 should be a single short paragraph");
        System.out.println("PASS: GenerateProse (paragraph division, exact count, layout integrity)");
    }
}