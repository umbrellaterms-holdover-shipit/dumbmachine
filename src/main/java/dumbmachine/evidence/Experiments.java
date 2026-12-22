package dumbmachine.evidence;

import dumbmachine.corpus.CorpusStore;
import dumbmachine.evidence.EvidenceStore.Direction;
import dumbmachine.evidence.EvidenceStore.Query;
import org.roaringbitmap.RoaringBitmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Deterministic bounded experiment queue mined from the real corpus: identical one-token-hole
 * contexts (same left/right HF tokens adjacent around the hole) with differing middle tokens.
 * BACKWARD enumerates the observed fillers of a hole (generation-shaped); FORWARD substitutes
 * fillers carried from the previous hole into the current context (recognition-shaped) — the
 * informative cross-context partial substitution.
 *
 * <p>Candidate contexts come from RoaringBitmap postings intersections ({@code utterancesOf(left)
 * ∩ utterancesOf(right)}), never cross-products; exact adjacency and surface extraction run only
 * on those bounded candidates through the store's durable offsets. Ordering is by canonical
 * identity so the queue is stable across restarts and identical corpora produce identical queues.
 */
public final class Experiments {
    /** Bounded work: at most this many experiments per build. */
    public static final int DEFAULT_LIMIT = 200;
    /** Distinct fillers carried from one hole to the next (deterministic: first-seen order). */
    static final int CARRY_CAP = 4;

    private final CorpusStore store;
    private final PostingsIndex postings;

    public Experiments(CorpusStore store, PostingsIndex postings) {
        this.store = store;
        this.postings = postings;
    }

    public record Build(List<Query> queue, int contextsExamined,
                        long nextAfterDenseId, boolean wrapped) {}

    /** Mines at most {@code limit} FORWARD experiments plus BACKWARD enumerations, hash-ordered,
     *  from the keyset frontier {@code afterDenseId}: round N examines anchors AFTER where round
     *  N-1 stopped, so an unchanged corpus still yields NEW contexts every round (progressive
     *  coverage), and {@code wrapped=true} reports a completed sweep back to the start. Anchors
     *  are TRAIN rows only — filtered by the durable split label, never by denseId sign. */
    public Build build(String criterion, String oracleVersion, int limit, long afterDenseId) {
        var seen = new java.util.LinkedHashSet<Long>();
        var queue = new ArrayList<Query>();
        var carry = new LinkedHashMap<String, Long>(); // filler -> dense id where observed
        int[] examined = {0};
        final int batch = 400;
        long cursor = afterDenseId;
        boolean wrapped = false;

        // Anchor frontier: keyset-stream bounded samples of TRAIN utterances for hole positions.
        while (queue.size() < limit) {
            List<CorpusStore.UtteranceDetail> rows = store.utteranceDetailsAfter(cursor, batch);
            if (rows.isEmpty()) { wrapped = cursor >= 0; break; } // frontier exhausted: sweep done
            for (CorpusStore.UtteranceDetail anchor : rows) {
                if (queue.size() >= limit) break; // cursor stays at the last mined anchor:
                cursor = anchor.denseId();        // the batch tail is re-examined next round
                if (!CorpusStore.Split.TRAIN.name().equals(anchor.split())) continue;
                examined[0]++;
                if (anchor.tokenIds().length < 3) continue;
                for (int hole = 1; hole < anchor.tokenIds().length - 1 && queue.size() < limit; hole++) {
                    int leftToken = (int) anchor.tokenIds()[hole - 1];
                    int rightToken = (int) anchor.tokenIds()[hole + 1];
                    // Bounded intersection: utterances containing BOTH neighbours — never a
                    // cross-product of left-utterances × right-utterances.
                    RoaringBitmap both = postings.utterancesOfAll(leftToken, rightToken);
                    if (both.isEmpty()) continue;
                    // Exact adjacency + surface extraction on bounded candidates only; remember
                    // where each distinct filler was observed (durable provenance).
                    Map<String, Long> fillers = new LinkedHashMap<>();
                    String leftSurface = null, rightSurface = null;
                    for (long denseId : bounded(both, 24)) {
                        String[] m = middle(denseId, leftToken, rightToken);
                        if (m == null) continue;
                        if (leftSurface == null) {
                            leftSurface = m[0];
                            rightSurface = m[1];
                        }
                        fillers.putIfAbsent(m[2], denseId);
                    }
                    if (leftSurface == null || fillers.size() < 2) continue;
                    long anchorDense = anchor.denseId();
                    // FORWARD (recognition-shaped): fillers observed in the PREVIOUS hole's context
                    // substituted into THIS context — the informative cross-context experiment.
                    for (var carried : carry.entrySet()) {
                        if (queue.size() >= limit) break;
                        Query q = new Query(EvidenceStore.identity(Direction.FORWARD, leftSurface, rightSurface,
                            carried.getKey(), criterion), Direction.FORWARD, leftSurface, rightSurface,
                            carried.getKey(), criterion, oracleVersion, anchorDense, carried.getValue());
                        if (seen.add(q.identity())) queue.add(q);
                    }
                    // BACKWARD (generation-shaped): enumerate the fillers observed in this context.
                    for (var filler : fillers.entrySet()) {
                        if (queue.size() >= limit) break;
                        Query q = new Query(EvidenceStore.identity(Direction.BACKWARD, leftSurface, rightSurface,
                            filler.getKey(), criterion), Direction.BACKWARD, leftSurface, rightSurface,
                            filler.getKey(), criterion, oracleVersion, anchorDense, filler.getValue());
                        if (seen.add(q.identity())) queue.add(q);
                    }
                    // Deterministic carry: first entries become the next hole's substitution sources.
                    if (carry.size() < CARRY_CAP) {
                        for (var filler : fillers.entrySet()) {
                            carry.putIfAbsent(filler.getKey(), filler.getValue());
                            if (carry.size() >= CARRY_CAP) break;
                        }
                    }
                }
            }
            if (rows.size() < batch) { wrapped = cursor >= 0; break; }
        }
        queue.sort(Comparator.comparingLong(Query::identity));
        return new Build(List.copyOf(queue), examined[0], wrapped ? -1 : cursor, wrapped);
    }

    /** First {@code cap} dense ids of a bitmap in insertion (ascending) order — bounded work. */
    public static List<Long> bounded(RoaringBitmap bitmap, int cap) {
        var out = new ArrayList<Long>(cap);
        for (int denseId : bitmap) {
            out.add((long) denseId);
            if (out.size() >= cap) break;
        }
        return out;
    }

    /** ALL middle surfaces at exact (left,right) token adjacency in the utterance — the shared
     *  adjacency truth used by mining and by the local exact oracle. */
    public static List<String> middles(CorpusStore store, long denseId, int leftToken, int rightToken) {
        CorpusStore.UtteranceDetail detail = store.utteranceByDenseId(denseId);
        if (detail == null) return List.of();
        long[] ids = detail.tokenIds();
        var out = new ArrayList<String>(1);
        for (int i = 1; i < ids.length - 1; i++) {
            if (ids[i - 1] == leftToken && ids[i + 1] == rightToken)
                out.add(surface(detail, i));
        }
        return out;
    }

    /** Returns {left, right, middle} surfaces of the hole at an exact (left,right) adjacency in
     *  the utterance, or null when the candidate does not actually contain that adjacency. */
    private String[] middle(long denseId, int leftToken, int rightToken) {
        CorpusStore.UtteranceDetail detail = store.utteranceByDenseId(denseId);
        if (detail == null) return null;
        long[] ids = detail.tokenIds();
        for (int i = 1; i < ids.length - 1; i++) {
            if (ids[i - 1] == leftToken && ids[i + 1] == rightToken) {
                return new String[]{surface(detail, i - 1), surface(detail, i + 1), surface(detail, i)};
            }
        }
        return null;
    }

    private static String surface(CorpusStore.UtteranceDetail detail, int tokenIndex) {
        int[] span = detail.tokenOffsets()[tokenIndex];
        return slice(detail.surface(), span[0], span[1]);
    }

    /** Slices by codepoint offsets (verified DJL units) into the exact surface. */
    private static String slice(String text, int startCp, int endCpExclusive) {
        int start = text.offsetByCodePoints(0, startCp);
        int end = startCp == endCpExclusive ? start : text.offsetByCodePoints(start, endCpExclusive - startCp);
        return text.substring(start, end);
    }
}
