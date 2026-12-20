package dumbmachine.generation;

import dumbmachine.clips.*;
import dumbmachine.corpus.Tokenizer;
import dumbmachine.fragments.Fragments;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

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
    /** {@code observedSlots}/{@code predictedSlots} count the immediate slot bindings of the output's
     *  top composition that are filled by a seed (verified/provenance membership, basis OBSERVED/
     *  PROVENANCE) versus by a composed child (derived color, basis INFERRED — predicted compatibility
     *  from an executable color). A sentence output is admitted even when every slot is predicted; the
     *  basis is carried honestly (plan Section 7). */
    public record Output(long fragment,Long derivation,String surface,List<String> tokens,long color,String trace,
                         int observedSlots,int predictedSlots){}
    public record Result(List<Output> outputs,long firings,int candidates,int uniqueSurfaces,
                         long intermediateFragments,long reusedIntermediates,boolean truncated,String status){}
    /** material: exact output material for canonical sequence rules (literals concatenated
     *  byte-for-byte); null on legacy token-surface fragments whose surface renders from tokens. */
    private record Node(long handle,long fragment,Long derivation,List<String> tokens,int depth,Set<Long> colors,String trace,String material,int observedSlots,int predictedSlots,boolean inferredColor){}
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
        var bank=RuleBank.load(c,r.version(),excludedRules);
        var rules=bank.rules();var byId=bank.byId();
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
            seedNodes.add(new Node(next++,id,null,tokens,depth,Set.copyOf(membership.get(id)),"Seed "+id+": "+Tokenizer.render(tokens),null,0,0,false));
        }
        // Lazy executable color application (INTEGRATION_COMPLETION §2.C defect 7): classify eligible raw
        // fragments under the head's CLASSIFY rules so learned colors reach composition without
        // materializing memberships. The basis is carried honestly — an inferred-color leaf counts as a
        // predicted slot binding, never an auto-labeled observed one.
        boolean hasClassify=rules.stream().anyMatch(x->x.kind()==CompositionRule.Kind.CLASSIFY);
        if(hasClassify){
            var lazyMaterials=new LinkedHashMap<Long,String>();
            try(var p=Sql.prepare(c,"SELECT id,surface FROM fragments WHERE depth=0 AND token_count<=? AND id NOT IN (SELECT fragment_id FROM version_memberships WHERE version_id=? AND state='VALID') ORDER BY id LIMIT 512",r.maxTokens(),r.version());var rows=p.executeQuery()){
                while(rows.next()){long fid=rows.getLong(1);String surface=rows.getString(2);if(surface!=null&&!surface.isEmpty())lazyMaterials.put(fid,surface);}
            }
            if(!lazyMaterials.isEmpty()){
                try{
                    var derivedBy=new HashMap<Long,List<Long>>();
                    var cr=CompositionRunner.classify(rules,List.of(),lazyMaterials,Map.of(),derivedBy,1000,r.timeout());
                    var byColor=new HashMap<Long,Set<Long>>();
                    for(var d:cr.derived())byColor.computeIfAbsent(d.handle(),k->new LinkedHashSet<>()).add(d.color());
                    for(var e:lazyMaterials.entrySet()){
                        var colors=byColor.get(e.getKey());
                        if(colors==null||colors.isEmpty())continue;
                        long fid=e.getKey();
                        var tokens=fragments.tokens(fid);
                        int depth=(int)Sql.number(c,"SELECT depth FROM fragments WHERE id=?",fid);
                        seedNodes.add(new Node(next++,fid,null,tokens,depth,Set.copyOf(colors),"Inferred "+fid+": "+Tokenizer.render(tokens),null,0,0,true));
                    }
                }catch(Exception unavailable){/* classification unavailable -> honest no lazy reach */}
            }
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
                var rule=byId.get(candidate.production());
                if(rule==null||candidate.slots().size()!=rule.slotCount()||candidate.color()!=rule.output())throw new IllegalStateException("Invalid worker candidate");
                if(rule.binary()){
                    var a=nodes.get(candidate.slots().get(0));var b=nodes.get(candidate.slots().get(1));
                    if(a==null||b==null||!a.colors().contains(rule.left())||!b.colors().contains(rule.right()))throw new IllegalStateException("Invalid worker candidate");
                    int depth=Math.max(a.depth(),b.depth())+1;
                    if(depth>r.depth()||a.tokens().size()+b.tokens().size()>r.maxTokens())continue;
                    String signature=rule.id()+":"+a.fragment()+":"+a.derivation()+":"+b.fragment()+":"+b.derivation()+":"+candidate.color();
                    if(!signatures.add(signature))continue;
                    if(a.derivation()!=null)reusedFragments.add(a.fragment());
                    if(b.derivation()!=null)reusedFragments.add(b.fragment());
                    long fragment=fragments.compose(List.of(a.fragment(),b.fragment()));
                    composedFragments.add(fragment);
                    long derivation=recordRaw(r.version(),rule.id(),fragment,signature,
                        Arrays.asList(a.fragment(),b.fragment()),Arrays.asList(a.derivation(),b.derivation()));
                    var tokens=new ArrayList<>(a.tokens());tokens.addAll(b.tokens());
                    int observed=(a.derivation()==null&&!a.inferredColor()?1:0)+(b.derivation()==null&&!b.inferredColor()?1:0);
                    var node=new Node(next++,fragment,derivation,List.copyOf(tokens),depth,Set.of(candidate.color()),
                        rule.name()+" -> "+Tokenizer.render(tokens)+"\n  "+a.trace().replace("\n","\n  ")+"\n  "+b.trace().replace("\n","\n  "),null,observed,2-observed,false);
                    nodes.put(node.handle(),node);newCount++;candidates++;
                    collect(node,r,outputs,surfaces);
                }else{
                    var binds=new ArrayList<Node>();
                    for(long h:candidate.slots()){
                        var n=nodes.get(h);
                        if(n==null)throw new IllegalStateException("Invalid worker candidate");
                        binds.add(n);
                    }
                    var slotColors=rule.slotColors();
                    for(int i=0;i<binds.size();i++)if(!binds.get(i).colors().contains(slotColors.get(i)))throw new IllegalStateException("Invalid worker candidate");
                    int depth=0,tokLen=0;
                    var tokens=new ArrayList<String>();
                    var children=new ArrayList<Long>();
                    var slotChildren=new ArrayList<Node>();
                    var childDerivations=new ArrayList<Long>();
                    var material=new StringBuilder();
                    int slotIdx=0;
                    for(var e:rule.elements()){
                        if(e instanceof CompositionRule.Literal lit){
                            children.add(fragments.literal(lit.material()));
                            childDerivations.add(null);
                            tokens.add(lit.material());material.append(lit.material());
                        }else{
                            var child=binds.get(slotIdx++);
                            children.add(child.fragment());slotChildren.add(child);
                            childDerivations.add(child.derivation());
                            tokens.addAll(child.tokens());
                            material.append(child.material()!=null?child.material():Tokenizer.render(child.tokens()));
                            depth=Math.max(depth,child.depth());
                        }
                    }
                    depth+=1;
                    tokLen=tokens.size();
                    if(depth>r.depth()||tokLen>r.maxTokens())continue;
                    String signature=rule.id()+":"+children.stream().map(String::valueOf).collect(Collectors.joining(","))
                        +":"+slotChildren.stream().map(n->n.derivation()!=null?String.valueOf(n.derivation()):"-").collect(Collectors.joining(","))
                        +":"+candidate.color();
                    if(!signatures.add(signature))continue;
                    for(var n:slotChildren)if(n.derivation()!=null)reusedFragments.add(n.fragment());
                    long fragment=fragments.composeMaterial(children,material.toString());
                    composedFragments.add(fragment);
                    long derivation=recordRaw(r.version(),rule.id(),fragment,signature,children,childDerivations);
                    var trace=new StringBuilder(rule.name()+" -> "+material);
                    for(var n:slotChildren)trace.append("\n  ").append(n.trace().replace("\n","\n  "));
                    int obs=0;for(var sc:slotChildren)if(sc.derivation()==null&&!sc.inferredColor())obs++;
                    var node=new Node(next++,fragment,derivation,List.copyOf(tokens),depth,Set.of(candidate.color()),trace.toString(),material.toString(),obs,slotChildren.size()-obs,false);
                    nodes.put(node.handle(),node);newCount++;candidates++;
                    collect(node,r,outputs,surfaces);
                }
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
        String surface=n.material()!=null?n.material():Tokenizer.render(n.tokens());
        surfaces.add(surface);
        if(results.size()<r.resultCap())results.putIfAbsent(surface,new Output(n.fragment(),n.derivation(),surface,n.tokens(),r.color()!=0?r.color():n.colors().stream().min(Long::compare).orElse(0L),n.trace(),n.observedSlots(),n.predictedSlots()));
    }
    /** Persist one derivation with position-keyed element children (literal fragments as leaves). */
    private long recordRaw(long version,long rule,long fragment,String signature,
                           java.util.List<Long> childFragments,java.util.List<Long> childDerivations)throws SQLException{
        return Sql.transaction(c,()->{
            Sql.update(c,"INSERT OR IGNORE INTO derivations(version_id,production_id,fragment_id,signature) VALUES(?,?,?,?)",version,rule,fragment,signature);
            long id=Sql.number(c,"SELECT id FROM derivations WHERE version_id=? AND signature=?",version,signature);
            for(int i=0;i<childFragments.size();i++){
                Sql.update(c,"INSERT OR IGNORE INTO derivation_children VALUES(?,?,?,?)",id,i,childFragments.get(i),childDerivations.get(i));
            }
            return id;
        });
    }
}