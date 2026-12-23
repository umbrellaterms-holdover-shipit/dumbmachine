
package dumbmachine.core;

import com.arcadedb.database.RID;

import java.util.*;
import java.util.function.Consumer;

public class ExpansionWorker {

    private final DumbMachine machine;
    private final RuleGraph graph;

    private final Consumer<DumbMachine.Discovery> onDiscovery;
    private final Consumer<String> onStatus;

    private final List<RID> targets = new ArrayList<>();
    private final Set<RID> known = new HashSet<>();

    private final ArrayDeque<RID> transformers = new ArrayDeque<>();
    private final Map<RID, Integer> cursors = new HashMap<>();
    private final Map<RID, Set<RID>> previouslyApplied = new HashMap<>();



    private volatile boolean running;
    private Thread thread;

    private boolean initialized;

    private volatile long applications;
    private volatile long candidates;

    public ExpansionWorker(
            DumbMachine machine,
            Consumer<DumbMachine.Discovery> onDiscovery,
            Consumer<String> onStatus
    ) {
        this.machine = machine;
        this.graph = machine.getGraph();
        this.onDiscovery = onDiscovery;
        this.onStatus = onStatus;
    }

    public synchronized void start() {
        if (thread != null && thread.isAlive()) return;

        running = true;

        thread = new Thread(this::run, "DumbMachine-Expansion");
        thread.setDaemon(true);
        thread.start();
    }

    public long getApplications() {
        return applications;
    }

    public long getCandidates() {
        return candidates;
    }

    public void pause() {
        running = false;
    }

    public boolean isRunning() {
        return running;
    }

    // Initialization

    private void initialize() {
        if (initialized) return;

        onStatus.accept("Loading exploration state...");

        for (RID id : graph.getRulesets()) {
            register(id, Boolean.TRUE.equals(graph.getValidity(id)));
        }

        initialized = true;
    }

    private void register(RID id, boolean valid) {
        if (!known.add(id)) return;

        targets.add(id);

        if (valid) {
            transformers.addLast(id);
            cursors.put(id, 0);
        }
    }

    // Exploration

    private void run() {
        try {
            initialize();

            while (running) {
                if (!expandNext()) {
                    onStatus.accept(
                            running ? "Graph exhausted" : "Paused"
                    );
                    return;
                }
            }

            onStatus.accept("Paused");

        } catch (Exception e) {
            onStatus.accept("Expansion stopped: " + e.getMessage());
        } finally {
            running = false;
        }
    }

    private boolean expandNext() {
        int remaining = transformers.size();

        while (remaining-- > 0 && running) {
            RID transformer = transformers.removeFirst();
            transformers.addLast(transformer);

            int cursor = cursors.get(transformer);

            if (cursor >= targets.size()) continue;

            Set<RID> explored = previouslyApplied.computeIfAbsent(
                    transformer, graph::getAppliedTargets
            );

            while (cursor < targets.size()
                    && explored.contains(targets.get(cursor))) {
                cursor++;
            }

            cursors.put(transformer, cursor);

            if (cursor >= targets.size()) {
                previouslyApplied.remove(transformer);
                continue;
            }

            RID target = targets.get(cursor);

            apply(transformer, target);

            cursors.put(transformer, cursor + 1);

            if (cursor + 1 >= targets.size()) {
                previouslyApplied.remove(transformer);
            }

            return true;
        }

        return false;
    }

    private void apply(RID transformer, RID target) {
        onStatus.accept("Applying " + transformer + " to " + target);

        String status;

        try {
            machine.expand(transformer, target, discovery -> {
                register(
                        discovery.resultingRuleset(),
                        discovery.valid()
                );
                long l = candidates++;
                onDiscovery.accept(discovery);
            });

            status = "COMPLETED";

        } catch (RuntimeException e) {
            status = "FAILED";
            onStatus.accept("Application failed: " + e.getMessage());
        }

        graph.recordApplication(transformer, target, status);
        applications++;
    }

    public void awaitStopped() throws InterruptedException {
        Thread current = thread;

        if (current != null) {
            current.join();
        }
    }
}
