package dumbmachine.corpus;

import java.util.ArrayList;
import java.util.List;

/** Stable reversible transcript serialization (spec §3.1): ordered contributions with literal
 *  participant boundary material, escaping collisions so exact message text is preserved. The
 *  serialized form is the material the production machine composes over — boundaries are authored
 *  literal elements, message texts fill slots. Boundaries use the control character U+0001, which
 *  is the one excluded character: any literal U+0001 inside a message is doubled, so a single
 *  boundary marker can never be forged by message text. {@link #restore} is the exact inverse. */
public final class Transcripts {
    public static final char ESC='\u0001';
    public static final String USER_BOUNDARY="\u0001U\u0001";
    public static final String ASSISTANT_BOUNDARY="\u0001A\u0001";
    public static final String END_BOUNDARY="\u0001E\u0001";
    public record Turn(String role,String text){}
    private Transcripts(){}

    /** One contribution boundary in the role of the message ('user' -> USER_BOUNDARY, 'assistant' -> ASSISTANT_BOUNDARY). */
    public static String boundary(String role){
        return switch(role){
            case "user" -> USER_BOUNDARY;
            case "assistant" -> ASSISTANT_BOUNDARY;
            default -> throw new IllegalArgumentException("Unsupported transcript role "+role);
        };
    }
    /** Serializable exact ordered material: boundary + escaped text per contribution, then the end marker. */
    public static String serialize(List<ConversationArchive.Message> messages){
        if(messages.isEmpty())throw new IllegalArgumentException("Empty transcript");
        var out=new StringBuilder();
        for(var m:messages){
            out.append(boundary(m.role())).append(escape(m.text()));
        }
        return out.append(END_BOUNDARY).toString();
    }
    /** Serialize synthesized turns (used by Chat fixture builders). */
    public static String serializeTurns(List<Turn> turns){
        if(turns.isEmpty())throw new IllegalArgumentException("Empty transcript");
        var out=new StringBuilder();
        for(var t:turns)out.append(boundary(t.role())).append(escape(t.text()));
        return out.append(END_BOUNDARY).toString();
    }
    /** Exact inverse of {@link #serialize}; malformed input is rejected, never guessed. */
    public static List<Turn> restore(String serialized){
        if(serialized==null||serialized.isEmpty())throw new IllegalArgumentException("Empty serialized transcript");
        var out=new ArrayList<Turn>();
        int i=0,n=serialized.length();
        while(i<n){
            StringBuilder text=new StringBuilder();
            boolean end=false;
            // boundary marker: ESC role ESC
            if(serialized.charAt(i)!=ESC||i+2>=n||serialized.charAt(i+2)!=ESC)
                throw new IllegalArgumentException("Malformed transcript boundary at "+i);
            char role=serialized.charAt(i+1);
            if(role=='E'){end=true;i+=3;break;}
            if(role!='U'&&role!='A')throw new IllegalArgumentException("Unknown transcript boundary at "+i);
            i+=3;
            while(i<n){
                char ch=serialized.charAt(i);
                if(ch==ESC){
                    if(i+1<n&&serialized.charAt(i+1)==ESC){text.append(ESC);i+=2;continue;}
                    break; // next boundary
                }
                text.append(ch);i++;
            }
            out.add(new Turn(role=='U'?"user":"assistant",unescape(text.toString())));
            if(end)break;
        }
        if(out.isEmpty())throw new IllegalArgumentException("No contributions in transcript");
        if(i!=n||serialized.charAt(n-3)!=ESC||serialized.charAt(n-2)!='E'||serialized.charAt(n-1)!=ESC)
            throw new IllegalArgumentException("Transcript missing end boundary");
        return List.copyOf(out);
    }
    private static String escape(String s){
        if(s.indexOf(ESC)<0)return s;
        var b=new StringBuilder(s.length()+8);
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);
            if(c==ESC)b.append(ESC);
            b.append(c);
        }
        return b.toString();
    }
    // The scan above already collapses doubled ESC pairs: in a scanned contribution a lone ESC is
    // exactly the content ESC (boundaries are the only other ESC occurrences, and they end the turn).
    private static String unescape(String s){return s;}
}
