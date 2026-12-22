package dumbmachine.corpus;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

/** Lossless source material primitives (ported from the retained V3 reference, SQL removed):
 *  exact file bytes, detected encoding, and exact byte-offset spans. Offsets are byte offsets into
 *  the stored bytes; slicing a span and decoding it with the file's charset reconstructs the exact
 *  material. Segmentation is reversible: the ordered line spans of a file cover [0,size)
 *  contiguously and rejoin to the exact bytes. Unknown/unsupported encodings keep the exact bytes
 *  and register a single whole-file span instead of pretending to segment. */
public final class SourceSnapshot {
    public record Decoded(String label, Charset charset, boolean bom, String text, boolean strict) {}

    private SourceSnapshot() {}

    // ---- encoding detection (exact bytes are always preserved regardless of label) ----
    public static Decoded decode(byte[] bytes) {
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF && (bytes[1] & 0xFF) == 0xBB && (bytes[2] & 0xFF) == 0xBF)
            return decodeStrictOr(bytes, 3, StandardCharsets.UTF_8, "UTF-8-BOM", true);
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFE && (bytes[1] & 0xFF) == 0xFF)
            return decodeStrictOr(bytes, 2, StandardCharsets.UTF_16BE, "UTF-16BE", true);
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xFE)
            return decodeStrictOr(bytes, 2, StandardCharsets.UTF_16LE, "UTF-16LE", true);
        return decodeStrictOr(bytes, 0, StandardCharsets.UTF_8, "UTF-8", false);
    }

    private static Decoded decodeStrictOr(byte[] bytes, int offset, Charset charset, String label, boolean bom) {
        byte[] body = Arrays.copyOfRange(bytes, offset, bytes.length);
        String text = new String(body, charset); // silently replaces malformed sequences
        boolean strict = Arrays.equals(text.getBytes(charset), body);
        return new Decoded(strict ? label : "UNSUPPORTED", charset, bom, text, strict);
    }

    public static String sha256(byte[] bytes) {
        try {
            var md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Streaming SHA-256 of a file (bounded memory, V3 archive-parity hashing). */
    public static String sha256(Path file) throws IOException {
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

    public static String sha256(String text) {
        return sha256(text.getBytes(StandardCharsets.UTF_8));
    }

    /** Byte ranges of consecutive lines (each line includes its terminator run). Charset must
     *  round-trip. Unsupported encodings must be registered as a single whole-file span instead. */
    public static List<long[]> lineRanges(String text, Charset charset) {
        var out = new ArrayList<long[]>();
        long lineStart = 0, pos = 0;
        int n = text.length(), i = 0;
        while (i < n) {
            int cp = text.codePointAt(i);
            int charCount = Character.charCount(cp);
            if (cp == '\r' || cp == '\n') {
                long runEnd = pos;
                while (i < n && ((text.codePointAt(i) == '\r') || (text.codePointAt(i) == '\n'))) {
                    runEnd += len(text.codePointAt(i), charset);
                    i += Character.charCount(text.codePointAt(i));
                }
                out.add(new long[]{lineStart, runEnd});
                pos = runEnd;
                lineStart = pos;
            } else {
                pos += len(cp, charset);
                i += charCount;
            }
        }
        if (pos > lineStart) out.add(new long[]{lineStart, pos});
        return out;
    }

    private static long len(int cp, Charset charset) {
        return new String(Character.toChars(cp)).getBytes(charset).length;
    }

    /** Exact-name and extension deny-list so credentials/keys are never snapshotted or previewed. */
    public static boolean isSecret(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return n.equals(".env") || n.startsWith(".env.")
            || n.equals("id_rsa") || n.equals("id_dsa") || n.equals("id_ed25519")
            || n.startsWith("id_rsa.") || n.startsWith("id_dsa.") || n.startsWith("id_ed25519.")
            || n.equals("authorized_keys") || n.equals(".git-credentials") || n.equals(".npmrc") || n.equals(".pypirc") || n.equals("credentials.json")
            || n.startsWith("secret") || n.startsWith("credential") || n.contains("password") || n.contains("apikey") || n.contains("api_key")
            || n.endsWith(".pem") || n.endsWith(".key") || n.endsWith(".p12") || n.endsWith(".pfx")
            || n.endsWith(".jks") || n.endsWith(".keystore") || n.endsWith(".der");
    }
}
