package dumbmachine.core;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Objects;

import static dumbmachine.core.ComputationalInstance.Kind.*;

/**
 * Owner-controlled creation and lifecycle; there is no global tick or evaluation
 * barrier. All running primitives read the same global compatible population.
 */
public final class ComputationalRuntime implements AutoCloseable {
    private final ComputationalPopulation population = new ComputationalPopulation();
    private final SecureRandom random = new SecureRandom();
    private final IdentityGraph graph;
    private boolean closed;

    public ComputationalRuntime() {
        this(null);
    }

    /** If supplied, the graph records definitions and instance provenance once. */
    public ComputationalRuntime(IdentityGraph graph) {
        this.graph = graph;
    }

    public ComputationalPopulation population() { return population; }

    public synchronized ComputationalInstance addScalarConstant(String name, Number value) {
        return create(name, SCALAR_CONSTANT, OutputType.SCALAR,
                Material.text("dumbmachine:v6:scalar-constant"), null, null, null, value);
    }

    public synchronized ComputationalInstance addIdentityConstant(String name, Identity value) {
        return create(name, IDENTITY_CONSTANT, OutputType.IDENTITY,
                Material.text("dumbmachine:v6:identity-constant"), null, null, null, value);
    }

    public synchronized ComputationalInstance addScalarNetwork(String name, int... hidden) {
        var network = new ScalarNetwork(hidden);
        return create(name, SCALAR_NETWORK, OutputType.SCALAR,
                networkDefinition(SCALAR_NETWORK, network), network, null, null, null);
    }

    public synchronized ComputationalInstance addIdentityNetwork(String name, int... hidden) {
        var network = new IdentityNetwork(hidden);
        return create(name, IDENTITY_NETWORK, OutputType.IDENTITY,
                networkDefinition(IDENTITY_NETWORK, network), network, null, null, null);
    }

    public synchronized ComputationalInstance addGrammar(String name, Grammar grammar) {
        var program = GrammarExecutor.compile(Objects.requireNonNull(grammar));
        return create(name, GRAMMAR, OutputType.SCALAR,
                grammar.toBytes(), null, program, null, null);
    }

    public synchronized ComputationalInstance addCompositor(String name, int arity) {
        var compositor = new IdentityCompositor(arity);
        return create(name, COMPOSITOR, OutputType.IDENTITY,
                Material.text("dumbmachine:v6:compositor:" + arity),
                null, null, compositor, null);
    }

    private static byte[] networkDefinition(ComputationalInstance.Kind kind, NeuralNetwork<?> network) {
        return Material.text("dumbmachine:v6:" + kind + ":" + Arrays.toString(network.getLayers()));
    }

    private ComputationalInstance create(String name, ComputationalInstance.Kind kind, OutputType type,
                                         byte[] definitionMaterial, NeuralNetwork<?> network,
                                         GrammarExecutor.Program program, IdentityCompositor compositor,
                                         Object initialValue) {
        if (closed) throw new IllegalStateException("Runtime closed");
        Objects.requireNonNull(name);
        if (name.isBlank()) throw new IllegalArgumentException("Name must not be empty");
        if ((kind == SCALAR_CONSTANT || kind == IDENTITY_CONSTANT) && !type.accepts(initialValue)) {
            throw new IllegalArgumentException("Invalid constant value");
        }
        Identity definition = Identity.hash(definitionMaterial);
        byte[] seed = new byte[Identity.BYTES];
        Identity id;
        do {
            random.nextBytes(seed);
            id = Identity.hash(seed);
        } while (population.get(id) != null || id.equals(definition));

        if (graph != null) {
            try {
                graph.register(definitionMaterial, definitionKind(kind), definitionLabel(kind, network, compositor));
                graph.registerInstance(seed, definition, name.strip());
            } catch (IOException error) {
                throw new UncheckedIOException(error);
            }
        }

        var instance = new ComputationalInstance(id, definition, name.strip(), kind, type,
                population, network, program, compositor, initialValue);
        population.add(instance);
        return instance;
    }

    private static String definitionKind(ComputationalInstance.Kind kind) {
        return kind == GRAMMAR ? "grammar" : "definition";
    }

    private static String definitionLabel(ComputationalInstance.Kind kind, NeuralNetwork<?> network,
                                          IdentityCompositor compositor) {
        if (network != null) return kind + " " + Arrays.toString(network.getLayers());
        if (compositor != null) return "Compositor (" + compositor.arity() + " inputs)";
        return kind.toString();
    }

    public synchronized void startAll() {
        if (closed) throw new IllegalStateException("Runtime closed");
        for (var instance : population.instances()) instance.start();
    }

    public synchronized void stopAll() {
        for (var instance : population.instances()) instance.stop();
    }

    public synchronized void remove(Identity id) {
        var instance = population.remove(Objects.requireNonNull(id));
        if (instance != null) instance.close();
    }

    public synchronized void clear() {
        for (var instance : population.instances()) remove(instance.id());
    }

    @Override public synchronized void close() {
        if (!closed) {
            closed = true;
            clear();
        }
    }
}
