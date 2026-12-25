
package dumbmachine.core;

import java.util.Arrays;
import java.util.Objects;
import java.util.Random;

/** Shared dense network and firing state for both output types. */
public abstract class NeuralNetwork<T> {

    public static final int INPUT_SIZE = Identity.BITS;

    private final int[] layers;

    private final double[] weights;

    private final Random random = new Random();

    private Identity input;

    private T output;

    private long firings;
    private String lastFailure;

    protected NeuralNetwork(int outputSize, int... hiddenLayers) {

        Objects.requireNonNull(hiddenLayers);

        layers = new int[hiddenLayers.length + 2];

        layers[0] = INPUT_SIZE;

        for (int i = 0; i < hiddenLayers.length; i++) {

            if (hiddenLayers[i] <= 0) {

                throw new IllegalArgumentException(
                        "Hidden layer size must be positive"
                );
            }

            layers[i + 1] = hiddenLayers[i];
        }

        if (outputSize <= 0) {
            throw new IllegalArgumentException("Output size must be positive");
        }
        layers[layers.length - 1] = outputSize;

        long weightCount = 0;

        for (int i = 1; i < layers.length; i++) {

            weightCount +=
                    ((long) layers[i - 1] + 1)
                            * layers[i];

            if (weightCount > Integer.MAX_VALUE) {

                throw new IllegalArgumentException(
                        "Network is too large"
                );
            }
        }

        weights = new double[(int) weightCount];

        randomize();
    }

    public final synchronized void randomize() {

        int offset = 0;

        for (int layer = 1;
             layer < layers.length;
             layer++) {

            int inputs = layers[layer - 1];

            int outputs = layers[layer];

            double limit = Math.sqrt(
                    6.0 / ((double) inputs + outputs)
            );

            for (int neuron = 0;
                 neuron < outputs;
                 neuron++) {

                // Bias
                weights[offset++] = 0.0;

                // Incoming weights
                for (int i = 0; i < inputs; i++) {

                    weights[offset++] =
                            (random.nextDouble() * 2.0 - 1.0)
                                    * limit;
                }
            }
        }
    }

    public synchronized void stimulate(Identity identity) {

        input = Objects.requireNonNull(identity);
    }

    public synchronized T fire() {

        if (input == null) {

            throw new IllegalStateException(
                    "Network has not been stimulated"
            );
        }

        output = evaluate(input);

        firings++;

        return output;
    }

    public synchronized T evaluate(Identity identity) {
        try {
            T result = decodeOutput(forward(identity));
            lastFailure = null;
            return result;
        } catch (RuntimeException failure) {
            lastFailure = failure.getMessage() == null ? failure.getClass().getSimpleName() : failure.getMessage();
            return saturationOutput();
        }
    }

    public synchronized String getLastFailure() { return lastFailure; }

    protected abstract T decodeOutput(double[] outputs);

    protected abstract T saturationOutput();

    /** Hidden layers use tanh; the output layer returns unactivated values. */
    protected final synchronized double[] forward(Identity identity) {

        Objects.requireNonNull(identity);

        float[] inputBits = identity.bits();

        double[] previous = new double[INPUT_SIZE];

        for (int i = 0; i < INPUT_SIZE; i++) {

            previous[i] = inputBits[i];
        }

        int offset = 0;

        for (int layer = 1;
             layer < layers.length;
             layer++) {

            int inputCount = layers[layer - 1];

            int outputCount = layers[layer];

            boolean outputLayer =
                    layer == layers.length - 1;

            double[] current =
                    new double[outputCount];

            for (int neuron = 0;
                 neuron < outputCount;
                 neuron++) {

                double sum = weights[offset++];

                for (int i = 0; i < inputCount; i++) {

                    sum += previous[i]
                            * weights[offset++];
                }

                if (!Double.isFinite(sum)) {
                    throw new ArithmeticException("Non-finite activation at layer " + layer + ", neuron " + neuron);
                }

                current[neuron] = outputLayer
                        ? sum
                        : Math.tanh(sum);
            }

            previous = current;
        }

        return previous;
    }

    public synchronized double[] getWeights() {

        return weights.clone();
    }

    public synchronized void setWeights(double[] values) {

        Objects.requireNonNull(values);

        if (values.length != weights.length) {

            throw new IllegalArgumentException(
                    "Expected "
                            + weights.length
                            + " weights, received "
                            + values.length
            );
        }

        for (double value : values) {

            if (!Double.isFinite(value)) {

                throw new IllegalArgumentException(
                        "Weights must be finite"
                );
            }
        }

        System.arraycopy(
                values,
                0,
                weights,
                0,
                weights.length
        );
    }

    public int getWeightCount() {

        return weights.length;
    }

    public int[] getLayers() {

        return layers.clone();
    }

    public synchronized Identity getInput() {

        return input;
    }

    public synchronized T getOutput() {

        return output;
    }

    public synchronized long getFirings() {

        return firings;
    }

    @Override
    public String toString() {

        return getClass().getSimpleName()
                + Arrays.toString(layers);
    }
}
