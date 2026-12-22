package dumbmachine.corpus;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Ordered transcript ingestion with explicit role delimiters (ported from the retained V3
 *  {@code TranscriptImporter}, parsing semantics unchanged): a line starting with {@code USER: } or
 *  {@code ASSISTANT: } opens a contribution (optional inline first line after a single space); every
 *  following non-marker line appends to the current contribution (joined by exact newlines). A
 *  transcript must begin with a role marker; empty contributions are formatting and are not stored.
 *  Role delimiters are unambiguous and never leak into stored message text. Contributions keep file
 *  order with stable ordinals. Serialization of generated transcripts is {@link Transcripts}. */
public final class TranscriptImport {
    private static final Pattern DELIMITER = Pattern.compile("^(USER|ASSISTANT): ?(.*)$");

    private TranscriptImport() {}

    public static List<ConversationArchive.Message> parse(String name, Path file) throws IOException {
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (java.nio.charset.CharacterCodingException e) {
            throw new IOException("Transcript must be UTF-8 text: " + file, e);
        }
        var out = new ArrayList<ConversationArchive.Message>();
        String role = null;
        StringBuilder body = new StringBuilder();
        int ordinal = 0, lineNo = 0;
        for (String raw : lines) {
            lineNo++;
            var m = DELIMITER.matcher(raw);
            if (m.matches()) {
                if (role != null && !body.toString().strip().isEmpty()) {
                    ordinal++;
                    out.add(new ConversationArchive.Message(name, "transcript", String.valueOf(ordinal), role, body.toString()));
                }
                role = m.group(1).toLowerCase(Locale.ROOT);
                body = new StringBuilder(m.group(2));
            } else {
                if (role == null)
                    throw new IOException("Transcript must begin with a USER: or ASSISTANT: marker (line " + lineNo + ")");
                if (body.length() > 0) body.append('\n');
                body.append(raw);
            }
        }
        if (role != null && !body.toString().strip().isEmpty()) {
            ordinal++;
            out.add(new ConversationArchive.Message(name, "transcript", String.valueOf(ordinal), role, body.toString()));
        }
        if (out.isEmpty()) throw new IOException("No USER:/ASSISTANT: contributions found in " + name);
        return List.copyOf(out);
    }
}
