package dumbmachine.corpus;

import java.text.BreakIterator;
import java.util.*;

/** Heuristic English sentence segmentation, preserving case and punctuation. */
public final class Utterances {
    private Utterances(){}
    public static List<String> fromMessage(String text){
        var result=new ArrayList<String>();
        String fence=null;
        var breaker=BreakIterator.getSentenceInstance(Locale.ENGLISH);
        for(String raw:text.split("\\R")){
            String line=raw.strip();
            if(fence!=null){
                if(line.startsWith(fence))fence=null;
                continue;
            }
            if(line.startsWith("\u0060\u0060\u0060")){fence="\u0060\u0060\u0060";continue;}
            if(line.startsWith("~~~")){fence="~~~";continue;}
            if(line.isEmpty()||line.startsWith("|")||line.matches("[-*_]{3,}")||line.matches("https?://\\S+"))continue;
            line=line.replaceFirst("^#{1,6}\\s+","").replaceFirst("^>\\s*","").replaceFirst("^(?:[-*+]\\s+|\\d+[.)]\\s+)","");
            breaker.setText(line);
            for(int start=breaker.first(),end=breaker.next();end!=BreakIterator.DONE;start=end,end=breaker.next()){
                String surface=Tokenizer.normalize(line.substring(start,end));
                if(surface.isEmpty()||surface.length()>4096||surface.codePoints().noneMatch(Character::isLetter))continue;
                result.add(surface);
            }
        }
        return List.copyOf(result);
    }
}
