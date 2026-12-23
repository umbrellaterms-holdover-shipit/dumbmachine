package dumbmachine.core;

import ai.djl.huggingface.tokenizers.Encoding;
import com.arcadedb.database.RID;
import net.sf.clipsrules.jni.CLIPSException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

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

    public DumbMachine() throws Exception {

        material = new Material();
        rules = new RulesEngine();
        graph = new RuleGraph();

        root = graph.storeRuleset(
                Files.readString(Path.of("data/rules.clp"))
        );
    }

    private Encoding execute(String text)
            throws CLIPSException {

        Encoding encoding = material.tokenize(text);

        rules.reset();
        rules.observe(encoding.getTokens());
        rules.run();

        return encoding;
    }

    public List<Classification> classify(String text) {

        List<Classification> results = new ArrayList<>();

        try {

            Encoding encoding = execute(text);

            for (int i = 0; i < encoding.getIds().length; i++) {

                var span = material.getSpan(text, encoding, i);

                if (span == null) {
                    continue;
                }

                results.add(new Classification(
                        span.start(),
                        span.end(),
                        rules.getColor(i)
                ));
            }

            return results;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public List<Classification> classify(
            RID transformingRuleset,
            String text
    ) {

        List<Classification> results = new ArrayList<>();

        try {

            String source = graph.getRuleset(transformingRuleset);

            Encoding encoding = material.tokenize(text);

            List<String> colors = rules.classify(
                    source,
                    encoding.getTokens()
            );

            for (int i = 0; i < colors.size(); i++) {

                var span = material.getSpan(text, encoding, i);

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

    private List<Candidate> generateCandidates(String text) {

        List<Candidate> results = new ArrayList<>();

        try {

            Encoding encoding = execute(text);

            for (var substitution : rules.getSubstitutions()) {

                String source = material.substitute(
                        encoding,
                        substitution.position(),
                        substitution.replacement()
                );

                if (source != null) {

                    results.add(new Candidate(
                            source,
                            substitution.position(),
                            substitution.replacement()
                    ));
                }
            }

            return results;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


    public List<RID> expand(RID target) {

        List<RID> results = new ArrayList<>();

        String source = graph.getRuleset(target);

        for (Candidate candidate : generateCandidates(source)) {

            RID destination = graph.storeRuleset(candidate.source());

            validate(destination);

            graph.connect(
                    target,
                    destination,
                    root,
                    candidate.position(),
                    candidate.replacement()
            );

            results.add(destination);
        }

        return results;
    }

    public boolean validate(RID id) {

        Boolean existing = graph.getValidity(id);

        if (existing != null) {
            return existing;
        }

        try {
            boolean valid = rules.validate(graph.getRuleset(id));

            graph.setValidity(id, valid);

            return valid;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public RID getRoot() {
        return root;
    }

    public RuleGraph getGraph() {
        return graph;
    }

    public void close() {

        try {
            material.close();
        } finally {
            graph.close();
        }
    }
}