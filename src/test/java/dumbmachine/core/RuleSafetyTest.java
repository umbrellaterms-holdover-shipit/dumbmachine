package dumbmachine.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RuleSafetyTest {
    @Test
    void allowsDeclarativeTheoryAndQuotedMaterial() {
        assertTrue(RuleSafety.permits("""
                (deftemplate theory-example (slot theory-value))
                (deffacts knowledge (theory-example (theory-value "(system foo)")))
                (defrule block (token (index ?i) (surface ">"))
                    (test (> ?i 0)) =>
                    (assert (forbidden (position ?i) (replacement "<"))))
                """));
    }

    @Test
    void rejectsExecutableFunctionsEvenInNestedExpressions() {
        for (String source : new String[]{
                "(defrule bad => (system \"dir\"))",
                "(defrule bad => (funcall system \"dir\"))",
                "(defrule bad => (while TRUE do (assert (color))))",
                "(defrule bad => (assert (theory-foo (eval \"x\"))))",
                "(deftemplate token (slot value (default-dynamic (system \"dir\"))))",
                "(deffacts okay (has-color x y)) ;comment\r(defrule bad => (eval \"x\"))"
        }) assertFalse(RuleSafety.permits(source), source);
    }
}
