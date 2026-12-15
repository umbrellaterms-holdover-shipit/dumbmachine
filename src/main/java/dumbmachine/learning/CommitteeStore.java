package dumbmachine.learning;

import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

/** Committee priors and predictions are persistent; posterior is derived from the observation cache. */
public final class CommitteeStore {
    private final Connection c;
    public CommitteeStore(Connection c){this.c=c;}
    public Committee load(long experiment)throws SQLException{
        var predictions=new LinkedHashMap<Long,Map<Long,Committee.Prediction>>();
        var priors=new LinkedHashMap<Long,Double>();
        try(var p=Sql.prepare(c,"SELECT h.id,h.weight,ec.query_id,cp.prediction FROM candidate_predictions cp JOIN hypotheses h ON h.id=cp.hypothesis_id JOIN experiment_candidates ec ON ec.id=cp.candidate_id WHERE ec.experiment_id=? AND h.state!='REJECTED' ORDER BY h.id,ec.id",experiment);var r=p.executeQuery()){
            while(r.next()){
                long id=r.getLong(1);priors.put(id,r.getDouble(2));
                predictions.computeIfAbsent(id,k->new LinkedHashMap<>()).put(r.getLong(3),Committee.Prediction.valueOf(r.getString(4)));
            }
        }
        var hypotheses=new ArrayList<Committee.Hypothesis>();
        for(var h:predictions.entrySet())hypotheses.add(new Committee.Hypothesis(h.getKey(),priors.get(h.getKey()),h.getValue()));
        var evidence=new LinkedHashMap<Long,EvidenceStore.Judgment>();
        try(var p=Sql.prepare(c,"SELECT ec.query_id,o.judgment FROM experiment_candidates ec JOIN observations o ON o.query_id=ec.query_id WHERE ec.experiment_id=? ORDER BY ec.id",experiment);var r=p.executeQuery()){
            while(r.next())evidence.put(r.getLong(1),EvidenceStore.Judgment.valueOf(r.getString(2)));
        }
        return new Committee(hypotheses,evidence,.08);
    }
    public void add(long experiment,String label,double prior,Map<Long,Committee.Prediction> predictions)throws SQLException{
        if(label.isBlank()||prior<=0||!Double.isFinite(prior)||predictions.isEmpty())throw new IllegalArgumentException("Invalid hypothesis");
        Sql.transaction(c,()->{
            long version=Sql.number(c,"SELECT version_id FROM experiments WHERE id=?",experiment);
            long id=Sql.insert(c,"INSERT INTO hypotheses(version_id,label,state,weight,description) VALUES(?,?,'PROPOSED',?,'experiment committee') RETURNING id",version,label,prior);
            for(var prediction:predictions.entrySet()){
                long candidate=Sql.number(c,"SELECT id FROM experiment_candidates WHERE experiment_id=? AND query_id=?",experiment,prediction.getKey());
                Sql.update(c,"INSERT INTO candidate_predictions VALUES(?,?,?)",candidate,id,prediction.getValue().name());
            }
            return null;
        });
    }
}
