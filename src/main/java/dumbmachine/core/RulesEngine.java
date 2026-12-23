package dumbmachine.core;

import net.sf.clipsrules.jni.CLIPSException;
import net.sf.clipsrules.jni.Environment;

import java.util.ArrayList;
import java.util.List;

public class RulesEngine {

    private final Environment clips;

    public record Substitution(
            int position,
            String replacement
    ) {}

    public RulesEngine() throws CLIPSException {

        clips = new Environment();
        clips.load("data/rules.clp");
    }

    public void reset() throws CLIPSException {
        clips.reset();
    }

    public void observe(String[] tokens)
            throws CLIPSException {

        for (int i = 0; i < tokens.length; i++) {

            clips.assertString(
                    "(token" +
                            " (index " + i + ")" +
                            " (surface " + quote(tokens[i]) + ")" +
                            " (length " + tokens[i].length() + "))"
            );
        }
    }

    public void run() throws CLIPSException {
        clips.run();
    }

    public String getColor(int index)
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