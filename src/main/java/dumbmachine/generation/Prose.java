package dumbmachine.generation;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Prose layout for the simple Generate screen: the machine's generated surfaces (one "sentence"
 *  each) are divided into paragraphs of 5–9 sentences separated by blank lines, producing exactly
 *  the requested number of sentences and avoiding undersized trailing paragraphs when possible.
 *  Pure string logic (no JavaFX) so it is fully testable headlessly on the core classpath. */
public final class Prose {
    private Prose(){}
    public static final int MIN_PARAGRAPH=5, MAX_PARAGRAPH=9;

    /** Random paragraph sizes summing exactly to {@code total}, each in [5,9]. Every total >= 5 is
     *  expressible as parts in [5,9] (5 and 6 are coprime), so this never leaves a 1–4 sentence tail
     *  unless the whole request itself is < 5. Deterministic for a given seed. */
    public static List<Integer> paragraphSizes(int total, Random rnd){
        if(total<=0)return List.of();
        if(total<MIN_PARAGRAPH)return List.of(total); // a short single paragraph is unavoidable
        var sizes=new ArrayList<Integer>();
        int remaining=total;
        while(remaining>0){
            if(remaining<=MAX_PARAGRAPH){sizes.add(remaining);break;}
            int hi=Math.min(MAX_PARAGRAPH,remaining-MIN_PARAGRAPH);
            int s=MIN_PARAGRAPH+rnd.nextInt(hi-MIN_PARAGRAPH+1);
            sizes.add(s);
            remaining-=s;
        }
        return sizes;
    }

    /** Assemble sentences into paragraph-formatted prose: within a paragraph sentences are joined by
     *  a single space; paragraphs are separated by a blank line. Consumes exactly
     *  {@code sentences.size()} surfaces, one per paragraph slot, in order. */
    public static String layout(List<String> sentences, Random rnd){
        if(sentences==null||sentences.isEmpty())return "";
        var sizes=paragraphSizes(sentences.size(),rnd);
        var sb=new StringBuilder();
        int idx=0;
        for(int p=0;p<sizes.size();p++){
            if(p>0)sb.append("\n\n");
            int n=sizes.get(p);
            for(int i=0;i<n;i++){
                if(i>0)sb.append(' ');
                sb.append(sentences.get(idx++));
            }
        }
        return sb.toString();
    }
}