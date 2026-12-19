package dumbmachine.learning;

import dumbmachine.evaluation.Benchmark;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

/** Online materialization bridge (plan Section 7 / mandate Section 6): re-homes live Chat
 *  contributions into the active-learning sweep/rule-task path. Every eligible user contribution of
 *  a learner is materialized exactly once as a context-scoped {@code CONVERSATION}-origin
 *  {@link QueryStore} query in the current learning context, with the same dedupe/ordering the rest
 *  of the V2 path uses. Materializing an observed contribution is NOT validation: the oracle decides
 *  membership on an experiment (the sweep/rule-task), never automatically. UNKNOWN stays unknown.
 *  Zero oracle calls by construction.
 *  <p>Eligibility follows the online-acquisition contract (spec 7.1): every contribution — supported,
 *  unsupported (NONE), cancelled, failed or blocked — is an observation, never a validated membership;
 *  TEST/holdout material is excluded; text is kept byte-exact. A whole-material hole {@code (0,len)}
 *  makes the contribution itself the query surface, so the sweep can substitute candidate fragments
 *  into it.</p> */
public final class OnlineMaterializer {
    public record Result(int materialized, int deduplicated, int heldoutSkipped, List<Long> queryIds){
        public Result{queryIds=List.copyOf(queryIds);}
    }

    private final Connection c;
    private final QueryStore queries;
    public OnlineMaterializer(Connection c){this.c=c;this.queries=new QueryStore(c);}

    /** Materialize a learner's eligible live contributions as whole-material {@code CONVERSATION}
     *  queries in {@code contextKey}. Newest-first, distinct-by-exact-text, learner-scoped, heldout
     *  excluded; idempotent under the QueryStore UNIQUE key. Returns the query ids created (new or
     *  previously materialized) and the counts of deduplicated/heldout-skipped contributions. */
    public Result materialize(long learnerId,String contextKey,String criterion,String oracleVersion,
                              int limit,int slotMin,int slotMax)throws SQLException{
        if(learnerId<=0)throw new IllegalArgumentException("Learner required");
        if(contextKey==null||contextKey.isBlank())throw new IllegalArgumentException("Context key required");
        if(criterion==null||criterion.isBlank()||oracleVersion==null||oracleVersion.isBlank())
            throw new IllegalArgumentException("Criterion and oracle version required");
        var eligible=new ArrayList<Long>();
        var dedup=new HashSet<String>();
        int heldout=0;
        try(var p=Sql.prepare(c,"SELECT cm.id,cm.text FROM chat_messages cm JOIN conversations cv ON cv.id=cm.conversation_id WHERE cm.role='USER' AND cv.learner_id=? ORDER BY cm.id DESC LIMIT ?",learnerId,Math.max(64,limit*4));var r=p.executeQuery()){
            while(r.next()){
                String text=r.getString(2);
                if(text==null||text.isBlank()||text.length()>4096)continue;
                if(!dedup.add(text))continue;
                if(Benchmark.heldoutMaterial(c,text)){heldout++;continue;}
                eligible.add(r.getLong(1));
            }
        }
        java.util.Collections.reverse(eligible); // oldest-first for stable ordinals
        var ids=new ArrayList<Long>();
        int materialized=0;
        for(long msgId:eligible){
            if(ids.size()>=limit)break;
            String text=queries.originMaterial(QueryStore.OriginType.CONVERSATION,msgId);
            int len=text.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
            long qid=queries.create(contextKey,QueryStore.Kind.CANDIDATE,QueryStore.OriginType.CONVERSATION,msgId,
                0,len,slotMin,slotMax,criterion,oracleVersion);
            if(!ids.contains(qid))ids.add(qid);
            materialized++;
        }
        return new Result(materialized,eligible.size()-materialized,heldout,ids);
    }

    /** The query ids currently materialized for a learner's live contributions in a context. */
    public List<Long> materializedQueryIds(long learnerId,String contextKey)throws SQLException{
        var out=new ArrayList<Long>();
        if(learnerId<=0)return out;
        try(var p=Sql.prepare(c,"SELECT q.id FROM dm_v2_queries q JOIN chat_messages cm ON cm.id=q.origin_id JOIN conversations cv ON cv.id=cm.conversation_id WHERE q.context_key=? AND q.origin_type='CONVERSATION' AND cm.role='USER' AND cv.learner_id=? ORDER BY q.id",contextKey,learnerId);var r=p.executeQuery()){
            while(r.next())out.add(r.getLong(1));
        }
        return List.copyOf(out);
    }
}