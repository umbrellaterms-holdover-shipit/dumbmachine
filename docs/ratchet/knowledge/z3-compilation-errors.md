# Z3 (turnkey 4.14.1) Java API — verified compilation facts

Fixes applied while wiring Binder/Induction (all verified by compiling and running the grammar gates; earlier auto-notes proposed fixes that do not match this API — replaced with the verified facts):

1. `Solver` has NO `set(String,int)` — timeouts go through `setParameters(Params)` with `params.add("timeout", ms)`.
2. Model values: `model.eval(var, true)` returns `Expr<?>`; cast to `com.microsoft.z3.IntNum` and call `getInt()` (or `getInt64()`), boxing explicitly for `Map<Integer,Long>`.
3. `Optimize` is NOT `AutoCloseable` and has NO `dispose()` — the owning `Context` reclaims all ASTs; do not try-with-resources it (compile error: "try-with-resources not applicable").
4. `z3.mkInt(0)` returns `ArithExpr<IntSort>`; keep objective sums typed as `ArithExpr<IntSort>` throughout `mkAdd`/`mkITE` chains. `MkMinimize` accepts it.
5. `AssertSoft` groups are SEPARATE lexicographic objectives in Z3 Optimize — a weighted soft group never trades off against `MkMinimize` complexity. To make weights compete, fold violations into ONE minimized sum with `mkITE`.
6. Alternative construction verified in Induction: `mkITE(bool, mkInt(w), mkInt(0))` accumulated via `mkAdd`, single `MkMinimize(objective)`, `opt.getModel().eval(used[a], true).isTrue()` for selection.

See Induction.solve for the working pattern; see Z3ProofTest for the timeout gate (pigeonhole PHP(8,7) — arithmetic subset-sum is solved instantly by simplex at any width and cannot exercise a timeout).
