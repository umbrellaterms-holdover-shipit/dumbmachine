package dumbmachine.learning;

import dumbmachine.corpus.Tokenizer;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

/** Refit between batches; select diverse probes without requiring more oracle calls. */
public final class ActiveScoring {
    private record Item(long candidate,long query,String surface,double oldReach,double cost){}
    private record Slot(String word,String context){}
    private final Connection c;
    public ActiveScoring(Connection c){this.c=c;}
    private static List<Slot> slots(String surface){
        var words=Tokenizer.tokenize(surface).stream().map(Tokenizer.Token::surface).toList();
        var out=new ArrayList<Slot>();
        for(int i=0;i<words.size();i++){
            var copy=new ArrayList<>(words);String word=copy.set(i,"<SLOT>");
            out.add(new Slot(word,String.join(" ",copy)));
        }
        return out;
    }
    public void refresh(long experiment)throws SQLException{
        var committee=new CommitteeStore(c).load(experiment);
        String version=Sql.string(c,"SELECT oracle_version FROM oracle_configs WHERE experiment_id=?",experiment);
        String criterion=version.startsWith("fake/")?"synthetic-demo-v1":"natural-english-v1";
        var cells=new ArrayList<SparseMembership.Cell>();
        var contradictory=new HashSet<String>();
        var unique=new LinkedHashMap<String,SparseMembership.Cell>();
        // Same oracle/criterion; sentence judgments only. A slot cell is a full sentence
        // substitution in context, not a claim about a word's unconditional validity.
        try(var p=Sql.prepare(c,"SELECT q.candidate,o.judgment FROM queries q JOIN observations o ON o.query_id=q.id WHERE q.oracle_version=? AND q.criterion=? AND q.kind='composition' AND q.context='' AND o.judgment IN ('VALID','INVALID') ORDER BY o.id DESC LIMIT 5000",version,criterion);var r=p.executeQuery()){
            while(r.next()){
                boolean valid=r.getString(2).equals("VALID");
                for(var slot:slots(r.getString(1))){
                    if(unique.size()>=50000)break;
                    String key=slot.word()+"\u0000"+slot.context();
                    var value=new SparseMembership.Cell(slot.word(),slot.context(),valid);
                    var old=unique.putIfAbsent(key,value);
                    if(old!=null&&old.valid()!=valid)contradictory.add(key);
                }
            }
        }
        for(var e:unique.entrySet())if(!contradictory.contains(e.getKey()))cells.add(e.getValue());
        var model=new SparseMembership(cells,4,12,42);
        var items=new ArrayList<Item>();
        var reach=new HashMap<String,Integer>();
        try(var p=Sql.prepare(c,"SELECT ec.id,ec.query_id,q.candidate,ec.reach,ec.estimated_cost FROM experiment_candidates ec JOIN queries q ON q.id=ec.query_id WHERE ec.experiment_id=? AND ec.state='PENDING' AND NOT EXISTS(SELECT 1 FROM observations o WHERE o.query_id=ec.query_id) ORDER BY ec.id LIMIT 10000",experiment);var r=p.executeQuery()){
            while(r.next()){
                var x=new Item(r.getLong(1),r.getLong(2),r.getString(3),r.getDouble(4),r.getDouble(5));items.add(x);
                for(String context:slots(x.surface()).stream().map(Slot::context).distinct().toList())reach.merge(context,1,Integer::sum);
            }
        }
        for(var x:items){
            var score=committee.score(x.query());
            double entropy=0,support=0;int influence=1;
            var slots=slots(x.surface());
            for(var slot:slots){
                var estimate=model.estimate(slot.word(),slot.context());
                entropy+=estimate.uncertainty();support+=estimate.support();
                influence=Math.max(influence,reach.getOrDefault(slot.context(),1));
            }
            double n=Math.max(1,slots.size());
            double uncertainty=entropy/n;
            double exploration=1/Math.sqrt(1+support/n);
            // Positive exploration floor even when committee agrees. Reach is a bounded
            // proxy over the current pool, not a claim about total grammar productivity.
            double information=score.coverage()>0?.75*score.information()+.20*uncertainty+.05*exploration:.85*uncertainty+.15*exploration;
            double estimatedReach=Math.max(1,Math.min(100,Math.max(x.oldReach(),influence)));
            String reason=String.format(Locale.ROOT,"committee %.3f bits (coverage %.2f), slot uncertainty %.3f, support %.1f, pool reach %.0f",score.information(),score.coverage(),uncertainty,support/n,estimatedReach);
            Sql.update(c,"UPDATE experiment_candidates SET information=?,reach=?,reason=? WHERE id=?",information,estimatedReach,reason,x.candidate());
        }
    }
}
