package dumbmachine.toolchain;

import com.microsoft.z3.ArithExpr;
import com.microsoft.z3.BoolExpr;
import com.microsoft.z3.Context;
import com.microsoft.z3.Expr;
import com.microsoft.z3.IntSort;
import com.microsoft.z3.IntExpr;
import com.microsoft.z3.Model;
import com.microsoft.z3.Params;
import com.microsoft.z3.Solver;
import com.microsoft.z3.Status;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Milestone 0 toolchain proof: the bundled Z3 native solves constrained assignments, reports
 *  UNSAT distinctly, honors a bounded timeout as UNKNOWN, and supports push/pop scopes. */
class Z3ProofTest {
    @Test
    void satisfiableAssignmentUnsatTimeoutAndScopes() {
        try (Context ctx = new Context()) {
            // SAT: bounded-domain assignment with a readable model.
            Solver solver = ctx.mkSolver();
            IntExpr x = ctx.mkIntConst("x");
            IntExpr y = ctx.mkIntConst("y");
            solver.add(ctx.mkEq(ctx.mkAdd(x, y), ctx.mkInt(10)));
            solver.add(ctx.mkGt(x, ctx.mkInt(3)));
            solver.add(ctx.mkLt(x, ctx.mkInt(7)));
            solver.add(ctx.mkGt(y, ctx.mkInt(3)));
            assertEquals(Status.SATISFIABLE, solver.check());
            Model model = solver.getModel();
            long xv = Long.parseLong(model.evaluate(x, true).toString());
            long yv = Long.parseLong(model.evaluate(y, true).toString());
            assertEquals(10, xv + yv);
            assertTrue(xv > 3 && xv < 7 && yv > 3, "model satisfies every constraint");

            // UNSAT is a distinct outcome, never silently SAT or UNKNOWN.
            Solver impossible = ctx.mkSolver();
            IntExpr z = ctx.mkIntConst("z");
            impossible.add(ctx.mkLt(z, ctx.mkInt(3)));
            impossible.add(ctx.mkGt(z, ctx.mkInt(5)));
            assertEquals(Status.UNSATISFIABLE, impossible.check());

            // Bounded timeout: a hard subset-sum under a 1ms budget returns UNKNOWN fast,
            // distinctly from SAT/UNSAT; the same instance without a timeout is satisfiable.
            long[] values = new long[48];
            long total = 0;
            for (int i = 0; i < values.length; i++) {
                values[i] = 1000000007L * (i + 7) % 999999937L;
                total += values[i];
            }
            Expr<IntSort> sum = null;
            BoolExpr[] picks = new BoolExpr[values.length];
            for (int i = 0; i < values.length; i++) {
                picks[i] = ctx.mkBoolConst("p" + i);
                Expr<IntSort> contribution = ctx.mkITE(picks[i], ctx.mkInt(values[i]), ctx.mkInt(0));
                sum = sum == null ? contribution : ctx.mkAdd(sum, contribution);
            }
            BoolExpr target = ctx.mkEq(sum, ctx.mkInt(total / 2));

            Params params = ctx.mkParams();
            params.add("timeout", 1);
            Solver bounded = ctx.mkSolver();
            bounded.setParameters(params);
            bounded.add(target);
            long start = System.nanoTime();
            assertEquals(Status.UNKNOWN, bounded.check(), "expired budget must be UNKNOWN, not a guess");
            assertTrue((System.nanoTime() - start) / 1_000_000 < 5_000, "timeout honored promptly");

            Solver patient = ctx.mkSolver();
            patient.add(target);
            assertEquals(Status.SATISFIABLE, patient.check(), "same instance is solvable without the budget");

            // Push/pop scopes for bounded context reuse.
            Solver scoped = ctx.mkSolver();
            scoped.add(ctx.mkGt(x, ctx.mkInt(0)));
            scoped.push();
            scoped.add(ctx.mkLt(x, ctx.mkInt(0)));
            assertEquals(Status.UNSATISFIABLE, scoped.check());
            scoped.pop();
            assertEquals(0, scoped.getNumScopes());
            assertEquals(Status.SATISFIABLE, scoped.check(), "popped assumptions no longer constrain");
        }
    }
}
