package dumbmachine.core;

import net.sf.clipsrules.jni.CLIPSException;
import net.sf.clipsrules.jni.Environment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class RulesEngine {

    private final Environment clips;
    private final Environment validator;
    private static final long MAX_RULE_FIRINGS = 10_000;

    public record Substitution(
            int position,
            String replacement
    ) {}

    public RulesEngine() throws CLIPSException {
        clips = new Environment();
        clips.load("data/rules.clp");

        validator = new Environment();
    }

    public void reset() throws CLIPSException {
        clips.reset();
    }

    public void observe(String[] tokens) throws CLIPSException {
        observe(clips, tokens);
    }

    public void observe(
            Environment environment,
            String[] tokens
    ) throws CLIPSException {

        for (int i = 0; i < tokens.length; i++) {

            environment.assertString(
                    "(token"
                            + " (index " + i + ")"
                            + " (surface " + quote(tokens[i]) + ")"
                            + " (length " + tokens[i].length() + "))"
            );
        }
    }

    public void run() throws CLIPSException {
        runBounded(clips);
    }

    public String getColor(
            Environment environment,
            int index
    ) throws CLIPSException {

        return environment.eval("""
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

    public String getColor(int index) throws CLIPSException {
        return getColor(clips, index);
    }

    public List<Substitution> getSubstitutions()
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

            results.add(
                    new Substitution(position, replacement)
            );
        }

        return results;
    }

    public List<String> classify(
            String ruleset,
            String[] tokens
    ) throws Exception {

        if (!loadRuleset(validator, ruleset)) {
            throw new IllegalArgumentException("Invalid ruleset");
        }

        validator.reset();

        observe(validator, tokens);

        runBounded(validator);

        List<String> colors = new ArrayList<>();

        for (int i = 0; i < tokens.length; i++) {
            colors.add(getColor(validator, i));
        }

        return colors;
    }

    public boolean validate(String source) throws IOException, CLIPSException {
        return loadRuleset(validator, source);
    }

    public boolean loadRuleset(
            Environment environment,
            String source
    ) throws IOException, CLIPSException {

        Path file = Files.createTempFile("dumbmachine-", ".clp");

        try {
            Files.writeString(file, source);

            environment.clear();

            try {
                environment.load(file.toString());
                return true;
            } catch (CLIPSException e) {
                return false;
            }

        } finally {
            Files.deleteIfExists(file);
        }
    }

    private void runBounded(Environment environment)
            throws CLIPSException {

        long fired = environment.run(MAX_RULE_FIRINGS);

        if (fired >= MAX_RULE_FIRINGS) {
            throw new IllegalStateException(
                    "Rule execution limit reached: " + fired
            );
        }
    }

    private String quote(String text) {

        return "\"" +
                text.replace("\\", "\\\\")
                        .replace("\"", "\\\"") +
                "\"";
    }

    private int clipsInt(String expression)
            throws CLIPSException {

        return Integer.parseInt(
                clips.eval(expression).toString()
        );
    }
}