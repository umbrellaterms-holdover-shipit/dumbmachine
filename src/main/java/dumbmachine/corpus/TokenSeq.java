package dumbmachine.corpus;

import java.util.ArrayList;
import java.util.List;

/**
 * Compact binary encoding of one utterance's HF token sequence: token ids as unsigned 16-bit
 * little-endian words and per-token codepoint offset spans as unsigned 16-bit pairs. Both encodings
 * are bounded by verified facts: the pinned GPT-2 vocabulary has 50,257 entries (fits uint16) and
 * utterance surfaces are capped at 4096 characters (offsets fit uint16). The tokenizer identity is
 * recorded separately on the utterance row, never mixed into the sequence bytes.
 *
 * <p>This is the durable corpus artifact for tokenization: reopening a store never re-tokenizes
 * unchanged content, it reads these sequences. Ids here are vocabulary ids, NOT learned color ids.
 */
public final class TokenSeq {
    /** Maximum encoded id (exclusive bound); the pinned GPT-2 vocabulary stays far below this. */
    public static final int MAX_ID = 0xFFFF;
    /** Maximum encodable codepoint offset; utterance surfaces are capped below this. */
    public static final int MAX_OFFSET = 0xFFFF;

    public record Sequence(byte[] ids, byte[] offsets, int count) {}

    private TokenSeq() {}

    /** Encodes ids and [start,end) codepoint offsets of one token list. */
    public static Sequence encode(List<HfTokenizer.Token> tokens) {
        if (tokens.size() > MAX_OFFSET) throw new IllegalArgumentException("Too many tokens: " + tokens.size());
        byte[] ids = new byte[tokens.size() * 2];
        byte[] offsets = new byte[tokens.size() * 4];
        for (int i = 0; i < tokens.size(); i++) {
            HfTokenizer.Token token = tokens.get(i);
            if (token.id() < 0 || token.id() > MAX_ID) throw new IllegalArgumentException("Token id out of uint16 range: " + token.id());
            putUint16(ids, i * 2, (int) token.id());
            if (token.start() < 0 || token.start() > MAX_OFFSET || token.end() < token.start() || token.end() > MAX_OFFSET)
                throw new IllegalArgumentException("Token offset out of uint16 range: " + token.start() + ".." + token.end());
            putUint16(offsets, i * 4, token.start());
            putUint16(offsets, i * 4 + 2, token.end());
        }
        return new Sequence(ids, offsets, tokens.size());
    }

    /** Decodes the token ids in order. */
    public static long[] decodeIds(byte[] ids, int count) {
        if (ids == null || ids.length != count * 2) throw new IllegalArgumentException("Corrupt token id sequence");
        long[] out = new long[count];
        for (int i = 0; i < count; i++) out[i] = getUint16(ids, i * 2);
        return out;
    }

    /** Decodes the [start,end) codepoint offset spans in token order. */
    public static int[][] decodeOffsets(byte[] offsets, int count) {
        if (offsets == null || offsets.length != count * 4) throw new IllegalArgumentException("Corrupt token offset sequence");
        int[][] out = new int[count][];
        for (int i = 0; i < count; i++) out[i] = new int[]{getUint16(offsets, i * 4), getUint16(offsets, i * 4 + 2)};
        return out;
    }

    /** Rehydrates full tokens from an utterance row's stored fields (surfaces re-read from the
     *  tokenizer vocabulary through a fresh encode of the decoded text is NOT used; surfaces come
     *  from {@link HfTokenizer#surfaces} of the exact utterance). */
    public static List<long[]> spans(byte[] offsets, int count) {
        int[][] spans = decodeOffsets(offsets, count);
        var out = new ArrayList<long[]>(count);
        for (int[] s : spans) out.add(new long[]{s[0], s[1]});
        return List.copyOf(out);
    }

    private static void putUint16(byte[] target, int at, int value) {
        target[at] = (byte) (value & 0xFF);
        target[at + 1] = (byte) ((value >>> 8) & 0xFF);
    }

    private static int getUint16(byte[] source, int at) {
        return (source[at] & 0xFF) | ((source[at + 1] & 0xFF) << 8);
    }
}
