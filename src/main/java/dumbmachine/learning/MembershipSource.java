package dumbmachine.learning;

/** Basis of a membership/probability answer (reference {@code representation/membership.py}).
 *  UNKNOWN is a first-class source: absent evidence is never a label. Predictions derived
 *  from executable rules are INFERRED and are experimentation candidates, never evidence. */
public enum MembershipSource {
    /** Direct oracle judgment of the exact pair. */
    OBSERVED,
    /** Evidence derived from exact source material (the origin's own material at the hole). */
    PROVENANCE,
    /** Rule-derived prediction; never evidence, never an expected label. */
    INFERRED,
    /** No evidence and no prediction for the pair. */
    UNKNOWN
}
