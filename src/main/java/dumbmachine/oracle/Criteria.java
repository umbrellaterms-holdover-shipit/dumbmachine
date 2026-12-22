package dumbmachine.oracle;

import java.util.Map;
import java.util.Set;

/**
 * Registered judgment rubrics. A criterion names WHAT a judgment means; an oracle may only answer
 * criteria it explicitly supports, and a criterion never silently reuses another's prompt or
 * semantics. {@link #LOCAL} is answered only by exact corpus lookups (occurrence, never general
 * validity) and is never sent to a provider.
 */
public final class Criteria {
    /** Local exact criterion: the candidate is judged only on corpus occurrence. */
    public static final String LOCAL = "corpus-occurrence-v1";
    /** Paid rubric: is the candidate a natural language fragment that fits the context? */
    public static final String NATURAL_FRAGMENT = "natural-fragment-v2";

    private static final Set<String> KNOWN = Set.of(LOCAL, NATURAL_FRAGMENT);
    private static final Map<String, String> PROMPTS = Map.of(
        NATURAL_FRAGMENT,
        "You are a strict linguistic acceptability judge. Decide only from the text given. "
            + "Reply with exactly one word: VALID if the candidate utterance is a natural, "
            + "grammatical fragment that fits the surrounding context; INVALID if it is not; "
            + "UNCERTAIN only when the text is genuinely ambiguous.");

    private Criteria() {}

    public static boolean known(String criterion) {
        return KNOWN.contains(criterion);
    }

    /** The provider system prompt for a criterion; local criteria have none (protocol error). */
    public static String prompt(String criterion) {
        String prompt = PROMPTS.get(criterion);
        if (prompt == null)
            throw new IllegalArgumentException("Criterion " + criterion + " has no provider prompt");
        return prompt;
    }
}
