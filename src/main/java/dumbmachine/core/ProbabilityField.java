
package dumbmachine.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

public final class ProbabilityField implements AutoCloseable {

    private final Object lock = new Object();

    private final Map<String, Participant> participants =
            new LinkedHashMap<>();

    private final ScheduledExecutorService scheduler;

    private boolean closed;

    public ProbabilityField() {
        this(Math.max(2,
                Runtime.getRuntime().availableProcessors()));
    }

    public ProbabilityField(int threads) {

        if (threads <= 0) {
            throw new IllegalArgumentException(
                    "Thread count must be positive.");
        }

        scheduler = Executors.newScheduledThreadPool(
                threads,
                runnable -> {
                    Thread thread = new Thread(
                            runnable, "probability-field");
                    thread.setDaemon(true);
                    return thread;
                });
    }

    // ---------------------------------------------------------
    // Participant
    // ---------------------------------------------------------

    private static final class Participant {

        final String name;

        final IdentityNetwork network;
        final NetworkRunner<Identity> runner;
        final SPSA trainer;

        final Set<Identity> population =
                new LinkedHashSet<>();

        final Set<String> sources =
                new LinkedHashSet<>();

        final List<Identity> externalInputs =
                new ArrayList<>();

        Identity input;
        Identity rawOutput;
        Identity selectedOutput;
        Identity target;

        int selectionDistance = -1;

        boolean automatic = true;
        boolean enabled;

        int observationsPerPerturbation = 10;
        int accumulatedObservations;

        double accumulatedLoss;

        double latestLoss = Double.NaN;
        double positiveLoss = Double.NaN;
        double negativeLoss = Double.NaN;

        long selectionChanges;
        long evaluatedFirings;

        Participant(
                String name,
                IdentityNetwork network,
                NetworkRunner<Identity> runner,
                SPSA trainer
        ) {
            this.name = name;
            this.network = network;
            this.runner = runner;
            this.trainer = trainer;
        }

        void resetObservations() {
            accumulatedObservations = 0;
            accumulatedLoss = 0.0;
        }
    }

    // ---------------------------------------------------------
    // Public read-only state
    // ---------------------------------------------------------

    public record Snapshot(
            String name,
            List<Integer> layers,
            int weightCount,
            long intervalMillis,
            boolean enabled,
            boolean running,
            double firingsPerSecond,
            long firings,

            Identity input,
            Identity rawOutput,
            Identity selectedOutput,
            int selectionDistance,
            long selectionChanges,

            List<Identity> population,
            List<String> sources,
            List<Identity> externalInputs,

            Identity target,
            boolean automatic,
            SPSA.Phase phase,

            double learningRate,
            double perturbation,

            int observationsPerPerturbation,
            int accumulatedObservations,

            long iterations,
            double latestLoss,
            double positiveLoss,
            double negativeLoss,

            String error
    ) {
    }

    // ---------------------------------------------------------
    // Participant management
    // ---------------------------------------------------------

    public void addParticipant(
            String name,
            int[] hiddenLayers,
            long intervalMillis,
            double learningRate,
            double perturbation
    ) {

        Objects.requireNonNull(name);
        Objects.requireNonNull(hiddenLayers);

        if (name.isBlank()) {
            throw new IllegalArgumentException(
                    "Participant name cannot be empty.");
        }

        synchronized (lock) {

            requireOpen();

            if (participants.containsKey(name)) {
                throw new IllegalArgumentException(
                        "Participant already exists: " + name);
            }

            IdentityNetwork network =
                    new IdentityNetwork(hiddenLayers);

            NetworkRunner<Identity> runner =
                    new NetworkRunner<>(
                            network,
                            scheduler,
                            intervalMillis);

            SPSA trainer =
                    new SPSA(
                            network,
                            learningRate,
                            perturbation);

            Participant participant = new Participant(
                    name, network, runner, trainer);

            runner.addOutputListener(
                    output -> onOutput(participant, output));

            participants.put(name, participant);
        }
    }

    public void addParticipant(String name) {

        addParticipant(
                name,
                new int[]{336, 336, 336},
                10,
                0.0001,
                0.01);
    }

    public void removeParticipant(String name) {

        synchronized (lock) {

            Participant participant = requireParticipant(name);

            participant.enabled = false;
            participant.runner.close();
            participant.trainer.stop();

            participants.remove(name);

            for (Participant other : participants.values()) {

                if (other.sources.remove(name)) {
                    refreshInput(other);
                }
            }
        }
    }

    public List<String> getParticipantNames() {

        synchronized (lock) {
            return List.copyOf(participants.keySet());
        }
    }

    // ---------------------------------------------------------
    // Possibility spaces
    // ---------------------------------------------------------

    public void setPopulation(
            String name,
            Collection<Identity> population
    ) {

        List<Identity> replacement = List.copyOf(population);

        synchronized (lock) {

            Participant participant = requireParticipant(name);

            participant.population.clear();
            participant.population.addAll(replacement);

            updateSelection(participant);
        }
    }

    public void addCandidate(
            String name,
            Identity identity
    ) {

        Objects.requireNonNull(identity);

        synchronized (lock) {

            Participant participant = requireParticipant(name);

            if (participant.population.add(identity)) {
                updateSelection(participant);
            }
        }
    }

    public void removeCandidate(
            String name,
            Identity identity
    ) {

        synchronized (lock) {

            Participant participant = requireParticipant(name);

            if (participant.population.remove(identity)) {
                updateSelection(participant);
            }
        }
    }

    // ---------------------------------------------------------
    // Connections
    // ---------------------------------------------------------

    public void connect(
            String source,
            String destination
    ) {

        synchronized (lock) {

            requireParticipant(source);

            Participant participant =
                    requireParticipant(destination);

            if (participant.sources.add(source)) {
                refreshInput(participant);
            }
        }
    }

    public void disconnect(
            String source,
            String destination
    ) {

        synchronized (lock) {

            Participant participant =
                    requireParticipant(destination);

            if (participant.sources.remove(source)) {
                refreshInput(participant);
            }
        }
    }

    public void setExternalInputs(
            String name,
            Collection<Identity> identities
    ) {

        List<Identity> replacement = List.copyOf(identities);

        synchronized (lock) {

            Participant participant = requireParticipant(name);

            participant.externalInputs.clear();
            participant.externalInputs.addAll(replacement);

            refreshInput(participant);
        }
    }

    public void stimulate(
            String name,
            Identity identity
    ) {

        setExternalInputs(name, List.of(identity));
    }

    public void clearExternalInputs(String name) {

        setExternalInputs(name, List.of());
    }

    // ---------------------------------------------------------
    // Input construction
    // ---------------------------------------------------------

    private void refreshInput(Participant participant) {

        List<Identity> material =
                new ArrayList<>(participant.externalInputs);

        for (String sourceName : participant.sources) {

            Participant source = participants.get(sourceName);

            if (source != null &&
                    source.selectedOutput != null) {

                material.add(source.selectedOutput);
            }
        }

        Identity nextInput;

        if (material.isEmpty()) {

            nextInput = null;

        } else if (material.size() == 1) {

            nextInput = material.get(0);

        } else {

            // Identity.combine sorts the constituent identities
            // before hashing, preserving repeated identities.
            nextInput = Identity.combine(material);
        }

        if (!Objects.equals(participant.input, nextInput)) {

            participant.input = nextInput;

            // Positive and negative perturbations must be
            // evaluated under the same conditioning identity.
            restartPerturbation(participant);

            if (nextInput != null) {
                participant.network.stimulate(nextInput);
            }
        }

        updateRunnerState(participant);
    }

    private void updateRunnerState(Participant participant) {

        boolean shouldRun =
                participant.enabled &&
                        participant.input != null;

        if (shouldRun && !participant.runner.isRunning()) {

            participant.runner.start();

        } else if (!shouldRun &&
                participant.runner.isRunning()) {

            participant.runner.stop();
        }
    }

    // ---------------------------------------------------------
    // Output propagation
    // ---------------------------------------------------------

    private void onOutput(
            Participant participant,
            Identity output
    ) {

        synchronized (lock) {

            if (closed ||
                    participants.get(participant.name)
                            != participant ||
                    !participant.enabled ||
                    participant.input == null) {

                return;
            }

            participant.rawOutput = output;

            // Evaluate the output before propagating selections.
            // Propagation can change the conditioning identity,
            // including through a self-connection.
            evaluateOutput(participant, output);

            updateSelection(participant);
        }
    }

    private void updateSelection(Participant participant) {

        Identity previous = participant.selectedOutput;

        IdentitySelector.Selection selection = null;

        if (participant.rawOutput != null) {

            selection = IdentitySelector.select(
                    participant.rawOutput,
                    participant.population);
        }

        if (selection == null) {

            participant.selectedOutput = null;
            participant.selectionDistance = -1;

        } else {

            participant.selectedOutput = selection.identity();
            participant.selectionDistance = selection.distance();
        }

        if (!Objects.equals(
                previous, participant.selectedOutput)) {

            participant.selectionChanges++;

            propagateSelection(participant);
        }
    }

    private void propagateSelection(Participant source) {

        for (Participant destination : participants.values()) {

            if (destination.sources.contains(source.name)) {

                refreshInput(destination);
            }
        }
    }

    // ---------------------------------------------------------
    // Firing controls
    // ---------------------------------------------------------

    public void start(String name) {

        synchronized (lock) {

            Participant participant = requireParticipant(name);

            participant.enabled = true;

            refreshInput(participant);
        }
    }

    public void stop(String name) {

        synchronized (lock) {

            Participant participant = requireParticipant(name);

            participant.enabled = false;
            participant.runner.stop();
        }
    }

    public void startAll() {

        synchronized (lock) {

            for (Participant participant : participants.values()) {

                participant.enabled = true;

                refreshInput(participant);
            }
        }
    }

    public void stopAll() {

        synchronized (lock) {

            for (Participant participant : participants.values()) {

                participant.enabled = false;
                participant.runner.stop();
            }
        }
    }

    public void setIntervalMillis(
            String name,
            long intervalMillis
    ) {

        synchronized (lock) {

            requireParticipant(name)
                    .runner.setIntervalMillis(intervalMillis);
        }
    }

    public void randomize(String name) {

        synchronized (lock) {

            Participant participant = requireParticipant(name);

            boolean learning =
                    participant.trainer.getPhase()
                            != SPSA.Phase.IDLE;

            participant.trainer.stop();
            participant.network.randomize();

            participant.resetObservations();

            participant.latestLoss = Double.NaN;
            participant.positiveLoss = Double.NaN;
            participant.negativeLoss = Double.NaN;

            participant.evaluatedFirings =
                    participant.network.getFirings();

            if (learning) {
                participant.trainer.start();
            }
        }
    }

    // ---------------------------------------------------------
    // Learning configuration
    // ---------------------------------------------------------

    public void setTarget(
            String name,
            Identity target
    ) {

        synchronized (lock) {

            Participant participant = requireParticipant(name);

            if (!Objects.equals(participant.target, target)) {

                participant.target = target;

                restartPerturbation(participant);
            }
        }
    }

    public void setAutomatic(
            String name,
            boolean automatic
    ) {

        synchronized (lock) {

            Participant participant = requireParticipant(name);

            if (participant.automatic != automatic) {

                participant.automatic = automatic;

                restartPerturbation(participant);
            }
        }
    }

    public void setLearningSettings(
            String name,
            double learningRate,
            double perturbation,
            int observationsPerPerturbation
    ) {

        if (!Double.isFinite(learningRate) ||
                learningRate <= 0) {

            throw new IllegalArgumentException(
                    "Learning rate must be positive and finite.");
        }

        if (!Double.isFinite(perturbation) ||
                perturbation <= 0) {

            throw new IllegalArgumentException(
                    "Perturbation must be positive and finite.");
        }

        if (observationsPerPerturbation <= 0) {

            throw new IllegalArgumentException(
                    "Observation count must be positive.");
        }

        synchronized (lock) {

            Participant participant = requireParticipant(name);

            boolean learning =
                    participant.trainer.getPhase()
                            != SPSA.Phase.IDLE;

            participant.trainer.stop();

            participant.trainer.setLearningRate(learningRate);
            participant.trainer.setPerturbation(perturbation);

            participant.observationsPerPerturbation =
                    observationsPerPerturbation;

            participant.resetObservations();

            participant.evaluatedFirings =
                    participant.network.getFirings();

            if (learning) {
                participant.trainer.start();
            }
        }
    }

    public void startLearning(String name) {

        synchronized (lock) {

            Participant participant = requireParticipant(name);

            participant.resetObservations();

            participant.trainer.start();

            participant.evaluatedFirings =
                    participant.network.getFirings();
        }
    }

    public void stopLearning(String name) {

        synchronized (lock) {

            Participant participant = requireParticipant(name);

            participant.trainer.stop();

            participant.resetObservations();
        }
    }

    private void restartPerturbation(Participant participant) {

        participant.resetObservations();

        if (participant.trainer.getPhase() != SPSA.Phase.IDLE) {

            participant.trainer.stop();
            participant.trainer.start();
        }

        participant.evaluatedFirings =
                participant.network.getFirings();
    }

    // ---------------------------------------------------------
    // Automatic and manual evaluation
    // ---------------------------------------------------------

    private void evaluateOutput(
            Participant participant,
            Identity output
    ) {

        if (!participant.automatic ||
                participant.target == null ||
                participant.trainer.getPhase()
                        == SPSA.Phase.IDLE) {

            return;
        }

        long firings = participant.network.getFirings();

        if (firings <= participant.evaluatedFirings) {
            return;
        }

        participant.evaluatedFirings = firings;

        double loss = IdentitySelector.loss(
                output,
                participant.target);

        accumulateLoss(participant, loss);
    }

    public void submitManualLoss(
            String name,
            double loss
    ) {

        if (!Double.isFinite(loss)) {

            throw new IllegalArgumentException(
                    "Loss must be finite.");
        }

        synchronized (lock) {

            Participant participant = requireParticipant(name);

            if (participant.automatic) {

                throw new IllegalStateException(
                        "Disable automatic evaluation first.");
            }

            if (participant.trainer.getPhase()
                    == SPSA.Phase.IDLE) {

                throw new IllegalStateException(
                        "Learning is not active.");
            }

            long firings = participant.network.getFirings();

            if (firings <= participant.evaluatedFirings) {

                throw new IllegalStateException(
                        "No new firing to evaluate.");
            }

            participant.evaluatedFirings = firings;

            accumulateLoss(participant, loss);
        }
    }

    private void accumulateLoss(
            Participant participant,
            double loss
    ) {

        participant.accumulatedLoss += loss;
        participant.accumulatedObservations++;

        if (participant.accumulatedObservations <
                participant.observationsPerPerturbation) {

            return;
        }

        double meanLoss =
                participant.accumulatedLoss /
                        participant.accumulatedObservations;

        participant.resetObservations();

        recordLoss(participant, meanLoss);
    }

    private void recordLoss(
            Participant participant,
            double loss
    ) {

        SPSA.Phase phase = participant.trainer.getPhase();

        participant.trainer.observeLoss(loss);

        participant.latestLoss = loss;

        if (phase == SPSA.Phase.POSITIVE) {

            participant.positiveLoss = loss;

        } else if (phase == SPSA.Phase.NEGATIVE) {

            participant.negativeLoss = loss;
        }
    }

    // ---------------------------------------------------------
    // Inspection
    // ---------------------------------------------------------

    public Snapshot getSnapshot(String name) {

        synchronized (lock) {

            return snapshot(requireParticipant(name));
        }
    }

    public List<Snapshot> getSnapshots() {

        synchronized (lock) {

            List<Snapshot> snapshots = new ArrayList<>();

            for (Participant participant : participants.values()) {

                snapshots.add(snapshot(participant));
            }

            return List.copyOf(snapshots);
        }
    }

    private Snapshot snapshot(Participant participant) {

        List<Integer> layers = new ArrayList<>();

        for (int layer : participant.network.getLayers()) {
            layers.add(layer);
        }

        Throwable error = participant.runner.getLastError();

        return new Snapshot(

                participant.name,
                List.copyOf(layers),
                participant.network.getWeightCount(),
                participant.runner.getIntervalMillis(),
                participant.enabled,
                participant.runner.isRunning(),
                participant.runner.getFiringsPerSecond(),
                participant.network.getFirings(),

                participant.input,
                participant.rawOutput,
                participant.selectedOutput,
                participant.selectionDistance,
                participant.selectionChanges,

                List.copyOf(participant.population),
                List.copyOf(participant.sources),
                List.copyOf(participant.externalInputs),

                participant.target,
                participant.automatic,
                participant.trainer.getPhase(),

                participant.trainer.getLearningRate(),
                participant.trainer.getPerturbation(),

                participant.observationsPerPerturbation,
                participant.accumulatedObservations,

                participant.trainer.getIterations(),
                participant.latestLoss,
                participant.positiveLoss,
                participant.negativeLoss,

                error == null ? null : error.toString()
        );
    }

    // ---------------------------------------------------------
    // Validation and lifecycle
    // ---------------------------------------------------------

    private Participant requireParticipant(String name) {

        requireOpen();

        Participant participant = participants.get(name);

        if (participant == null) {

            throw new IllegalArgumentException(
                    "Unknown participant: " + name);
        }

        return participant;
    }

    private void requireOpen() {

        if (closed) {

            throw new IllegalStateException(
                    "Probability field is closed.");
        }
    }

    @Override
    public void close() {

        synchronized (lock) {

            if (closed) {
                return;
            }

            closed = true;

            for (Participant participant : participants.values()) {

                participant.enabled = false;

                participant.runner.close();
                participant.trainer.stop();
            }

            participants.clear();

            scheduler.shutdownNow();
        }
    }
}
