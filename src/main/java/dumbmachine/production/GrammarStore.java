package dumbmachine.production;

import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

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
    /** Resolve an existing color id by name, or -1 when absent. */
    public long colorBy(String name)throws SQLException{
        String id=Sql.stringOrNull(c,"SELECT id FROM colors WHERE name=?",name);
        return id==null?-1:Long.parseLong(id);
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
    public record Recombination(long trial,List<String> resolutions){}
    /** Explicit cross-lineage fork: recipient is the baseline, selected donor productions and memberships are
     *  carried with their IDs, both parents recorded, conflicts resolved explicitly (never a silent union). */
    public Recombination recombine(long recipient,long donor,Set<MembershipKey> selectedMemberships,Set<Long> selectedRules,String label)throws SQLException{
        return Sql.transaction(c,()->{
            if(recipient==donor)throw new IllegalArgumentException("Recipient and donor must differ");
            if(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",recipient)!=1)throw new SQLException("Recipient must be sealed");
            if(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",donor)!=1)throw new SQLException("Donor must be sealed");
            var resolutions=new ArrayList<String>();
            var recipientNames=new HashMap<String,Long>();
            try(var p=Sql.prepare(c,"SELECT p.id,p.name FROM productions p JOIN version_productions v ON v.production_id=p.id WHERE v.version_id=?",recipient);var r=p.executeQuery()){
                while(r.next())recipientNames.put(r.getString(2),r.getLong(1));
            }
            var carriedRules=new ArrayList<Long>();
            var requiredColors=new TreeSet<Long>();
            for(Long rid:selectedRules){
                if(Sql.number(c,"SELECT COUNT(*) FROM version_productions WHERE version_id=? AND production_id=?",donor,rid)!=1)
                    throw new SQLException("Selected rule does not belong to the donor");
                String name,clips;
                try(var p=Sql.prepare(c,"SELECT name,clips_text FROM productions WHERE id=?",rid);var r=p.executeQuery()){
                    if(!r.next())throw new SQLException("Unknown production");
                    name=r.getString(1);clips=r.getString(2);
                }
                var rule=dumbmachine.clips.CompositionRule.parse(rid,name,clips); // restricted CLIPS validation
                Long existing=recipientNames.get(name);
                if(existing!=null&&existing!=rid){
                    resolutions.add("rule '"+name+"' conflicts with recipient rule "+existing+"; skipped");
                    continue;
                }
                carriedRules.add(rid);
                requiredColors.addAll(rule.colors());
            }
            var carried=new ArrayList<Membership>();
            var seen=new HashSet<MembershipKey>();
            for(long color:requiredColors)copyDonor(c,donor,recipient,color,carried,resolutions,seen);
            for(var key:selectedMemberships)copyDonor(c,donor,recipient,key,carried,resolutions,seen);
            long trial=forkInTransaction(recipient,label,List.of(),List.of(),carried);
            for(long rid:carriedRules)Sql.update(c,"INSERT OR IGNORE INTO version_productions VALUES(?,?)",trial,rid);
            Sql.update(c,"INSERT INTO version_parents VALUES(?,?)",trial,donor);
            if(Sql.number(c,"SELECT COUNT(*) FROM version_productions WHERE version_id=?",trial)>128)throw new SQLException("Recombined trial exceeds the rule limit");
            String detail=resolutions.isEmpty()?"":String.join("; ",resolutions);
            long id=Sql.insert(c,"INSERT INTO recombinations(recipient_version,donor_version,trial_version,outcome,detail) VALUES(?,?,?,'PROPOSED',?) RETURNING id",recipient,donor,trial,detail);
            dumbmachine.telemetry.SessionTelemetry.event("recombination.proposed",Map.of("recombination",id,"recipient",recipient,"donor",donor,"trial",trial,"rules",carriedRules.size(),"memberships",carried.size(),"conflicts",resolutions.size()));
            return new Recombination(trial,List.copyOf(resolutions));
        });
    }
    public void decideRecombination(long id,String outcome,String detail)throws SQLException{
        if(!Set.of("ACCEPTED","REJECTED").contains(outcome))throw new IllegalArgumentException("Decide to ACCEPT or REJECT");
        Sql.transaction(c,()->{
            if(Sql.update(c,"UPDATE recombinations SET outcome=?,detail=COALESCE(?,detail) WHERE id=? AND outcome='PROPOSED'",outcome,detail,id)!=1)
                throw new SQLException("Recombination is not open for decision or was already decided");
            dumbmachine.telemetry.SessionTelemetry.event("recombination.decided",Map.of("recombination",id,"outcome",outcome));
            return null;
        });
    }
    /** Copy donor memberships (selected pair or whole color) into the carried patch, skipping incompatible assertions. */
    private static void copyDonor(Connection c,long donor,long recipient,Object selector,List<Membership> out,List<String> resolutions,Set<MembershipKey> seen)throws SQLException{
        String sql=selector instanceof MembershipKey k
            ? "SELECT fragment_id,color_id,state,basis,confidence,evidence FROM version_memberships WHERE version_id=? AND fragment_id=? AND color_id=?"
            : "SELECT fragment_id,color_id,state,basis,confidence,evidence FROM version_memberships WHERE version_id=? AND color_id=?";
        try(var p=Sql.prepare(c,sql,selector instanceof MembershipKey k?new Object[]{donor,k.fragment(),k.color()}:new Object[]{donor,selector});var r=p.executeQuery()){
            while(r.next()){
                long frag=r.getLong(1),col2=r.getLong(2);
                var key=new MembershipKey(frag,col2);
                if(!seen.add(key))continue;
                String donorState=r.getString(3);
                boolean conflicting=false;
                try(var q=Sql.prepare(c,"SELECT state,basis FROM version_memberships WHERE version_id=? AND fragment_id=? AND color_id=?",recipient,frag,col2);var rows=q.executeQuery()){
                    if(rows.next()&&(!rows.getString(1).equals(donorState)||!rows.getString(2).equals(r.getString(4))))conflicting=true;
                }
                if(conflicting){
                    resolutions.add("membership ("+frag+","+col2+") conflicts with the recipient; skipped");
                    continue;
                }
                String evidence=r.getString(6)+" | recombined from donor "+donor;
                out.add(new Membership(frag,col2,State.valueOf(donorState),Basis.valueOf(r.getString(4)),r.getDouble(5),evidence));
            }
        }
    }
}
