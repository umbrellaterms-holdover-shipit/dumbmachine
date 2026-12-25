package dumbmachine.core;

import java.util.Random;

/** Produces a raw 336-bit identity for selection in binary space. */
public final class IdentityNetwork extends NeuralNetwork<Identity> {

    public static final int OUTPUT_SIZE = Identity.BITS;

    private final Random random = new Random();

    public IdentityNetwork(int... hiddenLayers) {
        super(OUTPUT_SIZE, hiddenLayers);
    }

    public synchronized double[] evaluateProbabilities(Identity identity) {
        return probabilities(forward(identity));
    }

    private static double[] probabilities(double[] logits) {
        for (int i = 0; i < logits.length; i++) {
            logits[i] = sigmoid(logits[i]);
        }
        return logits;
    }

    @Override
    protected Identity saturationOutput() { return Saturation.IDENTITY; }

    @Override
    protected Identity decodeOutput(double[] logits) {

        for (double logit : logits) {
            if (!Double.isFinite(logit)) throw new ArithmeticException("Non-finite identity logit");
        }
        double[] outputs = probabilities(logits);
        byte[] bytes = new byte[Identity.BYTES];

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
//            boolean bit = random.nextDouble() < outputs[i];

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

}
