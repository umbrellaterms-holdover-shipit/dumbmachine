package dumbmachine.core;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class NeuralNetworkTest {

    private final Identity input = Identity.fromBytes(new byte[Identity.BYTES]);

    @Test void scalarOutputIsLinearSignedAndNotIdentityEncoded() {
        var network = new ScalarNetwork(2);
        assertArrayEquals(new int[]{336, 2, 1}, network.getLayers());
        assertEquals((336 + 1) * 2 + 3, network.getWeightCount());
        assertNull(network.getOutput());
        assertThrows(IllegalStateException.class, network::fire);

        double[] weights = new double[network.getWeightCount()];
        weights[0] = 1.0; // first hidden neuron's bias
        weights[674] = -50_000.25; // output bias
        weights[675] = 2.0; // first hidden neuron's output weight
        network.setWeights(weights);

        double expected = -50_000.25 + 2 * Math.tanh(1.0);
        assertEquals(expected, network.evaluate(input), 1e-10);
        assertNull(network.getOutput());
        assertEquals(0, network.getFirings());

        network.stimulate(input);
        assertEquals(expected, network.fire(), 1e-10);
        assertEquals(expected, network.getOutput(), 1e-10);
        assertEquals(1, network.getFirings());

        weights[674] = 50_000.25;
        network.setWeights(weights);
        assertEquals(50_000.25 + 2 * Math.tanh(1.0), network.fire(), 1e-10);
    }

    @Test void identityOutputPreservesDeterministicBitOrderAndProbabilities() {
        var network = new IdentityNetwork();
        assertArrayEquals(new int[]{336, 336}, network.getLayers());
        assertEquals(337 * 336, network.getWeightCount());
        assertNull(network.getOutput());

        double[] weights = new double[network.getWeightCount()];
        Arrays.fill(weights, 0.0);
        for (int bit = 0; bit < Identity.BITS; bit++) {
            weights[bit * 337] = bit % 8 == 0 ? 2.0 : -2.0;
        }
        // Also exercise exactly 0.5, which must be decoded as 1.
        weights[335 * 337] = 0.0;
        network.setWeights(weights);

        byte[] expectedBytes = new byte[Identity.BYTES];
        Arrays.fill(expectedBytes, (byte) 0x80);
        expectedBytes[Identity.BYTES - 1] = (byte) 0x81;
        Identity expected = Identity.fromBytes(expectedBytes);
        assertEquals(expected, network.evaluate(input));
        assertEquals(expected, network.evaluate(input));
        double[] probabilities = network.evaluateProbabilities(input);
        assertEquals(336, probabilities.length);
        assertTrue(probabilities[0] > 0.5);
        assertTrue(probabilities[1] < 0.5);
        assertEquals(0.5, probabilities[335]);
        assertEquals(0.0, IdentitySelector.loss(expected, network.evaluate(input)));

        network.stimulate(input);
        assertEquals(expected, network.fire());
        assertEquals(expected, network.getOutput());
    }

    @Test void spsaConsumesLossEventsForEitherNetworkType() {
        for (NeuralNetwork<?> network : List.of(new ScalarNetwork(), new IdentityNetwork())) {
            double[] original = network.getWeights();
            var trainer = new SPSA(network, 0.01, 0.1);

            trainer.start();
            double[] positive = network.getWeights();
            assertEquals(SPSA.Phase.POSITIVE, trainer.getPhase());
            trainer.observeLoss(2.0);
            double[] negative = network.getWeights();
            assertEquals(SPSA.Phase.NEGATIVE, trainer.getPhase());
            trainer.observeLoss(1.0);
            assertEquals(1, trainer.getIterations());
            trainer.stop();
            assertEquals(SPSA.Phase.IDLE, trainer.getPhase());

            // The unfinished next perturbation was discarded, but the update remains.
            double[] learned = network.getWeights();
            for (int i = 0; i < learned.length; i++) {
                double direction = (positive[i] - negative[i]) / 0.2;
                assertEquals(original[i] - 0.05 * direction, learned[i], 1e-12);
            }
        }
    }

    @Test void scalarLearnsFromSquaredErrorWithoutIdentityDecoding() {
        var network = new ScalarNetwork();
        network.setWeights(new double[network.getWeightCount()]);
        var trainer = new SPSA(network, 0.1, 0.01);
        trainer.start();
        // With an all-zero input and no hidden layers, only the bias
        // determines the output. This makes the learning test reproducible.
        for (int i = 0; i < 100; i++) {
            double error = network.evaluate(input) - 10.0;
            trainer.observeLoss(error * error);
        }
        trainer.stop();
        assertEquals(10.0, network.evaluate(input), 0.001);
        assertEquals(50, trainer.getIterations());
    }

    @Test void probabilityFieldStillSelectsAndPropagatesIdentities() throws Exception {
        try (var field = new ProbabilityField(2)) {
            field.addParticipant("source", new int[]{4}, 10, 0.0001, 0.01);
            field.addParticipant("destination", new int[]{4}, 10, 0.0001, 0.01);
            Identity candidate = Identity.hash(Material.text("candidate"));
            field.setPopulation("source", List.of(candidate));
            field.connect("source", "destination");
            field.stimulate("source", input);
            field.startAll();

            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (field.getSnapshot("destination").rawOutput() == null
                    && System.nanoTime() < deadline) {
                Thread.sleep(10);
            }
            var source = field.getSnapshot("source");
            var destination = field.getSnapshot("destination");

            assertEquals(List.of(336, 4, 336), source.layers());
            assertNotNull(source.rawOutput());
            assertEquals(candidate, source.selectedOutput());
            assertEquals(source.rawOutput().distance(candidate), source.selectionDistance());
            assertEquals(candidate, destination.input());
            assertNotNull(destination.rawOutput());
        }
    }

    @Test void sameRunnerDeliversBothNativeOutputTypes() throws Exception {
        var scheduler = Executors.newScheduledThreadPool(2);
        try {
            var scalar = new ScalarNetwork();
            scalar.setWeights(new double[scalar.getWeightCount()]);
            scalar.stimulate(input);
            var identity = new IdentityNetwork();
            identity.stimulate(input);

            try (var scalarRunner = new NetworkRunner<>(scalar, scheduler, 10);
                 var identityRunner = new NetworkRunner<>(identity, scheduler, 10)) {
                var scalarValue = new AtomicReference<Double>();
                var identityValue = new AtomicReference<Identity>();
                var latch = new CountDownLatch(2);
                scalarRunner.addOutputListener(value -> {
                    if (scalarValue.compareAndSet(null, value)) latch.countDown();
                });
                identityRunner.addOutputListener(value -> {
                    if (identityValue.compareAndSet(null, value)) latch.countDown();
                });
                scalarRunner.start();
                identityRunner.start();

                assertTrue(latch.await(5, TimeUnit.SECONDS));
                assertEquals(0.0, scalarValue.get().doubleValue());
                assertEquals(identity.evaluate(input), identityValue.get());
                assertNull(scalarRunner.getLastError());
                assertNull(identityRunner.getLastError());
            }
        } finally {
            scheduler.shutdownNow();
        }
    }
}
