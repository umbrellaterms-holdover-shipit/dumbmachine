package dumbmachine.evidence;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Canonical exact-text substitution primitives. A fragment and a one-hole query are
 * independent endpoints. The experimental direction (which endpoint was held fixed)
 * is acquisition metadata, never the identity of a question.
 *
 * Coordinates are codepoint offsets into the exact decoded source, matching the pinned
 * DJL tokenizer's offsets. Source/byte provenance is retained separately by CorpusStore.
 * No trimming, BPE-glyph concatenation, case folding, or automatic spacing.
 */
public final class Substitution {
    private Substitution() {}

    public record Fragment(String material) {
        public Fragment {
            requireUnicode(material);
            if (material.isEmpty()) throw new IllegalArgumentException("Empty fragment");
        }
        public String key() { return digest("fragment-v1", material); }
    }

    /**
     * Scope distinguishes e.g. full utterance from source range or dialogue frame.
     * Envelope carries any additional exact fixed input actually considered by the oracle
     * (normally empty for an utterance). It is not provenance or a mutable display label.
     */
    public record Frame(String scope, String envelope, String left, String right) {
        public Frame {
            requireUnicode(scope);
            requireUnicode(envelope);
            requireUnicode(left);
            requireUnicode(right);
            if (scope.isBlank()) throw new IllegalArgumentException("Missing frame scope");
        }
        public String key() { return digest("frame-v1", scope, envelope, left, right); }

        /** Exact substitution, no formatting or whitespace inference. */
        public String instantiate(Fragment candidate) {
            return left + candidate.material() + right;
        }
    }

    /** Provenance coordinates remain independent from canonical frame identity. */
    public record Extraction(Frame frame, Fragment original, int startCodepoint, int endCodepoint) {}

    /** A single biological/lexical hypothesis can be tested in many contexts.
     *  A cell has a stable, unambiguous scope; neither selection direction nor source RID
     *  nor attempt number belongs in the identity. A new rubric/model or context is a new cell.
     *  The caller persists the actual observation and physical attempts separately.
     */
    public record Cell(String contextId, String frameKey, String fragmentKey,
                       String criterionVersion, String evaluatorVersion) {
        public Cell {
            requireNonblank(contextId);
            requireNonblank(frameKey);
            requireNonblank(fragmentKey);
            requireNonblank(criterionVersion);
            requireNonblank(evaluatorVersion);
        }
        public static Cell of(String contextId, Frame frame, Fragment fragment,
                              String criterionVersion, String evaluatorVersion) {
            return new Cell(contextId, frame.key(), fragment.key(), criterionVersion, evaluatorVersion);
        }
        public String key() {
            return digest("cell-v1", contextId, frameKey, fragmentKey, criterionVersion, evaluatorVersion);
        }
    }

    /** Build a frame using EXACT source offsets, including all material outside the hole.
     *  Multiple overlapping HF byte-level token offsets may map to the same character;
     *  the caller deduplicates span coordinates before materializing a frame.
     */
    public static Extraction extract(String scope, String envelope, String source,
                                     int startCodepoint, int endCodepoint) {
        requireUnicode(source);
        int count = source.codePointCount(0, source.length());
        if (startCodepoint < 0 || endCodepoint <= startCodepoint || endCodepoint > count)
            throw new IllegalArgumentException("Invalid source span");
        int start = source.offsetByCodePoints(0, startCodepoint);
        int end = source.offsetByCodePoints(start, endCodepoint - startCodepoint);
        return new Extraction(new Frame(scope, envelope, source.substring(0, start),
            source.substring(end)), new Fragment(source.substring(start, end)),
            startCodepoint, endCodepoint);
    }

    // Length-prefixed UTF-8 fields are unambiguous even if input contains NUL or delimiters.
    // Preserve all 256 bits. Dense integer IDs for bitmaps are allocated separately by the store.
    private static String digest(String tag, String... fields) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            update(md, tag);
            for (String field : fields) update(md, field);
            return HexFormat.of().formatHex(md.digest());
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static void update(MessageDigest md, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        md.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
        md.update(bytes);
    }

    private static void requireNonblank(String value) {
        requireUnicode(value);
        if (value.isBlank()) throw new IllegalArgumentException("Missing identity component");
    }

    private static void requireUnicode(String value) {
        Objects.requireNonNull(value);
        // UTF-8 encoders substitute malformed UTF-16 by default; don't hash two different
        // malformed inputs as identical text. Original undecodable bytes remain source data.
        if (value.codePoints().anyMatch(cp -> cp >= 0xD800 && cp <= 0xDFFF))
            throw new IllegalArgumentException("Unpaired UTF-16 surrogate");
    }
}
