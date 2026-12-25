
package dumbmachine.core;

import java.util.Random;

public final class SPSA {

    public enum Phase {
        IDLE,
        POSITIVE,
        NEGATIVE
    }

    private final NeuralNetwork<?> network;
    private final Random random = new Random();

    private double learningRate;
    private double perturbation;

    private double[] baseline;
    private double[] direction;

    private double positiveLoss = Double.NaN;
    private double negativeLoss = Double.NaN;
    private double lastGradientMagnitude = Double.NaN;

    private Phase phase = Phase.IDLE;

    private long iterations;
    private long observations;

    public SPSA(
            NeuralNetwork<?> network,
            double learningRate,
            double perturbation
    ) {
        this.network = network;

        setLearningRate(learningRate);
        setPerturbation(perturbation);
    }

    public synchronized void start() {
        if (phase != Phase.IDLE) {
            return;
        }

        beginIteration();
    }

    private void beginIteration() {
        baseline = network.getWeights();
        direction = new double[baseline.length];

        for (int i = 0; i < direction.length; i++) {
            direction[i] = random.nextBoolean() ? 1.0 : -1.0;
        }

        applyPerturbation(1.0);

        phase = Phase.POSITIVE;
    }

    private void applyPerturbation(double sign) {
        double[] modified = new double[baseline.length];

        for (int i = 0; i < modified.length; i++) {
            modified[i] = baseline[i]
                    + sign * perturbation * direction[i];
        }

        network.setWeights(modified);
    }

    public synchronized void observeLoss(double loss) {
        observeLoss(loss, true);
    }

    /**
     * Lab 5 samples the next perturbation from a live port at the start of
     * each pair. Commit a completed pair and leave the trainer idle so the
     * consumer can supply that magnitude before the next firing.
     * The original observeLoss method remains continuous for Labs 2 and 4.
     */
    public synchronized void observeLossAndPauseAfterIteration(double loss) {
        observeLoss(loss, false);
    }

    private void observeLoss(double loss, boolean continueImmediately) {
        if (!Double.isFinite(loss)) {
            throw new IllegalArgumentException(
                    "Loss must be finite"
            );
        }

        if (phase == Phase.IDLE) {
            throw new IllegalStateException(
                    "SPSA has not been started"
            );
        }

        observations++;

        switch (phase) {
            case POSITIVE -> {
                positiveLoss = loss;

                applyPerturbation(-1.0);

                phase = Phase.NEGATIVE;
            }

            case NEGATIVE -> {
                negativeLoss = loss;

                updateWeights();

                iterations++;

                phase = Phase.IDLE;
                baseline = null;
                direction = null;
                if (continueImmediately) {
                    beginIteration();
                }
            }

            case IDLE -> throw new IllegalStateException(
                    "SPSA is idle"
            );
        }
    }

    private void updateWeights() {
        double gradientScale =
                (positiveLoss - negativeLoss)
                        / (2.0 * perturbation);

        double[] updated = new double[baseline.length];

        for (int i = 0; i < updated.length; i++) {
            double gradient = gradientScale * direction[i];

            updated[i] = baseline[i]
                    - learningRate * gradient;
        }

        network.setWeights(updated);

        lastGradientMagnitude =
                Math.abs(gradientScale)
                        * Math.sqrt(direction.length);
    }

    public synchronized void stop() {
        if (phase == Phase.IDLE) {
            return;
        }

        // Discard the unfinished perturbation.
        network.setWeights(baseline);

        phase = Phase.IDLE;

        baseline = null;
        direction = null;
    }

    public synchronized void setLearningRate(double value) {
        requirePositive(value, "Learning rate");

        learningRate = value;
    }

    public synchronized void setPerturbation(double value) {
        requirePositive(value, "Perturbation");

        if (phase != Phase.IDLE) {
            throw new IllegalStateException(
                    "Stop SPSA before changing perturbation"
            );
        }

        perturbation = value;
    }

    private static void requirePositive(
            double value,
            String name
    ) {
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new IllegalArgumentException(
                    name + " must be positive and finite"
            );
        }
    }

    public synchronized Phase getPhase() {
        return phase;
    }

    public synchronized double getLearningRate() {
        return learningRate;
    }

    public synchronized double getPerturbation() {
        return perturbation;
    }

    public synchronized double getPositiveLoss() {
        return positiveLoss;
    }

    public synchronized double getNegativeLoss() {
        return negativeLoss;
    }

    public synchronized double getLastGradientMagnitude() {
        return lastGradientMagnitude;
    }

    public synchronized long getIterations() {
        return iterations;
    }

    public synchronized long getObservations() {
        return observations;
    }
}
