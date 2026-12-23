
package dumbmachine.core;

import com.arcadedb.database.RID;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

public class ExpansionWorker {

    private final DumbMachine machine;
    private final RuleGraph graph;

    private final Consumer<DumbMachine.Discovery> onDiscovery;
    private final Consumer<String> onStatus;

    private final ArrayDeque<RID> queue = new ArrayDeque<>();
    private final Set<RID> known = new HashSet<>();

    private volatile boolean running;
    private Thread thread;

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

    public void pause() {
        running = false;
    }

    public boolean isRunning() {
        return running;
    }

    private void run() {
        try {
            while (running) {
                discoverTransformers();

                if (!expandNext()) {
                    onStatus.accept("Graph exhausted");
                    break;
                }
            }
        } catch (Exception e) {
            onStatus.accept("Expansion stopped: " + e.getMessage());
        } finally {
            running = false;
            onStatus.accept("Expansion stopped");
        }
    }

    private void discoverTransformers() {
        for (RID id : graph.getValidRulesets()) {
            if (known.add(id)) {
                queue.addLast(id);
            }
        }
    }

    private boolean expandNext() {
        var targets = graph.getRulesets();
        int remaining = queue.size();

        while (remaining-- > 0 && running) {
            RID transformer = queue.removeFirst();
            queue.addLast(transformer);

            var explored = graph.getAppliedTargets(transformer);

            for (RID target : targets) {
                if (!explored.contains(target)) {
                    apply(transformer, target);
                    return true;
                }
            }
        }

        return false;
    }

    private void apply(RID transformer, RID target) {
        onStatus.accept("Applying " + transformer + " to " + target);

        String status;

        try {
            machine.expand(transformer, target, onDiscovery);
            status = "COMPLETED";
        } catch (RuntimeException e) {
            status = "FAILED";
            onStatus.accept("Application failed: " + e.getMessage());
        }

        graph.recordApplication(transformer, target, status);
    }

    public void awaitStopped() throws InterruptedException {
        Thread current = thread;

        if (current != null) {
            current.join();
        }
    }
}
