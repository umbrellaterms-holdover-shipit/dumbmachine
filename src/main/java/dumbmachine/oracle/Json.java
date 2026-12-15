package dumbmachine.oracle;
import java.math.BigDecimal;
import java.util.*;
/** Dependency-free JSON reader for the provider boundary. */
public final class Json {
    private final String s; private int i;
    private Json(String s){this.s=s;}
    public static Object parse(String s){var p=new Json(s);Object v=p.value(0);p.ws();if(p.i!=s.length())throw p.bad();return v;}
    public static String quote(String s){
        var b=new StringBuilder("\"");
        for(int i=0;i<s.length();i++){char c=s.charAt(i);switch(c){
            case '"' -> b.append("\\\"");
            case '\\' -> b.append("\\\\");
            default -> {if(c<32)b.append(String.format("\\u%04x",(int)c));else b.append(c);}
        }}
        return b.append('"').toString();
    }
    private IllegalArgumentException bad(){return new IllegalArgumentException("Malformed JSON at offset "+i);}
    private void ws(){while(i<s.length()&&" \t\r\n".indexOf(s.charAt(i))>=0)i++;}
    private boolean take(char c){ws();if(i<s.length()&&s.charAt(i)==c){i++;return true;}return false;}
    private void expect(char c){if(!take(c))throw bad();}
    private Object value(int depth){
        if(depth>64)throw bad();ws();if(i>=s.length())throw bad();
        char c=s.charAt(i);
        if(c=='"')return string();
        if(c=='{'){
            i++;var m=new LinkedHashMap<String,Object>();if(take('}'))return m;
            do{ws();String key=string();expect(':');m.put(key,value(depth+1));}while(take(','));expect('}');return m;
        }
        if(c=='['){
            i++;var a=new ArrayList<>();if(take(']'))return a;
            do{a.add(value(depth+1));}while(take(','));expect(']');return a;
        }
        for(String word:List.of("true","false","null"))if(s.startsWith(word,i)){i+=word.length();return word.equals("null")?null:Boolean.valueOf(word);}
        int start=i;
        while(i<s.length()&&"-+0123456789.eE".indexOf(s.charAt(i))>=0)i++;
        if(start==i)throw bad();return new BigDecimal(s.substring(start,i));
    }
    private String string(){
        expect('"');var b=new StringBuilder();
        while(i<s.length()){
            char c=s.charAt(i++);if(c=='"')return b.toString();if(c<32)throw bad();
            if(c!='\\'){b.append(c);continue;}
            if(i>=s.length())throw bad();char e=s.charAt(i++);
            switch(e){
                case '"','\\','/' -> b.append(e);
                case 'b' -> b.append('\b');
                case 'f' -> b.append('\f');
                case 'n' -> b.append('\n');
                case 'r' -> b.append('\r');
                case 't' -> b.append('\t');
                case 'u' -> {if(i+4>s.length())throw bad();b.append((char)Integer.parseInt(s.substring(i,i+4),16));i+=4;}
                default -> throw bad();
            }
        }
        throw bad();
    }
    public static Map<?,?> object(Object x){if(x instanceof Map<?,?> m)return m;throw new IllegalArgumentException("Expected JSON object");}
    public static String text(Object x){if(x instanceof String s)return s;throw new IllegalArgumentException("Expected JSON string");}
    public static BigDecimal number(Object x){if(x instanceof BigDecimal n)return n;throw new IllegalArgumentException("Expected JSON number");}
}
