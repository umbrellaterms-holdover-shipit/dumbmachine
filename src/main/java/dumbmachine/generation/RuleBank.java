package dumbmachine.generation;

import dumbmachine.clips.CompositionRule;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

/** Parses the executable rules of a sealed version into one ordered bank. Generation, recognition
 *  and completion all read the SAME rule representation from the SAME source (spec §3.3/§4); rules
 *  that are neither legacy binary CLIPS nor canonical sequence text are sealed typed-era artifacts
 *  from the retired engine and remain readable but are not executable on the unified surface. */
public final class RuleBank {
    public record Bank(List<CompositionRule> rules,Map<Long,CompositionRule> byId){
        public Bank{rules=List.copyOf(rules);byId=Map.copyOf(byId);}
    }
    private RuleBank(){}
    public static Bank load(Connection c,long version,Set<Long> excludedRules)throws SQLException{
        var rules=new ArrayList<CompositionRule>();
        var byId=new HashMap<Long,CompositionRule>();
        var names=new HashSet<String>();
        try(var p=Sql.prepare(c,"SELECT p.id,p.name,p.clips_text FROM productions p JOIN version_productions vp ON vp.production_id=p.id WHERE vp.version_id=? ORDER BY p.id",version);var rows=p.executeQuery()){
            while(rows.next()){
                if(!excludedRules.isEmpty()&&excludedRules.contains(rows.getLong(1)))continue;
                CompositionRule rule;
                try{rule=CompositionRule.parse(rows.getLong(1),rows.getString(2),rows.getString(3));}
                catch(IllegalArgumentException typedEraRule){
                    // Typed-era productions were retired with the rejected typed engine (Gate A).
                    // They stay readable in stored sealed versions but are not executable on the
                    // unified surface; they are never silently reinterpreted as English rules.
                    continue;
                }
                if(!names.add(rule.name()))throw new IllegalArgumentException("Duplicate rule name "+rule.name());
                rules.add(rule);byId.put(rule.id(),rule);
            }
        }
        if(rules.size()>128)throw new IllegalArgumentException("At most 128 rules in this execution slice");
        return new Bank(rules,byId);
    }
}