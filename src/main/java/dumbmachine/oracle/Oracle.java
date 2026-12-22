package dumbmachine.oracle;

import dumbmachine.evidence.EvidenceStore;

/** One judgment source for evidence queries. Implementations own their criterion compatibility:
 *  a judge call for an unsupported criterion/mismatched version is a protocol error, never a
 *  silently re-labeled answer. Paid implementations enforce budget gates at the attempt boundary. */
public interface Oracle {
    String version();

    /** Judges one canonical query; result is never UNKNOWN from a real oracle call (unknown is
     *  what the queue records when no oracle is configured or the budget refuses). */
    EvidenceStore.Observation judge(EvidenceStore.Query query) throws Exception;

    /** Whether this oracle may answer the given criterion (identity/criterion pinning). */
    boolean supports(String criterion);
}
