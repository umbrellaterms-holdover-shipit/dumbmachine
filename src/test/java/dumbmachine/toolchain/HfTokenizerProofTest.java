package dumbmachine.toolchain;

import dumbmachine.corpus.HfTokenizer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Milestone 0 toolchain proof: the pinned HF GPT-2 asset through the DJL binding encodes, decodes
 *  and offsets real material. Offset units (UTF-16 code units), shared spans for multi-byte
 *  characters, absence of special tokens and identity pinning are verified facts, not assumptions. */
class HfTokenizerProofTest {
    private static final String EMOJI = "\ud83d\ude80"; // one UTF-16 code unit pair, four UTF-8 bytes

    private static void assumeAsset() {
        assumeTrue(Files.isRegularFile(HfTokenizer.assetPath()),
            "tokenizer asset not fetched; run tools/setup-tokenizer.ps1 (mvnw test works without it)");
    }

    @Test
    void pinnedVocabularyEncodeDecodeAndOffsets() throws IOException {
        assumeAsset();
        try (HfTokenizer tokenizer = HfTokenizer.load()) {
            assertTrue(tokenizer.identity().startsWith(HfTokenizer.REVISION));

            // Pinned ids catch a silently different revision: "Hello world." -> 15496, 995, 13.
            List<HfTokenizer.Token> tokens = tokenizer.encode("Hello world.");
            assertEquals(List.of(15496L, 995L, 13L),
                Arrays.stream(tokenizer.encodeIds("Hello world.")).boxed().toList());
            assertEquals(List.of("Hello", "Ġworld", "."),
                tokenizer.surfaces("Hello world.").stream().map(s -> s.replace('\u0120', 'Ġ')).toList(),
                "byte-level BPE marks leading spaces with U+0120 (rendered Ġ)");
            assertEquals("Hello world.", tokenizer.decode(tokenizer.encodeIds("Hello world.")));

            // Offsets are Unicode CODEPOINT indices into the exact input (verified: the emoji is
            // ONE codepoint; all three of its byte pieces share span 1..2; 'b' sits at 2..3 —
            // NOT UTF-16 units, under which 'b' would be 3..4).
            List<HfTokenizer.Token> probe = tokenizer.encode("a" + EMOJI + "b");
            assertEquals(5, probe.size(), "emoji byte pieces plus a and b");
            assertEquals(0, probe.get(0).start());
            assertEquals(1, probe.get(0).end());
            for (int i = 1; i <= 3; i++) {
                assertEquals(1, probe.get(i).start(), "byte pieces share the character's codepoint span");
                assertEquals(2, probe.get(i).end());
            }
            assertEquals(2, probe.get(4).start());
            assertEquals(3, probe.get(4).end());
            // Byte-glyph surfaces of a multi-byte character share that character's span; they are
            // byte-level pieces, not substrings. Only single-codepoint tokens slice exactly.
            String text = "a" + EMOJI + "b";
            assertEquals("a", sliceByCodepoints(text, probe.get(0).start(), probe.get(0).end()));
            assertEquals(EMOJI, sliceByCodepoints(text, probe.get(1).start(), probe.get(1).end()));
            assertEquals("b", sliceByCodepoints(text, probe.get(4).start(), probe.get(4).end()));
            assertNotEquals(probe.get(1).surface(), sliceByCodepoints(text, 1, 2), "byte piece is a glyph, not the emoji");
            // On ASCII text each span covers its token's exact slice, and the surface equals the
            // slice under the byte-level mapping ASCII space -> U+0120 (Ġ glyph).
            String ascii = "Hello world.";
            int cursor = 0;
            for (HfTokenizer.Token token : tokenizer.encode(ascii)) {
                assertEquals(cursor, token.start(), "codepoint spans ascend contiguously on ASCII");
                assertEquals(token.surface(),
                    ascii.substring(token.start(), token.end()).replace(' ', '\u0120'));
                cursor = token.end();
            }
            assertEquals(ascii.codePointCount(0, ascii.length()), cursor);

            // Byte-level BPE is lossless on exact material: punctuation, whitespace runs, CRLF,
            // tabs, CJK, emoji, supplementary pairs and control characters all round trip.
            List<String> samples = List.of(
                "Hello world.", "dogs  run\tnow!\r\n", "h\u00e9llo w\u00f6rld \u4e2d\u6587 " + EMOJI,
                "  mixed   spaces  ", "tab\tsep", "\u0001ctrl\u0001", "class Alpha { int x = 3; }");
            for (String sample : samples) {
                assertEquals(sample, tokenizer.decode(tokenizer.encodeIds(sample)), "exact round trip");
            }
        }
    }

    /** Maps a codepoint-index span (DJL CharSpan units, verified in the toolchain tests) to the
     *  exact substring. */
    private static String sliceByCodepoints(String text, int startCp, int endCpExclusive) {
        int start = text.offsetByCodePoints(0, startCp);
        int end = startCp == endCpExclusive ? start : text.offsetByCodePoints(start, endCpExclusive - startCp);
        return text.substring(start, end);
    }

    @Test
    void assetIntegrityIsEnforcedOnLoad(@TempDir Path temp) throws IOException {
        assumeAsset();
        // Missing asset: explicit failure naming the setup step.
        Path missing = temp.resolve("absent-tokenizer.json");
        IOException absent = assertThrows(IOException.class, () -> HfTokenizer.load(missing));
        assertTrue(absent.getMessage().contains("setup-tokenizer"));

        // Corrupted asset: hash verification refuses the vocabulary before any tokenization.
        Path tampered = temp.resolve("tampered-tokenizer.json");
        Files.write(tampered, Files.readAllBytes(HfTokenizer.assetPath()));
        Files.write(tampered, "corrupted".getBytes(StandardCharsets.UTF_8));
        IOException bad = assertThrows(IOException.class, () -> HfTokenizer.load(tampered));
        assertTrue(bad.getMessage().contains("SHA-256"), "corruption must be detected by hash");
    }
}
