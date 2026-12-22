package dumbmachine.grammar;

import com.microsoft.z3.Context;
import dumbmachine.clips.CompositionRule;
import dumbmachine.clips.CompositionRunner;
import dumbmachine.evidence.EvidenceStore;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The shared solve loop over ONE authoritative grammar (recognition, completion and generation run
 * the same stored rules). Recognition derives colors from materials through real native CLIPS
 * forward execution (CLASSIFY predicates lowered to facts) and drops derivations that durable
 * evidence contradicts — refusals are a distinct status, never silent. Generation starts from a
 * partially bound goal: the JGraphT projection names the relevant productions, an AND-OR traversal
 * expands slots in element order (repeated slots stay distinct positions; unbound slots bind from
 * the finite candidate fact base OR from nested verified productions, with visited-color and depth
 * bounds so cyclic grammars terminate), Z3 assigns the unbound slots over those finite domains, and
 * EVERY derivation is verified by a native forward CLIPS run of the exact assigned handles before
 * it is returned — the solver proposes, CLIPS disposes. Nested verified derivations are published
 * as synthetic facts their consumers can bind (compositional verification: each level proved in
 * its own forward run). UNSAT, UNKNOWN (bounded solver timeout — unresolved, not rejected),
 * REFUSED (evidence veto) and BOUNDED (cycle/depth cut) are reported distinctly.
 */
public final class Machine {
    public enum Status { DERIVED, UNSAT, UNKNOWN, REFUSED, BOUNDED }

    public record Derivation(long color, long production, String rendered, List<Long> slotHandles,
                             CompositionRunner.Basis basis) {}

    public record Result(Status status, List<Derivation> derivations, String note) {}

    /** One candidate fact the loop may bind: a handle (material reference) with its color. */
    public record CandidateFact(long handle, long color, String material) {}

    /** Fault-injection seam for the loop's native-validation step (milestone-4 crash gate);
     *  the production value is always {@code machine::recognize}. */
    public interface Recognizer {
        Result recognize(List<CandidateFact> facts, int cap) throws Exception;
    }

    private static final int MAX_DEPTH = 12;
    private static final int CLIPS_CAP = 100;
    private static final Duration CLIPS_TIMEOUT = Duration.ofSeconds(30);
    /** Synthetic handles for published derivations; real handles come from the caller's fact base. */
    private static final long SYNTH_BASE = 10_000_000;

    private final GrammarStore grammar;
    private final EvidenceStore evidence;
    private final Binder binder;

    public Machine(GrammarStore grammar, EvidenceStore evidence, Context z3, long binderTimeoutMs) {
        this(grammar, evidence, new Binder(z3, binderTimeoutMs));
    }

    /** Injection form: the binder is the finite-domain solver; tests substitute a bounded-outcome
     *  binder to prove UNKNOWN propagation without pretending Z3 is slow. */
    public Machine(GrammarStore grammar, EvidenceStore evidence, Binder binder) {
        this.grammar = grammar;
        this.evidence = evidence;
        this.binder = binder;
    }

    // ---------------------------------------------------------------- recognition

    /** Derives colors for the given materials via native CLIPS forward execution over ACCEPTED
     *  grammar rules. Derivations contradicted by a durable INVALID observation are dropped and
     *  reported: surviving derivations yield DERIVED (with the refusal count in the note), all
     *  refused yields REFUSED, nothing derived yields UNSAT. */
    public Result recognize(List<CandidateFact> facts, int cap) throws Exception {
        List<CompositionRule> rules = acceptedRules();
        if (rules.isEmpty()) return new Result(Status.UNSAT, List.of(), "no accepted rules");
        var materials = new LinkedHashMap<Long, String>();
        for (CandidateFact fact : facts) materials.put(fact.handle(), fact.material());
        CompositionRunner.ClassifyRound round = CompositionRunner.classify(
            rules, facts.stream().filter(f -> f.color() > 0)
                .map(f -> new CompositionRunner.Fact(f.handle(), f.color())).toList(),
            materials, cap, CLIPS_TIMEOUT);
        var derivations = new ArrayList<Derivation>();
        int refused = 0;
        for (CompositionRunner.Derived derived : round.derived()) {
            String material = materials.get(derived.handle());
            if (material != null && evidenceContradicts(material)) {
                refused++;
                continue;
            }
            derivations.add(new Derivation(derived.color(), derived.production(),
                material == null ? "" : material, List.of(derived.handle()), derived.basis()));
        }
        if (!derivations.isEmpty())
            return new Result(Status.DERIVED, List.copyOf(derivations),
                "firings=" + round.round().firings() + (refused == 0 ? "" : "; refused=" + refused));
        if (refused > 0)
            return new Result(Status.REFUSED, List.of(),
                refused + " derivation(s) refused: durable evidence contradiction");
        return new Result(Status.UNSAT, List.of(), "no rule fired (firings=" + round.round().firings() + ")");
    }

    /** True when the durable evidence recorded an INVALID observation for this exact material. */
    private boolean evidenceContradicts(String material) {
        for (EvidenceStore.EvidenceRow row : evidence.rows(2_000, 0))
            if ("INVALID".equals(row.result()) && row.candidate().equals(material)) return true;
        return false;
    }

    private List<CompositionRule> acceptedRules() {
        var rules = new ArrayList<CompositionRule>();
        for (GrammarStore.ProductionRow row : grammar.productions())
            if (row.status() == GrammarStore.Status.ACCEPTED) rules.add(row.rule());
        return rules;
    }

    // ---------------------------------------------------------------- generation

    private enum Outcome { SAT, UNSAT, UNKNOWN }

    /** One AND-OR expansion step: outcome plus the synthetic handle of the published derivation
     *  (-1 when nothing was published) so an OR-parent can bind this derivation as a fact. */
    private record Step(Outcome outcome, long publishedHandle) {
        static Step of(Outcome outcome) {
            return new Step(outcome, -1);
        }
    }

    /** Generation from a partially bound goal: produce {@code goalColor}, honoring already-bound
     *  slot positions. Unbound slots bind from the finite candidate fact base or from nested
     *  verified productions. */
    public Result generate(long goalColor, Map<Integer, Long> boundSlots,
                           List<CandidateFact> candidates) {
        // The projection is rebuilt per solve from the CURRENT durable grammar: rules may have
        // been adopted, rejected or added since this Machine was constructed (bounded: rule
        // sets are small and revalidation is the stored-truth contract).
        Projection projection = new Projection(grammar);
        Set<Long> relevant = projection.contributingProductions(goalColor);
        if (relevant.isEmpty())
            return new Result(Status.UNSAT, List.of(), "no accepted production produces color " + goalColor);
        Set<String> vetoed = vetoedMaterials();
        var derivations = new ArrayList<Derivation>();
        var notes = new LinkedHashSet<String>();
        boolean sawUnknown = false, sawRefusal = false, sawBounded = false;
        for (GrammarStore.ProductionRow production : grammar.productionsProducing(goalColor)) {
            if (!relevant.contains(production.prodId())) continue;
            int before = notes.size();
            Step step = expandAndVerify(production, boundSlots, new ArrayList<>(candidates), vetoed,
                notes, 0, new LinkedHashSet<>(), derivations);
            if (step.outcome() == Outcome.UNKNOWN) sawUnknown = true;
            for (String note : notes.stream().skip(before).toList()) {
                if (note.startsWith("refused")) sawRefusal = true;
                if (note.startsWith("bounded")) sawBounded = true;
            }
        }
        if (!derivations.isEmpty())
            return new Result(Status.DERIVED, List.copyOf(derivations),
                "verified by forward CLIPS" + (notes.isEmpty() ? "" : "; " + String.join("; ", notes)));
        if (sawUnknown) return new Result(Status.UNKNOWN, List.of(),
            "solver unknown within bounded timeout — unresolved, not rejected");
        if (sawRefusal) return new Result(Status.REFUSED, List.of(), String.join("; ", notes));
        if (sawBounded) return new Result(Status.BOUNDED, List.of(), String.join("; ", notes));
        return new Result(Status.UNSAT, List.of(), String.join("; ", notes));
    }

    /** Builds finite slot domains (facts, then nested verified productions as OR-branch), binds
     *  unbound slots with Z3, and verifies the exact assignment with native forward CLIPS. */
    private Step expandAndVerify(GrammarStore.ProductionRow production, Map<Integer, Long> boundSlots,
                                 List<CandidateFact> working, Set<String> vetoed, Set<String> notes,
                                 int depth, Set<Long> seenColors, List<Derivation> derivations) {
        if (depth > MAX_DEPTH) {
            notes.add("bounded: depth cap reached at production " + production.prodId());
            return Step.of(Outcome.UNSAT);
        }
        CompositionRule rule = production.rule();
        var domains = new ArrayList<Binder.SlotDomain>();
        for (int s = 0; s < rule.slotColors().size(); s++) {
            Long bound = boundSlots.get(s);
            if (bound != null) continue; // partially bound goal: this slot is fixed
            long slotColor = rule.slotColors().get(s);
            var domain = new ArrayList<Long>();
            int admissibleBeforeVeto = 0;
            for (CandidateFact fact : working)
                if (fact.color() == slotColor) {
                    admissibleBeforeVeto++;
                    if (!vetoed.contains(fact.material())) domain.add(fact.handle());
                }
            if (domain.isEmpty()) {
                if (admissibleBeforeVeto > 0) {
                    notes.add("refused: every candidate for slot " + s + " of " + production.name()
                        + " is vetoed by durable evidence");
                    return Step.of(Outcome.UNSAT);
                }
                Step nested = nestSlot(slotColor, working, vetoed, notes, depth, seenColors, derivations);
                if (nested.outcome() == Outcome.UNKNOWN) return Step.of(Outcome.UNKNOWN);
                if (domain.isEmpty()) {
                    notes.add("unsat: no admissible candidate for slot " + s + " of " + production.name());
                    return Step.of(Outcome.UNSAT);
                }
            }
            domains.add(new Binder.SlotDomain(s, domain.stream().mapToLong(Long::longValue).toArray()));
        }
        Binder.Binding binding = binder.bind(
            domains.toArray(new Binder.SlotDomain[0]), new int[0][], new long[0][]);
        if (binding.outcome() == Binder.Outcome.UNKNOWN) return Step.of(Outcome.UNKNOWN);
        if (binding.outcome() == Binder.Outcome.UNSAT) {
            notes.add("unsat: no finite binding satisfies " + production.name());
            return Step.of(Outcome.UNSAT);
        }
        // Materialize the full assignment: caller-bound slots + solver assignments.
        var handleBySlot = new LinkedHashMap<Integer, Long>();
        var handles = new ArrayList<Long>();
        for (int s = 0; s < rule.slotColors().size(); s++) {
            Long bound = boundSlots.get(s);
            long handle = bound != null ? bound : binding.assignments().get(s);
            handleBySlot.put(s, handle);
            handles.add(handle);
        }
        // Forward CLIPS verification of THIS assignment: canonical COMPOSE rules are positive
        // conjunctive, so firing depends only on the bound handles — verify against exactly the
        // assigned facts (whole-fact-base runs would truncate at the candidate cap and could miss
        // the assigned binding entirely).
        var verifyHandles = new LinkedHashSet<Long>(handles);
        var facts = new ArrayList<CompositionRunner.Fact>();
        for (CandidateFact fact : working)
            if (verifyHandles.contains(fact.handle()))
                facts.add(new CompositionRunner.Fact(fact.handle(), fact.color()));
        CompositionRunner.Round round;
        try {
            round = CompositionRunner.run(List.of(rule), facts, CLIPS_CAP, CLIPS_TIMEOUT);
        } catch (Exception failure) {
            notes.add("forward validation failed: " + failure.getMessage());
            return Step.of(Outcome.UNSAT);
        }
        boolean verified = round.candidates().stream().anyMatch(c ->
            c.color() == production.output() && c.slots().equals(handles));
        if (!verified) {
            notes.add("forward validation rejected the binding of " + production.name());
            return Step.of(Outcome.UNSAT);
        }
        String rendered = render(rule, handleBySlot, working);
        derivations.add(new Derivation(production.output(), production.prodId(), rendered,
            List.copyOf(handles), CompositionRunner.Basis.RULE));
        // Publish as a synthetic fact so later slots and OR-parents can bind this derivation.
        long handle = SYNTH_BASE + working.size();
        working.add(new CandidateFact(handle, production.output(), rendered));
        return new Step(Outcome.SAT, handle);
    }

    /** OR-branch for one empty slot domain: derive the slot color through nested productions
     *  (cycle-guarded by {@code seenColors}; each nested derivation is verified recursively). */
    private Step nestSlot(long slotColor, List<CandidateFact> working, Set<String> vetoed,
                          Set<String> notes, int depth, Set<Long> seenColors,
                          List<Derivation> derivations) {
        if (!seenColors.add(slotColor)) {
            notes.add("bounded: cyclic grammar branch cut at color " + slotColor);
            return Step.of(Outcome.UNSAT); // terminates the cycle; reported as BOUNDED upstream
        }
        for (GrammarStore.ProductionRow nested : grammar.productionsProducing(slotColor)) {
            Step step = expandAndVerify(nested, Map.of(), working, vetoed, notes, depth + 1,
                new LinkedHashSet<>(seenColors), derivations);
            if (step.outcome() == Outcome.UNKNOWN) return step;
            if (step.outcome() != Outcome.SAT) continue;
            return new Step(Outcome.SAT, step.publishedHandle()); // first verified alternative
        }
        return Step.of(Outcome.UNSAT);
    }

    /** Faithful rendering: ordered literals verbatim, slots as their bound exact material,
     *  single-space separated (the v4 surface convention for composed material). */
    private static String render(CompositionRule rule, Map<Integer, Long> handleBySlot,
                                 List<CandidateFact> candidates) {
        var materialOf = new LinkedHashMap<Long, String>();
        for (CandidateFact fact : candidates) materialOf.put(fact.handle(), fact.material());
        StringBuilder text = new StringBuilder();
        int slot = 0;
        for (CompositionRule.Element element : rule.elements()) {
            if (element instanceof CompositionRule.Literal l) {
                text.append(l.material());
            } else {
                Long handle = handleBySlot.get(slot++);
                String material = handle == null ? null : materialOf.get(handle);
                text.append(material == null ? "\u25c7" : material.strip());
            }
            text.append(' ');
        }
        return text.toString().strip();
    }

    /** Materials with a durable INVALID observation — refused as binding candidates. */
    private Set<String> vetoedMaterials() {
        var out = new LinkedHashSet<String>();
        for (EvidenceStore.EvidenceRow row : evidence.rows(2_000, 0))
            if ("INVALID".equals(row.result())) out.add(row.candidate());
        return out;
    }
}
