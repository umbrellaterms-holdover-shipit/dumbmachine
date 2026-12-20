package dumbmachine.constraints;

import dumbmachine.clips.CompositionRule;
import dumbmachine.learning.QueryStore;
import dumbmachine.persistence.Sql;
import dumbmachine.production.GrammarStore;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;

/**
 * Machine-owned COMPOSE construction (INTEGRATION_COMPLETION §2.B defect 6 / mandate Section 6):
 * once a supported open query resolves to a machine-allocated target color, the machine emits the
 * byte-exact canonical COMPOSE production
 * {@code name :: lit "<left material>", slot <target color>, lit "<right material>" => <sentence color>}
 * with NO author grammar input. The left/right material are the exact byte slices of the resolved
 * query's origin that flank its one-hole substitution slot; the slot color is the learned
 * classification color for that slot population. The rule is validated by a round-trip through
 * {@link CompositionRule#parse} and forked into a new sealed grammar version, so a learned
 * classification plus a query-backed composition reach the executable grammar used by generation.
 */
public final class MachineCompose {
    public record Built(long version,long sentenceColor,long queryId,String name,CompositionRule rule){}

    private final Connection c;
    public MachineCompose(Connection c){this.c=c;}

    /** Build the COMPOSE rule for {@code queryId}'s hole with {@code slotColor}, fork a sealed
     *  version from {@code parent}, and return the new version + rule. Zero oracle/author calls. */
    public Built build(long parent,String contextKey,long queryId,long slotColor)throws SQLException{
        var qs=new QueryStore(c);
        var q=qs.get(queryId);
        String origin=qs.originMaterial(q.originType(),q.originId());
        byte[] bytes=origin.getBytes(StandardCharsets.UTF_8);
        int start=q.holeStart()==null?0:q.holeStart();
        int end=q.holeEnd()==null?bytes.length:q.holeEnd();
        if(start<0||end<start||end>bytes.length)throw new IllegalArgumentException("Resolved query hole is outside its origin (stale row)");
        String left=new String(Arrays.copyOfRange(bytes,0,start),StandardCharsets.UTF_8);
        String right=new String(Arrays.copyOfRange(bytes,end,bytes.length),StandardCharsets.UTF_8);
        var grammar=new GrammarStore(c);
        long sentenceColor=grammar.color("compose-q"+queryId,"machine composition for resolved query "+queryId);
        String name="compose-q"+queryId;
        String text=CompositionRule.source(name,List.of(
            new CompositionRule.Literal(left),
            new CompositionRule.Slot(slotColor),
            new CompositionRule.Literal(right)),sentenceColor);
        // Validate by a full round-trip through the restricted parser (never store unvalidated code).
        CompositionRule rule=CompositionRule.parse(queryId,name,text);
        long version=new GrammarStore(c).fork(parent,"Machine COMPOSE "+name,
            List.of(new GrammarStore.Rule(name,text,"machine-compose "+queryId)),List.of(),List.of());
        return new Built(version,sentenceColor,queryId,name,rule);
    }

    /** The resolved query id recorded on a rule test (the slot's origin query). */
    public static long queryId(Connection c,long testId)throws SQLException{
        return Sql.number(c,"SELECT query_id FROM dm_v2_rule_tests WHERE id=?",testId);
    }
}