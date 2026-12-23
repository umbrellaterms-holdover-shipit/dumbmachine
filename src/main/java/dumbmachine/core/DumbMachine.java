package dumbmachine.core;

import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer;
import ai.djl.huggingface.tokenizers.Encoding;
import ai.djl.huggingface.tokenizers.jni.CharSpan;
import net.sf.clipsrules.jni.CLIPSException;
import net.sf.clipsrules.jni.Environment;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class DumbMachine {

    private final HuggingFaceTokenizer tokenizer;
    private final Environment clips;

    public record Classification(
            int start,
            int end,
            String color
    ) {}

    public DumbMachine() throws Exception {

        tokenizer = HuggingFaceTokenizer.newInstance(
                Path.of("data/tokenizer.json")
        );

        clips = new Environment();
        clips.load("data/rules.clp");
    }

    private void observe(String material) throws Exception {

        clips.reset();

        Encoding encoding = tokenizer.encode(material);
        String[] tokens = encoding.getTokens();

        for (int i = 0; i < tokens.length; i++) {

            clips.assertString(
                    "(token" +
                            " (index " + i + ")" +
                            " (surface " + quote(tokens[i]) + ")" +
                            " (length " + tokens[i].length() + "))"
            );
        }

        clips.run();
    }

    public List<Classification> classify(String material) {

        List<Classification> results = new ArrayList<>();

        try {
            observe(material);

            Encoding encoding = tokenizer.encode(material);
            CharSpan[] spans = encoding.getCharTokenSpans();

            if (spans == null) {
                return results;
            }

            for (int i = 0; i < spans.length; i++) {

                if (spans[i] == null) {
                    continue;
                }

                int start = material.offsetByCodePoints(
                        0, spans[i].getStart());

                int end = material.offsetByCodePoints(
                        0, spans[i].getEnd());

                if (start >= end) {
                    continue;
                }

                String color = getColor(i);

                results.add(
                        new Classification(start, end, color)
                );
            }

            return results;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public List<String> generate(String material) {

        List<String> results = new ArrayList<>();

        try {
            observe(material);

            Encoding encoding = tokenizer.encode(material);
            long[] tokens = encoding.getIds();

            String query =
                    "(find-all-facts ((?s substitute)) TRUE)";

            int count = clipsInt(
                    "(length$ " + query + ")"
            );

            for (int i = 1; i <= count; i++) {

                String fact = "(nth$ " + i + " " + query + ")";

                int position = clipsInt(
                        "(fact-slot-value " + fact + " position)"
                );

                String replacement = clips.eval(
                        "(fact-slot-value " + fact + " replacement)"
                ).toString();

                long[] replacementTokens =
                        tokenizer.encode(replacement).getIds();

                if (position < 0 || position >= tokens.length) {
                    continue;
                }

                long[] candidate = new long[
                        tokens.length - 1 + replacementTokens.length
                        ];

                System.arraycopy(
                        tokens, 0,
                        candidate, 0,
                        position
                );

                System.arraycopy(
                        replacementTokens, 0,
                        candidate, position,
                        replacementTokens.length
                );

                System.arraycopy(
                        tokens, position + 1,
                        candidate, position + replacementTokens.length,
                        tokens.length - position - 1
                );

                results.add(tokenizer.decode(candidate, false));
            }

            return results;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String getColor(int index) throws Exception {

        return clips.eval("""
            (if (any-factp ((?c color)) (= ?c:index %d))
                then
                    (fact-slot-value
                        (nth$ 1
                            (find-all-facts ((?c color))
                                (= ?c:index %d)))
                        value)
                else black)
            """.formatted(index, index)).toString();
    }

    private String quote(String text) {

        return "\"" +
                text.replace("\\", "\\\\")
                        .replace("\"", "\\\"") +
                "\"";
    }

    private int clipsInt(String clipsExpression) throws CLIPSException {
        return Integer.parseInt(
                clips.eval(clipsExpression).toString()
        );
    }

    public void close() {

        tokenizer.close();
    }
}