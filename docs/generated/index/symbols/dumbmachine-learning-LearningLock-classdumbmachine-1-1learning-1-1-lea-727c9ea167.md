<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::LearningLock

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/LearningLock.java](../../../../src/main/java/dumbmachine/learning/LearningLock.java) (snapshot line 9)

Process-wide gate preventing two LearningCoordinator runs from being active at once, including across the Learn and Sweep views. External inference is budgeted an
...\[excerpt omitted\]...
so a second concurrent coordinator must not be able to launch. The holder MUST call release() when the run ends (success or failure).

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_learning\_lock.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_learning_lock.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java) — line 176

## Members

- final AtomicBoolean dumbmachine.learning.LearningLock.HELD — snapshot line 10
  - Referenced by: [dumbmachine.learning.LearningLock.isHeld](dumbmachine-learning-LearningLock-classdumbmachine-1-1learning-1-1-lea-727c9ea167.md), [dumbmachine.learning.LearningLock.release](dumbmachine-learning-LearningLock-classdumbmachine-1-1learning-1-1-lea-727c9ea167.md), [dumbmachine.learning.LearningLock.tryAcquire](dumbmachine-learning-LearningLock-classdumbmachine-1-1learning-1-1-lea-727c9ea167.md)
- dumbmachine.learning.LearningLock.LearningLock() — snapshot line 11
- static boolean dumbmachine.learning.LearningLock.tryAcquire() — snapshot line 14
  - Acquire the single learning slot; returns false if another coordinator is already running.
  - References: [dumbmachine.learning.LearningLock.HELD](dumbmachine-learning-LearningLock-classdumbmachine-1-1learning-1-1-lea-727c9ea167.md)
- static void dumbmachine.learning.LearningLock.release() — snapshot line 17
  - Release the learning slot.
  - References: [dumbmachine.learning.LearningLock.HELD](dumbmachine-learning-LearningLock-classdumbmachine-1-1learning-1-1-lea-727c9ea167.md)
- static boolean dumbmachine.learning.LearningLock.isHeld() — snapshot line 20
  - Whether a coordinator run is currently active.
  - References: [dumbmachine.learning.LearningLock.HELD](dumbmachine-learning-LearningLock-classdumbmachine-1-1learning-1-1-lea-727c9ea167.md)
