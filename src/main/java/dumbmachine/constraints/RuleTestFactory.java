package dumbmachine.constraints;

import dumbmachine.oracle.Json;
import dumbmachine.persistence.Sql;
import dumbmachine.production.GrammarStore;
import java.sql.*;
import java.util.*;

/** Evidence-derived labeled rule tests (plan §5.1): for a machine-allocated target color, builds
 *  {@code dm_v2_rule_tests} samples **exclusively** from real evidence in the active context
 *  (ORACLE/PROVENANCE/HOLDOUT), each carrying its origin query context. UNKNOWN stays unknown and
 *  INFERRED predictions are experimentation candidates for the sweep — never expected labels in a
 *  test. The holdout slice for scoring is drawn separately by the task service and never appears in
 *  this sample set (correction 13). */
public final class RuleTestFactory {
    private final Connection c;
    private final GrammarStore grammar;
    public RuleTestFactory(Connection c){this.c=c;this.grammar=new GrammarStore(c);}

    /** Build a rule test for an open query: machine-allocates a color for the query's hole slot
     *  population and persists evidence-only samples. Returns the new test id. */
    public long createForOpenQuery(String contextKey,long versionId,GrammarMiner.OpenQuery open,String rubric)throws SQLException{
        long color=grammar.color("color-q"+open.queryId(),"machine-allocated color for open query "+open.queryId());
        String samples=samplesJson(contextKey,open.queryId());
        return Sql.insert(c,"""
            INSERT INTO dm_v2_rule_tests(context_key,version_id,color,samples,rubric,query_id)
            VALUES(?,?,?,?,?,?) RETURNING id
            """,contextKey,versionId,color,samples,rubric,open.queryId());
    }

    /** JSON array of observed evidence rows for the query's population (source always real). */
    private String samplesJson(String contextKey,long queryId)throws SQLException{
        var sb=new StringBuilder("[\n");
        boolean first=true;
        try(var p=Sql.prepare(c,"SELECT o.fragment_id,o.judgment,o.source,o.rendered FROM dm_v2_observations o WHERE o.context_key=? AND o.query_id=? ORDER BY o.fragment_id",contextKey,queryId);var r=p.executeQuery()){
            while(r.next()){
                if(!first)sb.append(",\n");
                first=false;
                sb.append("  {\"query_id\":").append(queryId)
                  .append(",\"fragment_id\":").append(r.getLong(1))
                  .append(",\"judgment\":").append(Json.quote(r.getString(2)))
                  .append(",\"source\":").append(Json.quote(r.getString(3)))
                  .append(",\"rendered\":").append(Json.quote(r.getString(4)))
                  .append("}");
            }
        }
        sb.append("\n]");
        return sb.toString();
    }

    /** Load the samples of a rule test as a list of evidence rows (labels all from real evidence). */
    public List<Sample> samples(long testId)throws SQLException{
        String samples=Sql.string(c,"SELECT samples FROM dm_v2_rule_tests WHERE id=?",testId);
        if(samples==null||samples.isBlank())return List.of();
        var out=new ArrayList<Sample>();
        Object root=Json.parse(samples);
        for(var item:(List<?>)root){
            var m=Json.object(item);
            out.add(new Sample(Json.number(m.get("query_id")).longValueExact(),
                Json.number(m.get("fragment_id")).longValueExact(),
                Json.text(m.get("judgment")),Json.text(m.get("source")),
                Json.text(m.get("rendered"))));
        }
        return List.copyOf(out);
    }

    public record Sample(long queryId,long fragmentId,String judgment,String source,String rendered){}

    /** Draw and persist the machine's train/holdout split for a rule test (INTEGRATION_COMPLETION
     *  §2.B defect 4): holdout fragments are chosen deterministically by fragment id and the test's
     *  split seed, persisted once at task creation, and never re-split at scoring. Returns the
     *  holdout fragment set. The holdout is hidden from the author brief (RuleTaskService filters
     *  it out) and used only for the post-score generalization check. */
    public Set<Long> persistSplit(long testId)throws SQLException{
        long seed=testId;
        var samples=samples(testId);
        var holdout=new LinkedHashSet<Long>();
        for(var s:samples)if((s.fragmentId()*31+seed)%4==0)holdout.add(s.fragmentId());
        Sql.update(c,"UPDATE dm_v2_rule_tests SET split_seed=?,holdout_fragments=? WHERE id=?",
            seed,jsonLongs(holdout),testId);
        return Set.copyOf(holdout);
    }

    /** The persisted holdout fragment set of a rule test (empty when never split). */
    public Set<Long> holdoutFragments(long testId)throws SQLException{
        String s=Sql.string(c,"SELECT holdout_fragments FROM dm_v2_rule_tests WHERE id=?",testId);
        if(s==null||s.isBlank())return Set.of();
        var out=new LinkedHashSet<Long>();
        for(var item:(List<?>)Json.parse(s))out.add(Json.number(item).longValueExact());
        return Set.copyOf(out);
    }

    private static String jsonLongs(Set<Long> ids){
        var sb=new StringBuilder("[");
        boolean first=true;
        for(long id:new java.util.TreeSet<>(ids)){
            if(!first)sb.append(',');
            first=false;
            sb.append(id);
        }
        return sb.append(']').toString();
    }
}