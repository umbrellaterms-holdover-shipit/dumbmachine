package dumbmachine.corpus;

import ai.djl.huggingface.tokenizers.Encoding;
import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * The pinned GPT-2 byte-level BPE tokenizer asset executed through the DJL binding.
 *
 * <p>This is the ONLY lexical tokenizer in V4: it replaces the retired handwritten V3 pattern
 * tokenizer for corpus tokenization, CLIPS token facts and rendering. The asset is downloaded and
 * SHA-256 verified by {@code tools/setup-tokenizer.ps1}; {@link #load} re-verifies the hash on
 * every load, so a corrupted or silently replaced vocabulary can never enter the corpus. No model
 * inference happens here: encoding and decoding are pure string operations of the pinned asset.
 *
 * <p>Identity and revision are explicit ({@link #identity()}): persisted token sequences record
 * this identity so they are never silently mixed with a different tokenizer revision. Byte-level
 * BPE is lossless on valid UTF-8 input; {@code decode(encode(text).ids)} reproduces the exact
 * input, verified in tests with punctuation, whitespace, mixed scripts and supplementary
 * characters. Offset spans are <b>Unicode codepoint indices</b> into the exact input text (DJL
 * {@code CharSpan} units, empirically verified in the toolchain tests, not assumed): several
 * byte-level tokens of one multi-byte character share that character's span, and token surfaces of
 * such characters are byte glyphs, not substrings.
 */
public final class HfTokenizer implements AutoCloseable {
    /** One token: dense vocabulary id (NOT a learned color id), surface piece and span. */
    public record Token(long id, String surface, int start, int end) {}

    public static final String REVISION = "openai-community/gpt2@607a30d783dfa663caf39e06633721c8d4cfcd7e";
    public static final String SHA256 = "8414cab924d8b9b33013f0d221c5862f365ee9be39c5c2bfae8a5a9e970478a6";
    public static final Path DEFAULT_ASSET = Path.of("data", "v4", "assets", "tokenizer.json");

    private static volatile HfTokenizer shared;

    private final HuggingFaceTokenizer tokenizer;
    private final String identity;

    private HfTokenizer(HuggingFaceTokenizer tokenizer, String identity) {
        this.tokenizer = tokenizer;
        this.identity = identity;
    }

    /** Asset location; override with {@code -Ddumbmachine.tokenizer.asset=<path>} for tests. */
    public static Path assetPath() {
        return Path.of(System.getProperty("dumbmachine.tokenizer.asset", DEFAULT_ASSET.toString()));
    }

    public static HfTokenizer load() throws IOException {
        return load(assetPath());
    }

    /** Loads and hash-verifies the pinned asset. Fails loudly on absence or corruption. */
    public static HfTokenizer load(Path asset) throws IOException {
        if (!Files.isRegularFile(asset)) {
            throw new IOException("Tokenizer asset missing: " + asset.toAbsolutePath() + " (run tools/setup-tokenizer.ps1)");
        }
        String sha = sha256(asset);
        if (!sha.equals(SHA256)) {
            throw new IOException("Tokenizer asset SHA-256 mismatch: " + asset.toAbsolutePath() + " got " + sha);
        }
        // Native binding is bundled in the DJL tokenizers jar (win-x86_64 natives included);
        // no network access and no model weights are involved.
        return new HfTokenizer(HuggingFaceTokenizer.newInstance(asset), REVISION + " sha256:" + sha.substring(0, 16));
    }

    /** Process-wide shared instance; the pinned asset is small and construction is not free. */
    public static HfTokenizer shared() {
        HfTokenizer t = shared;
        if (t != null) return t;
        synchronized (HfTokenizer.class) {
            if (shared == null) {
                try {
                    shared = load();
                } catch (IOException e) {
                    throw new IllegalStateException("Pinned tokenizer asset unavailable", e);
                }
            }
            return shared;
        }
    }

    /** Tokenizer identity: pinned revision plus asset hash prefix; recorded with persisted sequences. */
    public String identity() {
        return identity;
    }

    /** Token surfaces in encoding order (byte-level BPE pieces, e.g. leading-space pieces). */
    public List<String> surfaces(String text) {
        return List.of(tokenizer.encode(text).getTokens());
    }

    /** Tokens with dense ids and offset spans into the exact input text. */
    public List<Token> encode(String text) {
        synchronized (tokenizer) {
            Encoding enc = tokenizer.encode(text);
            long[] ids = enc.getIds();
            String[] surfaces = enc.getTokens();
            ai.djl.huggingface.tokenizers.jni.CharSpan[] spans = enc.getCharTokenSpans();
            var out = new ArrayList<Token>(ids.length);
            for (int i = 0; i < ids.length; i++) {
                int start = spans != null && spans[i] != null ? spans[i].getStart() : -1;
                int end = spans != null && spans[i] != null ? spans[i].getEnd() : -1;
                out.add(new Token(ids[i], surfaces[i], start, end));
            }
            return List.copyOf(out);
        }
    }

    public long[] encodeIds(String text) {
        synchronized (tokenizer) {
            return tokenizer.encode(text).getIds();
        }
    }

    /** Byte-level BPE decode of an id sequence (exact inverse on valid UTF-8 input). */
    public String decode(long[] ids) {
        synchronized (tokenizer) {
            return tokenizer.decode(ids, false);
        }
    }

    @Override
    public void close() {
        tokenizer.close();
    }

    private static String sha256(Path file) throws IOException {
        try {
            var md = MessageDigest.getInstance("SHA-256");
            try (var in = Files.newInputStream(file)) {
                byte[] buffer = new byte[65536];
                int n;
                while ((n = in.read(buffer)) != -1) md.update(buffer, 0, n);
            }
            return HexFormat.of().formatHex(md.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
