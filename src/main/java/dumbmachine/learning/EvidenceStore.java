package dumbmachine.learning;

import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.Optional;

/** Observation cache: UNKNOWN is absent, UNCERTAIN is an actual acquired answer. */
public final class EvidenceStore {
    public enum Judgment { VALID, INVALID, UNCERTAIN }
    public record Query(String kind,String candidate,String context,String criterion,String oracleVersion){}
    public record Observation(Judgment judgment,String raw,String provenance,String requestId,int inputTokens,int outputTokens,Long costMicros,long elapsedMs){}
    private final Connection c;
    public EvidenceStore(Connection c){this.c=c;}
    public long query(Query q)throws SQLException{
        return Sql.transaction(c,()->{
            Sql.update(c,"INSERT OR IGNORE INTO queries(kind,candidate,context,criterion,oracle_version) VALUES(?,?,?,?,?)",q.kind(),q.candidate(),q.context(),q.criterion(),q.oracleVersion());
            return Sql.number(c,"SELECT id FROM queries WHERE kind=? AND candidate=? AND context=? AND criterion=? AND oracle_version=?",q.kind(),q.candidate(),q.context(),q.criterion(),q.oracleVersion());
        });
    }
    public boolean record(long query,Observation o)throws SQLException{
        return Sql.transaction(c,()->{
            int inserted=Sql.update(c,"INSERT INTO observations(query_id,judgment,raw_answer,provenance,request_id,input_tokens,output_tokens,cost_micros,elapsed_ms) VALUES(?,?,?,?,?,?,?,?,?) ON CONFLICT(query_id) DO NOTHING",query,o.judgment().name(),o.raw(),o.provenance(),o.requestId(),o.inputTokens(),o.outputTokens(),o.costMicros(),o.elapsedMs());
            if(inserted==0&&!o.judgment().name().equals(Sql.string(c,"SELECT judgment FROM observations WHERE query_id=?",query)))throw new SQLException("Conflicting cached judgment; use a distinct oracle version or criterion");
            return inserted==1;
        });
    }
    public Optional<Judgment> judgment(long query)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT judgment FROM observations WHERE query_id=?",query);var r=p.executeQuery()){
            return r.next()?Optional.of(Judgment.valueOf(r.getString(1))):Optional.empty();
        }
    }
}
