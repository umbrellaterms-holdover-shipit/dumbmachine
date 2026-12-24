
package dumbmachine.core;

import ai.djl.huggingface.tokenizers.Encoding;
import com.arcadedb.database.RID;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class DumbMachine {

    private final Material material;
    private final RulesEngine rules;
    private final RuleGraph graph;

    private final RID root;

    public record Classification(
            int start,
            int end,
            String color
    ) {}

    public record Candidate(
            String source,
            int position,
            String replacement
    ) {}

    public record Discovery(
            RID rulesetBeingTransformed,
            RID resultingRuleset,
            RID transformingRuleset,
            RID transformation,
            boolean valid
    ) {}

    public DumbMachine() throws Exception {

        material = new Material();
        rules = new RulesEngine();
        graph = new RuleGraph();

        root = graph.storeRuleset(
                Files.readString(Path.of("data/rules.clp"))
        );

        validate(root);
    }

    // Validation

    public boolean validate(RID id) {

        Boolean existing = graph.getValidity(id);

        if (existing != null) {
            return existing;
        }

        try {

            boolean valid = rules.validate(
                    graph.getRuleset(id)
            );

            graph.setValidity(id, valid);

            return valid;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // Classification

    public List<Classification> classify(
            RID transformingRuleset,
            String text
    ) {

        List<Classification> results = new ArrayList<>();

        try {

            String source = graph.getRuleset(
                    transformingRuleset
            );

            Encoding encoding = material.tokenize(text);

            List<String> colors = rules.classify(
                    source,
                    encoding.getTokens()
            );

            for (int i = 0; i < colors.size(); i++) {

                var span = material.getSpan(
                        text, encoding, i
                );

                if (span == null) continue;

                results.add(new Classification(
                        span.start(),
                        span.end(),
                        colors.get(i)
                ));
            }

            return results;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // Generation

    public List<Candidate> generate(
            RID transformingRuleset,
            String text
    ) {

        List<Candidate> results = new ArrayList<>();

        try {

            String source = graph.getRuleset(
                    transformingRuleset
            );

            Encoding encoding = material.tokenize(text);

            var substitutions = rules.generate(
                    source,
                    encoding.getTokens()
            );

            for (var substitution : substitutions) {

                String candidate = material.substitute(
                        encoding,
                        substitution.position(),
                        substitution.replacement()
                );

                if (candidate == null) continue;

                results.add(new Candidate(
                        candidate,
                        substitution.position(),
                        substitution.replacement()
                ));
            }

            return results;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // Graph expansion

    public List<RID> expand(
            RID transformingRuleset,
            RID rulesetBeingTransformed,
            Consumer<Discovery> onDiscovery
    ) {

        if (!validate(transformingRuleset)) {
            throw new IllegalArgumentException(
                    "Invalid transforming ruleset: "
                            + transformingRuleset
            );
        }

        List<RID> results = new ArrayList<>();

        String source = graph.getRuleset(
                rulesetBeingTransformed
        );

        var candidates = generate(
                transformingRuleset,
                source
        );

        for (Candidate candidate : candidates) {

            RID destination = graph.storeRuleset(
                    candidate.source()
            );

            boolean valid = validate(destination);

            RID transformation = graph.connect(
                    rulesetBeingTransformed,
                    destination,
                    transformingRuleset,
                    candidate.position(),
                    candidate.replacement()
            );

            results.add(destination);

            onDiscovery.accept(new Discovery(
                    rulesetBeingTransformed,
                    destination,
                    transformingRuleset,
                    transformation,
                    valid
            ));
        }

        return results;
    }

    public List<RID> expand(
            RID transformingRuleset,
            RID rulesetBeingTransformed
    ) {

        return expand(
                transformingRuleset,
                rulesetBeingTransformed,
                discovery -> {}
        );
    }

    public RID introduce(String source) {
        RID id = graph.storeRuleset(source);
        validate(id);
        return id;
    }

    // Access

    public RID getRoot() {
        return root;
    }

    public RuleGraph getGraph() {
        return graph;
    }

    public String[] tokenize(String text) {
        return material.tokenize(text).getTokens();
    }

    public void close() {

        try {
            material.close();
        } finally {
            graph.close();
        }
    }
}

