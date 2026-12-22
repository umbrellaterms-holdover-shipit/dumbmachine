package dumbmachine.evidence;

import dumbmachine.corpus.CorpusStore;
import dumbmachine.telemetry.LiveTelemetry;
import org.roaringbitmap.RoaringBitmap;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * TRAIN-domain token postings over the corpus: one compressed RoaringBitmap of utterance dense ids
 * per HF token id, built from the store's durable token sequences (never re-tokenized). Bitmaps are
 * persisted as durable artifact partitions via {@link CorpusStore#putArtifact}; a restart hydrates
 * bytes instead of rebuilding, and hydration is refused unless BOTH the corpus token total and the
 * tokenizer identity recorded with the partitions match the current store, so a changed tokenizer
 * or corpus can never hydrate stale partitions.
 *
 * <p>This is the indexed lookup substrate for evidence work: candidate contexts come from bitmap
 * intersections over sparse sets, never exhaustive cross-products. Postings say WHICH utterances
 * contain a token; exact position/adjacency checks run only on those bounded candidates, reading
 * the stored offsets of those rows.
 */
public final class PostingsIndex {
    public static final String ARTIFACT_PREFIX = "postings/train/v1/";
    /** Monotonic per-store revision stamped into artifact keys; bumped on every rebuild. */
    private long revision;
    private final long[] counters = new long[2]; // artifactHits, rebuilds

    private final CorpusStore store;
    private final java.util.HashMap<Integer, RoaringBitmap> postings = new java.util.HashMap<>();
    private boolean hydrated;

    public PostingsIndex(CorpusStore store) {
        this.store = store;
    }

    public long artifactHits() {
        return counters[0];
    }

    public long rebuilds() {
        return counters[1];
    }

    public long revision() {
        return revision;
    }

    /** Current corpus token total AND tokenizer identity must match the recorded revision, else
     *  rebuild: identical totals with an unchanged tokenizer hydrate, anything else cannot. */
    public void load() throws IOException {
        CorpusStore.CorpusSummary summary = store.summary(); // ONE directory sizing per load
        byte[] known = store.artifact(ARTIFACT_PREFIX + "revision");
        if (known != null && known.length == 24 && summary.tokens() == readLong(known, 0)
            && identityHash(summary) == readLong(known, 16)) {
            revision = readLong(known, 8);
            if (hydrate()) {
                counters[0]++;
                return;
            }
        }
        rebuild(summary);
    }

    /** Rebuilds postings from durable token sequences via ONE deliberate keyset streaming pass
     *  over the denseId index (batch of full records — no per-RID refetch, no OFFSET walks, no
     *  re-tokenization) and publishes partitions atomically. The bitmap domain is TRAIN only:
     *  rows are filtered by their durable SPLIT LABEL, never by denseId sign (dense ids are
     *  universal since the real-scale fixes; DEV/TEST rows carry dense ids too). */
    public void rebuild(CorpusStore.CorpusSummary summary) throws IOException {
        summaryTokens = summary.tokens();
        postings.clear();
        long after = -1;
        final int batch = 500;
        LiveTelemetry.count("postings.rebuild");
        while (true) {
            List<CorpusStore.UtteranceDetail> rows = store.utteranceDetailsAfter(after, batch);
            if (rows.isEmpty()) break;
            for (CorpusStore.UtteranceDetail row : rows) {
                after = row.denseId();
                if (!CorpusStore.Split.TRAIN.name().equals(row.split())) continue;
                for (long tokenId : row.tokenIds())
                    postings.computeIfAbsent((int) tokenId, k -> new RoaringBitmap()).add((int) row.denseId());
            }
            if (rows.size() < batch) break;
        }
        publish();
        counters[1]++;
        hydrated = true;
    }

    /** Partitions of 4096 bitmaps per artifact; absent postings for unseen tokens are empty sets. */
    private void publish() throws IOException {
        List<Integer> tokenIds = new ArrayList<>(postings.keySet());
        tokenIds.sort(Integer::compareTo);
        int partition = 0;
        for (int start = 0; start < tokenIds.size(); start += 4096) {
            List<Integer> shard = tokenIds.subList(start, Math.min(tokenIds.size(), start + 4096));
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (DataOutputStream out = new DataOutputStream(bytes)) {
                out.writeInt(shard.size());
                for (int tokenId : shard) {
                    out.writeInt(tokenId);
                    postings.get(tokenId).serialize(out);
                }
            }
            store.putArtifact(ARTIFACT_PREFIX + "p" + partition++, bytes.toByteArray());
        }
        // Record the partition count and new revision; revision = prior + 1.
        long next = revision + 1;
        store.putArtifact(ARTIFACT_PREFIX + "revision",
            writeLong(summaryTokens, next, identityHash(store.summary())));
        revision = next;
    }

    private long summaryTokens;

    private boolean hydrate() throws IOException {
        try {
            int partition = 0;
            postings.clear();
            while (true) {
                byte[] payload = store.artifact(ARTIFACT_PREFIX + "p" + partition);
                if (payload == null) break;
                try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload))) {
                    int count = in.readInt();
                    for (int i = 0; i < count; i++) {
                        int tokenId = in.readInt();
                        RoaringBitmap bitmap = new RoaringBitmap();
                        bitmap.deserialize(in);
                        postings.put(tokenId, bitmap);
                    }
                }
                partition++;
            }
            hydrated = !postings.isEmpty();
            return hydrated;
        } catch (IOException corrupt) {
            return false; // fall through to rebuild; partial artifacts are never trusted
        }
    }

    /** Utterance dense ids containing the token (empty set for unseen tokens). */
    public RoaringBitmap utterancesOf(int tokenId) {
        ensureLoaded();
        return postings.getOrDefault(tokenId, new RoaringBitmap());
    }

    /** Utterances containing ALL tokens (intersection over postings, no cross-product). */
    public RoaringBitmap utterancesOfAll(int... tokenIds) {
        ensureLoaded();
        RoaringBitmap result = null;
        for (int tokenId : tokenIds) {
            RoaringBitmap next = postings.getOrDefault(tokenId, new RoaringBitmap());
            result = result == null ? next.clone() : RoaringBitmap.and(result, next);
            if (result.isEmpty()) return result;
        }
        return result == null ? new RoaringBitmap() : result;
    }

    private void ensureLoaded() {
        if (!hydrated) throw new IllegalStateException("PostingsIndex not loaded; call load() first");
    }

    /** Deterministic artifact dependency key component for caches derived from these postings. */
    public static String dependencyKey(String tokenizerIdentity, long revision) {
        try {
            var md = MessageDigest.getInstance("SHA-256");
            md.update((tokenizerIdentity + "/" + revision).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(md.digest(), 0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 24-byte revision row: corpus token total, postings revision, tokenizer-identity hash. */
    private static byte[] writeLong(long a, long b, long c) {
        byte[] out = new byte[24];
        for (int i = 0; i < 8; i++) {
            out[i] = (byte) (a >>> (56 - i * 8));
            out[8 + i] = (byte) (b >>> (56 - i * 8));
            out[16 + i] = (byte) (c >>> (56 - i * 8));
        }
        return out;
    }

    /** Stable hash of the recorded tokenizer identity (identity mixing guard). */
    private static long identityHash(CorpusStore.CorpusSummary summary) {
        return summary.tokenizerIdentity() == null ? 0L : summary.tokenizerIdentity().hashCode();
    }

    private static long readLong(byte[] bytes, int at) {
        long value = 0;
        for (int i = 0; i < 8; i++) value = (value << 8) | (bytes[at + i] & 0xFF);
        return value;
    }
}
