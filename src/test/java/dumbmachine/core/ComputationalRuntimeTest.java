package dumbmachine.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static dumbmachine.core.ComputationalInstance.*;
import static dumbmachine.core.GrammarToken.*;
import static org.junit.jupiter.api.Assertions.*;

class ComputationalRuntimeTest {
    @TempDir Path directory;

    private static void await(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condition.getAsBoolean() && System.nanoTime() < deadline) Thread.sleep(5);
        assertTrue(condition.getAsBoolean(), "Condition did not become true");
    }

    private static void bind(ComputationalInstance destination, String name,
                             ComputationalInstance source) {
        destination.port(name).bindDirect(source.id());
    }

    private static Grammar passThrough() {
        return new Grammar().append(BEGIN_BLOCK).append(DECLARE_INTEGER)
                .append(RETURN).append(READ_SLOT, 0).append(END_BLOCK);
    }

    private static Grammar delayed() {
        return new Grammar().append(BEGIN_BLOCK).append(DECLARE_INTEGER).append(DECLARE_INTEGER)
                .append(SLEEP).append(READ_SLOT, 0)
                .append(RETURN).append(READ_SLOT, 1).append(END_BLOCK);
    }

    @Test void definitionAndInstanceIdentitiesAreDistinctAndRecorded() throws Exception {
        try (var graph = new IdentityGraph(directory.resolve("v6"));
             var runtime = new ComputationalRuntime(graph)) {
            var a = runtime.addGrammar("first", passThrough());
            var b = runtime.addGrammar("second", passThrough());
            assertEquals(passThrough().getIdentity(), a.definition());
            assertEquals(a.definition(), b.definition());
            assertNotEquals(a.id(), b.id());
            assertNotEquals(a.port(slot(0)).id(), b.port(slot(0)).id());
            assertEquals(a.definition(), graph.instanceDefinition(a.id()));
            assertEquals(b.definition(), graph.instanceDefinition(b.id()));

            var n = runtime.addScalarNetwork("network", 4);
            var n2 = runtime.addScalarNetwork("network2", 4);
            assertEquals(n.definition(), n2.definition());
            n.randomizeWeights();
            assertEquals(n.definition(), n2.definition());
            assertNotEquals(n.id(), n2.id());
            assertNotEquals(n.definition(), runtime.addIdentityNetwork("identity", 4).definition());

            var two = runtime.addCompositor("two", 2);
            var three = runtime.addCompositor("three", 3);
            assertEquals(two.definition(), runtime.addCompositor("another two", 2).definition());
            assertNotEquals(two.definition(), three.definition());
            assertEquals(3, two.ports().size()); // two identity slots, one interval
            assertEquals(4, three.ports().size());
        }
    }

    @Test void globalSelectionIsByStableInstanceIdentityAndAdmitsNewSources() {
        try (var runtime = new ComputationalRuntime()) {
            var a = runtime.addScalarConstant("a", 2);
            var b = runtime.addScalarConstant("b", 7);
            var output = runtime.addGrammar("function", passThrough());
            var selector = runtime.addIdentityConstant("proposal", a.id());

            Port input = output.port(slot(0));
            input.bindSelected(selector.id());
            assertEquals(2, input.read());
            assertEquals(a.id(), input.lastRead().source());
            assertEquals(0, input.lastRead().distance());

            selector.setConstant(b.id());
            assertEquals(7, input.read());
            assertEquals(b.id(), input.lastRead().source());
            assertEquals(2, input.selectionChanges());

            // No per-port eligible list or reconfiguration: a newly added
            // scalar computation is immediately an exact eligible match.
            var newborn = runtime.addScalarConstant("newborn", 91);
            selector.setConstant(newborn.id());
            assertEquals(91, input.read());
            assertEquals(newborn.id(), input.lastRead().source());

            // A scalar grammar is equally eligible even if it hasn't fired.
            selector.setConstant(output.id());
            assertNull(input.read());
            assertEquals(output.id(), input.lastRead().source());
            assertEquals(0, input.lastRead().distance());

            assertThrows(IllegalArgumentException.class, () -> input.bindDirect(selector.id()));
            assertThrows(IllegalArgumentException.class, () -> input.bindSelected(b.id()));

            input.bindDirect(a.id());
            runtime.remove(a.id());
            assertNull(input.read());
            assertEquals("Source removed", input.lastRead().status());

            input.bindSelected(selector.id());
            runtime.remove(output.id());
            assertNotEquals(output.id(), input.inspect().source());
        }
    }

    @Test void compositionUsesSortedRawIdsAndRetainsDuplicateInputs() throws Exception {
        try (var runtime = new ComputationalRuntime()) {
            Identity a = Identity.hash(Material.text("a"));
            Identity b = Identity.hash(Material.text("b"));
            var sa = runtime.addIdentityConstant("a", a);
            var sb = runtime.addIdentityConstant("b", b);
            var interval = runtime.addScalarConstant("interval", 5);
            var composite = runtime.addCompositor("three", 3);
            bind(composite, INTERVAL, interval);
            bind(composite, slot(0), sb);
            bind(composite, slot(1), sa);

            composite.start();
            await(() -> composite.status().contains("Slot 2"));
            assertNull(composite.output());
            bind(composite, slot(2), sa);
            await(() -> composite.output() != null);
            assertEquals(Identity.combine(List.of(a, b, a)), composite.output());

            bind(composite, slot(0), sa);
            await(() -> Identity.combine(List.of(a, a, a)).equals(composite.output()));
        }
    }

    @Test void sleepingGrammarReadsNewBindingWhileOtherGrammarRuns() throws Exception {
        try (var runtime = new ComputationalRuntime()) {
            var interval = runtime.addScalarConstant("interval", 1000);
            var fastInterval = runtime.addScalarConstant("fast interval", 2);
            var wait = runtime.addScalarConstant("wait", 300);
            var one = runtime.addScalarConstant("one", 1);
            var seven = runtime.addScalarConstant("seven", 7);
            var sleeper = runtime.addGrammar("sleep", delayed());
            var other = runtime.addGrammar("other", passThrough());
            var selector = runtime.addIdentityConstant("selector", one.id());

            bind(sleeper, INTERVAL, interval);
            bind(sleeper, slot(0), wait);
            sleeper.port(slot(1)).bindSelected(selector.id());
            bind(other, INTERVAL, fastInterval);
            bind(other, slot(0), seven);

            sleeper.start();
            await(() -> sleeper.port(slot(0)).lastRead() != null);
            assertTrue(sleeper.executing());

            other.start();
            await(() -> other.firings() >= 3);
            assertNull(sleeper.output(), "Sleeping grammar must remain unpublished");
            selector.setConstant(seven.id());

            await(() -> sleeper.output() != null);
            assertEquals(BigInteger.valueOf(7), sleeper.output());
            assertEquals(seven.id(), sleeper.port(slot(1)).lastRead().source());
        }
    }

    @Test void grammarLimitsAndStopCancelWithoutOverlappingExecutions() throws Exception {
        try (var runtime = new ComputationalRuntime()) {
            var interval = runtime.addScalarConstant("interval", 1000);
            var delay = runtime.addScalarConstant("delay", 5000);
            var value = runtime.addScalarConstant("value", 12);
            var function = runtime.addGrammar("slow", delayed());
            bind(function, INTERVAL, interval);
            bind(function, slot(0), delay);
            bind(function, slot(1), value);

            function.setLimits(new GrammarExecutor.Limits(100, 30));
            function.start();
            await(() -> function.lastExecution() != null);
            assertEquals(GrammarExecutor.Outcome.TIME_LIMIT, function.lastExecution().outcome());
            assertNull(function.output());
            function.stop();
            await(() -> function.status().equals("Stopped"));

            function.setLimits(GrammarExecutor.DEFAULT_LIMITS);
            function.start();
            await(function::executing);
            function.stop();
            delay.setConstant(1);
            function.start(); // while cancellation may still be unwinding

            await(() -> function.output() != null);
            assertEquals(BigInteger.valueOf(12), function.output());
            assertEquals(1, function.firings(), "Cancelled execution must not publish");
            function.stop();
            await(() -> !function.executing() && function.status().equals("Stopped"));
            assertEquals(BigInteger.valueOf(12), function.output(), "Stopping retains last publication");
        }
    }

    @Test void feedbackReadsPriorPublicationInsteadOfRecursing() throws Exception {
        try (var runtime = new ComputationalRuntime()) {
            var interval = runtime.addScalarConstant("interval", 10);
            var seed = runtime.addScalarConstant("seed", 4);
            var one = runtime.addScalarConstant("one", 1);
            var addOne = runtime.addGrammar("feedback", new Grammar()
                    .append(BEGIN_BLOCK).append(DECLARE_INTEGER).append(DECLARE_INTEGER)
                    .append(RETURN).append(ADD).append(READ_SLOT, 0).append(READ_SLOT, 1)
                    .append(END_BLOCK));
            bind(addOne, INTERVAL, interval);
            bind(addOne, slot(0), addOne);
            bind(addOne, slot(1), one);
            addOne.start();
            await(() -> addOne.status().contains("has not published"));
            assertNull(addOne.output());

            bind(addOne, slot(0), seed);
            await(() -> addOne.output() != null);
            bind(addOne, slot(0), addOne);
            await(() -> ((Number) addOne.output()).intValue() >= 8);
            assertTrue(addOne.firings() >= 4);
        }
    }

    @Test void consumerDrivenLearningSamplesTheSameLossAndKeepsPairMagnitude() throws Exception {
        try (var runtime = new ComputationalRuntime()) {
            var stimulus = runtime.addIdentityConstant("stimulus", Identity.hash(Material.text("cat")));
            var rate = runtime.addScalarConstant("rate", 0.01);
            var magnitude = runtime.addScalarConstant("magnitude", 0.05);
            var loss = runtime.addScalarConstant("loss", 1.0);
            var interval = runtime.addScalarConstant("interval", 15);
            var network = runtime.addScalarNetwork("learner", 4);
            bind(network, INTERVAL, interval);
            bind(network, STIMULUS, stimulus);
            bind(network, LEARNING_RATE, rate);
            bind(network, PERTURBATION, magnitude);
            bind(network, LOSS, loss);
            network.setSamplesPerPhase(8);
            network.setLearningEnabled(true);
            network.start();

            await(() -> network.learning().phase() == SPSA.Phase.POSITIVE
                    && network.learning().samples() >= 1);
            magnitude.setConstant(0.1);
            stimulus.setConstant(Identity.hash(Material.text("dog")));
            await(() -> network.learning().phase() == SPSA.Phase.NEGATIVE);
            assertEquals(0.05, network.learning().perturbation(), 0.0);
            rate.setConstant(0.02);
            await(() -> network.learning().iterations() >= 1);
            assertEquals(0.02, network.learning().learningRate(), 0.0);
            await(() -> network.learning().perturbation() == 0.1);
            await(() -> network.learning().iterations() >= 2);
            assertEquals(1, loss.firings(), "Loss source only published once");
            assertTrue(network.learning().observations() >= 4,
                    "Same finite loss publication consumed in multiple pairs");
            assertEquals(1.0, network.learning().latestLoss());
        }
    }

    @Test void missingLossAndInvalidIntervalAreNotInventedAndAParameterCanBeSelected() throws Exception {
        try (var runtime = new ComputationalRuntime()) {
            var stimulus = runtime.addIdentityConstant("stimulus", Identity.hash(Material.text("x")));
            var interval = runtime.addScalarConstant("interval", -1);
            var validInterval = runtime.addScalarConstant("good interval", 5);
            var rate = runtime.addScalarConstant("rate", 0.01);
            var magnitude = runtime.addScalarConstant("magnitude", 0.02);
            var loss = runtime.addScalarConstant("loss", new BigDecimal("0.25"));
            var parameterSelector = runtime.addIdentityConstant("interval selector", interval.id());
            var network = runtime.addIdentityNetwork("learner", 2);
            network.port(INTERVAL).bindSelected(parameterSelector.id());
            bind(network, STIMULUS, stimulus);
            bind(network, LEARNING_RATE, rate);
            bind(network, PERTURBATION, magnitude);
            network.setSamplesPerPhase(1);
            network.setLearningEnabled(true);
            network.start();

            await(() -> network.status().contains("must be positive"));
            assertNull(network.output());
            parameterSelector.setConstant(validInterval.id());
            await(() -> network.firings() >= 3);
            assertEquals(0, network.learning().observations());
            assertTrue(Double.isNaN(network.learning().latestLoss()));
            assertInstanceOf(Identity.class, network.output());
            bind(network, LOSS, loss);
            await(() -> network.learning().iterations() >= 1);
            assertEquals(0.25, network.learning().latestLoss());
        }
    }

    @Test void functionsAndNetworksAreInterchangeableAndIntervalCanBeAFunction() throws Exception {
        try (var runtime = new ComputationalRuntime()) {
            var ten = runtime.addScalarConstant("ten", 10);
            var interval = runtime.addScalarConstant("interval", 5);
            var stimulus = runtime.addIdentityConstant("stimulus", Identity.hash(Material.text("s")));
            var function = runtime.addGrammar("producer", passThrough());
            bind(function, INTERVAL, interval);
            bind(function, slot(0), ten);

            var neural = runtime.addScalarNetwork("neural", 4);
            bind(neural, INTERVAL, function);
            bind(neural, STIMULUS, stimulus);

            var receiver = runtime.addGrammar("receiver", passThrough());
            bind(receiver, INTERVAL, interval);
            bind(receiver, slot(0), function);
            runtime.startAll();

            await(() -> receiver.output() != null && neural.output() != null);
            assertEquals(BigInteger.TEN, receiver.output());
            assertInstanceOf(Double.class, neural.output());
            bind(receiver, slot(0), neural);
            await(() -> neural.id().equals(receiver.port(slot(0)).lastRead().source()));
            assertTrue(receiver.firings() > 0);
        }
    }
}
