package dumbmachine.generation;

import dumbmachine.clips.*;
import dumbmachine.corpus.Tokenizer;
import dumbmachine.fragments.Fragments;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.time.Duration;
import java.util.*;

public final class Generator {
    public record Request(long version,long seed,int pool,int depth,int minTokens,int maxTokens,int firingCap,int resultCap,
                          long color,List<String> required,Map<Integer,String> positions,Duration timeout){
        public Request{
            required=List.copyOf(required);positions=Map.copyOf(positions);
            if(version<=0||pool<2||pool>96||depth<1||depth>6||minTokens<1||maxTokens<minTokens||maxTokens>64||
                firingCap<1||firingCap>1000||resultCap<1||resultCap>500||color<0||timeout.isZero()||timeout.isNegative()||timeout.compareTo(Duration.ofMinutes(2))>0)
                throw new IllegalArgumentException("Invalid generation bounds");
            for(int p:positions.keySet())if(p<1||p>maxTokens)throw new IllegalArgumentException("Position outside length bounds");
        }
    }
    public record Output(long fragment,Long derivation,String surface,List<String> tokens,long color,String trace){}
    public record Result(List<Output> outputs,long firings,int candidates,int uniqueSurfaces,
                         long intermediateFragments,long reusedIntermediates,boolean truncated,String status){}
    private record Node(long handle,long fragment,Long derivation,List<String> tokens,int depth,Set<Long> colors,String trace){}
    private final Connection c;
    public Generator(Connection c){this.c=c;}
    public Result generate(Request r)throws Exception{
        return generate(r,Set.of(),false);
    }
    /** Ablation excludes rules without changing the sealed source version. */
    public Result generate(Request r,Set<Long> excludedRules,boolean composedOnly)throws Exception{
        long telemetryStart=System.nanoTime();
        dumbmachine.telemetry.SessionTelemetry.event("generation.start",Map.of("version",r.version(),"seed",r.seed(),"pool",r.pool(),"depth",r.depth(),"minTokens",r.minTokens(),"maxTokens",r.maxTokens(),"excludedRules",excludedRules,"composedOnly",composedOnly));
        if(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",r.version())!=1)throw new IllegalArgumentException("Unknown grammar version");
        var rules=new ArrayList<CompositionRule>();
        var byId=new HashMap<Long,CompositionRule>();
        var names=new HashSet<String>();
        try(var p=Sql.prepare(c,"SELECT p.id,p.name,p.clips_text FROM productions p JOIN version_productions vp ON vp.production_id=p.id WHERE vp.version_id=? ORDER BY p.id",r.version());var rows=p.executeQuery()){
            while(rows.next()){
                if(excludedRules.contains(rows.getLong(1)))continue;
                CompositionRule rule;
                try{rule=CompositionRule.parse(rows.getLong(1),rows.getString(2),rows.getString(3));}
                catch(IllegalArgumentException typedEraRule){
                    // Typed-era productions were retired with the rejected typed engine (Gate A).
                    // They stay readable in stored sealed versions but are not executable on the
                    // unified token surface; they are never silently reinterpreted as English rules.
                    continue;
                }
                if(!names.add(rule.name()))throw new IllegalArgumentException("Duplicate rule name "+rule.name());
                rules.add(rule);byId.put(rule.id(),rule);
            }
        }
        if(rules.size()>128)throw new IllegalArgumentException("At most 128 rules in this execution slice");
        var fragments=new Fragments(c);
        var membership=new LinkedHashMap<Long,Set<Long>>();
        // Bounded seed reservoir; required tokens get first priority within this reservoir.
        try(var p=Sql.prepare(c,"SELECT m.fragment_id,m.color_id FROM version_memberships m JOIN fragments f ON f.id=m.fragment_id WHERE m.version_id=? AND m.state='VALID' AND f.token_count<=? AND f.depth<=? ORDER BY m.fragment_id,m.color_id LIMIT 10000",r.version(),r.maxTokens(),r.depth());var rows=p.executeQuery()){
            while(rows.next())membership.computeIfAbsent(rows.getLong(1),k->new LinkedHashSet<>()).add(rows.getLong(2));
        }
        boolean truncated=membership.size()>r.pool()||membership.values().stream().mapToInt(Set::size).sum()>=10000;
        var random=new Random(r.seed());
        var ids=new ArrayList<>(membership.keySet());
        Collections.shuffle(ids,random);
        var seedNodes=new ArrayList<Node>();
        long next=1;
        for(long id:ids){
            var tokens=fragments.tokens(id);
            int depth=(int)Sql.number(c,"SELECT depth FROM fragments WHERE id=?",id);
            seedNodes.add(new Node(next++,id,null,tokens,depth,Set.copyOf(membership.get(id)),"Seed "+id+": "+Tokenizer.render(tokens)));
        }
        var wanted=new HashSet<>(r.required());wanted.addAll(r.positions().values());
        seedNodes.sort(Comparator.comparingInt((Node n)->(int)n.tokens().stream().filter(wanted::contains).count()).reversed());
        var nodes=new LinkedHashMap<Long,Node>();
        for(var n:seedNodes.subList(0,Math.min(r.pool(),seedNodes.size())))nodes.put(n.handle(),n);
        var outputs=new LinkedHashMap<String,Output>();
        var signatures=new HashSet<String>();
        var surfaces=new HashSet<String>();
        // Intermediate-fragment productivity (reported separately from completed-surface productivity):
        // composed fragments as distinct structures, plus those genuinely reused as inputs by a later composition.
        var composedFragments=new HashSet<Long>();
        var reusedFragments=new HashSet<Long>();
        long fired=0;
        int candidates=0;
        long deadline=System.nanoTime()+r.timeout().toNanos();
        if(!composedOnly)for(var n:nodes.values())collect(n,r,outputs,surfaces);
        for(int round=0;round<r.depth()&&!nodes.isEmpty()&&!rules.isEmpty()&&fired<r.firingCap()&&outputs.size()<r.resultCap();round++){
            if(Thread.currentThread().isInterrupted())throw new InterruptedException();
            long remaining=deadline-System.nanoTime();
            if(remaining<=0){truncated=true;break;}
            var active=new ArrayList<>(nodes.values());Collections.shuffle(active,random);
            // Newer/deeper fragments get precedence in the bounded pool.
            active.sort(Comparator.comparingInt(Node::depth).reversed());
            if(active.size()>r.pool()){truncated=true;active=new ArrayList<>(active.subList(0,r.pool()));}
            var facts=new ArrayList<CompositionRunner.Fact>();
            for(var n:active)for(long color:n.colors().stream().sorted().toList())facts.add(new CompositionRunner.Fact(n.handle(),color));
            if(facts.size()>3000){truncated=true;facts=new ArrayList<>(facts.subList(0,3000));}
            var response=CompositionRunner.run(rules,facts,(int)(r.firingCap()-fired),Duration.ofNanos(remaining));
            fired+=response.firings();truncated|=response.capped();
            int newCount=0;
            for(var candidate:response.candidates()){
                var a=nodes.get(candidate.left());var b=nodes.get(candidate.right());var rule=byId.get(candidate.production());
                if(a==null||b==null||rule==null||!a.colors().contains(rule.left())||!b.colors().contains(rule.right())||candidate.color()!=rule.output())throw new IllegalStateException("Invalid worker candidate");
                int depth=Math.max(a.depth(),b.depth())+1;
                if(depth>r.depth()||a.tokens().size()+b.tokens().size()>r.maxTokens())continue;
                String signature=rule.id()+":"+a.fragment()+":"+a.derivation()+":"+b.fragment()+":"+b.derivation()+":"+candidate.color();
                if(!signatures.add(signature))continue;
                if(a.derivation()!=null)reusedFragments.add(a.fragment());
                if(b.derivation()!=null)reusedFragments.add(b.fragment());
                long fragment=fragments.compose(List.of(a.fragment(),b.fragment()));
                composedFragments.add(fragment);
                long derivation=record(r.version(),rule.id(),fragment,signature,a,b);
                var tokens=new ArrayList<>(a.tokens());tokens.addAll(b.tokens());
                var node=new Node(next++,fragment,derivation,List.copyOf(tokens),depth,Set.of(candidate.color()),
                    rule.name()+" -> "+Tokenizer.render(tokens)+"\n  "+a.trace().replace("\n","\n  ")+"\n  "+b.trace().replace("\n","\n  "));
                nodes.put(node.handle(),node);newCount++;candidates++;
                collect(node,r,outputs,surfaces);
                if(outputs.size()>=r.resultCap()){truncated=true;break;}
            }
            if(newCount==0)break;
        }
        if(outputs.size()>=r.resultCap()||fired>=r.firingCap())truncated=true;
        dumbmachine.telemetry.SessionTelemetry.event("generation.result",Map.of("version",r.version(),"seed",r.seed(),"firings",fired,"derivations",candidates,"unique",surfaces.size(),"intermediateFragments",composedFragments.size(),"reusedIntermediates",reusedFragments.size(),"truncated",truncated,"elapsedMs",(System.nanoTime()-telemetryStart)/1_000_000));
        for(var output:outputs.values())dumbmachine.telemetry.SessionTelemetry.event("generation.output",Map.of("version",r.version(),"surface",output.surface(),"fragment",output.fragment(),"derived",output.derivation()!=null,"color",output.color()));
        return new Result(List.copyOf(outputs.values()),fired,candidates,surfaces.size(),
            composedFragments.size(),reusedFragments.size(),truncated,
            outputs.isEmpty()?"No match within bounded search (not evidence of invalidity)":"Generated locally; validity not yet judged");
    }
    private static void collect(Node n,Request r,Map<String,Output> results,Set<String> surfaces){
        if(n.tokens().size()<r.minTokens()||n.tokens().size()>r.maxTokens()||r.color()!=0&&!n.colors().contains(r.color()))return;
        var remaining=new ArrayList<>(n.tokens());
        for(String required:r.required())if(!remaining.remove(required))return;
        for(var p:r.positions().entrySet())if(p.getKey()>n.tokens().size()||!n.tokens().get(p.getKey()-1).equals(p.getValue()))return;
        String surface=Tokenizer.render(n.tokens());
        surfaces.add(surface);
        if(results.size()<r.resultCap())results.putIfAbsent(surface,new Output(n.fragment(),n.derivation(),surface,n.tokens(),r.color()!=0?r.color():n.colors().stream().min(Long::compare).orElse(0L),n.trace()));
    }
    private long record(long version,long rule,long fragment,String signature,Node a,Node b)throws SQLException{
        return Sql.transaction(c,()->{
            Sql.update(c,"INSERT OR IGNORE INTO derivations(version_id,production_id,fragment_id,signature) VALUES(?,?,?,?)",version,rule,fragment,signature);
            long id=Sql.number(c,"SELECT id FROM derivations WHERE version_id=? AND signature=?",version,signature);
            Sql.update(c,"INSERT OR IGNORE INTO derivation_children VALUES(?,?,?,?)",id,0,a.fragment(),a.derivation());
            Sql.update(c,"INSERT OR IGNORE INTO derivation_children VALUES(?,?,?,?)",id,1,b.fragment(),b.derivation());
            return id;
        });
    }
}
