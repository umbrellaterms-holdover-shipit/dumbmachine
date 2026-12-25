package dumbmachine.core;

import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Byte encodings are explicit; identity never implies semantic similarity. */
public final class Material implements AutoCloseable {
    public record Token(int position, long vocabularyId, String surface, Identity identity) {}
    private final HuggingFaceTokenizer tokenizer;

    public Material(Path tokenizerFile) throws Exception {
        tokenizer = HuggingFaceTokenizer.newInstance(tokenizerFile);
    }

    public List<Token> tokenize(String text) {
        var encoding = tokenizer.encode(text);
        String[] surfaces = encoding.getTokens();
        long[] ids = encoding.getIds();
        var result = new ArrayList<Token>();
        for (int i = 0; i < surfaces.length; i++) {
            result.add(new Token(i, ids[i], surfaces[i], Identity.hash(text(surfaces[i]))));
        }
        return List.copyOf(result);
    }

    public static byte[] text(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    public static byte[] integer(int value) {
        return ByteBuffer.allocate(Integer.BYTES).putInt(value).array();
    }

    public static byte[] floating(float value) {
        return ByteBuffer.allocate(Float.BYTES).putInt(Float.floatToRawIntBits(value)).array();
    }

    @Override public void close() { tokenizer.close(); }
}
