package dumbmachine.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RulesEngineTest {
    private static final String BASE = """
            (deftemplate token (slot index) (slot surface) (slot length))
            (deftemplate substitute (slot position) (slot replacement))
            (defrule propose (token (index ?i)) =>
                (assert (substitute (position ?i) (replacement red)))
                (assert (substitute (position ?i) (replacement blue))))
            """;

    @Test
    void vetoIsLocalAndIndependentOfRuleOrder() throws Exception {
        var engine = new RulesEngine();
        var tokens = new String[]{"hello"};

        assertEquals(2, engine.generate(BASE, tokens).size());

        String constrained = BASE + """
                (deftemplate forbidden (slot position) (slot replacement))
                (defrule veto (token (index ?i)) =>
                    (assert (forbidden (position ?i) (replacement red))))
                """;
        var remaining = engine.generate(constrained, tokens);
        assertEquals(1, remaining.size());
        assertEquals("blue", remaining.getFirst().replacement());

        assertEquals(2, engine.generate(BASE, tokens).size());
    }
}
