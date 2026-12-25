package dumbmachine.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class MaterialTest {
    @TempDir Path directory;

    @Test void subwordsAreHashedAsIndividualSurfacesAndOrderIsRetained() throws Exception {
        Path model = directory.resolve("tokenizer.json");
        Files.writeString(model, """
            {"version":"1.0","truncation":null,"padding":null,"added_tokens":[],
             "normalizer":null,"pre_tokenizer":{"type":"WhitespaceSplit"},"post_processor":null,"decoder":null,
             "model":{"type":"BPE","dropout":null,"unk_token":null,"continuing_subword_prefix":null,
                      "end_of_word_suffix":null,"fuse_unk":false,"byte_fallback":false,
                      "vocab":{"a":0,"b":1,"ab":2},"merges":["a b"]}}
            """);
        try (var material = new Material(model)) {
            var tokens = material.tokenize("aba ab");
            assertEquals(List.of("ab", "a", "ab"), tokens.stream().map(Material.Token::surface).toList());
            assertEquals(List.of(0, 1, 2), tokens.stream().map(Material.Token::position).toList());
            assertEquals(Identity.hash(Material.text("ab")), tokens.get(0).identity());
            assertEquals(tokens.get(0).identity(), tokens.get(2).identity());
        }
    }
}
