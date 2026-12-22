package dumbmachine.oracle;

import dumbmachine.corpus.CorpusStore;
import dumbmachine.corpus.HfTokenizer;
import dumbmachine.evidence.EvidenceStore;
import dumbmachine.evidence.Experiments;
import dumbmachine.evidence.PostingsIndex;
import org.roaringbitmap.RoaringBitmap;

import java.util.List;

/**
 * Local exact oracle: judges {@link Criteria#LOCAL} queries by deterministic corpus lookup —
 * tokenize the context and candidate surfaces with the pinned HF tokenizer, intersect TRAIN
 * postings for the context tokens, then check exact adjacency on the bounded candidates through
 * durable offsets. A VALID result means "this exact material is observed in the corpus" and never
 * general grammatical validity. No network, no model inference, no cost.
 *
 * <p>Distinct outcomes: the context itself unobserved is UNKNOWN (absence of the context is not
 * evidence about the candidate); a multi-token surface (not a canonical single hole token) is
 * UNKNOWN rather than force-fit.
 */
public final class LocalExactOracle implements Oracle {
    public static final String VERSION = "local-exact-v1";
    private static final int ADJACENCY_CAP = 24;

    private final CorpusStore store;
    private final PostingsIndex postings;
    private final HfTokenizer tokenizer;

    public LocalExactOracle(CorpusStore store, PostingsIndex postings, HfTokenizer tokenizer) {
        this.store = store;
        this.postings = postings;
        this.tokenizer = tokenizer;
    }

    @Override
    public String version() {
        return VERSION;
    }

    @Override
    public boolean supports(String criterion) {
        return Criteria.LOCAL.equals(criterion);
    }

    @Override
    public EvidenceStore.Observation judge(EvidenceStore.Query query) {
        if (!supports(query.criterion()))
            throw new IllegalArgumentException("Oracle protocol mismatch: " + query.criterion());
        long start = System.nanoTime();
        int left = singleToken(query.left()), right = singleToken(query.right());
        int candidate = singleToken(query.candidate());
        if (left < 0 || right < 0 || candidate < 0)
            return unknown(query, start, "non-single-token surface");
        RoaringBitmap both = postings.utterancesOfAll(left, right);
        if (both.isEmpty())
            return unknown(query, start, "context-unobserved");
        for (long denseId : Experiments.bounded(both, ADJACENCY_CAP)) {
            for (String middle : Experiments.middles(store, denseId, left, right)) {
                if (middle.equals(query.candidate()))
                    return new EvidenceStore.Observation(query.identity(),
                        EvidenceStore.Judgment.VALID, VERSION, "corpus-occurrence:dense=" + denseId,
                        "", null, null, null, (System.nanoTime() - start) / 1_000_000);
            }
        }
        return new EvidenceStore.Observation(query.identity(), EvidenceStore.Judgment.INVALID,
            VERSION, "context-observed-without-candidate", "", null, null, null,
            (System.nanoTime() - start) / 1_000_000);
    }

    /** HF token id when the surface encodes to exactly one token, else -1. */
    private int singleToken(String surface) {
        List<HfTokenizer.Token> tokens = tokenizer.encode(surface);
        return tokens.size() == 1 ? (int) tokens.get(0).id() : -1;
    }

    private EvidenceStore.Observation unknown(EvidenceStore.Query query, long start, String reason) {
        return new EvidenceStore.Observation(query.identity(), EvidenceStore.Judgment.UNKNOWN,
            VERSION, reason, "", null, null, null, (System.nanoTime() - start) / 1_000_000);
    }
}
