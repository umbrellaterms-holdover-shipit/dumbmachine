package dumbmachine.grammar;

import com.microsoft.z3.Context;
import com.microsoft.z3.IntExpr;
import com.microsoft.z3.Model;
import com.microsoft.z3.Solver;
import com.microsoft.z3.Status;

import java.util.HashMap;
import java.util.Map;

/**
 * Finite-domain slot binding with Z3. A partial derivation binds some slots and leaves others
 * unknown; the solver assigns each unbound slot one value from its finite candidate domain subject
 * to membership, optional distinctness and optional forbidden-value exclusions. SAT, UNSAT and
 * UNKNOWN are reported distinctly — an UNKNOWN (bounded timeout) is never falsely rejected as
 * unsatisfiable and never guessed.
 */
public class Binder {
    public enum Outcome { SAT, UNSAT, UNKNOWN }

    /** One slot: 0-based position within the production, finite candidate value domain. */
    public record SlotDomain(int position, long[] candidates) {}

    public record Binding(Outcome outcome, Map<Integer, Long> assignments) {}

    private final Context context;
    private final long timeoutMs;

    public Binder(Context context, long timeoutMs) {
        this.context = context;
        this.timeoutMs = timeoutMs;
    }

    /** Solves the assignment; forbidden pairs (a,b) exclude equal assignments of two slots. */
    public Binding bind(SlotDomain[] slots, int[][] distinctPairs, long[][] forbidden) {
        Solver solver = context.mkSolver();
        com.microsoft.z3.Params params = context.mkParams();
        params.add("timeout", (int) timeoutMs);
        solver.setParameters(params);
        Map<Integer, IntExpr> vars = new HashMap<>();
        for (SlotDomain slot : slots) {
            IntExpr var = context.mkIntConst("slot_" + slot.position());
            vars.put(slot.position(), var);
            var disjunction = new com.microsoft.z3.BoolExpr[slot.candidates().length];
            for (int i = 0; i < slot.candidates().length; i++)
                disjunction[i] = context.mkEq(var, context.mkInt(slot.candidates()[i]));
            solver.add(disjunction.length == 0 ? context.mkFalse() : context.mkOr(disjunction));
        }
        for (int[] pair : distinctPairs) {
            IntExpr a = vars.get(pair[0]), b = vars.get(pair[1]);
            if (a != null && b != null) solver.add(context.mkNot(context.mkEq(a, b)));
        }
        for (long[] f : forbidden) {
            IntExpr var = vars.get((int) f[0]);
            if (var != null) solver.add(context.mkNot(context.mkEq(var, context.mkInt(f[1]))));
        }
        Status status = solver.check();
        if (status == Status.SATISFIABLE) {
            Model model = solver.getModel();
            Map<Integer, Long> assignments = new HashMap<>();
            for (SlotDomain slot : slots) {
                var value = (com.microsoft.z3.IntNum) model.eval(vars.get(slot.position()), true);
                assignments.put(slot.position(), (long) value.getInt());
            }
            return new Binding(Outcome.SAT, Map.copyOf(assignments));
        }
        return new Binding(status == Status.UNSATISFIABLE ? Outcome.UNSAT : Outcome.UNKNOWN, Map.of());
    }
}
