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

import java.util.ArrayList;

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

            // Bounded timeout: pigeonhole PHP(8,7) — UNSAT, and provably hard for resolution —
            // under a 1ms budget expires as UNKNOWN, fast and distinctly from SAT/UNSAT. (An
            // arithmetic subset-sum was tried first: Z3's simplex solves it instantly at any
            // width, so it can never exercise a timeout.) The trivial UNSAT above shows a real
            // contradiction is still reported; here the budget simply runs out unresolved.
            int pigeons = 8, holes = 7;
            @SuppressWarnings("unchecked")
            Expr<com.microsoft.z3.BoolSort>[][] sits = new Expr[pigeons][holes];
            for (int p = 0; p < pigeons; p++)
                for (int h = 0; h < holes; h++) sits[p][h] = ctx.mkBoolConst("p" + p + "h" + h);
            var php = new ArrayList<BoolExpr>();
            for (int p = 0; p < pigeons; p++) {
                BoolExpr[] anywhere = new BoolExpr[holes];
                for (int h = 0; h < holes; h++) anywhere[h] = (BoolExpr) sits[p][h];
                php.add(ctx.mkOr(anywhere));
            }
            for (int h = 0; h < holes; h++)
                for (int a = 0; a < pigeons; a++)
                    for (int b = a + 1; b < pigeons; b++)
                        php.add(ctx.mkNot(ctx.mkAnd((BoolExpr) sits[a][h], (BoolExpr) sits[b][h])));

            Params params = ctx.mkParams();
            params.add("timeout", 1);
            Solver bounded = ctx.mkSolver();
            bounded.setParameters(params);
            bounded.add(php.toArray(new BoolExpr[0]));
            long start = System.nanoTime();
            assertEquals(Status.UNKNOWN, bounded.check(), "expired budget must be UNKNOWN, not a guess");
            assertTrue((System.nanoTime() - start) / 1_000_000 < 5_000, "timeout honored promptly");

            // A pigeonhole instance is UNSAT no matter how long the solver thinks — but proving
            // it takes far beyond the 1ms budget above; assert a tightened variant instead:
            // removing one pigeon makes it trivially satisfiable without any timeout.
            Solver relaxed = ctx.mkSolver();
            var relaxedClauses = new ArrayList<BoolExpr>(php.subList(0, pigeons - 1));
            for (int h = 0; h < holes; h++)
                for (int a = 0; a < pigeons - 1; a++)
                    for (int b = a + 1; b < pigeons - 1; b++)
                        relaxedClauses.add(ctx.mkNot(ctx.mkAnd((BoolExpr) sits[a][h], (BoolExpr) sits[b][h])));
            relaxed.add(relaxedClauses.toArray(new BoolExpr[0]));
            assertEquals(Status.SATISFIABLE, relaxed.check(),
                "PHP(7,7) is satisfiable without any budget");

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
