package dumbmachine.constraints;

import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

/** Machine-owned grammar/constraint mining (plan §5.1, reference {@code grammar.py}
 *  {@code GrammarMiner.mine/_openness}): scans the context's observed query partitions and
 *  marks a one-hole query **open** when it shows at least one non-provenance VALID substitution
 *  and at least two binary (VALID/INVALID) observations — the generous "supported" predicate of
 *  the reference. Open queries become rule-target candidates; their observed edges are written
 *  to {@code dm_v2_constraints} (observed edges only — never INFERRED, never UNKNOWN). Zero-oracle
 *  by construction. */
public final class GrammarMiner {
    public record OpenQuery(long queryId,long sentenceId,int alternativeValid,int provenanceValid,
                            int invalid,int uncertain,int binarySupport){}
    public record Summary(int queriesExamined,int queriesOpen,int constraints,int created,int updated){
        public int oracleJudgments(){return 0;} // mining is invariantly zero-oracle
    }
    private final Connection c;
    public GrammarMiner(Connection c){this.c=c;}

    /** Mine the context's queries for open slots; persist observed edges as constraints. */
    public Summary mine(String contextKey)throws SQLException{
        int examined=0,open=0,created=0,updated=0,constraints=0;
        try(var p=Sql.prepare(c,"""
            SELECT q.id, o.query_id,
                   SUM(CASE WHEN o.judgment='VALID' AND o.source<>'PROVENANCE' THEN 1 ELSE 0 END) alternative_valid,
                   SUM(CASE WHEN o.judgment='VALID' AND o.source='PROVENANCE' THEN 1 ELSE 0 END) provenance_valid,
                   SUM(CASE WHEN o.judgment='INVALID' THEN 1 ELSE 0 END) invalid,
                   SUM(CASE WHEN o.judgment='UNCERTAIN' THEN 1 ELSE 0 END) uncertain,
                   SUM(CASE WHEN o.judgment IN ('VALID','INVALID') THEN 1 ELSE 0 END) binary_support
            FROM dm_v2_observations o JOIN dm_v2_queries q ON q.id=o.query_id
            WHERE o.context_key=?
            GROUP BY o.query_id ORDER BY binary_support DESC
            """,contextKey);var r=p.executeQuery()){
            while(r.next()){
                examined++;
                OpenQuery q=new OpenQuery(r.getLong(2),r.getLong(1),r.getInt(3),r.getInt(4),r.getInt(5),r.getInt(6),r.getInt(7));
                if(q.alternativeValid()<1||q.binarySupport()<2)continue;
                open++;
                constraints+=persistEdges(contextKey,q.queryId());
            }
        }
        return new Summary(examined,open,constraints,created,updated);
    }

    /** Write the query's observed edges as constraints (observed only). Returns rows written. */
    private int persistEdges(String contextKey,long queryId)throws SQLException{
        final int[] written={0};
        Sql.transaction(c,()->{
            try(var p=Sql.prepare(c,"SELECT fragment_id,judgment,source FROM dm_v2_observations WHERE context_key=? AND query_id=?",contextKey,queryId);var r=p.executeQuery()){
                while(r.next()){
                    String basis=switch(r.getString(3)){
                        case "PROVENANCE" -> "PROVENANCE";
                        case "HOLDOUT" -> "HOLDOUT";
                        default -> "ORACLE";
                    };
                    int n=Sql.update(c,"""
                        INSERT INTO dm_v2_constraints(context_key,query_id,fragment_id,judgment,basis)
                        VALUES(?,?,?,?,?)
                        ON CONFLICT(context_key,query_id,fragment_id)
                        DO UPDATE SET judgment=excluded.judgment,basis=excluded.basis
                        """,contextKey,queryId,r.getLong(1),r.getString(2),basis);
                    written[0]+=n;
                }
            }
            return null;
        });
        return written[0];
    }

    /** Open queries in the context for the current head (used by the rule-task pipeline). */
    public List<OpenQuery> openQueries(String contextKey)throws SQLException{
        var out=new ArrayList<OpenQuery>();
        try(var p=Sql.prepare(c,"""
            SELECT q.id, o.query_id,
                   SUM(CASE WHEN o.judgment='VALID' AND o.source<>'PROVENANCE' THEN 1 ELSE 0 END),
                   SUM(CASE WHEN o.judgment='VALID' AND o.source='PROVENANCE' THEN 1 ELSE 0 END),
                   SUM(CASE WHEN o.judgment='INVALID' THEN 1 ELSE 0 END),
                   SUM(CASE WHEN o.judgment='UNCERTAIN' THEN 1 ELSE 0 END),
                   SUM(CASE WHEN o.judgment IN ('VALID','INVALID') THEN 1 ELSE 0 END)
            FROM dm_v2_observations o JOIN dm_v2_queries q ON q.id=o.query_id
            WHERE o.context_key=? GROUP BY o.query_id
            """,contextKey);var r=p.executeQuery()){
            while(r.next()){
                OpenQuery q=new OpenQuery(r.getLong(2),r.getLong(1),r.getInt(3),r.getInt(4),r.getInt(5),r.getInt(6),r.getInt(7));
                if(q.alternativeValid()>=1&&q.binarySupport()>=2)out.add(q);
            }
        }
        return out;
    }
}