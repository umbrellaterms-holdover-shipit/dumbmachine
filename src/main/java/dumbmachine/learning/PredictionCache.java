package dumbmachine.learning;

import dumbmachine.clips.CompositionRule;
import dumbmachine.clips.CompositionRunner;
import dumbmachine.persistence.Sql;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.*;
import java.time.Duration;
import java.util.*;

/** Lazy cache of derived color facts from executable CLASSIFY rules (plan Section 2.4).
 *  Predictions are INFERRED, never evidence: absent rows are UNKNOWN (never a label), and a
 *  rule-derived prediction is an experimentation candidate, never an expected label.
 *  Every read is keyed by context_key + version_id + rules_hash (the exact immutable rule-set
 *  identity the facts were derived under); a rules_hash change therefore never serves stale
 *  predictions, and {@link #invalidate} purges stale-hash rows explicitly. No eager
 *  classification: facts are derived only for the fragment candidates requested here. */
public final class PredictionCache {
    public record Derived(long fragmentId,long colorId,long productionId,CompositionRunner.Basis basis,double confidence){}
    public record Prediction(long fragmentId,long colorId,CompositionRunner.Basis basis,double confidence){}

    private final Connection c;
    public PredictionCache(Connection c){this.c=c;}

    /** Exact immutable identity of a rule set, in deterministic rule-id order. Any change to the
     *  rule set (accepted/competing/refined rule) changes the hash and invalidates the cache. */
    public static String rulesHash(List<CompositionRule> rules){
        var sorted=new ArrayList<>(rules);
        sorted.sort(Comparator.comparingLong(CompositionRule::id));
        try{
            var md=MessageDigest.getInstance("SHA-256");
            for(var r:sorted)md.update((r.id()+"|"+r.kind().name()+"|"+r.encode()+"\n").getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(md.digest());
        }catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }

    /** Prediction status for a (fragment,color) pair from cached/derived rows. Empty = UNKNOWN:
     *  a missing derivation is not nonmembership (confirmed by the status enum). */
    public static MembershipSource statusOf(List<Prediction> rows){
        return rows.isEmpty()?MembershipSource.UNKNOWN:MembershipSource.INFERRED;
    }

    /** Lazily classify one fragment under the given rule set and version, then store the derived
     *  facts in the cache. Observed (non-INVALID) memberships of the fragment under the version
     *  are supplied as color facts; observed INVALID evidence for a derived pair overrides the
     *  basis to EVIDENCE_CONFLICT (routes that pair to acquisition/recheck). Returns the derived
     *  facts; empty when the fragment matches no rule (UNKNOWN). */
    public List<Derived> classify(String contextKey,long versionId,String rulesHash,List<CompositionRule> rules,
                                  long fragmentId,String material,Map<Long,Double> ruleConfidence,
                                  Map<Long,List<Long>> derivedBy,int cap,Duration timeout)throws SQLException,IOException,InterruptedException{
        if(contextKey==null||contextKey.isBlank())throw new IllegalArgumentException("Context key required");
        if(rulesHash==null||rulesHash.isBlank())throw new IllegalArgumentException("Rules hash required");
        var facts=observedFacts(versionId,fragmentId);
        var cr=CompositionRunner.classify(rules,facts,Map.of(fragmentId,material),ruleConfidence,derivedBy,cap,timeout);
        var out=new ArrayList<Derived>();
        for(var d:cr.derived()){
            CompositionRunner.Basis basis=d.basis();
            double confidence=d.confidence();
            if(isObservedInvalid(versionId,fragmentId,d.color())){
                basis=CompositionRunner.Basis.EVIDENCE_CONFLICT;
                confidence*=0.5;
            }
            out.add(new Derived(fragmentId,d.color(),d.production(),basis,confidence));
        }
        store(contextKey,versionId,rulesHash,List.copyOf(out));
        return List.copyOf(out);
    }

    /** Cached derived facts for one fragment under an exact context+version+rules_hash key.
     *  Rows under any other hash (stale rule set) are never served. */
    public List<Prediction> predictions(String contextKey,long versionId,String rulesHash,long fragmentId)throws SQLException{
        var out=new ArrayList<Prediction>();
        try(var p=Sql.prepare(c,"SELECT fragment_id,color_id,basis,confidence FROM dm_v2_predictions WHERE context_key=? AND version_id=? AND rules_hash=? AND fragment_id=?",contextKey,versionId,rulesHash,fragmentId);var r=p.executeQuery()){
            while(r.next())out.add(new Prediction(r.getLong(1),r.getLong(2),CompositionRunner.Basis.valueOf(r.getString(3)),r.getDouble(4)));
        }
        return List.copyOf(out);
    }

    /** Invalidate cached predictions for a context+version whose rules set changed: purge rows
     *  derived under any hash other than the current one. Old rows stay in quarantine-equivalent
     *  history only if re-hashed; here they are removed so a changed rule set can never be
     *  confused with its predecessor. */
    public int invalidate(String contextKey,long versionId,String currentHash)throws SQLException{
        return Sql.update(c,"DELETE FROM dm_v2_predictions WHERE context_key=? AND version_id=? AND rules_hash<>?",contextKey,versionId,currentHash);
    }
    /** Invalidate every cached prediction of a context+version (context reset / version change). */
    public int invalidateAll(String contextKey,long versionId)throws SQLException{
        return Sql.update(c,"DELETE FROM dm_v2_predictions WHERE context_key=? AND version_id=?",contextKey,versionId);
    }

    private void store(String contextKey,long versionId,String rulesHash,List<Derived> derived)throws SQLException{
        if(derived.isEmpty())return; // absent row = UNKNOWN; nothing to cache
        Sql.transaction(c,()->{
            // Dedupe by (fragment,color): RULE_ALTERNATIVE rows share basis and confidence.
            var seen=new HashSet<Long>();
            for(var d:derived){
                if(!seen.add(d.colorId()))continue;
                Sql.update(c,"""
                    INSERT INTO dm_v2_predictions(context_key,version_id,rules_hash,fragment_id,color_id,basis,confidence)
                    VALUES(?,?,?,?,?,?,?)
                    ON CONFLICT(context_key,version_id,rules_hash,fragment_id,color_id)
                    DO UPDATE SET basis=excluded.basis,confidence=excluded.confidence
                    """,contextKey,versionId,rulesHash,d.fragmentId(),d.colorId(),d.basis().name(),d.confidence());
            }
            return null;
        });
    }

    private List<CompositionRunner.Fact> observedFacts(long versionId,long fragmentId)throws SQLException{
        var out=new ArrayList<CompositionRunner.Fact>();
        try(var p=Sql.prepare(c,"SELECT color_id FROM version_memberships WHERE version_id=? AND fragment_id=? AND state<>'INVALID'",versionId,fragmentId);var r=p.executeQuery()){
            while(r.next())out.add(new CompositionRunner.Fact(fragmentId,r.getLong(1)));
        }
        return List.copyOf(out);
    }
    private boolean isObservedInvalid(long versionId,long fragmentId,long colorId)throws SQLException{
        return Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=? AND fragment_id=? AND color_id=? AND state='INVALID' AND basis='OBSERVED'",versionId,fragmentId,colorId)!=0;
    }
}
