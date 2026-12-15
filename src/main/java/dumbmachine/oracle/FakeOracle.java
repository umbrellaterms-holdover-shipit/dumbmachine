package dumbmachine.oracle;
import dumbmachine.learning.EvidenceStore;
import java.util.Set;
/** Synthetic demonstration fixture, not a general linguistic authority. */
public final class FakeOracle implements Oracle {
    private static final Set<String> VALID=Set.of("red dogs run","red dogs sleep","red cats run","red cats sleep",
        "blue dogs run","blue dogs sleep","blue cats run","blue cats sleep");
    public String version(){return "fake/demo-v1";}
    public EvidenceStore.Observation judge(EvidenceStore.Query q){
        var j=VALID.contains(q.candidate())?EvidenceStore.Judgment.VALID:EvidenceStore.Judgment.INVALID;
        return new EvidenceStore.Observation(j,j.name(),version(),null,0,0,0L,0);
    }
}
