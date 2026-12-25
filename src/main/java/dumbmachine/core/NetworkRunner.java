
package dumbmachine.core;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleConsumer;

public final class NetworkRunner implements AutoCloseable {

    private final NeuralNetwork network;
    private final ScheduledExecutorService scheduler;

    private final CopyOnWriteArrayList<DoubleConsumer> listeners =
            new CopyOnWriteArrayList<>();

    private ScheduledFuture<?> task;

    private long intervalMillis;
    private long generation;

    private volatile double firingsPerSecond;
    private volatile Throwable lastError;

    private long measurementStart;
    private long measurementFirings;

    public NetworkRunner(
            NeuralNetwork network,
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

        measurementStart = System.nanoTime();
        measurementFirings = 0;
        firingsPerSecond = 0.0;

        long currentGeneration = ++generation;

        task = scheduler.scheduleWithFixedDelay(
                () -> tick(currentGeneration),
                0,
                intervalMillis,
                TimeUnit.MILLISECONDS
        );
    }

    private synchronized void tick(long currentGeneration) {
        if (currentGeneration != generation) {
            return;
        }

        try {
            if (network.getInput() != null) {
                double output = network.fire();

                measurementFirings++;

                for (DoubleConsumer listener : listeners) {
                    listener.accept(output);
                }
            }

            updateMeasurement();

        } catch (RuntimeException error) {
            lastError = error;
            stop();
        }
    }

    private void updateMeasurement() {
        long now = System.nanoTime();
        long elapsed = now - measurementStart;

        if (elapsed >= 1_000_000_000L) {
            double seconds = elapsed / 1_000_000_000.0;

            firingsPerSecond = measurementFirings / seconds;

            measurementStart = now;
            measurementFirings = 0;
        }
    }

    public synchronized void stop() {
        generation++;

        if (task != null) {
            task.cancel(false);
            task = null;
        }

        firingsPerSecond = 0.0;
    }

    public synchronized void setIntervalMillis(long value) {
        validateInterval(value);

        if (intervalMillis == value) {
            return;
        }

        boolean running = isRunning();

        if (running) {
            stop();
        }

        intervalMillis = value;

        if (running) {
            start();
        }
    }

    private static void validateInterval(long value) {
        if (value <= 0) {
            throw new IllegalArgumentException(
                    "Firing interval must be positive"
            );
        }
    }

    public void addOutputListener(DoubleConsumer listener) {
        listeners.addIfAbsent(
                Objects.requireNonNull(listener)
        );
    }

    public void removeOutputListener(DoubleConsumer listener) {
        listeners.remove(listener);
    }

    public synchronized boolean isRunning() {
        return task != null
                && !task.isCancelled()
                && !task.isDone();
    }

    public synchronized long getIntervalMillis() {
        return intervalMillis;
    }

    public double getFiringsPerSecond() {
        return firingsPerSecond;
    }

    public double getOutput() {
        return network.getOutput();
    }

    public Throwable getLastError() {
        return lastError;
    }

    public NeuralNetwork getNetwork() {
        return network;
    }

    @Override
    public void close() {
        stop();
        listeners.clear();
    }
}
