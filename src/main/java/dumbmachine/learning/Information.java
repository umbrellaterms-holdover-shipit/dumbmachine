package dumbmachine.learning;

/** Information-theoretic utilities ported at equation parity from the reference V2 learner
 *  ({@code learning/information.py} and {@code learning/game.py}). No massaging: these
 *  functions reproduce the reference numbers exactly on the same inputs. */
public final class Information {
    private Information() {}

    /** Shannon entropy in bits, ignoring zero-mass outcomes. */
    public static double entropy(double... probabilities) {
        double sum = 0.0;
        for (double p : probabilities) {
            if (p > 0.0) sum -= p * (Math.log(p) / Math.log(2));
        }
        return sum;
    }

    /** Expected binary information over the (normalized) valid/invalid/uncertain mass. */
    public static double expectedBinaryInformation(double validMass, double invalidMass, double uncertainMass) {
        double total = validMass + invalidMass + uncertainMass;
        if (total <= 0) return 0.0;
        return entropy(validMass / total, invalidMass / total, uncertainMass / total);
    }

    /** Observed split utility discounted by coverage; UNKNOWN contributes no fake labels. */
    public static double knownPartitionUtility(long valid, long invalid, long uncertain, long unknown) {
        long known = valid + invalid;
        long total = known + uncertain + unknown;
        if (known == 0 || total == 0) return 0.0;
        return expectedBinaryInformation(valid, invalid, uncertain) * known / total;
    }

    /** Value of buying evidence, kept separate from known partition utility. */
    public static double sparseExplorationValue(long valid, long invalid, long uncertain, long unknown) {
        long known = valid + invalid;
        long total = known + uncertain + unknown;
        return (total == 0 ? 0.0 : (double) unknown / total) / (1.0 + known);
    }
}
