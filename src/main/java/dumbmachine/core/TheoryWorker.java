package dumbmachine.core;

import com.arcadedb.database.RID;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class TheoryWorker {
    private final ExpansionWorker expansion;
    private final Consumer<ExpansionWorker.Introduction> onIntroduction;
    private final Set<RID> seen = ConcurrentHashMap.newKeySet();
    private final LinkedBlockingQueue<RID> examples = new LinkedBlockingQueue<>();

    private volatile boolean running;
    private volatile Thread thread;
    private volatile String status = "Stopped";
    private volatile long requests;
    private volatile long introduced;

    public TheoryWorker(ExpansionWorker expansion,
                        Consumer<ExpansionWorker.Introduction> onIntroduction) {
        this.expansion = expansion;
        this.onIntroduction = onIntroduction;
    }

    public void observe(RID id) {
        if (seen.add(id)) examples.add(id);
    }

    public synchronized void start(String model, long delayMillis) throws IOException {
        if (isBusy()) return;
        var author = new TheoryAuthor(model);
        if (delayMillis < 0) throw new IllegalArgumentException("Negative delay");

        running = true;
        thread = new Thread(() -> run(author, delayMillis), "DumbMachine-Theory");
        thread.setDaemon(true);
        thread.start();
    }

    public void stop() {
        running = false;
    }

    public boolean isRunning() { return running; }
    public boolean isBusy() { return thread != null && thread.isAlive(); }
    public String getStatus() { return status; }
    public long getRequests() { return requests; }
    public long getIntroduced() { return introduced; }

    private void run(TheoryAuthor author, long delayMillis) {
        try {
            while (running) {
                status = "Waiting for an invalid ruleset";
                RID id = examples.poll(200, TimeUnit.MILLISECONDS);
                if (id == null) continue;
                if (!running) {
                    examples.add(id);
                    break;
                }
                var example = expansion.example(id);
                if (example == null) continue;
                if (!running) {
                    examples.add(id);
                    break;
                }

                status = "Requesting theory for " + id;
                requests++;
                try {
                    String source = author.author(example);
                    if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
                    var result = expansion.introduce(source);
                    if (result.added()) {
                        introduced++;
                        onIntroduction.accept(result);
                    }
                    status = result.added()
                            ? (result.valid() ? "Introduced valid theory" : "Introduced invalid theory")
                            : "Theory already exists";
                } catch (InterruptedException e) {
                    throw e;
                } catch (Exception e) {
                    // Stop on errors instead of spending indefinitely on failed requests.
                    status = "Theory stopped: " + e.getMessage();
                    examples.add(id);
                    return;
                }

                long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(delayMillis);
                while (running && System.nanoTime() < deadline) {
                    long remaining = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
                    Thread.sleep(Math.max(1, Math.min(200, remaining)));
                }
            }
            status = "Stopped";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            status = "Interrupted";
        } catch (RuntimeException e) {
            status = "Theory stopped: " + e.getMessage();
        } finally {
            running = false;
        }
    }

    // Application shutdown cancels the HTTP wait; the ordinary stop button
    // allows a request already in flight to finish.
    public void shutdown() {
        stop();
        Thread current = thread;
        if (current != null) current.interrupt();
    }

    public void awaitStopped() throws InterruptedException {
        Thread current = thread;
        if (current != null) current.join();
    }
}
