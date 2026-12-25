package dumbmachine.core;

/** Produces a signed double directly, without encoding it as an identity. */
public final class ScalarNetwork extends NeuralNetwork<Double> {

    public static final int OUTPUT_SIZE = 1;

    public ScalarNetwork(int... hiddenLayers) {
        super(OUTPUT_SIZE, hiddenLayers);
    }

    @Override
    protected Double decodeOutput(double[] outputs) {
        return outputs[0];
    }
}
