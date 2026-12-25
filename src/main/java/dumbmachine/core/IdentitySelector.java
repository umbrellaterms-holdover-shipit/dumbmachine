
package dumbmachine.core;

import java.util.Collection;
import java.util.Objects;

public final class IdentitySelector {

    public static final int BIT_COUNT = 336;

    private IdentitySelector() {
    }

    public record Selection(
            Identity identity,
            int distance
    ) {

        public boolean isExact() {
            return distance == 0;
        }

        public double normalizedDistance() {
            return (double) distance / BIT_COUNT;
        }
    }

    /**
     * Selects the permitted identity nearest to the raw output
     * in binary space.
     *
     * Distance is measured using Hamming distance, not
     * numerical proximity.
     *
     * Equal-distance candidates are resolved using deterministic
     * identity ordering.
     *
     * Returns null if the population is empty.
     */
    public static Selection select(
            Identity output,
            Collection<Identity> population
    ) {

        Objects.requireNonNull(output, "Output cannot be null.");
        Objects.requireNonNull(population, "Population cannot be null.");

        Identity best = null;
        int bestDistance = Integer.MAX_VALUE;

        for (Identity candidate : population) {

            int distance = output.distance(candidate);

            // Nothing can be closer than an exact match.
            if (distance == 0) {
                return new Selection(candidate, 0);
            }

            if (distance < bestDistance ||
                    (distance == bestDistance &&
                            candidate.compareTo(best) < 0)) {

                best = candidate;
                bestDistance = distance;
            }
        }

        if (best == null) {
            return null;
        }

        return new Selection(best, bestDistance);
    }

    /**
     * Evaluates the raw network output against a target identity.
     *
     * Every bit contributes equally to the loss.
     *
     * 0.0 = identical
     * 1.0 = every bit differs
     *
     * This deliberately evaluates the raw output rather than
     * the selected identity, preserving a learning signal
     * even when the correct identity has already been selected.
     */
    public static double loss(
            Identity output,
            Identity target
    ) {

        Objects.requireNonNull(output, "Output cannot be null.");
        Objects.requireNonNull(target, "Target cannot be null.");

        return (double) output.distance(target) / BIT_COUNT;
    }
}
