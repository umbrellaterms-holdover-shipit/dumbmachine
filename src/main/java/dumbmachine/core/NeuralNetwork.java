
package dumbmachine.core;

import java.util.Arrays;
import java.util.Random;

public final class NeuralNetwork {

    private final int[] layers;
    private final int[] offsets;
    private final double[] weights;

    private Identity input;
    private double output = Double.NaN;
    private long firings;

    public NeuralNetwork(int... hiddenLayers) {
        layers = new int[hiddenLayers.length + 2];

        layers[0] = Identity.BITS;
        layers[layers.length - 1] = 1;

        for (int i = 0; i < hiddenLayers.length; i++) {
            if (hiddenLayers[i] <= 0) {
                throw new IllegalArgumentException(
                        "Layer sizes must be positive"
                );
            }

            layers[i + 1] = hiddenLayers[i];
        }

        offsets = new int[layers.length - 1];

        int total = 0;

        for (int i = 0; i < offsets.length; i++) {
            offsets[i] = total;

            int count = Math.multiplyExact(
                    Math.addExact(layers[i], 1),
                    layers[i + 1]
            );

            total = Math.addExact(total, count);
        }

        weights = new double[total];

        randomize();
    }

    public synchronized void stimulate(Identity identity) {
        if (identity == null) {
            throw new IllegalArgumentException("Input cannot be null");
        }

        input = identity;
    }

    public synchronized double fire() {
        if (input == null) {
            throw new IllegalStateException("No input supplied");
        }

        output = evaluate(input);
        firings++;

        return output;
    }

    public synchronized double evaluate(Identity identity) {
        float[] bits = identity.bits();

        double[] values = new double[bits.length];

        for (int i = 0; i < bits.length; i++) {
            values[i] = bits[i];
        }

        for (int layer = 0; layer < offsets.length; layer++) {
            int inputs = layers[layer];
            int outputs = layers[layer + 1];

            double[] next = new double[outputs];

            int cursor = offsets[layer];

            for (int neuron = 0; neuron < outputs; neuron++) {
                double sum = weights[cursor++];

                for (int i = 0; i < inputs; i++) {
                    sum += values[i] * weights[cursor++];
                }

                boolean finalLayer = layer == offsets.length - 1;

                next[neuron] = finalLayer
                        ? sum
                        : Math.tanh(sum);
            }

            values = next;
        }

        return values[0];
    }

    public synchronized void randomize() {
        Random random = new Random();

        for (int layer = 0; layer < offsets.length; layer++) {
            int inputs = layers[layer];
            int outputs = layers[layer + 1];

            double scale = Math.sqrt(
                    6.0 / ((double) inputs + outputs)
            );

            int cursor = offsets[layer];

            for (int neuron = 0; neuron < outputs; neuron++) {
                // Bias
                weights[cursor++] = 0.0;

                // Incoming weights
                for (int i = 0; i < inputs; i++) {
                    weights[cursor++] =
                            (random.nextDouble() * 2.0 - 1.0)
                                    * scale;
                }
            }
        }
    }

    public synchronized double[] getWeights() {
        return weights.clone();
    }

    public synchronized void setWeights(double[] replacement) {
        if (replacement.length != weights.length) {
            throw new IllegalArgumentException(
                    "Incorrect weight count: expected "
                            + weights.length
            );
        }

        for (double value : replacement) {
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException(
                        "Weights must be finite"
                );
            }
        }

        System.arraycopy(
                replacement,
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

    public synchronized double getOutput() {
        return output;
    }

    public synchronized long getFirings() {
        return firings;
    }

    @Override
    public String toString() {
        return "NeuralNetwork"
                + Arrays.toString(layers)
                + " (" + weights.length + " weights)";
    }
}
