package dumbmachine.author;

import dumbmachine.persistence.Sql;
import java.sql.*;

public final class AuthorStore {
    private final Connection c;
    public AuthorStore(Connection c){this.c=c;}
    public record Run(long id,long parent,String model,String state,String prompt,String response,Long trial,String error,Long cost){}
    public long begin(long parent,String model,String prompt)throws SQLException{
        if(model.isBlank()||prompt.length()>64000||Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",parent)!=1)throw new IllegalArgumentException("Invalid author request");
        return Sql.insert(c,"INSERT INTO author_runs(parent_version,model,state,prompt) VALUES(?,?,'IN_FLIGHT',?) RETURNING id",parent,model,prompt);
    }
    /** Persist the prompt after the durable attempt identity was allocated (namespace exp-r<id>- is unique). */
    public void setPrompt(long id,String prompt)throws SQLException{
        if(prompt==null||prompt.length()>64000)throw new IllegalArgumentException("Oversized prompt");
        if(Sql.update(c,"UPDATE author_runs SET prompt=? WHERE id=? AND state='IN_FLIGHT'",prompt,id)!=1)throw new SQLException("Run is not in flight");
    }
    public void complete(long id,String response,Integer input,Integer output,Long cost,String request)throws SQLException{
        if(response==null||response.length()>64000)throw new IllegalArgumentException("Oversized or missing response");
        if(Sql.update(c,"UPDATE author_runs SET state='READY',response=?,input_tokens=?,output_tokens=?,cost_micros=?,request_id=? WHERE id=? AND state='IN_FLIGHT'",response,input,output,cost,request,id)!=1)throw new SQLException("Run is not in flight");
    }
    public void fail(long id,String error)throws SQLException{
        Sql.update(c,"UPDATE author_runs SET state='FAILED',error=? WHERE id=? AND state='IN_FLIGHT'",error,id);
    }
    public void fail(long id,Exception failure)throws SQLException{
        String reason=dumbmachine.oracle.ProviderDiagnostics.describe(failure);
        if(failure instanceof dumbmachine.oracle.ProviderDiagnostics.Failure f){
            var usage=f.usage();
            Sql.update(c,"UPDATE author_runs SET state='FAILED',error=?,input_tokens=?,output_tokens=?,cost_micros=?,request_id=? WHERE id=? AND state='IN_FLIGHT'",reason,usage.input(),usage.output(),usage.cost(),usage.requestId(),id);
        }else fail(id,reason);
    }
    public void reject(long id)throws SQLException{
        if(Sql.update(c,"UPDATE author_runs SET state='REJECTED' WHERE id=? AND state IN ('READY','STAGED')",id)!=1)throw new SQLException("Run cannot be rejected");
    }
    public Run get(long id)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT id,parent_version,model,state,prompt,response,trial_version,error,cost_micros FROM author_runs WHERE id=?",id);var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Unknown author run");
            return new Run(r.getLong(1),r.getLong(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getObject(7)==null?null:r.getLong(7),r.getString(8),r.getObject(9)==null?null:r.getLong(9));
        }
    }
    /** Author-proposal staging (spans/memberships/grammar patches) was retired with the AAC
     *  author-driven learning path (owner mandate 2026-12-19). {@code author_runs} remains the
     *  durable ledger for the rule-task path; the machine-owned rule staging gate arrives with the
     *  rule-task service and validates rule code only (CompositionRule.parse + worker re-validation). */
}
