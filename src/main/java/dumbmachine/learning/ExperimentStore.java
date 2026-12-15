package dumbmachine.learning;

import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

/** Durable candidate pool; dispatch and reservation lifecycle belong to Wave 3. */
public final class ExperimentStore {
    public enum Game { WORD_COLOR, FRAGMENT_COLOR, SLOT, COMPOSITION, DISCRIMINATION, REFINEMENT, FRAGMENTATION, INTERACTION, COVERAGE }
    public enum Prediction { ALLOW, FORBID, UNKNOWN }
    public record Candidate(long id,long query,double information,double reach,double cost,String reason){}
    private final Connection c;
    public ExperimentStore(Connection c){this.c=c;}
    public long create(long version,Game game,long seed,int budget)throws SQLException{
        return Sql.insert(c,"INSERT INTO experiments(version_id,game,seed,budget) VALUES(?,?,?,?) RETURNING id",version,game.name(),seed,budget);
    }
    public long propose(long experiment,long query,double information,double reach,double cost,String reason)throws SQLException{
        if(!Double.isFinite(information)||!Double.isFinite(reach)||!Double.isFinite(cost)||information<0||reach<0||cost<=0)throw new IllegalArgumentException("Invalid score components");
        return Sql.transaction(c,()->{
            Sql.update(c,"INSERT OR IGNORE INTO experiment_candidates(experiment_id,query_id,information,reach,estimated_cost,reason) VALUES(?,?,?,?,?,?)",experiment,query,information,reach,cost,reason);
            return Sql.number(c,"SELECT id FROM experiment_candidates WHERE experiment_id=? AND query_id=?",experiment,query);
        });
    }
    public long hypothesis(long version,String label,String description)throws SQLException{
        return Sql.insert(c,"INSERT INTO hypotheses(version_id,label,state,weight,description) VALUES(?,?,'PROPOSED',1,?) RETURNING id",version,label,description);
    }
    public void predict(long candidate,long hypothesis,Prediction prediction)throws SQLException{
        Sql.update(c,"INSERT INTO candidate_predictions VALUES(?,?,?) ON CONFLICT(candidate_id,hypothesis_id) DO UPDATE SET prediction=excluded.prediction",candidate,hypothesis,prediction.name());
    }
    public List<Candidate> pending(long experiment,int limit)throws SQLException{
        if(limit<1)throw new IllegalArgumentException("Positive limit");
        List<Candidate> result=new ArrayList<>();
        try(var p=Sql.prepare(c,"SELECT c.id,c.query_id,c.information,c.reach,c.estimated_cost,c.reason FROM experiment_candidates c WHERE c.experiment_id=? AND c.state='PENDING' AND NOT EXISTS(SELECT 1 FROM observations o WHERE o.query_id=c.query_id) ORDER BY c.id LIMIT ?",experiment,limit);var r=p.executeQuery()){
            while(r.next())result.add(new Candidate(r.getLong(1),r.getLong(2),r.getDouble(3),r.getDouble(4),r.getDouble(5),r.getString(6)));
        }
        return List.copyOf(result);
    }
}
