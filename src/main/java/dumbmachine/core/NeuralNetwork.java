
package dumbmachine.core;

import java.util.Arrays;
import java.util.Objects;
import java.util.Random;

public final class NeuralNetwork {

    public static final int INPUT_SIZE = 336;
    public static final int OUTPUT_SIZE = 336;

    private final int[] layers;

    private final double[] weights;

    private final Random random = new Random();

    private Identity input;

    private Identity output;

    private long firings;

    public NeuralNetwork(int... hiddenLayers) {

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

        layers[layers.length - 1] = OUTPUT_SIZE;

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

    public synchronized void randomize() {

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

    public synchronized Identity fire() {

        if (input == null) {

            throw new IllegalStateException(
                    "Network has not been stimulated"
            );
        }

        output = evaluate(input);

        firings++;

        return output;
    }

    public synchronized Identity evaluate(Identity identity) {

        double[] outputs = evaluateProbabilities(identity);

        return encodeOutput(outputs);
    }

    public synchronized double[] evaluateProbabilities(
            Identity identity
    ) {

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

                current[neuron] = outputLayer
                        ? sigmoid(sum)
                        : Math.tanh(sum);
            }

            previous = current;
        }

        return previous;
    }

    private Identity encodeOutput(double[] outputs) {

        byte[] bytes = new byte[OUTPUT_SIZE / 8];

        // Two alternative mechanisms for converting neural
        // outputs into a binary identity.
        //
        // Deterministic thresholding produces the same
        // identity for the same outputs and requires no
        // random sampling.
        //
        // Probabilistic sampling interprets each output as
        // the probability that its corresponding bit is 1,
        // allowing uncertainty and exploration between
        // firings.
        //
        // Both mechanisms are retained for experimentation.
        // Sigmoid constrains the outputs to [0, 1].

        for (int i = 0; i < OUTPUT_SIZE; i++) {

            // Deterministic
            boolean bit = outputs[i] >= 0.5;

            // Probabilistic
//             boolean bit = random.nextDouble() < outputs[i];

            if (bit) {

                int byteIndex = i / 8;

                int bitIndex = 7 - (i % 8);

                bytes[byteIndex] |=
                        (byte) (1 << bitIndex);
            }
        }

        // Construct an identity directly from the output
        // bits. Do not hash them.
        //
        // Hashing would destroy the relationship between
        // the neural outputs and the resulting identity.

        return Identity.fromBytes(bytes);
    }

    private static double sigmoid(double value) {

        // Numerically stable sigmoid.

        if (value >= 0.0) {

            return 1.0 / (1.0 + Math.exp(-value));
        }

        double exponential = Math.exp(value);

        return exponential / (1.0 + exponential);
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

    public synchronized Identity getOutput() {

        return output;
    }

    public synchronized long getFirings() {

        return firings;
    }

    @Override
    public String toString() {

        return "NeuralNetwork"
                + Arrays.toString(layers);
    }
}
