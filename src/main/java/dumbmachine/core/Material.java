package dumbmachine.core;

import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer;
import ai.djl.huggingface.tokenizers.Encoding;
import ai.djl.huggingface.tokenizers.jni.CharSpan;

import java.nio.file.Path;

public class Material {

    private final HuggingFaceTokenizer tokenizer;

    public record Span(int start, int end) {}

    public Material() throws Exception {

        tokenizer = HuggingFaceTokenizer.newInstance(
                Path.of("data/tokenizer.json")
        );
    }

    public Encoding tokenize(String text) {
        return tokenizer.encode(text);
    }

    public String decode(long[] tokens) {
        return tokenizer.decode(tokens, false);
    }

    public Span getSpan(
            String text,
            Encoding encoding,
            int position
    ) {

        CharSpan[] spans = encoding.getCharTokenSpans();

        if (spans == null ||
                position < 0 ||
                position >= spans.length ||
                spans[position] == null) {
            return null;
        }

        int start = text.offsetByCodePoints(
                0, spans[position].getStart());

        int end = text.offsetByCodePoints(
                0, spans[position].getEnd());

        return start < end ? new Span(start, end) : null;
    }

    public String substitute(
            Encoding encoding,
            int position,
            String replacement
    ) {

        long[] tokens = encoding.getIds();

        if (position < 0 || position >= tokens.length) {
            return null;
        }

        long[] inserted = tokenize(replacement).getIds();

        long[] result = new long[
                tokens.length - 1 + inserted.length
                ];

        System.arraycopy(
                tokens, 0,
                result, 0,
                position
        );

        System.arraycopy(
                inserted, 0,
                result, position,
                inserted.length
        );

        System.arraycopy(
                tokens, position + 1,
                result, position + inserted.length,
                tokens.length - position - 1
        );

        return decode(result);
    }

    public void close() {
        tokenizer.close();
    }
}