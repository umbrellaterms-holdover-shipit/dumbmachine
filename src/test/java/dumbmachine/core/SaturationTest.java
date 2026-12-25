package dumbmachine.core;

import org.junit.jupiter.api.Test;
import java.math.BigInteger;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static dumbmachine.core.ComputationalInstance.*;
import static dumbmachine.core.GrammarToken.*;
import static org.junit.jupiter.api.Assertions.*;

class SaturationTest {
    private static void assertSaturated(Object value) {
        assertInstanceOf(Double.class, value);
        assertEquals(-1L, Double.doubleToRawLongBits((Double) value));
    }

    private static void await(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condition.getAsBoolean() && System.nanoTime() < deadline) Thread.sleep(5);
        assertTrue(condition.getAsBoolean(), "Condition did not become true");
    }

    private static void bind(ComputationalInstance instance, String port, ComputationalInstance source) {
        instance.port(port).bindDirect(source.id());
    }

    private static Grammar binary(GrammarToken op) {
        return new Grammar().append(BEGIN_BLOCK).append(DECLARE_INTEGER).append(DECLARE_INTEGER)
                .append(RETURN).append(op).append(READ_SLOT, 0).append(READ_SLOT, 1).append(END_BLOCK);
    }

    @Test void allOnesAreCanonicalAndNumericallyDecodable() {
        assertSaturated(Saturation.SCALAR);
        assertSaturated(Saturation.encodeScalar(Double.NaN));
        assertSaturated(Saturation.encodeScalar(Double.longBitsToDouble(0x7ff8000000012345L)));
        assertSaturated(Saturation.encodeScalar(Float.NaN));
        assertSaturated(Saturation.encodeScalar(Double.POSITIVE_INFINITY));
        assertSaturated(Saturation.encodeScalar(Double.NEGATIVE_INFINITY));
        assertSaturated(Saturation.encodeScalar(Double.MAX_VALUE));
        assertSaturated(Saturation.encodeScalar(BigInteger.TEN.pow(500)));
        assertEquals(-Double.MAX_VALUE, Saturation.encodeScalar(-Double.MAX_VALUE));
        assertEquals(Double.MAX_VALUE, Saturation.asDouble(Saturation.SCALAR));
        assertEquals(Saturation.MAX_DECIMAL, Saturation.decode(Saturation.SCALAR));
        assertEquals("ff".repeat(42), Saturation.IDENTITY.hex());
        assertEquals(0, Saturation.IDENTITY.distance(Saturation.IDENTITY));
        assertTrue(OutputType.SCALAR.accepts(Saturation.SCALAR));
        assertTrue(OutputType.IDENTITY.accepts(Saturation.IDENTITY));
        assertEquals(Identity.combine(List.of(Saturation.IDENTITY, Saturation.IDENTITY)),
                new IdentityCompositor(2).compose(List.of(Saturation.IDENTITY, Saturation.IDENTITY)));
    }

    @Test void saturatedValuesParticipateInArithmeticAndEncodeBackAtBoundary() {
        var result = GrammarExecutor.execute(binary(SUBTRACT), i -> Saturation.SCALAR, GrammarExecutor.DEFAULT_LIMITS);
        assertTrue(result.succeeded());
        assertEquals(BigInteger.ZERO, result.value());

        var reduced = GrammarExecutor.execute(binary(DIVIDE), i -> i == 0 ? Saturation.SCALAR : 2, GrammarExecutor.DEFAULT_LIMITS);
        assertTrue(reduced.succeeded());
        assertEquals(Saturation.MAX_DECIMAL.toBigIntegerExact().divide(BigInteger.TWO), reduced.value());
        var same = GrammarExecutor.execute(binary(ADD), i -> i == 0 ? Saturation.SCALAR : 0, GrammarExecutor.DEFAULT_LIMITS);
        assertTrue(same.succeeded());
        assertSaturated(same.value());

        var tooLarge = GrammarExecutor.execute(binary(MULTIPLY), i -> Saturation.SCALAR, GrammarExecutor.DEFAULT_LIMITS);
        assertEquals(GrammarExecutor.Outcome.NUMERIC_LIMIT, tooLarge.outcome());
        assertSaturated(tooLarge.value());
    }

    @Test void numericalArithmeticAndOperationFailuresHaveSameBitPattern() {
        var divide = GrammarExecutor.execute(binary(DIVIDE), i -> 0, GrammarExecutor.DEFAULT_LIMITS);
        assertEquals(GrammarExecutor.Outcome.ERROR, divide.outcome());
        assertSaturated(divide.value());
        var operation = GrammarExecutor.execute(binary(ADD), i -> 1, new GrammarExecutor.Limits(1, 1000));
        assertEquals(GrammarExecutor.Outcome.OPERATION_LIMIT, operation.outcome());
        assertSaturated(operation.value());
        var invalid = GrammarExecutor.execute(binary(ADD), i -> null, GrammarExecutor.DEFAULT_LIMITS);
        assertEquals(GrammarExecutor.Outcome.ERROR, invalid.outcome());
        assertSaturated(invalid.value());
    }

    @Test void overflowedNeuralLogitProducesSaturationNotZeroBits() {
        for (NeuralNetwork<?> net : List.of(new ScalarNetwork(), new IdentityNetwork())) {
            var weights = new double[net.getWeightCount()];
            Arrays.fill(weights, Double.MAX_VALUE);
            net.setWeights(weights);
            net.stimulate(Saturation.IDENTITY);
            var output = net.fire();
            if (net instanceof ScalarNetwork) assertSaturated(output);
            else assertEquals(Saturation.IDENTITY, output);
            assertNotNull(net.getLastFailure());
            assertEquals(1, net.getFirings());
            assertEquals(output, net.getOutput());
        }
    }

    @Test void spsaAcceptsSaturatedLossAndComputesFiniteScaledUpdate() {
        var network = new ScalarNetwork();
        network.setWeights(new double[network.getWeightCount()]);
        var trainer = new SPSA(network, 0.0001, 0.01);
        trainer.start();
        double[] positive = network.getWeights();
        trainer.observeLossAndPauseAfterIteration(Saturation.SCALAR);
        trainer.observeLossAndPauseAfterIteration(0);
        assertEquals(1, trainer.getIterations());
        assertEquals(Double.MAX_VALUE, trainer.getPositiveLoss());
        assertNull(trainer.getLastUpdateFailure());
        double expected = BigDecimal.valueOf(Double.MAX_VALUE).multiply(new BigDecimal("0.005")).doubleValue();
        double[] learned = network.getWeights();
        for (int i = 0; i < learned.length; i++) {
            assertEquals(-Math.copySign(expected, positive[i]), learned[i], expected * 1e-15);
        }
        trainer.start();
        double[] before = learned.clone();
        trainer.observeLossAndPauseAfterIteration(Saturation.SCALAR);
        trainer.observeLossAndPauseAfterIteration(Double.NaN);
        assertEquals(2, trainer.getIterations());
        assertArrayEquals(before, network.getWeights());
        assertEquals(Double.MAX_VALUE, Saturation.mean(Double.MAX_VALUE, 20, Saturation.SCALAR));
    }

    @Test void impossibleWeightUpdateDoesNotCorruptWeights() {
        var net = new ScalarNetwork();
        var trainer = new SPSA(net, Double.MAX_VALUE, 0.01);
        double[] baseline = net.getWeights();
        trainer.start();
        trainer.observeLossAndPauseAfterIteration(Saturation.SCALAR);
        trainer.observeLossAndPauseAfterIteration(-Double.MAX_VALUE);
        assertArrayEquals(baseline, net.getWeights());
        assertEquals(SPSA.Phase.IDLE, trainer.getPhase());
        assertNotNull(trainer.getLastUpdateFailure());
        assertEquals(0, trainer.getIterations());
    }

    @Test void runawayFeedbackPublishesRepeatedLossAndSelectorKeepsTraining() throws Exception {
        try (var runtime = new ComputationalRuntime()) {
            var tick = runtime.addScalarConstant("interval", 5);
            var seed = runtime.addScalarConstant("seed", 2);
            var rate = runtime.addScalarConstant("rate", 0.0001);
            var magnitude = runtime.addScalarConstant("magnitude", 0.01);
            var stimulus = runtime.addIdentityConstant("stimulus", Saturation.IDENTITY);
            var loss = runtime.addGrammar("loss", binary(MULTIPLY));
            bind(loss, INTERVAL, tick);
            bind(loss, slot(0), seed);
            bind(loss, slot(1), seed);
            loss.start();
            await(() -> BigInteger.valueOf(4).equals(loss.output()));
            bind(loss, slot(0), loss);
            bind(loss, slot(1), loss);
            await(() -> Saturation.isScalar(loss.output()));
            long count = loss.firings();

            var selector = runtime.addIdentityNetwork("selector", 2);
            bind(selector, INTERVAL, tick);
            bind(selector, STIMULUS, stimulus);
            bind(selector, LEARNING_RATE, rate);
            bind(selector, PERTURBATION, magnitude);
            bind(selector, LOSS, loss);
            selector.setSamplesPerPhase(3);
            selector.setLearningEnabled(true);
            selector.start();
            await(() -> selector.learning().iterations() >= 2);
            assertTrue(loss.firings() > count);
            assertEquals(Double.MAX_VALUE, selector.learning().latestLoss());
            assertEquals(Double.MAX_VALUE, selector.learning().positiveLoss());
            assertEquals(Double.MAX_VALUE, selector.learning().negativeLoss());

            // Rewiring is still a recovery mechanism; neither source is frozen.
            bind(loss, slot(0), seed);
            bind(loss, slot(1), seed);
            await(() -> BigInteger.valueOf(4).equals(loss.output()));
        }
    }
}
