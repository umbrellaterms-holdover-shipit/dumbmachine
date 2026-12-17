package dumbmachine.api;

import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

/** Durable idempotent operation record. Same ID and same request returns the existing status/result;
 *  same ID with a different request is a conflict. Resume is never a replay of paid calls. */
public final class OperationJournal {
    private final Connection c;
    public OperationJournal(Connection c){this.c=c;}

    public record Status(String operationId,String contractVersion,String requestHash,String state,
                         String resultJson,String detail,boolean retryable,boolean terminal){}

    public Status record(String operationId,String contractVersion,Object request)throws SQLException{
        Contract.requireVersion(contractVersion);
        if(operationId==null||operationId.isBlank()||operationId.length()>200)throw new IllegalArgumentException("Invalid operationId");
        String canonical=Contract.hashOf(request);
        String requestJson=Canonical.write(request);
        return Sql.transaction(c,()->{
            long existing=count(operationId);
            if(existing!=0){
                var current=get(operationId);
                if(!current.requestHash().equals(canonical))
                    throw new IllegalStateException("Operation "+operationId+" already exists with a different request");
                return status(operationId,current.contractVersion(),current.requestHash(),current.state(),current.resultJson(),current.detail());
            }
            Sql.update(c,"INSERT INTO contract_operations(operation_id,contract_version,request_hash,request_json,state) VALUES(?,?,?,?,'QUEUED')",
                operationId,contractVersion,canonical,requestJson);
            return status(operationId,contractVersion,canonical,Contract.States.QUEUED,null,null);
        });
    }
    private long count(String operationId)throws SQLException{return Sql.number(c,"SELECT COUNT(*) FROM contract_operations WHERE operation_id=?",operationId);}

    public Status get(String operationId)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT operation_id,contract_version,request_hash,state,result_json,detail FROM contract_operations WHERE operation_id=?",operationId);var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Unknown operation "+operationId);
            return status(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6));
        }
    }
    /** Guarded transition; terminal states are idempotent for the same result. */
    public Status transition(String operationId,String to,Object result,String detail,Set<String> from)throws SQLException{
        if(!Contract.States.ALL.contains(to))throw new IllegalArgumentException("Invalid state "+to);
        String resultJson=result==null?null:Canonical.write(result);
        return Sql.transaction(c,()->{
            var current=get(operationId);
            if(current.terminal()){
                if(Objects.equals(current.resultJson(),resultJson))return current;
                throw new IllegalStateException("Operation "+operationId+" is terminal ("+current.state()+")");
            }
            if(from!=null&&!from.contains(current.state()))throw new IllegalStateException("Illegal transition "+current.state()+"->"+to);
            Sql.update(c,"UPDATE contract_operations SET state=?,result_json=?,detail=?,updated_at=CURRENT_TIMESTAMP WHERE operation_id=?",
                to,resultJson,detail,operationId);
            return get(operationId);
        });
    }
    /** Replay a stored terminal result as a parsed map, or null when none is durable. */
    public Map<String,Object> storedResult(String operationId)throws SQLException{
        var current=get(operationId);
        if(current.terminal()&&current.resultJson()!=null)
            return (Map<String,Object>)dumbmachine.oracle.Json.parse(current.resultJson());
        return null;
    }
    /** Atomic claim: transitions QUEUED -> RUNNING only for the caller that recorded the operation.
     *  False means another party already claimed it or it is terminal (replay/admission decisions by caller). */
    public boolean claim(String operationId)throws SQLException{
        return Sql.transaction(c,()->Sql.update(c,"UPDATE contract_operations SET state='RUNNING',updated_at=CURRENT_TIMESTAMP WHERE operation_id=? AND state='QUEUED'",operationId)==1);
    }
    public Status started(String operationId)throws SQLException{
        return transition(operationId,Contract.States.RUNNING,null,null,Set.of(Contract.States.QUEUED,Contract.States.PAUSED,Contract.States.RUNNING));
    }
    public Status completed(String operationId,Object result)throws SQLException{
        return transition(operationId,Contract.States.COMPLETED,result,null,Set.of(Contract.States.RUNNING,Contract.States.QUEUED,Contract.States.PAUSED));
    }
    public Status rejected(String operationId,String detail)throws SQLException{
        return transition(operationId,Contract.States.REJECTED,null,detail,Set.of(Contract.States.QUEUED,Contract.States.RUNNING,Contract.States.PAUSED));
    }
    public Status blocked(String operationId,String detail)throws SQLException{
        return transition(operationId,Contract.States.BLOCKED,null,detail,Set.of(Contract.States.RUNNING,Contract.States.PAUSED,Contract.States.QUEUED));
    }
    public Status cancelled(String operationId)throws SQLException{
        return transition(operationId,Contract.States.CANCELLED,null,null,Set.of(Contract.States.QUEUED,Contract.States.RUNNING,Contract.States.PAUSED));
    }
    public List<Status> recent(int limit)throws SQLException{
        if(limit<1||limit>500)throw new IllegalArgumentException("Invalid limit");
        var out=new ArrayList<Status>();
        try(var p=Sql.prepare(c,"SELECT operation_id,contract_version,request_hash,state,result_json,detail FROM contract_operations ORDER BY id DESC LIMIT ?",limit);var r=p.executeQuery()){
            while(r.next())out.add(status(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6)));
        }
        return List.copyOf(out);
    }
    /** Status helper kept package-visible for tests. */
    static Status status(String operationId,String contractVersion,String requestHash,String state,String resultJson,String detail){
        boolean terminal=Contract.States.TERMINAL.contains(state);
        boolean retryable=(state.equals(Contract.States.QUEUED)||state.equals(Contract.States.PAUSED)||state.equals(Contract.States.BLOCKED))&&!terminal;
        return new Status(operationId,contractVersion,requestHash,state,resultJson,detail,retryable,terminal);
    }
}
