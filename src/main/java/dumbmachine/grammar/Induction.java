package dumbmachine.grammar;

import com.microsoft.z3.Context;
import com.microsoft.z3.Expr;
import com.microsoft.z3.Optimize;
import com.microsoft.z3.Status;
import dumbmachine.clips.CompositionRule;
import org.roaringbitmap.RoaringBitmap;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Machine-owned color induction from REAL derived evidence (milestone-2 observations): positives
 * are materials that occurred in the mined contexts, negatives are materials observed NOT to fit.
 * Candidate predicate atoms are generated only from real positive material (observed
 * prefixes/suffixes, length bounds) — never from a fixed taxonomy. RoaringBitmap membership sets
 * measure each atom's coverage so hopeless candidates die before the solver. Z3 Optimize then
 * selects the hypothesis: covering EVERY positive is hard, covering a negative is a weighted soft
 * violation, total atom complexity is minimized. A satisfying assignment is a hypothesis, not a
 * semantic judgment — adoption still requires held-out measurement and forward validation.
 *
 * <p>Competing hypotheses come from a different weighting regime (purity-first vs complexity-first);
 * where they disagree, a real corpus material exercising the disagreement is recorded as a rejected
 * alternative. The winner is a canonical CLASSIFY {@link CompositionRule}, re-validated by parse.
 */
public final class Induction {
    public static final int MAX_ATOMS = 16; // CompositionRule parses at most 16 predicate atoms
    public static final int MAX_MATERIAL = 4096;

    /** One candidate atom with its measured coverage over the example index space. */
    record Candidate(CompositionRule.Predicate atom, int complexity, RoaringBitmap coversPositives,
                     RoaringBitmap coversNegatives, String render) {}

    public record Hypothesis(CompositionRule rule, List<String> selectedAtoms,
                             List<String> rejectedAlternatives, int complexity) {}

    private final Context z3;
    private long ruleId = 1;

    public Induction(Context z3) {
        this.z3 = z3;
    }

    /** Induces a CLASSIFY predicate separating positives from negatives. Two weighting regimes
     *  compete in Z3 (complexity-first, purity-first); the winner is selected on MEASURED grounds
     *  — fewer covered negatives, then lower complexity — never by regime preference. Throws when
     *  the real evidence admits no covering hypothesis (a gap is reported, never papered over). */
    public Hypothesis learnColor(String ruleName, long outputColor, List<String> positives,
                                 List<String> negatives) throws Exception {
        if (positives.size() < 2) throw new IllegalArgumentException("Need ≥2 positives");
        List<Candidate> candidates = candidates(positives, negatives);
        if (candidates.isEmpty()) throw new IllegalStateException("No candidate atom covers any positive");

        Hypothesis complexityFirst = solve(ruleName, outputColor, candidates,
            positives.size(), negatives.size(), 1, 1);
        Hypothesis purityFirst = solve(ruleName, outputColor, candidates,
            positives.size(), negatives.size(), 1, 100);
        if (complexityFirst == null && purityFirst == null)
            throw new IllegalStateException("No hypothesis covers all positives: " + ruleName);
        Hypothesis primary = betterOf(complexityFirst, purityFirst, negatives);
        Hypothesis loser = primary == complexityFirst ? purityFirst : complexityFirst;
        var rejected = new ArrayList<String>();
        if (loser != null && !loser.selectedAtoms().equals(primary.selectedAtoms())) {
            String disagreement = disagreementExample(primary.rule(), loser.rule(), positives, negatives);
            rejected.add(loser.rule().encode()
                + (disagreement == null ? "" : " (disagrees on: " + disagreement + ")"));
        }
        return new Hypothesis(primary.rule(), primary.selectedAtoms(), List.copyOf(rejected),
            primary.complexity());
    }

    /** Model selection on measured criteria: fewer negatives covered wins; ties break to the
     *  cheaper hypothesis. Both are feasible coverings of the positives — this is selection, not
     *  semantic judgment. */
    private Hypothesis betterOf(Hypothesis a, Hypothesis b, List<String> negatives) {
        if (a == null) return b;
        if (b == null) return a;
        long violationsA = negatives.stream().filter(n -> holds(a.rule().predicate(), n)).count();
        long violationsB = negatives.stream().filter(n -> holds(b.rule().predicate(), n)).count();
        if (violationsA != violationsB) return violationsA < violationsB ? a : b;
        return a.complexity() <= b.complexity() ? a : b;
    }

    /** Candidate atoms strictly from real positive material, coverage-measured, pruned. */
    private List<Candidate> candidates(List<String> positives, List<String> negatives) {
        var seen = new LinkedHashSet<String>();
        var out = new ArrayList<Candidate>();
        int index = 0;
        for (String material : positives) {
            if (material.isEmpty() || material.length() > MAX_MATERIAL) continue;
            for (int n = 2; n <= Math.min(8, material.length() - 1); n++) {
                String suffix = material.substring(material.length() - n);
                if (seen.add("suffix:" + suffix))
                    addCandidate(out, new CompositionRule.Suffix(suffix), 2, positives, negatives);
                String prefix = material.substring(0, n);
                if (seen.add("prefix:" + prefix))
                    addCandidate(out, new CompositionRule.Prefix(prefix), 2, positives, negatives);
            }
            if (seen.add("len≤" + material.length()))
                addCandidate(out, new CompositionRule.LenAtMost(material.length()), 1, positives, negatives);
            // LenAtLeast costs one extra: it generalizes infinitely upward with zero evidence,
            // so on a tie the bounded form must win (an open lower bound accepted "zzqqw").
            if (seen.add("len≥" + material.length()))
                addCandidate(out, new CompositionRule.LenAtLeast(material.length()), 2, positives, negatives);
            if (++index >= 64 || out.size() >= MAX_ATOMS) break; // bounded generation over real material
        }
        return out;
    }

    private void addCandidate(List<Candidate> out, CompositionRule.Predicate atom, int complexity,
                              List<String> positives, List<String> negatives) {
        RoaringBitmap pos = new RoaringBitmap(), neg = new RoaringBitmap();
        for (int i = 0; i < positives.size(); i++)
            if (holds(atom, positives.get(i))) pos.add(i);
        if (pos.isEmpty()) return; // covers nothing observed: dead candidate
        for (int i = 0; i < negatives.size(); i++)
            if (holds(atom, negatives.get(i))) neg.add(i);
        out.add(new Candidate(atom, complexity, pos, neg, atomText(atom)));
    }

    private static String atomText(CompositionRule.Predicate atom) {
        // Render exactly as it will appear inside the CLASSIFY rule text.
        return CompositionRule.classifySource("probe", atom, 1)
            .substring("probe :: ".length(), CompositionRule.classifySource("probe", atom, 1).length()
                - " => 1".length());
    }

    /** Z3 Optimize selection: hypothesis is the OR of selected atoms (a single selected atom
     *  becomes the bare predicate). ONE minimized sum — atom complexity plus covered negatives
     *  times {@code negativeWeight} — so the two regimes genuinely trade off; AssertSoft groups
     *  would be separate lexicographic objectives and the weights would never compete. */
    private Hypothesis solve(String ruleName, long outputColor, List<Candidate> candidates,
                             int positiveCount, int negativeCount, int complexityWeight,
                             int negativeWeight) throws Exception {
        Optimize opt = z3.mkOptimize();
        // No explicit dispose: the owning Context reclaims all ASTs; Optimize has no close().
        @SuppressWarnings("unchecked")
        Expr<com.microsoft.z3.BoolSort>[] used = new Expr[candidates.size()];
        com.microsoft.z3.ArithExpr<com.microsoft.z3.IntSort> objective = z3.mkInt(0);
        for (int a = 0; a < candidates.size(); a++) {
            used[a] = z3.mkBoolConst("used_" + a);
            objective = z3.mkAdd(objective, z3.mkITE(used[a],
                z3.mkInt(candidates.get(a).complexity() * complexityWeight), z3.mkInt(0)));
        }
        // Hard: every positive must be covered.
        for (int p = 0; p < positiveCount; p++) {
            var covers = new ArrayList<Expr<com.microsoft.z3.BoolSort>>();
            for (int a = 0; a < candidates.size(); a++)
                if (candidates.get(a).coversPositives().contains(p)) covers.add(used[a]);
            if (covers.isEmpty()) return null; // evidence gap for this positive
            opt.Assert(z3.mkOr(covers.toArray(new Expr[0])));
        }
        // Weighted violations: each negative covered by the selected set adds negativeWeight.
        for (int n = 0; n < negativeCount; n++) {
            var hits = new ArrayList<Expr<com.microsoft.z3.BoolSort>>();
            for (int a = 0; a < candidates.size(); a++)
                if (candidates.get(a).coversNegatives().contains(n)) hits.add(used[a]);
            if (hits.isEmpty()) continue; // no candidate can hit this negative
            objective = z3.mkAdd(objective, z3.mkITE(z3.mkOr(hits.toArray(new Expr[0])),
                z3.mkInt(negativeWeight), z3.mkInt(0)));
        }
        opt.MkMinimize(objective);
        if (opt.Check() != Status.SATISFIABLE) return null;
        var selected = new ArrayList<String>();
        var atoms = new ArrayList<CompositionRule.Predicate>();
        int total = 0;
        com.microsoft.z3.Model model = opt.getModel();
        for (int a = 0; a < candidates.size(); a++)
            if (model.eval(used[a], true).isTrue()) {
                selected.add(candidates.get(a).render());
                atoms.add(candidates.get(a).atom());
                total += candidates.get(a).complexity();
            }
        if (atoms.isEmpty()) return null;
        // Hard coverage means OR-semantics: every positive is covered by at least one atom.
        CompositionRule.Predicate predicate = atoms.size() == 1
            ? atoms.get(0) : new CompositionRule.Or(atoms);
        CompositionRule rule = CompositionRule.parse(ruleId(), ruleName,
            CompositionRule.classifySource(ruleName, predicate, outputColor));
        return new Hypothesis(rule, List.copyOf(selected), List.of(), total);
    }

    private long ruleId() {
        return ruleId++;
    }

    /** A real material where the two hypotheses disagree (negatives preferred). */
    private String disagreementExample(CompositionRule primary, CompositionRule competing,
                                       List<String> positives, List<String> negatives) {
        for (String material : negatives)
            if (holds(primary.predicate(), material) != holds(competing.predicate(), material))
                return material;
        for (String material : positives)
            if (holds(primary.predicate(), material) != holds(competing.predicate(), material))
                return material;
        return null;
    }

    /** Host-side predicate evaluation (the same semantics the CLIPS lowering receives as facts). */
    public static boolean holds(CompositionRule.Predicate p, String material) {
        if (p instanceof CompositionRule.And a) {
            for (var q : a.parts()) if (!holds(q, material)) return false;
            return true;
        }
        if (p instanceof CompositionRule.Or o) {
            for (var q : o.parts()) if (holds(q, material)) return true;
            return false;
        }
        if (p instanceof CompositionRule.Suffix e) return material.endsWith(e.material());
        if (p instanceof CompositionRule.Prefix e) return material.startsWith(e.material());
        if (p instanceof CompositionRule.Substr e) return material.contains(e.material());
        if (p instanceof CompositionRule.Exact e) return material.equals(e.material());
        if (p instanceof CompositionRule.LenAtMost e) return material.length() <= e.n();
        if (p instanceof CompositionRule.LenAtLeast e) return material.length() >= e.n();
        throw new IllegalArgumentException("Unsupported induction atom: " + p.getClass().getSimpleName());
    }
}
