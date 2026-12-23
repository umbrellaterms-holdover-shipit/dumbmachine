
package dumbmachine.core;

import net.sf.clipsrules.jni.CLIPSException;
import net.sf.clipsrules.jni.Environment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class RulesEngine {

    private static final long MAX_RULE_FIRINGS = 10_000;

    private final Environment clips;

    public record Substitution(
            int position,
            String replacement
    ) {}

    public RulesEngine() throws CLIPSException {
        clips = new Environment();
    }

    // Public operations

    public synchronized boolean validate(String ruleset)
            throws Exception {

        return loadRuleset(ruleset);
    }

    public synchronized List<String> classify(
            String ruleset,
            String[] tokens
    ) throws Exception {

        execute(ruleset, tokens);

        List<String> colors = new ArrayList<>();

        for (int i = 0; i < tokens.length; i++) {
            colors.add(getColor(i));
        }

        return colors;
    }

    public synchronized List<Substitution> generate(
            String ruleset,
            String[] tokens
    ) throws Exception {

        execute(ruleset, tokens);

        return getSubstitutions();
    }

    // Execution

    private void execute(
            String ruleset,
            String[] tokens
    ) throws Exception {

        if (!loadRuleset(ruleset)) {
            throw new IllegalArgumentException(
                    "Invalid transforming ruleset"
            );
        }

        clips.reset();

        observe(tokens);

        runBounded();
    }

    private boolean loadRuleset(String source)
            throws IOException, CLIPSException {

        Path file = Files.createTempFile(
                "dumbmachine-", ".clp"
        );

        try {

            Files.writeString(file, source);

            clips.clear();

            try {
                clips.load(file.toString());
                return true;
            } catch (CLIPSException e) {
                return false;
            }

        } finally {
            Files.deleteIfExists(file);
        }
    }

    private void observe(String[] tokens)
            throws CLIPSException {

        for (int i = 0; i < tokens.length; i++) {

            clips.assertString(
                    "(token"
                            + " (index " + i + ")"
                            + " (surface " + quote(tokens[i]) + ")"
                            + " (length " + tokens[i].length() + "))"
            );
        }
    }

    private void runBounded() throws CLIPSException {

        long fired = clips.run(MAX_RULE_FIRINGS);

        if (fired >= MAX_RULE_FIRINGS) {
            throw new IllegalStateException(
                    "Rule execution limit reached: " + fired
            );
        }
    }

    // Results

    private String getColor(int index)
            throws CLIPSException {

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

    private List<Substitution> getSubstitutions()
            throws CLIPSException {

        List<Substitution> results = new ArrayList<>();

        String query =
                "(find-all-facts ((?s substitute)) TRUE)";

        int count = clipsInt("(length$ " + query + ")");

        for (int i = 1; i <= count; i++) {

            String fact = "(nth$ " + i + " " + query + ")";

            int position = clipsInt(
                    "(fact-slot-value " + fact + " position)"
            );

            String replacement = clips.eval(
                    "(fact-slot-value " + fact + " replacement)"
            ).toString();

            results.add(new Substitution(
                    position,
                    replacement
            ));
        }

        return results;
    }

    // Utilities

    private String quote(String text) {

        return "\""
                + text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                + "\"";
    }

    private int clipsInt(String expression)
            throws CLIPSException {

        return Integer.parseInt(
                clips.eval(expression).toString()
        );
    }
}
