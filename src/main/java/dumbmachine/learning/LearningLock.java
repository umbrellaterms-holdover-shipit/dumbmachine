package dumbmachine.learning;

import java.util.concurrent.atomic.AtomicBoolean;

/** Process-wide gate preventing two {@link LearningCoordinator} runs from being active at once,
 *  including across the Learn and Sweep views. External inference is budgeted and the session
 *  budget is shared, so a second concurrent coordinator must not be able to launch. The holder
 *  MUST call {@link #release()} when the run ends (success or failure). */
public final class LearningLock {
    private static final AtomicBoolean HELD = new AtomicBoolean();
    private LearningLock(){}

    /** Acquire the single learning slot; returns false if another coordinator is already running. */
    public static boolean tryAcquire(){return HELD.compareAndSet(false,true);}

    /** Release the learning slot. */
    public static void release(){HELD.set(false);}

    /** Whether a coordinator run is currently active. */
    public static boolean isHeld(){return HELD.get();}
}