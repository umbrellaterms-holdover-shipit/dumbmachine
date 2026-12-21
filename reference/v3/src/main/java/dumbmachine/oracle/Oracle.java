package dumbmachine.oracle;
import dumbmachine.learning.EvidenceStore;
public interface Oracle {
    String version();
    EvidenceStore.Observation judge(EvidenceStore.Query query) throws Exception;
}
