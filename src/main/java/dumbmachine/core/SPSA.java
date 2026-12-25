
package dumbmachine.core;

import java.util.Random;
import java.math.BigDecimal;
import java.math.MathContext;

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
    private String lastUpdateFailure;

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
        loss = Saturation.asDouble(loss);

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

                try {
                    updateWeights();
                    iterations++;
                    lastUpdateFailure = null;
                } catch (ArithmeticException | IllegalArgumentException failure) {
                    // A genuinely unrepresentable weight update cannot be
                    // committed. Keep the baseline and try the next pair.
                    network.setWeights(baseline);
                    lastUpdateFailure = failure.getMessage();
                }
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
        double difference = positiveLoss - negativeLoss;
        double denominator = 2.0 * perturbation;
        double gradientScale = difference / denominator;
        double step = learningRate * gradientScale;
        BigDecimal wideStep = null;

        // Keep the normal dense-network path cheap. Use wider intermediates
        // only where the double formula overflowed/underflowed. In particular,
        // MAX / (2*c) may overflow even though rate * MAX / (2*c) fits.
        if (!Double.isFinite(difference) || !Double.isFinite(denominator)
                || !Double.isFinite(gradientScale) || !Double.isFinite(step)
                || (positiveLoss != negativeLoss && (gradientScale == 0 || step == 0))) {
            BigDecimal wideDifference = BigDecimal.valueOf(positiveLoss).subtract(BigDecimal.valueOf(negativeLoss));
            BigDecimal wideDenominator = BigDecimal.valueOf(perturbation).multiply(BigDecimal.valueOf(2));
            var wideGradient = wideDifference.divide(wideDenominator, MathContext.DECIMAL128);
            gradientScale = wideGradient.doubleValue();
            wideStep = wideDifference.multiply(BigDecimal.valueOf(learningRate))
                    .divide(wideDenominator, MathContext.DECIMAL128);
            step = wideStep.doubleValue();
        }

        double[] updated = new double[baseline.length];
        for (int i = 0; i < updated.length; i++) {
            double proposed = Math.fma(-step, direction[i], baseline[i]);
            if (!Double.isFinite(proposed) && wideStep != null) {
                // The scaled step alone can exceed MAX while its difference
                // with a baseline still fits. Check the actual final weight.
                proposed = BigDecimal.valueOf(baseline[i])
                        .subtract(direction[i] > 0 ? wideStep : wideStep.negate()).doubleValue();
            }
            if (!Double.isFinite(proposed)) {
                throw new ArithmeticException("Weight update exceeds finite scalar range");
            }
            updated[i] = proposed;
        }
        network.setWeights(updated);

        lastGradientMagnitude = Saturation.encodeScalar(
                Math.abs(gradientScale) * Math.sqrt(direction.length)).doubleValue();
    }

    public synchronized String getLastUpdateFailure() {
        return lastUpdateFailure;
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
        value = Saturation.asDouble(value);
        requirePositive(value, "Learning rate");

        learningRate = value;
    }

    public synchronized void setPerturbation(double value) {
        value = Saturation.asDouble(value);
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
