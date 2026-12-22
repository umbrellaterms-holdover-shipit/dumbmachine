package dumbmachine.grammar;

import com.microsoft.z3.Context;
import dumbmachine.clips.CompositionRule;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Induction mechanism gate (actual Z3 Optimize over real material strings): the hypothesis is an
 *  OR of selected atoms whose selection covers every positive (hard), competing weighting regimes
 *  produce genuinely different hypotheses when negatives exist, the winner is selected on measured
 *  violations, and the loser plus a feasible disagreement counterexample are recorded. */
class InductionTest {
    @Test
    void competingRegimesDisagreeAndSelectionIsMeasured() throws Exception {
        try (Context z3 = new Context()) {
            Induction induction = new Induction(z3);
            // Positives share no single affix; the negative cxx is covered by every length bound
            // AND by the shared suffix — only the OR of the two prefixes rejects it. Regimes:
            // complexity-first regresses to len≤3 (covers the negative), purity-first pays for
            // the OR (prefix axx ∨ prefix bxx); measured selection must pick the OR.
            Induction.Hypothesis hypothesis = induction.learnColor("ab-ish", 7,
                List.of("axx", "bxx"), List.of("cxx"));

            CompositionRule.Predicate predicate = hypothesis.rule().predicate();
            for (String positive : List.of("axx", "bxx"))
                assertTrue(Induction.holds(predicate, positive), "hard coverage of " + positive);
            assertFalse(Induction.holds(predicate, "cxx"), "measured winner rejects the negative");
            assertInstanceOf(CompositionRule.Or.class, predicate,
                "covering both positives without the negative needs a disjunction");
            assertEquals(7, hypothesis.rule().output());
            assertFalse(hypothesis.rejectedAlternatives().isEmpty(),
                "the losing regime plus its disagreement counterexample must be recorded");
            assertTrue(hypothesis.rejectedAlternatives().get(0).contains("cxx"),
                "counterexample is a real material where the hypotheses differ: "
                    + hypothesis.rejectedAlternatives().get(0));
            // The rule text is canonical and parses back.
            CompositionRule parsed = CompositionRule.parse(9, hypothesis.rule().name(),
                hypothesis.rule().encode());
            assertEquals(hypothesis.rule().encode(), parsed.encode());
        }
    }

    @Test
    void noNegativesSelectsMinimalCoverAndReportsNoDisagreement() throws Exception {
        try (Context z3 = new Context()) {
            Induction induction = new Induction(z3);
            Induction.Hypothesis hypothesis = induction.learnColor("shorts", 3,
                List.of("cat", "dog", "fox"), List.of());
            for (String positive : List.of("cat", "dog", "fox"))
                assertTrue(Induction.holds(hypothesis.rule().predicate(), positive));
            assertTrue(hypothesis.rejectedAlternatives().isEmpty(),
                "identical selections across regimes record no rejected alternative");
            assertEquals(1, hypothesis.complexity(), "a single length bound is the minimal cover");
        }
    }

    @Test
    void uncoverablePositivesReportTheGapInsteadOfGuessing() throws Exception {
        try (Context z3 = new Context()) {
            Induction induction = new Induction(z3);
            // One atom per candidate, and no conjunction: a positive set no candidate covers
            // entirely cannot yield a single-atom-free OR... "aa" and "zz" share no affix and no
            // single length bound covers both without being trivially wide — but OR covers any
            // union, so the real gap case is a positive with no generative atom at all.
            assertThrows(Exception.class, () -> induction.learnColor("impossible", 4,
                List.of(""), List.of()),
                "empty material generates no atoms: the evidence gap must surface");
        }
    }
}
