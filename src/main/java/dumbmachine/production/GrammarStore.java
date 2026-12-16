package dumbmachine.production;

import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.List;

/** Create sealed snapshots atomically. Editing is always a new version. */
public final class GrammarStore {
    public enum State { VALID, INVALID, UNCERTAIN }
    public enum Basis { OBSERVED, INFERRED }
    public record Membership(long fragment,long color,State state,Basis basis,double confidence,String evidence){}
    public record Rule(String name,String clips,String provenance){}
    public record MembershipKey(long fragment,long color){}
    private final Connection c;
    public GrammarStore(Connection c){this.c=c;}
    public long root()throws SQLException{return Sql.number(c,"SELECT MIN(id) FROM grammar_versions");}
    public long color(String name,String description)throws SQLException{
        return Sql.transaction(c,()->colorInTransaction(name,description));
    }
    public long colorInTransaction(String name,String description)throws SQLException{
        if(name.isBlank())throw new IllegalArgumentException("Empty color");
        if(c.getAutoCommit())throw new SQLException("Transaction required");
        {
            Sql.update(c,"INSERT OR IGNORE INTO colors(name,description) VALUES(?,?)",name,description);
            if(!description.equals(Sql.string(c,"SELECT description FROM colors WHERE name=?",name)))
                throw new SQLException("Color name already has another definition; create a new color");
            return Sql.number(c,"SELECT id FROM colors WHERE name=?",name);
        }
    }
    public long fork(long parent,String label,List<Rule> additions,List<Long> removals,List<Membership> changes)throws SQLException{
        return Sql.transaction(c,()->forkInTransaction(parent,label,additions,removals,changes));
    }
    public long forkInTransaction(long parent,String label,List<Rule> additions,List<Long> removals,List<Membership> changes)throws SQLException{
        return forkInTransaction(parent,label,additions,removals,changes,List.of());
    }
    public long forkInTransaction(long parent,String label,List<Rule> additions,List<Long> removals,List<Membership> changes,List<MembershipKey> retractions)throws SQLException{
        if(c.getAutoCommit())throw new SQLException("Transaction required");
        {
            if(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",parent)!=1)throw new SQLException("Parent not sealed");
            long id=Sql.insert(c,"INSERT INTO grammar_versions(label) VALUES(?) RETURNING id",label);
            Sql.update(c,"INSERT INTO version_parents VALUES(?,?)",id,parent);
            Sql.update(c,"INSERT INTO version_productions SELECT ?,production_id FROM version_productions WHERE version_id=?",id,parent);
            Sql.update(c,"INSERT INTO version_memberships SELECT ?,fragment_id,color_id,state,basis,confidence,evidence FROM version_memberships WHERE version_id=?",id,parent);
            for(long removed:removals)Sql.update(c,"DELETE FROM version_productions WHERE version_id=? AND production_id=?",id,removed);
            for(var rule:additions){
                if(rule.name().isBlank()||rule.clips().isBlank())throw new SQLException("Empty rule");
                Sql.update(c,"INSERT OR IGNORE INTO productions(name,clips_text,provenance) VALUES(?,?,?)",rule.name(),rule.clips(),rule.provenance());
                long rid=Sql.number(c,"SELECT id FROM productions WHERE name=? AND clips_text=? AND provenance=?",rule.name(),rule.clips(),rule.provenance());
                Sql.update(c,"INSERT OR IGNORE INTO version_productions VALUES(?,?)",id,rid);
            }
            for(var key:retractions){
                if(Sql.update(c,"DELETE FROM version_memberships WHERE version_id=? AND fragment_id=? AND color_id=?",id,key.fragment(),key.color())!=1)
                    throw new IllegalArgumentException("Membership to retract is not present in parent: "+key);
            }
            for(var m:changes){
                if(retractions.contains(new MembershipKey(m.fragment(),m.color())))throw new IllegalArgumentException("Cannot add and retract the same membership in one patch");
                if(!Double.isFinite(m.confidence())||m.confidence()<0||m.confidence()>1)throw new SQLException("Invalid membership confidence");
                Sql.update(c,"INSERT INTO version_memberships VALUES(?,?,?,?,?,?,?) ON CONFLICT(version_id,fragment_id,color_id) DO UPDATE SET state=excluded.state,basis=excluded.basis,confidence=excluded.confidence,evidence=excluded.evidence",id,m.fragment(),m.color(),m.state().name(),m.basis().name(),m.confidence(),m.evidence());
            }
            Sql.update(c,"UPDATE grammar_versions SET sealed=1 WHERE id=?",id);
            return id;
        }
    }
    public String membership(long version,long fragment,long color)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT state FROM version_memberships WHERE version_id=? AND fragment_id=? AND color_id=?",version,fragment,color);var r=p.executeQuery()){
            return r.next()?r.getString(1):"UNKNOWN";
        }
    }
}
