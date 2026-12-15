package dumbmachine.learning;

import dumbmachine.corpus.Tokenizer;
import java.util.*;

/** Negative-space probes: bounded mutations of generated surfaces, not assumed invalid labels. */
public final class Frontier {
    private Frontier(){}
    public static List<String> mutations(Collection<String> surfaces,int limit,long seed){
        if(limit<0||limit>10000)throw new IllegalArgumentException("Mutation limit");
        Set<String> originals=new HashSet<>(surfaces);
        var sorted=new ArrayList<>(originals);Collections.sort(sorted);
        var random=new Random(seed);Collections.shuffle(sorted,random);
        var results=new LinkedHashSet<String>();
        if(limit==0)return List.of();
        for(String surface:sorted){
            var tokens=Tokenizer.tokenize(surface).stream().map(Tokenizer.Token::surface).toList();
            for(int i=0;i<tokens.size()-1;i++){
                var changed=new ArrayList<>(tokens);Collections.swap(changed,i,i+1);
                String value=Tokenizer.render(changed);
                if(!originals.contains(value))results.add(value);
                if(results.size()>=limit)return List.copyOf(results);
            }
        }
        return List.copyOf(results);
    }
}
