
package dumbmachine.core;

import com.google.gson.Gson;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import java.time.Duration;
import java.time.Instant;

import java.util.List;
import java.util.Map;

public class TheoryAuthor {

    private static final Path TELEMETRY =
            Path.of("data/theory-telemetry.jsonl");

    public record Example(
            String transformingRuleset,
            String rulesetBeingTransformed,
            int position,
            String replacement,
            String invalidResult,
            String[] tokens) {}

    String validationError;

    String instructions = Files.readString(
            Path.of("data/TheoryAuthorPrompt.md")
    );

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .build();

    private final Gson gson = new Gson();

    private final String model;
    private final String key;

    public TheoryAuthor(String model) throws IOException {

        this.model = model.strip();
        key = System.getenv("OPENROUTER_API_KEY");

        if (key == null || key.isBlank() || this.model.isEmpty()) {
            throw new IllegalArgumentException(
                    "Set OPENROUTER_API_KEY and a model"
            );
        }
    }

    public String author(Example example) throws Exception {

        try {

            String body = gson.toJson(Map.of(
                    "model", model,
                    "reasoning", Map.of(
                            "effort", "medium"
                    ),
                    "messages", List.of(
                            Map.of(
                                    "role", "system",
                                    "content", instructions
                            ),
                            Map.of(
                                    "role", "user",
                                    "content", gson.toJson(example)
                            )

                    ),
                    "max_tokens", 12096,
                    "temperature", 0.3,
                    "stream", false
            ));

            log("request", JsonParser.parseString(body));

            var request = HttpRequest.newBuilder(
                            URI.create(
                                    "https://openrouter.ai/api/v1/chat/completions"
                            )
                    )
                    .timeout(Duration.ofSeconds(120))
                    .header("Authorization", "Bearer " + key)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            var response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            log("response", Map.of(
                    "status", response.statusCode(),
                    "body", response.body()
            ));

            if (response.statusCode() != 200) {
                throw new java.io.IOException(
                        "OpenRouter HTTP " + response.statusCode()
                );
            }

            var choice = JsonParser.parseString(response.body())
                    .getAsJsonObject()
                    .getAsJsonArray("choices")
                    .get(0)
                    .getAsJsonObject();

            if (!"stop".equals(
                    choice.get("finish_reason").getAsString()
            )) {
                throw new java.io.IOException(
                        "Incomplete OpenRouter response"
                );
            }

            String source = choice
                    .getAsJsonObject("message")
                    .get("content")
                    .getAsString()
                    .strip();

            // Some models wrap source in Markdown.
            if (source.startsWith("```") && source.endsWith("```")) {

                int newline = source.indexOf('\n');

                if (newline >= 0) {
                    source = source.substring(
                            newline + 1,
                            source.length() - 3
                    ).strip();
                }
            }

            if (source.isBlank() || source.length() > 32_768) {
                throw new java.io.IOException(
                        "Empty or oversized theory"
                );
            }

            log("theory", source);

            return source;

        } catch (Exception e) {

            try {
                log("error", Map.of(
                        "type", e.getClass().getName(),
                        "message", String.valueOf(e.getMessage())
                ));
            } catch (Exception loggingFailure) {
                e.addSuppressed(loggingFailure);
            }

            throw e;
        }
    }

    private void log(String event, Object data) throws Exception {

        Files.createDirectories(TELEMETRY.getParent());

        String entry = gson.toJson(Map.of(
                "timestamp", Instant.now().toString(),
                "event", event,
                "data", data
        ));

        Files.writeString(
                TELEMETRY,
                entry + System.lineSeparator(),
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
        );
    }
}
