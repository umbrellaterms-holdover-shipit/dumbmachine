
package dumbmachine.core;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public final class NetworkRunner<T> implements AutoCloseable {

    private final NeuralNetwork<T> network;

    private final ScheduledExecutorService scheduler;

    private final CopyOnWriteArrayList<Consumer<T>>
            listeners = new CopyOnWriteArrayList<>();

    private volatile long intervalMillis;

    private volatile Throwable lastError;

    private ScheduledFuture<?> task;

    private volatile double firingsPerSecond;

    private long measurementStart;

    private long measurementFirings;

    public NetworkRunner(
            NeuralNetwork<T> network,
            ScheduledExecutorService scheduler,
            long intervalMillis
    ) {

        this.network = Objects.requireNonNull(network);

        this.scheduler = Objects.requireNonNull(scheduler);

        validateInterval(intervalMillis);

        this.intervalMillis = intervalMillis;
    }

    public synchronized void start() {

        if (isRunning()) {
            return;
        }

        lastError = null;

        firingsPerSecond = 0.0;

        measurementStart = System.nanoTime();

        measurementFirings = network.getFirings();

        task = scheduler.scheduleWithFixedDelay(
                this::tick,
                0,
                intervalMillis,
                TimeUnit.MILLISECONDS
        );
    }

    public synchronized void stop() {

        if (task != null) {

            task.cancel(false);

            task = null;
        }

        firingsPerSecond = 0.0;
    }

    private void tick() {

        try {

            if (network.getInput() == null) {
                return;
            }

            T output = network.fire();

            updateFiringRate();

            for (Consumer<T> listener : listeners) {

                listener.accept(output);
            }

        } catch (Exception exception) {

            lastError = exception;
        }
    }

    private void updateFiringRate() {

        long now = System.nanoTime();

        long elapsed = now - measurementStart;

        if (elapsed >= 1_000_000_000L) {

            long currentFirings = network.getFirings();

            firingsPerSecond =
                    (currentFirings - measurementFirings)
                            * 1_000_000_000.0
                            / elapsed;

            measurementStart = now;

            measurementFirings = currentFirings;
        }
    }

    public synchronized void setIntervalMillis(
            long intervalMillis
    ) {

        validateInterval(intervalMillis);

        if (this.intervalMillis == intervalMillis) {
            return;
        }

        boolean running = isRunning();

        if (running) {
            stop();
        }

        this.intervalMillis = intervalMillis;

        if (running) {
            start();
        }
    }

    private static void validateInterval(long intervalMillis) {

        if (intervalMillis <= 0) {

            throw new IllegalArgumentException(
                    "Firing interval must be positive"
            );
        }
    }

    public void addOutputListener(
            Consumer<T> listener
    ) {

        listeners.add(Objects.requireNonNull(listener));
    }

    public void removeOutputListener(
            Consumer<T> listener
    ) {

        listeners.remove(listener);
    }

    public synchronized boolean isRunning() {

        return task != null
                && !task.isCancelled()
                && !task.isDone();
    }

    public long getIntervalMillis() {

        return intervalMillis;
    }

    public double getFiringsPerSecond() {

        return firingsPerSecond;
    }

    public T getOutput() {

        return network.getOutput();
    }

    public Throwable getLastError() {

        return lastError;
    }

    public NeuralNetwork<T> getNetwork() {

        return network;
    }

    @Override
    public void close() {

        stop();

        listeners.clear();
    }
}
