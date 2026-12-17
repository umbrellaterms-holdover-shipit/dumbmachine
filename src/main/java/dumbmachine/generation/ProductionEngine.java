package dumbmachine.generation;

import dumbmachine.clips.*;
import dumbmachine.fragments.Fragments;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.time.Duration;
import java.util.*;

/** Bounded typed production engine: rounds apply host-validated typed rules over a typed fact pool,
 *  materialize durable typed fragments and derivations, and collect artifacts of requested kinds.
 *  The legacy token surface remains handled by {@link Generator}; this engine is the same machinery,
 *  widened to typed intermediate structures, multiple inputs, links and typed outputs. */
public final class ProductionEngine {
    public record Item(long fragment,String kind,String name,long color){}
    public record Link(long from,long to,String label,long ruleId){}
    public record Output(String kind,String name,long fragment,long left,long right,long color,Long derivation,long[] chain){}
    public record Result(List<Output> outputs,List<Link> links,long firings,int derivations,boolean truncated,String status){}
    private record Node(long handle,long fragment,String kind,String name,Long derivation,int depth,Set<Long> colors,String trace){}
    private final Connection c;
    public ProductionEngine(Connection c){this.c=c;}

    public List<ProductionRule> typedRules(long version)throws SQLException{
        var out=new ArrayList<ProductionRule>();
        try(var p=Sql.prepare(c,"SELECT p.id,p.name,p.clips_text FROM productions p JOIN version_productions v ON v.production_id=p.id WHERE v.version_id=? ORDER BY p.id",version);var r=p.executeQuery()){
            while(r.next()){
                try{out.add(ProductionRule.parse(r.getLong(1),r.getString(2),r.getString(3)));}
                catch(IllegalArgumentException unsupportedRule){
                    // token-surface rules and other non-typed productions belong to their own engines
                }
            }
        }
        return List.copyOf(out);
    }
    public Result generate(long version,List<ProductionRule> rules,List<Item> inputs,Set<String> wantedKinds,
                           int pool,int maxDepth,int maxFirings,int maxResults,Duration timeout)throws Exception{
        if(rules.size()>128||inputs.size()>1000||pool<2||pool>96)throw new IllegalArgumentException("Engine bounds");
        if(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",version)!=1)throw new IllegalArgumentException("Unknown sealed grammar version");
        var byId=new HashMap<Long,ProductionRule>();
        for(var rule:rules)byId.put(rule.id(),rule);
        var fragments=new Fragments(c);
        var nodes=new LinkedHashMap<Long,Node>();
        long next=1;
        for(var input:inputs){
            int depth=(int)Sql.number(c,"SELECT depth FROM fragments WHERE id=?",input.fragment());
            nodes.put(next,new Node(next,input.fragment(),input.kind(),input.name(),null,depth,Set.of(input.color()),"Input "+input.kind()+":"+input.fragment()));
            next++;
        }
        var outputs=new ArrayList<Output>();
        var links=new ArrayList<Link>();
        var signatures=new HashSet<String>();
        long fired=0;
        boolean truncated=false;
        long deadline=System.nanoTime()+timeout.toNanos();
        for(int round=0;round<maxDepth&&!nodes.isEmpty()&&!rules.isEmpty()&&fired<maxFirings&&outputs.size()<maxResults;round++){
            if(Thread.currentThread().isInterrupted())throw new InterruptedException();
            long remaining=deadline-System.nanoTime();
            if(remaining<=0){truncated=true;break;}
            var active=new ArrayList<>(nodes.values());
            active.sort(Comparator.comparingInt(Node::depth).reversed());
            if(active.size()>pool){truncated=true;active=new ArrayList<>(active.subList(0,pool));}
            var facts=new ArrayList<TypedRunner.Fact>();
            for(var n:active)for(long color:n.colors().stream().sorted().toList())
                facts.add(new TypedRunner.Fact(n.handle(),n.kind(),n.name(),color));
            if(facts.size()>3000){truncated=true;facts=new ArrayList<>(facts.subList(0,3000));}
            var response=TypedRunner.run(rules,facts,(int)(maxFirings-fired),Duration.ofNanos(remaining));
            fired+=response.firings();truncated|=response.capped();
            int newCount=0;
            int derivations=0;
            for(var candidate:response.candidates()){
                var rule=byId.get(candidate.ruleId());
                long leftHandle=candidate.left(),rightHandle=candidate.right();
                var a=nodes.get(leftHandle);var b=nodes.get(rightHandle);
                if(a==null||b==null||rule==null)continue;
                if(leftHandle==rightHandle||a.fragment()==b.fragment())continue; // no self-composition
                if(!a.kind().equals(rule.leftKind())||!b.kind().equals(rule.rightKind())||candidate.color()!=rule.outColor())
                    throw new IllegalStateException("Invalid typed worker candidate");
                int depth=Math.max(a.depth(),b.depth())+1;
                if(depth>maxDepth)continue;
                String signature=rule.id()+":"+a.fragment()+":"+a.derivation()+":"+b.fragment()+":"+b.derivation()+":"+candidate.color();
                if(!signatures.add(signature))continue;
                long fragment=fragments.compose(candidate.outKind(),List.of(a.fragment(),b.fragment()));
                String outName=candidate.outName()==null||candidate.outName().equals("-")?null:candidate.outName();
                if(outName!=null)fragments.setName(fragment,outName);
                long derivation=record(version,rule.id(),fragment,signature,a.fragment(),a.derivation(),b.fragment(),b.derivation());
                derivations++;
                var node=new Node(next++,fragment,candidate.outKind(),outName,derivation,depth,Set.of(candidate.color()),
                    rule.name()+" -> "+candidate.outKind()+" ["+a.fragment()+","+b.fragment()+"]\n  "+a.trace().replace("\n","\n  ")+"\n  "+b.trace().replace("\n","\n  "));
                nodes.put(node.handle(),node);newCount++;
                int linkPos=0;
                for(var link:response.links()){
                    if(link.from()==leftHandle&&link.to()==rightHandle){
                        Sql.update(c,"INSERT OR IGNORE INTO typed_links(fragment_id,position,from_id,to_id,label) VALUES(?,?,?,?,?)",fragment,linkPos++,a.fragment(),b.fragment(),link.label());
                        links.add(new Link(a.fragment(),b.fragment(),link.label(),rule.id()));
                    }
                }
                if(wantedKinds.contains(candidate.outKind()))outputs.add(new Output(candidate.outKind(),outName,fragment,a.fragment(),b.fragment(),candidate.color(),derivation,new long[]{a.fragment(),b.fragment()}));
            }
            if(newCount==0)break;
        }
        if(outputs.size()>=maxResults||fired>=maxFirings)truncated=true;
        String status=outputs.isEmpty()?"No typed derivation within bounds (status for typed recognition)":"Generated typed artifacts; validity not yet judged";
        return new Result(List.copyOf(outputs),List.copyOf(links),fired,(int)Math.min(Integer.MAX_VALUE,Math.max(0,fired)),truncated,status);
    }
    private long record(long version,long rule,long fragment,String signature,long leftFragment,Long leftDerivation,
                        long rightFragment,Long rightDerivation)throws SQLException{
        return Sql.transaction(c,()->{
            Sql.update(c,"INSERT OR IGNORE INTO derivations(version_id,production_id,fragment_id,signature) VALUES(?,?,?,?)",version,rule,fragment,signature);
            long id=Sql.number(c,"SELECT id FROM derivations WHERE version_id=? AND signature=?",version,signature);
            Sql.update(c,"INSERT OR IGNORE INTO derivation_children VALUES(?,?,?,?)",id,0,leftFragment,leftDerivation);
            Sql.update(c,"INSERT OR IGNORE INTO derivation_children VALUES(?,?,?,?)",id,1,rightFragment,rightDerivation);
            return id;
        });
    }
}
