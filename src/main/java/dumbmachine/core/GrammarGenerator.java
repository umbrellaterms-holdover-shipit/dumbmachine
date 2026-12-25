
package dumbmachine.core;

import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

public final class GrammarGenerator {

    public static final Limits DEFAULT_LIMITS =
            new Limits(100, 100, 5_000);

    public enum Outcome {
        COMPLETE,
        TOKEN_LIMIT,
        ATTEMPT_LIMIT,
        TIME_LIMIT,
        DEAD_END,
        CANCELLED,
        ERROR
    }

    public record Limits(
            int maxTokens,
            int maxAttempts,
            long timeoutMillis
    ) {
        public Limits {

            if (maxTokens <= 0) {
                throw new IllegalArgumentException(
                        "Token limit must be positive"
                );
            }

            if (maxAttempts <= 0) {
                throw new IllegalArgumentException(
                        "Attempt limit must be positive"
                );
            }

            if (timeoutMillis <= 0
                    || timeoutMillis >
                    Long.MAX_VALUE / 1_000_000L) {

                throw new IllegalArgumentException(
                        "Invalid generation timeout"
                );
            }
        }
    }

    public record Result(
            Outcome outcome,
            Grammar grammar,
            int attempts,
            long selections,
            long elapsedNanos,
            String message
    ) {

        public boolean succeeded() {
            return outcome == Outcome.COMPLETE;
        }

        public double elapsedMillis() {
            return elapsedNanos / 1_000_000.0;
        }
    }

    @FunctionalInterface
    public interface Selector {

        int select(
                Grammar partial,
                List<Grammar.Element> possibilities
        );
    }

    @FunctionalInterface
    public interface Observer {

        void observe(
                Grammar previous,
                Grammar.Element selected,
                Grammar next
        );
    }

    public static final class Cancellation {

        private final AtomicBoolean cancelled =
                new AtomicBoolean(false);

        public void cancel() {
            cancelled.set(true);
        }

        public boolean isCancelled() {
            return cancelled.get();
        }
    }

    private final Selector selector;

    public GrammarGenerator() {
        this(randomSelector(new Random()));
    }

    public GrammarGenerator(long seed) {
        this(randomSelector(new Random(seed)));
    }

    public GrammarGenerator(Selector selector) {
        this.selector = Objects.requireNonNull(selector);
    }

    public static Selector randomSelector(Random random) {

        Objects.requireNonNull(random);

        return (partial, possibilities) ->
                random.nextInt(possibilities.size());
    }

    public Grammar.Element selectNext(Grammar partial) {

        List<Grammar.Element> possibilities =
                GrammarValidator.nextElements(partial);

        if (possibilities.isEmpty()) {
            throw new IllegalStateException(
                    "Grammar has no legal extensions"
            );
        }

        int index = selector.select(
                partial,
                possibilities
        );

        if (index < 0 || index >= possibilities.size()) {
            throw new IllegalArgumentException(
                    "Selector returned invalid index: " + index
            );
        }

        return possibilities.get(index);
    }

    public Grammar extend(Grammar partial) {
        return partial.append(selectNext(partial));
    }

    public Result generate() {
        return generate(
                new Grammar(),
                DEFAULT_LIMITS
        );
    }

    public Result generate(Limits limits) {
        return generate(
                new Grammar(),
                limits
        );
    }

    public Result generate(
            Grammar seed,
            Limits limits
    ) {
        return generate(
                seed,
                limits,
                new Cancellation(),
                (previous, selected, next) -> {}
        );
    }

    public Result generate(
            Grammar seed,
            Limits limits,
            Cancellation cancellation,
            Observer observer
    ) {

        Objects.requireNonNull(seed);
        Objects.requireNonNull(limits);
        Objects.requireNonNull(cancellation);
        Objects.requireNonNull(observer);

        long started = System.nanoTime();

        long timeoutNanos =
                limits.timeoutMillis() * 1_000_000L;

        long selections = 0;

        int attempts = 0;

        Grammar current = seed;

        Outcome lastFailure = Outcome.DEAD_END;

        GrammarValidator.Result seedValidation =
                GrammarValidator.validate(seed);

        if (!seedValidation.isValidPrefix()) {

            return result(
                    Outcome.ERROR,
                    seed,
                    attempts,
                    selections,
                    started,
                    "Invalid seed: "
                            + seedValidation.message()
            );
        }

        try {

            while (attempts < limits.maxAttempts()) {

                attempts++;

                current = seed;

                while (true) {

                    if (cancellation.isCancelled()
                            || Thread.currentThread()
                            .isInterrupted()) {

                        return result(
                                Outcome.CANCELLED,
                                current,
                                attempts,
                                selections,
                                started,
                                "Generation cancelled"
                        );
                    }

                    if (System.nanoTime() - started
                            >= timeoutNanos) {

                        return result(
                                Outcome.TIME_LIMIT,
                                current,
                                attempts,
                                selections,
                                started,
                                "Generation time limit reached"
                        );
                    }

                    if (current.size() > limits.maxTokens()) {

                        return result(
                                Outcome.TOKEN_LIMIT,
                                current,
                                attempts,
                                selections,
                                started,
                                "Seed exceeds token limit"
                        );
                    }

                    GrammarValidator.Result validation =
                            GrammarValidator.validate(current);

                    if (validation.isComplete()) {

                        return result(
                                Outcome.COMPLETE,
                                current,
                                attempts,
                                selections,
                                started,
                                "Complete grammar generated"
                        );
                    }

                    if (!validation.isValidPrefix()) {

                        lastFailure = Outcome.DEAD_END;

                        break;
                    }

                    if (current.size() >= limits.maxTokens()) {

                        lastFailure = Outcome.TOKEN_LIMIT;

                        break;
                    }

                    List<Grammar.Element> possibilities =
                            GrammarValidator.nextElements(
                                    current
                            );

                    if (possibilities.isEmpty()) {

                        lastFailure = Outcome.DEAD_END;

                        break;
                    }

                    int index = selector.select(
                            current,
                            possibilities
                    );

                    if (index < 0
                            || index >= possibilities.size()) {

                        return result(
                                Outcome.ERROR,
                                current,
                                attempts,
                                selections,
                                started,
                                "Selector returned invalid index: "
                                        + index
                        );
                    }

                    Grammar.Element selected =
                            possibilities.get(index);

                    Grammar previous = current;

                    current = current.append(selected);

                    selections++;

                    observer.observe(
                            previous,
                            selected,
                            current
                    );
                }

                // This attempt failed.
                // Restart from the original seed.
            }

            return result(
                    Outcome.ATTEMPT_LIMIT,
                    current,
                    attempts,
                    selections,
                    started,
                    "Attempt limit reached. Last failure: "
                            + lastFailure
            );

        } catch (RuntimeException error) {

            return result(
                    Outcome.ERROR,
                    current,
                    attempts,
                    selections,
                    started,
                    error.getClass().getSimpleName()
                            + ": "
                            + error.getMessage()
            );
        }
    }

    private static Result result(
            Outcome outcome,
            Grammar grammar,
            int attempts,
            long selections,
            long started,
            String message
    ) {

        return new Result(
                outcome,
                grammar,
                attempts,
                selections,
                System.nanoTime() - started,
                message
        );
    }
}
