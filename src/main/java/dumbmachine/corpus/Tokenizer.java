package dumbmachine.corpus;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class Tokenizer {
    private static final Pattern TOKEN = Pattern.compile("[\\p{L}\\p{M}\\p{N}]+(?:['’][\\p{L}\\p{M}\\p{N}]+)*|[^\\s]", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern SPACE = Pattern.compile("\\s+",Pattern.UNICODE_CHARACTER_CLASS);
    public record Token(String surface, boolean word) {}
    private Tokenizer() {}
    public static String normalize(String text) {
        return SPACE.matcher(Normalizer.normalize(text,Normalizer.Form.NFC)).replaceAll(" ").strip();
    }
    public static List<Token> tokenize(String text) {
        var result = new ArrayList<Token>();
        var matcher = TOKEN.matcher(normalize(text));
        while (matcher.find()) {
            String token = matcher.group();
            result.add(new Token(token, Character.isLetterOrDigit(token.codePointAt(0)) || Character.getType(token.codePointAt(0))==Character.NON_SPACING_MARK));
        }
        return List.copyOf(result);
    }
    public static String render(List<String> tokens) {
        StringBuilder out = new StringBuilder();
        String previous = "";
        for (String token : tokens) {
            if (!out.isEmpty() && !token.matches("[,.;:!?%)\\]}]") && !previous.matches("[(\\[{]")) out.append(' ');
            out.append(token);
            previous=token;
        }
        return out.toString();
    }
}
