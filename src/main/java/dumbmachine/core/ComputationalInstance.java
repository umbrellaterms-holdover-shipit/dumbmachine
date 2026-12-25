package dumbmachine.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * One stable-addressed computation with fixed structure and mutable wiring.
 * A virtual thread runs each non-constant instance independently. Only that
 * thread executes the computation; consumers read the volatile publication.
 */
public final class ComputationalInstance implements AutoCloseable {
    public enum Kind {
        SCALAR_CONSTANT, IDENTITY_CONSTANT, SCALAR_NETWORK, IDENTITY_NETWORK,
        GRAMMAR, COMPOSITOR
    }

    public static final String INTERVAL = "Interval (ms)";
    public static final String STIMULUS = "Stimulus";
    public static final String LEARNING_RATE = "Learning rate";
    public static final String PERTURBATION = "Perturbation";
    public static final String LOSS = "Loss";

    public static String slot(int index) { return "Slot " + index; }

    public record Publication(Object value, long sequence, long timeNanos) {}

    public record Learning(boolean enabled, SPSA.Phase phase, long iterations,
                           long observations, int samples, int samplesPerPhase,
                           double latestLoss, double positiveLoss, double negativeLoss,
                           double learningRate, double perturbation, String status) {}

    private static final long RETRY_MILLIS = 20;

    private final Identity id;
    private final Identity definition;
    private final String name;
    private final Kind kind;
    private final OutputType outputType;
    private final Map<String, Port> ports;
    private final NeuralNetwork<?> network;
    private final SPSA trainer;
    private final GrammarExecutor.Program program;
    private final IdentityCompositor compositor;

    private final Object modelLock = new Object();
    private final Object lifecycle = new Object();
    private Thread worker;
    private volatile boolean requested;
    private volatile boolean disposed;
    private volatile boolean executing;
    private volatile Publication publication;
    private volatile String status = "Stopped";
    private volatile long attempts;
    private volatile double firingRate;
    private long rateStart;
    private long rateFirings;

    private volatile GrammarExecutor.Limits limits = GrammarExecutor.DEFAULT_LIMITS;
    private volatile GrammarExecutor.Result lastExecution;

    // Only the network's worker and explicit operator interventions
    // access this state while holding modelLock.
    private boolean learningEnabled;
    private int samplesPerPhase = 10;
    private int samples;
    private double meanLoss;
    private double latestLoss = Double.NaN;
    private double appliedRate = Double.NaN;
    private double appliedPerturbation = Double.NaN;
    private String learningStatus = "Disabled";
    private volatile Learning learning;

    ComputationalInstance(Identity id, Identity definition, String name, Kind kind,
                          OutputType outputType, ComputationalPopulation population,
                          NeuralNetwork<?> network, GrammarExecutor.Program program,
                          IdentityCompositor compositor, Object initialValue) {
        this.id = Objects.requireNonNull(id);
        this.definition = Objects.requireNonNull(definition);
        this.name = Objects.requireNonNull(name);
        this.kind = Objects.requireNonNull(kind);
        this.outputType = Objects.requireNonNull(outputType);
        this.network = network;
        this.program = program;
        this.compositor = compositor;

        var inputs = new LinkedHashMap<String, Port>();
        if (!isConstant()) {
            addPort(inputs, population, INTERVAL, OutputType.SCALAR);
        }
        if (network != null) {
            addPort(inputs, population, STIMULUS, OutputType.IDENTITY);
            addPort(inputs, population, LEARNING_RATE, OutputType.SCALAR);
            addPort(inputs, population, PERTURBATION, OutputType.SCALAR);
            addPort(inputs, population, LOSS, OutputType.SCALAR);
            // These constructor values are never used to train in this runtime:
            // the active magnitude and update rate must be read from their ports.
            trainer = new SPSA(network, 1.0, 1.0);
        } else {
            trainer = null;
        }
        if (program != null) {
            for (int i = 0; i < program.getSlotCount(); i++) {
                addPort(inputs, population, slot(i), OutputType.SCALAR);
            }
        }
        if (compositor != null) {
            for (int i = 0; i < compositor.arity(); i++) {
                addPort(inputs, population, slot(i), OutputType.IDENTITY);
            }
        }
        ports = Collections.unmodifiableMap(inputs);
        refreshLearning();

        if (isConstant()) {
            setConstant(initialValue);
        }
    }

    private void addPort(Map<String, Port> inputs, ComputationalPopulation population,
                         String name, OutputType type) {
        inputs.put(name, new Port(id, name, type, population));
    }

    public Identity id() { return id; }
    public Identity definition() { return definition; }
    public String name() { return name; }
    public Kind kind() { return kind; }
    public OutputType outputType() { return outputType; }
    public List<Port> ports() { return List.copyOf(ports.values()); }
    public Publication publication() { return publication; }
    public Object output() {
        Publication latest = publication;
        return latest == null ? null : latest.value();
    }
    public long firings() {
        Publication latest = publication;
        return latest == null ? 0 : latest.sequence();
    }
    public long attempts() { return attempts; }
    public boolean running() { return requested; }
    public boolean executing() { return executing; }
    public String status() { return status; }
    public Learning learning() { return learning; }
    public GrammarExecutor.Limits limits() { return limits; }
    public GrammarExecutor.Result lastExecution() { return lastExecution; }
    public int[] layers() { return network == null ? new int[0] : network.getLayers(); }
    public int weightCount() { return network == null ? 0 : network.getWeightCount(); }
    public int arity() { return compositor == null ? 0 : compositor.arity(); }

    public double firingsPerSecond() {
        Publication latest = publication;
        return requested && latest != null
                && System.nanoTime() - latest.timeNanos() < 1_000_000_000L
                ? firingRate : 0.0;
    }

    public boolean isConstant() {
        return kind == Kind.SCALAR_CONSTANT || kind == Kind.IDENTITY_CONSTANT;
    }

    public boolean isNetwork() { return network != null; }

    public Port port(String name) {
        Port result = ports.get(name);
        if (result == null) throw new IllegalArgumentException("Unknown port: " + name);
        return result;
    }

    public void setConstant(Object value) {
        if (!isConstant()) throw new IllegalStateException("Not a constant source");
        if (!outputType.accepts(value)) throw new IllegalArgumentException("Invalid " + outputType + " value");
        synchronized (lifecycle) {
            if (disposed) throw new IllegalStateException("Instance removed");
            publish(value);
            status = "Published";
        }
    }

    public void setLimits(GrammarExecutor.Limits limits) {
        if (program == null) throw new IllegalStateException("Not a grammar");
        this.limits = Objects.requireNonNull(limits);
    }

    public void setLearningEnabled(boolean enabled) {
        requireNetwork();
        synchronized (modelLock) {
            if (disposed && enabled) throw new IllegalStateException("Instance removed");
            if (learningEnabled != enabled) {
                learningEnabled = enabled;
                if (!enabled) {
                    trainer.stop();
                    resetSamples();
                }
                learningStatus = enabled ? "Waiting for firing" : "Disabled";
                refreshLearning();
            }
        }
    }

    public void setSamplesPerPhase(int count) {
        requireNetwork();
        if (count <= 0) throw new IllegalArgumentException("Observation count must be positive");
        synchronized (modelLock) {
            if (samplesPerPhase != count) {
                // An explicit operator intervention starts a fresh pair.
                trainer.stop();
                resetSamples();
                samplesPerPhase = count;
                refreshLearning();
            }
        }
    }

    public void randomizeWeights() {
        requireNetwork();
        synchronized (modelLock) {
            trainer.stop();
            resetSamples();
            network.randomize();
            latestLoss = Double.NaN;
            learningStatus = learningEnabled ? "Weights randomized" : "Disabled";
            refreshLearning();
        }
    }

    private void requireNetwork() {
        if (network == null) throw new IllegalStateException("Not a network");
    }

    public void start() {
        if (isConstant()) return;
        synchronized (lifecycle) {
            if (disposed) throw new IllegalStateException("Instance removed");
            if (requested) return;
            requested = true;
            status = "Starting";
            if (worker == null) launch();
        }
    }

    private void launch() {
        rateStart = System.nanoTime();
        rateFirings = firings();
        firingRate = 0.0;
        worker = Thread.ofVirtual().name("dm-" + name).unstarted(this::run);
        worker.start();
    }

    public void stop() {
        if (isConstant()) return;
        synchronized (lifecycle) {
            requested = false;
            firingRate = 0.0;
            if (worker != null) {
                status = "Stopping";
                worker.interrupt();
            } else {
                status = "Stopped";
            }
        }
    }

    private void run() {
        Error fatalError = null;
        try {
            while (requested && !Thread.currentThread().isInterrupted()) {
                long delay = RETRY_MILLIS;
                boolean validInterval = false;
                try {
                    // Never fire before a real, compatible interval is available.
                    delay = intervalMillis();
                    validInterval = true;
                    attempts++;
                    executing = true;
                    status = "Executing";
                    if (network != null) {
                        executeNetwork();
                    } else {
                        Object output = program != null ? executeGrammar() : executeCompositor();
                        publishIfRunning(output);
                    }
                    if (requested && !Thread.currentThread().isInterrupted()) status = "Running";
                } catch (Waiting unavailable) {
                    status = "Waiting: " + unavailable.getMessage();
                } catch (RuntimeException error) {
                    status = "Error: " + message(error);
                } finally {
                    executing = false;
                }

                if (!requested || Thread.currentThread().isInterrupted()) break;
                if (validInterval) {
                    // The next delay sees any rewire or value change during execution.
                    try {
                        delay = intervalMillis();
                    } catch (Waiting unavailable) {
                        status = "Waiting: " + unavailable.getMessage();
                        delay = RETRY_MILLIS;
                    }
                }
                Thread.sleep(delay);
            }
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        } catch (Error fatal) {
            // Do not endlessly relaunch a worker that failed with a VM/stack
            // error. Preserve its last valid publication and permit manual restart.
            fatalError = fatal;
            throw fatal;
        } finally {
            synchronized (lifecycle) {
                if (fatalError != null) requested = false;
                worker = null;
                executing = false;
                // A start issued while stopping must not launch a second
                // execution until this worker has completely finished.
                if (requested && !disposed) {
                    launch();
                } else {
                    status = disposed ? "Removed" : fatalError != null ? "Error: " + fatalError.getClass().getSimpleName() : "Stopped";
                }
            }
        }
    }

    private static final class Waiting extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private Waiting(String message) { super(message); }
    }

    private Object required(String name) {
        Port port = port(name);
        Object result = port.read();
        if (result == null) {
            throw new Waiting(name + ": " + port.lastRead().status());
        }
        return result;
    }

    private long intervalMillis() {
        double value = ((Number) required(INTERVAL)).doubleValue();
        if (!Double.isFinite(value) || value <= 0.0 || value >= Long.MAX_VALUE / 1_000_000.0) {
            throw new Waiting(INTERVAL + " must be positive and representable");
        }
        return Math.max(1, (long) Math.ceil(value));
    }

    private void executeNetwork() {
        Identity stimulus = (Identity) required(STIMULUS);

        synchronized (modelLock) {
            if (!requested || Thread.currentThread().isInterrupted()) return;
            network.stimulate(stimulus);

            // A perturbed firing belongs to a single pair even if the stimulus
            // changes between observations. Do not restart on rewiring.
            if (learningEnabled && trainer.getPhase() == SPSA.Phase.IDLE) {
                try {
                    double magnitude = positiveParameter(PERTURBATION);
                    trainer.setPerturbation(magnitude);
                    trainer.start();
                    appliedPerturbation = magnitude;
                    learningStatus = "Observing";
                } catch (Waiting unavailable) {
                    learningStatus = unavailable.getMessage();
                } catch (RuntimeException error) {
                    learningStatus = "Error: " + message(error);
                    trainer.stop();
                    resetSamples();
                }
            }

            try {
                Object value = network.fire();
                if (!outputType.accepts(value)) {
                    trainer.stop();
                    resetSamples();
                    learningStatus = "Non-finite output; unfinished perturbation discarded";
                    throw new IllegalStateException("Network produced a non-finite output");
                }
                boolean published = publishIfRunning(value);
                if (published && learningEnabled && trainer.getPhase() != SPSA.Phase.IDLE) {
                    consumeLoss();
                }
            } finally {
                refreshLearning();
            }
        }
    }

    private void consumeLoss() {
        try {
            double loss = ((Number) required(LOSS)).doubleValue();
            if (!Double.isFinite(loss)) throw new Waiting("Loss must be finite");
            latestLoss = loss;

            // Sample the rate when it is actually needed by a weight update.
            if (samples + 1 >= samplesPerPhase && trainer.getPhase() == SPSA.Phase.NEGATIVE) {
                double rate = positiveParameter(LEARNING_RATE);
                trainer.setLearningRate(rate);
                appliedRate = rate;
            }
            // An arithmetic mean without a potentially overflowing sum.
            double nextMean = meanLoss * ((double) samples / (samples + 1))
                    + loss / (samples + 1);
            if (!Double.isFinite(nextMean)) throw new Waiting("Mean loss is not representable");
            meanLoss = nextMean;
            samples++;
            learningStatus = "Observing";
            if (samples >= samplesPerPhase) {
                trainer.observeLossAndPauseAfterIteration(meanLoss);
                resetSamples();
                if (trainer.getPhase() == SPSA.Phase.IDLE) {
                    learningStatus = "Pair committed";
                }
            }
        } catch (Waiting unavailable) {
            // Firing continues. An absent, invalid, or stale loss is NOT
            // replaced by zero. Stale finite publications may be read again.
            learningStatus = unavailable.getMessage();
        } catch (RuntimeException error) {
            trainer.stop();
            resetSamples();
            learningStatus = "Error: " + message(error);
        }
    }

    private double positiveParameter(String name) {
        double value = ((Number) required(name)).doubleValue();
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new Waiting(name + " must be positive and finite");
        }
        return value;
    }

    private void resetSamples() {
        samples = 0;
        meanLoss = 0.0;
    }

    private void refreshLearning() {
        if (trainer == null) return;
        learning = new Learning(learningEnabled, trainer.getPhase(), trainer.getIterations(),
                trainer.getObservations(), samples, samplesPerPhase, latestLoss,
                trainer.getPositiveLoss(), trainer.getNegativeLoss(),
                appliedRate, appliedPerturbation, learningStatus);
    }

    private Number executeGrammar() {
        String[] missing = {null};
        var result = program.execute(index -> {
            try {
                return (Number) required(slot(index));
            } catch (Waiting unavailable) {
                missing[0] = unavailable.getMessage();
                throw unavailable;
            }
        }, limits);
        lastExecution = result;
        if (missing[0] != null) throw new Waiting(missing[0]);
        if (!result.succeeded()) {
            throw new IllegalStateException(result.outcome() + ": " + result.message());
        }
        return result.value();
    }

    private Identity executeCompositor() {
        var inputs = new ArrayList<Identity>(compositor.arity());
        for (int i = 0; i < compositor.arity(); i++) {
            inputs.add((Identity) required(slot(i)));
        }
        return compositor.compose(inputs);
    }

    private boolean publishIfRunning(Object output) {
        synchronized (lifecycle) {
            if (!requested || disposed || Thread.currentThread().isInterrupted()) return false;
            if (!outputType.accepts(output)) throw new IllegalArgumentException("Invalid publication");
            publish(output);
            return true;
        }
    }

    /** Caller holds lifecycle. A publication changes atomically. */
    private void publish(Object output) {
        long now = System.nanoTime();
        long sequence = firings() + 1;
        publication = new Publication(output, sequence, now);
        if (!isConstant() && now - rateStart >= 1_000_000_000L) {
            firingRate = (sequence - rateFirings) * 1_000_000_000.0 / (now - rateStart);
            rateStart = now;
            rateFirings = sequence;
        }
    }

    private static String message(Throwable error) {
        return error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
    }

    @Override public void close() {
        synchronized (lifecycle) {
            disposed = true;
            stop();
            if (isConstant()) status = "Removed";
        }
        if (isNetwork()) setLearningEnabled(false);
    }

    @Override public String toString() {
        return name + " [" + id.hex().substring(0, 10) + "]";
    }
}
