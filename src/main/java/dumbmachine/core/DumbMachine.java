package dumbmachine.core;

import ai.djl.huggingface.tokenizers.Encoding;
import net.sf.clipsrules.jni.CLIPSException;

import java.util.ArrayList;
import java.util.List;

public class DumbMachine {

    private final Material material;
    private final RulesEngine rules;

    public record Classification(
            int start,
            int end,
            String color
    ) {}

    public DumbMachine() throws Exception {
        material = new Material();
        rules = new RulesEngine();
    }

    private Encoding execute(String text)
            throws CLIPSException {

        Encoding encoding = material.tokenize(text);

        rules.reset();
        rules.observe(encoding.getTokens());
        rules.run();

        return encoding;
    }

    public List<Classification> classify(String text) {

        List<Classification> results = new ArrayList<>();

        try {

            Encoding encoding = execute(text);

            for (int i = 0; i < encoding.getIds().length; i++) {

                var span = material.getSpan(text, encoding, i);

                if (span == null) {
                    continue;
                }

                results.add(new Classification(
                        span.start(),
                        span.end(),
                        rules.getColor(i)
                ));
            }

            return results;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public List<String> generate(String text) {

        List<String> results = new ArrayList<>();

        try {

            Encoding encoding = execute(text);

            for (var substitution : rules.getSubstitutions()) {

                String candidate = material.substitute(
                        encoding,
                        substitution.position(),
                        substitution.replacement()
                );

                if (candidate != null) {
                    results.add(candidate);
                }
            }

            return results;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void close() {
        material.close();
    }
}