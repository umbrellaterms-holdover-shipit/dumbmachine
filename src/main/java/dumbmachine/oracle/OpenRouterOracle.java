package dumbmachine.oracle;

import dumbmachine.evidence.EvidenceStore;
import dumbmachine.settings.ModelSettings;
import dumbmachine.telemetry.SessionTelemetry;

import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Paid oracle over the OpenRouter chat API (ported from the retained reference integration; V4
 * evidence shapes). Judgments answer only {@link Criteria#NATURAL_FRAGMENT}; identity pins the
 * exact model+revision so a judgment is never reused across provider versions. Budget is enforced
 * at the attempt boundary BEFORE each connect (including retries); cancellation propagates as
 * thread interruption; dedup happens upstream (the durable evidence identity means a judged query
 * is never dispatched twice).
 */
public final class OpenRouterOracle implements Oracle {
    private static final String SUFFIX = "/fragment-v2";
    public static final String ENDPOINT = "https://openrouter.ai/api/v1/chat/completions";

    private final String model;
    private final String key;
    private final String identity;
    private final int maxTokens;
    private final String effort;
    private final int timeoutSeconds;
    private final HttpClient client;
    private final OracleBudget.AttemptGate attemptGate;

    public OpenRouterOracle(String model, String key, int maxTokens, String effort,
                            int timeoutSeconds, OracleBudget.AttemptGate attemptGate) {
        if (!ModelSettings.compatibleModel(model == null ? null : model.strip()) || key == null || key.isBlank())
            throw new IllegalArgumentException("Model and OPENROUTER_API_KEY required");
        if (maxTokens < 16 || maxTokens > ModelSettings.MAX_TOKENS)
            throw new IllegalArgumentException("Oracle token limit must be 16–65536");
        ModelSettings.reasoningJson(effort); // validates the effort name
        ModelSettings.validateTimeout(timeoutSeconds);
        this.model = model.strip();
        this.key = key;
        this.identity = versionFor(this.model);
        this.maxTokens = maxTokens;
        this.effort = effort;
        this.timeoutSeconds = timeoutSeconds;
        this.attemptGate = attemptGate;
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(timeoutSeconds)).build();
    }

    public static String versionFor(String model) {
        return "openrouter/" + model.strip() + SUFFIX;
    }

    public static boolean supportsIdentity(String identity) {
        return identity != null && identity.startsWith("openrouter/") && identity.endsWith(SUFFIX);
    }

    @Override
    public String version() {
        return identity;
    }

    @Override
    public boolean supports(String criterion) {
        return Criteria.NATURAL_FRAGMENT.equals(criterion);
    }

    @Override
    public EvidenceStore.Observation judge(EvidenceStore.Query query) throws Exception {
        if (!query.oracleVersion().equals(version()) || !supports(query.criterion()))
            throw new IllegalArgumentException("Oracle protocol mismatch");
        if (query.candidate().length() > 4096 || query.contextWithHole().length() > 4096)
            throw new IllegalArgumentException("Oracle input too long");
        String system = Criteria.prompt(query.criterion());
        String user = "Context: " + Json.quote(query.contextWithHole())
            + "\nCandidate for the hole: " + Json.quote(query.candidate());
        String body = "{\"model\":" + Json.quote(model)
            + ",\"messages\":[{\"role\":\"system\",\"content\":" + Json.quote(system)
            + "},{\"role\":\"user\",\"content\":" + Json.quote(user)
            + "}],\"max_tokens\":" + maxTokens
            + ",\"temperature\":0,\"stream\":false" + ModelSettings.reasoningJson(effort) + "}";
        var request = HttpRequest.newBuilder(URI.create(ENDPOINT))
            .timeout(Duration.ofSeconds(timeoutSeconds))
            .header("Authorization", "Bearer " + key)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();
        long start = System.nanoTime();
        String ticket = UUID.randomUUID().toString();
        try {
            HttpResponse<String> response = null;
            for (int retry = 0; retry <= 2; retry++) {
                if (retry > 0 && attemptGate != null && !attemptGate.tryAcquire("Oracle", "connect-retry-" + retry)) {
                    SessionTelemetry.event("provider.attemptRefused", Map.of("actor", "Oracle",
                        "attempt", retry + 1, "reason", "Attempt budget exhausted before connect retry"));
                    throw new java.io.IOException("Attempt budget exhausted before connect retry");
                }
                ticket = UUID.randomUUID().toString();
                start = System.nanoTime();
                SessionTelemetry.event("provider.request", Map.of("actor", "Oracle", "ticket", ticket,
                    "model", model, "maxTokens", maxTokens, "reasoningEffort", effort,
                    "timeoutSeconds", timeoutSeconds, "requestChars", body.length(), "connectionRetry", retry));
                SessionTelemetry.exchange("Oracle", "request", ticket, body, key);
                try {
                    response = client.send(request, HttpResponse.BodyHandlers.ofString());
                    break;
                } catch (HttpConnectTimeoutException connectFailure) {
                    if (retry == 2) throw connectFailure;
                    if (Thread.currentThread().isInterrupted()) throw new InterruptedException("Oracle dispatch cancelled");
                    SessionTelemetry.event("provider.connectRetry", Map.of("actor", "Oracle",
                        "ticket", ticket, "retry", retry + 1, "reason", "Connection timed out before request delivery"));
                    Thread.sleep(500L << retry);
                }
            }
            if (response == null) throw new java.io.IOException("OpenRouter connection retries exhausted");
            ProviderDiagnostics.response("Oracle", ticket, response.statusCode(), response.body(),
                (System.nanoTime() - start) / 1_000_000);
            SessionTelemetry.exchange("Oracle", "response", ticket, response.body(), key);
            if (response.statusCode() != 200) throw ProviderDiagnostics.http(response.statusCode(), response.body());
            try {
                return decode(response.body(), (System.nanoTime() - start) / 1_000_000, version(), query.identity());
            } catch (RuntimeException malformed) {
                throw ProviderDiagnostics.invalid("Oracle", response.body());
            }
        } catch (Exception failure) {
            SessionTelemetry.event("provider.failure", Map.of("actor", "Oracle", "ticket", ticket,
                "reason", ProviderDiagnostics.describe(failure)));
            SessionTelemetry.error("oracle.provider", failure);
            throw failure;
        }
    }

    /** Decodes one chat-completion judgment; the raw label is preserved in provenance. */
    public static EvidenceStore.Observation decode(String body, long elapsed, String version, long queryIdentity) {
        var root = Json.object(Json.parse(body));
        if (!(root.get("choices") instanceof List<?> choices) || choices.isEmpty())
            throw new IllegalArgumentException("Missing choice");
        var choice = Json.object(choices.get(0));
        if (!"stop".equals(choice.get("finish_reason")))
            throw new IllegalArgumentException("Incomplete provider response");
        var message = Json.object(choice.get("message"));
        String raw = Json.text(message.get("content")).strip();
        EvidenceStore.Judgment judgment;
        try {
            judgment = EvidenceStore.Judgment.valueOf(raw);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Oracle returned a non-label response");
        }
        var usage = Json.object(root.get("usage"));
        int in = Json.number(usage.get("prompt_tokens")).intValueExact();
        int out = Json.number(usage.get("completion_tokens")).intValueExact();
        Long cost = usage.get("cost") == null ? null
            : Json.number(usage.get("cost")).movePointRight(6).setScale(0, RoundingMode.CEILING).longValueExact();
        if (in < 0 || out < 0 || cost != null && cost < 0) throw new IllegalArgumentException("Invalid usage");
        String actual = Objects.toString(root.get("model"), "unknown");
        return new EvidenceStore.Observation(queryIdentity, judgment, version + " served=" + actual,
            "provider-judgment", Json.text(root.get("id")), in, out, cost, elapsed);
    }
}
