package dumbmachine.loop;

import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.HfTokenizer;
import dumbmachine.evidence.EvidenceStore;
import dumbmachine.grammar.GrammarStore;
import dumbmachine.grammar.Machine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * The chat/generation surface over the SHARED machine (milestone 4) — no second generator and no
 * hand-coded conversation grammar. A turn runs real tokenizer segmentation, recognition through
 * native CLIPS (which colors does the input actually hold?), then generation from the learned
 * COMPOSE productions that consume those colors, with the candidate pool drawn from the durable
 * evidence that trained the rules. Paragraphs are consecutive bounded generations. Every reply
 * carries provenance (production id, name, durable lineage); a turn with no derivation FAILS
 * explicitly with what was attempted — text is never invented. Initial output need not be
 * semantically good; it must be conditioned on the actual input and use learned rules, which is
 * exactly what falls out of the shared solve loop.
 */
public final class Chat {
    /** Durable lineage of one rule that contributed to a reply. */
    public record Provenance(long productionId, String name, String source, String derivation,
                             double heldOutScore, long rejectedAlternatives) {}

    public record Turn(String input, String reply, Machine.Status status, String note,
                       List<Provenance> provenance, List<String> recognizedMaterials, long ms) {
        public boolean derived() { return status == Machine.Status.DERIVED; }
    }

    /** Paragraphs are at most this many consecutive generations (bounded, surfaced in the note). */
    private static final int MAX_PARAGRAPH = 4;
    private static final int RECOGNIZE_CAP = 100;
    private static final long FIRST_HANDLE = 1;

    private final Machine machine;
    private final GrammarStore grammar;
    private final EvidenceStore evidence;
    private final HfTokenizer tokenizer;

    public Chat(Machine machine, GrammarStore grammar, EvidenceStore evidence, HfTokenizer tokenizer) {
        this.machine = machine;
        this.grammar = grammar;
        this.evidence = evidence;
        this.tokenizer = tokenizer;
    }

    /** One chat turn over the shared machine. */
    public Turn turn(String input) {
        long t0 = System.nanoTime();
        if (input == null || input.strip().isEmpty())
            return new Turn("", "", Machine.Status.UNSAT, "empty input", List.of(), List.of(), 0);

        // 1. Real segmentation: the pinned HF tokenizer is the only lexical tokenizer in V4.
        List<String> surfaces = new ArrayList<>();
        for (HfTokenizer.Token token : tokenizer.encode(input))
            if (!token.surface().strip().isEmpty()) surfaces.add(token.surface().strip());

        // 2. Recognition through native CLIPS: what colors does this input hold?
        var facts = new ArrayList<Machine.CandidateFact>();
        long handle = FIRST_HANDLE;
        for (String surface : surfaces) facts.add(new Machine.CandidateFact(handle++, 0, surface));
        Machine.Result recognized;
        try {
            recognized = machine.recognize(facts, RECOGNIZE_CAP);
        } catch (Exception failure) {
            return new Turn(input, "", Machine.Status.REFUSED,
                "recognition failed: " + failure.getMessage(), List.of(), surfaces, ms(t0));
        }
        if (recognized.status() != Machine.Status.DERIVED)
            return new Turn(input, "", recognized.status(),
                "no learned rule recognizes this input (" + recognized.note() + ")",
                List.of(), surfaces, ms(t0));

        // 3. Generation from learned COMPOSE productions consuming a recognized color, over a
        //    candidate pool of the evidence-validated materials (stripped, exact inputs first).
        var pool = new ArrayList<Machine.CandidateFact>();
        var seen = new LinkedHashMap<Long, List<String>>();
        for (Machine.Derivation derivation : recognized.derivations())
            seen.computeIfAbsent(derivation.color(), c -> new ArrayList<>())
                .add(derivation.rendered());
        for (EvidenceStore.EvidenceRow row : evidence.rows(2_000, 0))
            if ("VALID".equals(row.result()))
                for (var color : seen.keySet())
                    if (holdsColor(color, row.candidate().strip()))
                        addUnique(pool, new Machine.CandidateFact(handle++, color, row.candidate().strip()));
        for (var color : seen.keySet())
            for (String material : seen.get(color))
                addUnique(pool, new Machine.CandidateFact(handle++, color, material));

        long goal = pairGoalFor(seen.keySet());
        if (goal <= 0)
            return new Turn(input, "", Machine.Status.UNSAT,
                "no learned composition consumes any recognized color " + seen.keySet(),
                provenance(recognized), surfaces, ms(t0));

        // 4. Paragraph: consecutive bounded generations over the shared machine.
        var texts = new ArrayList<String>();
        var provenance = new ArrayList<Provenance>(provenance(recognized));
        var notes = new ArrayList<String>();
        Machine.Status last = Machine.Status.UNSAT;
        for (int sentence = 0; sentence < MAX_PARAGRAPH; sentence++) {
            Machine.Result generated = machine.generate(goal, java.util.Map.of(), pool);
            last = generated.status();
            notes.add(generated.note());
            if (generated.status() != Machine.Status.DERIVED) break;
            for (Machine.Derivation derivation : generated.derivations()) {
                if (!texts.contains(derivation.rendered())) texts.add(derivation.rendered());
                GrammarStore.ProductionRow row = grammar.production(derivation.production());
                if (row != null) addProvenance(provenance, row);
                // feed the paragraph: this derivation becomes a candidate for the next sentence
                addUnique(pool, new Machine.CandidateFact(handle++, goal, derivation.rendered()));
            }
        }
        if (texts.isEmpty())
            return new Turn(input, "", last, "no derivation: " + String.join("; ", notes),
                provenance, surfaces, ms(t0));
        return new Turn(input, String.join(" ", texts), Machine.Status.DERIVED,
            String.join("; ", notes), provenance, surfaces, ms(t0));
    }

    /** The output color of an ACCEPTED COMPOSE production consuming any recognized color. */
    private long pairGoalFor(java.util.Set<Long> recognizedColors) {
        for (GrammarStore.ProductionRow row : grammar.productions())
            if (row.status() == GrammarStore.Status.ACCEPTED
                && row.rule().kind() == CompositionRule.Kind.COMPOSE
                && row.rule().slotColors().stream().anyMatch(recognizedColors::contains))
                return row.output();
        return -1;
    }

    /** Does the learned CLASSIFY rule of this color hold for the material? (host-side check to
     *  build the pool; recognition itself still ran natively.) */
    private boolean holdsColor(long color, String material) {
        for (GrammarStore.ProductionRow row : grammar.productionsProducing(color))
            if (row.rule().kind() == CompositionRule.Kind.CLASSIFY
                && dumbmachine.grammar.Induction.holds(row.rule().predicate(), material))
                return true;
        return false;
    }

    private List<Provenance> provenance(Machine.Result recognized) {
        var out = new ArrayList<Provenance>();
        for (Machine.Derivation derivation : recognized.derivations()) {
            GrammarStore.ProductionRow row = grammar.production(derivation.production());
            if (row != null) addProvenance(out, row);
        }
        return out;
    }

    private static void addProvenance(List<Provenance> out, GrammarStore.ProductionRow row) {
        Provenance p = new Provenance(row.prodId(), row.name(), row.lineage().source(),
            row.lineage().derivation(), row.lineage().heldOutScore(),
            row.lineage().rejectedAlternatives());
        if (!out.contains(p)) out.add(p);
    }

    private static void addUnique(List<Machine.CandidateFact> pool, Machine.CandidateFact fact) {
        for (Machine.CandidateFact existing : pool)
            if (existing.material().equals(fact.material()) && existing.color() == fact.color()) return;
        pool.add(fact);
    }

    private static long ms(long t0) { return (System.nanoTime() - t0) / 1_000_000; }
}
