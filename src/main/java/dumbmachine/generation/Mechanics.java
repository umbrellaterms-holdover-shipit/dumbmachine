package dumbmachine.generation;

import dumbmachine.clips.CompositionRule;
import dumbmachine.clips.CompositionRunner;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.time.Duration;
import java.util.*;

/** Recognition and completion: the two other directions of the ONE fragment/color/rule machine
 *  (spec §4). The same canonical {@link CompositionRule} elements, the same versioned membership
 *  store and the same quarantined CLIPS worker as generation; the host performs bounded
 *  span/chart search, exact material comparison and assembly, and keeps hypotheses distinct from
 *  verified membership, unknown/negative evidence distinct from insufficiency, and cancellation
 *  distinct throughout. These queries are read-only: recognizing or completing never writes
 *  fragments, derivations or memberships. */
public final class Mechanics {
    private final Connection c;
    public Mechanics(Connection c){this.c=c;}

    public record Bounds(int maxDepth,int maxSpans,int workerCap,int resultCap,Duration timeout,long seed){
        public Bounds{
            if(maxDepth<1||maxDepth>8||maxSpans<1||maxSpans>5000||workerCap<1||workerCap>1000||resultCap<1||resultCap>500
                ||timeout.isZero()||timeout.isNegative()||timeout.compareTo(Duration.ofMinutes(2))>0)
                throw new IllegalArgumentException("Invalid query bounds");
        }
    }
    public record Parse(int start,int end,long color,boolean verified,long production,List<Parse> children,String material){
        public Parse{children=List.copyOf(children);}
    }
    /** A candidate membership for an unfamiliar span: the production's other elements account for
     *  the remainder of the material, but this interval has no verified membership or derivation
     *  for the slot color. It is a hypothesis, not an automatic membership. */
    public record Hypothesis(int start,int end,long color,long production,String material){}
    public record RecognizeRequest(long version,String material,long targetColor,long targetProduction,Bounds bounds){
        public RecognizeRequest{ if(version<=0||material==null||material.isEmpty()||material.length()>4096||targetColor<0||targetProduction<0)throw new IllegalArgumentException("Invalid recognition request"); }
    }
    public record RecognizeResult(String status,List<Parse> fullCoverage,List<Hypothesis> hypotheses,int firings,boolean truncated,long elapsedMs){
        public RecognizeResult{fullCoverage=List.copyOf(fullCoverage);hypotheses=List.copyOf(hypotheses);}
    }
    public record CompleteRequest(long version,String prefix,long targetColor,long targetProduction,Bounds bounds){
        public CompleteRequest{ if(version<=0||prefix==null||prefix.length()>4096||targetColor<0||targetProduction<0)throw new IllegalArgumentException("Invalid completion request"); }
    }
    public record Completion(String material,Parse derivation,long color,long production){
        public Completion{ if(derivation==null)throw new IllegalArgumentException("Completion requires a derivation"); }
    }
    public record CompleteResult(String status,List<Completion> completions,int firings,boolean truncated,long elapsedMs){
        public CompleteResult{completions=List.copyOf(completions);}
    }

    public static final String STATUS_VERIFIED="VERIFIED",STATUS_HYPOTHESIS="HYPOTHESIS",STATUS_IMPOSSIBLE="IMPOSSIBLE",
        STATUS_INSUFFICIENTLY_BOUNDED="INSUFFICIENTLY_BOUNDED",STATUS_NONE="NONE",STATUS_SUPPORTED="SUPPORTED",
        STATUS_CANCELLED="CANCELLED";

    /** Byte-exact material reconstructed from a production derivation parse tree: the production's
     *  literal elements interleave the slot children in element order (exactly the persisted
     *  derivation layout), and membership leaves carry their exact stored surface. The
     *  reconstruction must equal the parse's own material or the derivation is not faithful. */
    public static String reconstructMaterial(Connection c,Parse p)throws SQLException{
        var sb=new StringBuilder();
        append(c,p,sb);
        if(!sb.toString().equals(p.material()))throw new IllegalStateException("derivation does not reconstruct its material");
        return sb.toString();
    }
    private static void append(Connection c,Parse p,StringBuilder sb)throws SQLException{
        if(p.children().isEmpty()){sb.append(p.material());return;}
        if(p.production()<=0)throw new IllegalStateException("composed derivation without a production");
        var rule=ruleById(c,p.production());
        int k=0;
        for(var e:rule.elements()){
            if(e instanceof CompositionRule.Literal lit)sb.append(lit.material());
            else append(c,p.children().get(k++),sb);
        }
        if(k!=p.children().size())throw new IllegalStateException("derivation children do not match the rule");
    }
    private static CompositionRule ruleById(Connection c,long id)throws SQLException{
        String name,clips;
        try(var p=Sql.prepare(c,"SELECT name,clips_text FROM productions WHERE id=?",id);var r=p.executeQuery()){
            if(!r.next())throw new IllegalStateException("Unknown production "+id);
            name=r.getString(1);clips=r.getString(2);
        }
        return CompositionRule.parse(id,name,clips);
    }

    public RecognizeResult recognize(RecognizeRequest req)throws Exception{
        long start=System.nanoTime();
        try{return recognizeInternal(req,start);}
        catch(Chart.Cancelled ce){return new RecognizeResult(STATUS_CANCELLED,List.of(),List.of(),0,false,(System.nanoTime()-start)/1_000_000);}
        catch(InterruptedException ie){return new RecognizeResult(STATUS_CANCELLED,List.of(),List.of(),0,false,(System.nanoTime()-start)/1_000_000);}
    }
    public CompleteResult complete(CompleteRequest req)throws Exception{
        long start=System.nanoTime();
        try{return completeInternal(req,start);}
        catch(Chart.Cancelled ce){return new CompleteResult(STATUS_CANCELLED,List.of(),0,false,(System.nanoTime()-start)/1_000_000);}
        catch(InterruptedException ie){return new CompleteResult(STATUS_CANCELLED,List.of(),0,false,(System.nanoTime()-start)/1_000_000);}
    }

    private RecognizeResult recognizeInternal(RecognizeRequest req,long start)throws Exception{
        long telemetryStart=System.nanoTime();
        if(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",req.version())!=1)throw new IllegalArgumentException("Unknown grammar version");
        dumbmachine.telemetry.SessionTelemetry.event("recognition.start",Map.of("version",req.version(),"material",req.material(),"targetColor",req.targetColor(),"targetProduction",req.targetProduction()));
        var bank=RuleBank.load(c,req.version(),Set.of());
        var chart=new Chart(c,req.version(),req.material(),bank,req.bounds());
        chart.run();
        boolean haveFull=chart.hasFullCoverage();
        var full=chart.fullCoverage(req.targetColor(),req.targetProduction());
        List<Hypothesis> hypotheses=List.of();
        if(!haveFull&&!chart.truncated)hypotheses=chart.hypotheses();
        String status=haveFull?STATUS_VERIFIED:(chart.truncated?STATUS_INSUFFICIENTLY_BOUNDED:(!hypotheses.isEmpty()?STATUS_HYPOTHESIS:STATUS_IMPOSSIBLE));
        dumbmachine.telemetry.SessionTelemetry.event("recognition.result",Map.of("version",req.version(),"status",status,"firings",chart.firings,"fullCoverage",full.size(),"hypotheses",hypotheses.size(),"truncated",chart.truncated,"elapsedMs",(System.nanoTime()-telemetryStart)/1_000_000));
        return new RecognizeResult(status,full,hypotheses,chart.firings,chart.truncated,(System.nanoTime()-start)/1_000_000);
    }

    private CompleteResult completeInternal(CompleteRequest req,long start)throws Exception{
        long telemetryStart=System.nanoTime();
        if(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",req.version())!=1)throw new IllegalArgumentException("Unknown grammar version");
        dumbmachine.telemetry.SessionTelemetry.event("completion.start",Map.of("version",req.version(),"prefix",req.prefix(),"targetColor",req.targetColor(),"targetProduction",req.targetProduction()));
        var bank=RuleBank.load(c,req.version(),Set.of());
        var bounds=req.bounds();
        String prefix=req.prefix();
        var prefixChart=new Chart(c,req.version(),prefix,bank,bounds);
        prefixChart.run();
        var reservoir=loadReservoir(req.version(),bounds);
        var fills=new Fills(bank,reservoir,bounds);
        int routeCap=Math.min(bounds.maxSpans(),bounds.resultCap()*8);
        var routes=new ArrayList<Route>();
        for(var rule:bank.rules()){
            if(routes.size()>=routeCap)break;
            if(rule.slotCount()==0){
                if(elementsConcat(rule).startsWith(prefix))routes.add(new Route(rule,List.of()));
            }else{
                dfsRoute(rule,0,0,false,new ArrayList<>(),routes,routeCap,prefixChart,fills);
            }
        }
        boolean truncated=prefixChart.truncated||reservoir.truncated||fills.truncated;
        var completions=new LinkedHashMap<String,Completion>();
        for(var route:routes){
            if(completions.size()>=bounds.resultCap()){truncated=true;break;}
            var built=buildCompletion(route,prefix,req.targetColor(),req.targetProduction());
            if(built!=null)completions.putIfAbsent(built.material(),built);
        }
        var ordered=new ArrayList<>(completions.values());
        ordered.sort(Comparator.comparing(Completion::material));
        if(ordered.size()>bounds.resultCap()){
            truncated=true;
            ordered=new ArrayList<>(ordered.subList(0,bounds.resultCap()));
        }
        String status=ordered.isEmpty()?(truncated?STATUS_INSUFFICIENTLY_BOUNDED:STATUS_NONE):STATUS_SUPPORTED;
        dumbmachine.telemetry.SessionTelemetry.event("completion.result",Map.of("version",req.version(),"status",status,"completions",ordered.size(),"truncated",truncated,"firings",prefixChart.firings+fills.firings,"elapsedMs",(System.nanoTime()-telemetryStart)/1_000_000));
        return new CompleteResult(status,ordered,prefixChart.firings+fills.firings,truncated,(System.nanoTime()-start)/1_000_000);
    }

    // ------------------------------------------------------------------ recognition chart
    private record Span(int start,int end){}

    /** Bounded chart over exact material: stored memberships plus derived colors via CLIPS rounds.
     *  Hypotheses are created separately and never feed back as facts. Read-only. */
    private static final class Chart {
        private static final class Cancelled extends RuntimeException{}
        private final Connection c;
        private final long version;
        private final String material;
        private final RuleBank.Bank bank;
        private final Bounds bounds;
        private final List<CompositionRule> executable=new ArrayList<>();
        private final Map<Span,List<Parse>> parses=new LinkedHashMap<>();
        private final Set<String> dedupe=new HashSet<>();
        private final long deadline;
        private int parsesCount=0;
        private int firings=0;
        private boolean truncated=false;

        Chart(Connection c,long version,String material,RuleBank.Bank bank,Bounds bounds){
            this.c=c;this.version=version;this.material=material;this.bank=bank;this.bounds=bounds;
            this.deadline=System.nanoTime()+bounds.timeout().toNanos();
            for(var r:bank.rules())if(r.slotCount()>0)executable.add(r);
        }
        private static void checkCancel(){if(Thread.currentThread().isInterrupted())throw new Cancelled();}

        void run()throws Exception{
            checkCancel();
            loadKnown();
            for(var rule:bank.rules())if(rule.slotCount()==0)applyConstant(rule);
            boolean changed=true;
            int maxEntries=Math.max(1,bounds.maxSpans()*4);
            for(int round=0;round<bounds.maxDepth()&&changed;round++){
                if(System.nanoTime()>deadline){truncated=true;break;}
                checkCancel();
                var snap=snapshotFacts();
                if(snap.facts.isEmpty())break;
                long remaining=deadline-System.nanoTime();
                if(remaining<=0){truncated=true;break;}
                var response=CompositionRunner.run(executable,snap.facts,Math.min(bounds.workerCap(),bounds.resultCap()),Duration.ofNanos(remaining));
                firings+=response.firings();
                if(response.capped())truncated=true;
                int added=0;
                for(var cand:response.candidates()){
                    checkCancel();
                    if(parsesCount>=maxEntries){truncated=true;break;}
                    var rule=bank.byId().get(cand.production());
                    if(rule==null||cand.slots().size()!=rule.slotCount()||cand.color()!=rule.output())continue;
                    var placement=tile(rule,cand.slots(),snap);
                    if(placement==null)continue;
                    if(add(new Parse(placement.start,placement.end,rule.output(),true,rule.id(),
                        placement.children,material.substring(placement.start,placement.end))))added++;
                }
                changed=added>0;
            }
        }

        private void loadKnown()throws SQLException{
            Map<String,List<Long>> known=new HashMap<>();
            try(var p=Sql.prepare(c,"SELECT f.surface,m.color_id FROM version_memberships m JOIN fragments f ON f.id=m.fragment_id WHERE m.version_id=? AND m.state='VALID' ORDER BY f.surface,m.color_id",version);var r=p.executeQuery()){
                while(r.next())known.computeIfAbsent(r.getString(1),k->new ArrayList<>()).add(r.getLong(2));
            }
            int L=material.length();
            int maxEntries=Math.max(1,bounds.maxSpans()*4);
            for(int len=1;len<=L;len++){
                for(int s=0;s+len<=L;s++){
                    if(parsesCount>=maxEntries){truncated=true;return;}
                    var sub=material.substring(s,s+len);
                    var colors=known.get(sub);
                    if(colors==null)continue;
                    for(long color:colors){
                        if(parsesCount>=maxEntries){truncated=true;return;}
                        add(new Parse(s,s+len,color,true,0,List.of(),sub));
                    }
                }
            }
        }
        private void applyConstant(CompositionRule rule){
            if(elementsConcat(rule).equals(material))add(new Parse(0,material.length(),rule.output(),true,rule.id(),List.of(),material));
        }

        private record Snapshot(List<CompositionRunner.Fact> facts,Map<Long,int[]> spanByHandle,Map<Long,Long> colorByHandle){}
        private Snapshot snapshotFacts(){
            var entries=new ArrayList<Parse>();
            for(var list:parses.values())entries.addAll(list);
            entries.sort(Comparator.comparingInt((Parse p)->p.start()).thenComparingInt((Parse p)->p.end())
                .thenComparingLong(Parse::color).thenComparingLong(Parse::production));
            var facts=new ArrayList<CompositionRunner.Fact>();
            var span=new LinkedHashMap<Long,int[]>();
            var color=new LinkedHashMap<Long,Long>();
            int budget=Math.min(3000,entries.size());
            if(budget<entries.size())truncated=true;
            for(int i=0;i<budget;i++){
                var p=entries.get(i);
                long handle=i+1;
                facts.add(new CompositionRunner.Fact(handle,p.color()));
                span.put(handle,new int[]{p.start(),p.end()});
                color.put(handle,p.color());
            }
            return new Snapshot(facts,span,color);
        }

        /** Host-side material comparison on top of the CLIPS color-combination candidates: the rule's
         *  literal elements must sit exactly in the gaps between the ordered binding spans. */
        private Placement tile(CompositionRule rule,List<Long> bindings,Snapshot snap){
            int k=bindings.size();
            if(k!=rule.slotCount())return null;
            var spans=new int[k][];
            var slotColors=rule.slotColors();
            for(int i=0;i<k;i++){
                int[] s=snap.spanByHandle.get(bindings.get(i));
                if(s==null)return null;
                Long hc=snap.colorByHandle.get(bindings.get(i));
                if(hc==null||hc.longValue()!=slotColors.get(i))return null;
                spans[i]=s;
            }
            var first=rule.elements().get(0);
            if(first instanceof CompositionRule.Slot){
                int pos=spans[0][0];
                var r=walk(rule,pos,spans);
                return r==null||r.end<=pos?null:new Placement(pos,r.end,r.children);
            }
            String lit=((CompositionRule.Literal)first).material();
            int attempts=0;
            for(int o=0;o+lit.length()<=material.length();o++){
                if(!material.regionMatches(o,lit,0,lit.length()))continue;
                if(++attempts>64)break;
                var r=walk(rule,o,spans);
                if(r!=null)return new Placement(o,r.end,r.children);
            }
            return null;
        }
        private record Placement(int start,int end,List<Parse> children){}
        private record Walk(int end,List<Parse> children){}
        private Walk walk(CompositionRule rule,int pos,int[][] spans){
            int slotIdx=0;
            var children=new ArrayList<Parse>();
            for(var e:rule.elements()){
                if(e instanceof CompositionRule.Literal lit){
                    int len=lit.material().length();
                    if(pos+len>material.length()||!material.regionMatches(pos,lit.material(),0,len))return null;
                    pos+=len;
                }else{
                    if(slotIdx>=spans.length||spans[slotIdx][0]!=pos)return null;
                    int end=spans[slotIdx][1];
                    var pp=parseAt(pos,end,((CompositionRule.Slot)e).color());
                    if(pp==null)return null;
                    children.add(pp);
                    pos=end;
                    slotIdx++;
                }
            }
            return slotIdx==spans.length?new Walk(pos,children):null;
        }
        private Parse parseAt(int start,int end,long color){
            var list=parses.get(new Span(start,end));
            if(list==null)return null;
            for(var p:list)if(p.color()==color)return p;
            return null;
        }

        boolean add(Parse p){
            if(!dedupe.add(keyOf(p)))return false;
            if(parsesCount>=Math.max(1,bounds.maxSpans()*4)){truncated=true;return false;}
            parses.computeIfAbsent(new Span(p.start(),p.end()),s->new ArrayList<>()).add(p);
            parsesCount++;
            return true;
        }
        private static String keyOf(Parse p){
            var sb=new StringBuilder().append(p.start()).append('-').append(p.end()).append('-').append(p.color()).append('-').append(p.production());
            for(var ch:p.children())sb.append('[').append(ch.start()).append(',').append(ch.end()).append(',').append(ch.color()).append(']');
            return sb.toString();
        }

        boolean hasFullCoverage(){
            var list=parses.get(new Span(0,material.length()));
            return list!=null&&!list.isEmpty();
        }
        List<Parse> fullCoverage(long targetColor,long targetProduction){
            var list=parses.get(new Span(0,material.length()));
            if(list==null)return List.of();
            var out=new ArrayList<Parse>();
            for(var p:list){
                if(targetColor>0&&p.color()!=targetColor)continue;
                if(targetProduction>0&&p.production()!=targetProduction)continue;
                out.add(p);
            }
            out.sort(Comparator.comparingLong(Parse::color));
            return List.copyOf(out);
        }
        boolean hasColor(int start,int end,long color){
            var list=parses.get(new Span(start,end));
            if(list==null)return false;
            for(var p:list)if(p.color()==color)return true;
            return false;
        }

        /** A new possible unknown span yields a candidate hypothesis (not membership): a placement of
         *  this production accounts for the whole material with at least one unmatched slot. */
        List<Hypothesis> hypotheses(){
            var out=new ArrayList<Hypothesis>();
            if(truncated)return out;
            for(var rule:bank.rules()){
                if(rule.slotCount()==0)continue;
                if(Thread.currentThread().isInterrupted())throw new Cancelled();
                dfsHyp(rule,0,0,new ArrayList<>(),out);
                if(out.size()>=bounds.maxSpans()){truncated=true;break;}
            }
            return List.copyOf(out);
        }
        private void dfsHyp(CompositionRule rule,int idx,int pos,List<int[]> hyps,List<Hypothesis> out){
            if(out.size()>=bounds.maxSpans())return;
            if(Thread.currentThread().isInterrupted())throw new Cancelled();
            if(idx==rule.elements().size()){
                if(pos==material.length()&&!hyps.isEmpty()){
                    for(var h:hyps)out.add(new Hypothesis(h[0],h[1],h[2],rule.id(),material.substring(h[0],h[1])));
                }
                return;
            }
            var e=rule.elements().get(idx);
            if(e instanceof CompositionRule.Literal lit){
                int len=lit.material().length();
                if(pos+len<=material.length()&&material.regionMatches(pos,lit.material(),0,len))dfsHyp(rule,idx+1,pos+len,hyps,out);
                return;
            }
            long color=((CompositionRule.Slot)e).color();
            for(int end=pos+1;end<=material.length();end++){
                if(hasColor(pos,end,color)){
                    dfsHyp(rule,idx+1,end,hyps,out);
                }else{
                    hyps.add(new int[]{pos,end,(int)color});
                    dfsHyp(rule,idx+1,end,hyps,out);
                    hyps.remove(hyps.size()-1);
                }
                if(out.size()>=bounds.maxSpans())return;
            }
        }
    }

    // ------------------------------------------------------------------ completion
    private record FragInfo(long color,long fragment,String surface){}
    private record Reservoir(List<FragInfo> all,TreeMap<Long,List<FragInfo>> byColor,boolean truncated){}
    private Reservoir loadReservoir(long version,Bounds bounds)throws SQLException{
        var byColor=new TreeMap<Long,List<FragInfo>>();
        var all=new ArrayList<FragInfo>();
        int rows=0;
        var saw=new HashSet<String>();
        try(var p=Sql.prepare(c,"SELECT f.id,f.surface,m.color_id FROM version_memberships m JOIN fragments f ON f.id=m.fragment_id WHERE m.version_id=? AND m.state='VALID' ORDER BY m.color_id,f.surface,f.id",version);var r=p.executeQuery()){
            while(r.next()){
                if(rows>=Math.max(1,bounds.maxSpans()*4))break;
                var list=byColor.get(r.getLong(3));
                if(list==null){list=new ArrayList<>();byColor.put(r.getLong(3),list);}
                String key=r.getLong(3)+"|"+r.getString(2);
                if(!saw.add(key))continue;                    // dedupe identical surface per color
                if(list.size()>=Math.max(8,bounds.resultCap()*2))continue;
                list.add(new FragInfo(r.getLong(3),r.getLong(1),r.getString(2)));
                all.add(new FragInfo(r.getLong(3),r.getLong(1),r.getString(2)));
                rows++;
            }
        }
        // Lazy executable color application (INTEGRATION_COMPLETION §2.C defect 7): classify eligible
        // raw fragments under the head's CLASSIFY rules so learned colors are available as completion
        // fills without materializing memberships. Bounded, honest inferred basis, zero oracle calls.
        boolean hasClassify;
        try(var chk=Sql.prepare(c,"SELECT COUNT(*) FROM version_productions v JOIN productions p ON p.id=v.production_id WHERE v.version_id=?",version);var cr=chk.executeQuery()){
            hasClassify=cr.next()&&cr.getInt(1)>0;
        }
        if(hasClassify){
            var bank=RuleBank.load(c,version,Set.of());
            if(bank.rules().stream().anyMatch(r->r.kind()==CompositionRule.Kind.CLASSIFY)){
                var lazyMaterials=new LinkedHashMap<Long,String>();
                try(var p=Sql.prepare(c,"SELECT id,surface FROM fragments WHERE depth=0 AND token_count<=64 AND id NOT IN (SELECT fragment_id FROM version_memberships WHERE version_id=? AND state='VALID') ORDER BY id LIMIT 256",version);var lazyRows=p.executeQuery()){
                    while(lazyRows.next()){long fid=lazyRows.getLong(1);String surface=lazyRows.getString(2);if(surface!=null&&!surface.isEmpty())lazyMaterials.put(fid,surface);}
                }
                if(!lazyMaterials.isEmpty()){
                    try{
                        var derivedBy=new HashMap<Long,List<Long>>();
                        var resp=CompositionRunner.classify(bank.rules(),List.of(),lazyMaterials,Map.of(),derivedBy,1000,bounds.timeout());
                        for(var d:resp.derived()){
                            String surface=lazyMaterials.get(d.handle());
                            if(surface==null)continue;
                            long color=d.color();
                            var list=byColor.get(color);
                            if(list==null){list=new ArrayList<>();byColor.put(color,list);}
                            String key=color+"|"+surface;
                            if(saw.add(key)){
                                if(list.size()<Math.max(8,bounds.resultCap()*2)){
                                    list.add(new FragInfo(color,d.handle(),surface));
                                    all.add(new FragInfo(color,d.handle(),surface));
                                    rows++;
                                }
                            }
                        }
                    }catch(Exception unavailable){/* classification unavailable -> honest no lazy fills */}
                }
            }
        }
        boolean truncated=rows>=Math.max(1,bounds.maxSpans()*4);
        return new Reservoir(List.copyOf(all),byColor,truncated);
    }

    private record Tree(long production,long color,String material,boolean literal,List<Tree> children){
        Tree{children=List.copyOf(children);}
        static Tree literal(String m){return new Tree(0,0,m,true,List.of());}
    }

    /** Bounded read-only derive machinery for completion fills: stored VALID memberships plus rule
     *  compositions assembled from the same CLIPS-worker candidates generation uses. */
    private final class Fills {
        private final RuleBank.Bank bank;
        private final List<CompositionRule> executable;
        private final Reservoir reservoir;
        private final Bounds bounds;
        private final Map<Long,List<Tree>> byColor=new HashMap<>();
        private final Set<String> derivedKeys=new HashSet<>();
        private int firings=0;
        private boolean truncated=false;
        private boolean built=false;
        private static final int FILLS_DEPTH=3;

        Fills(RuleBank.Bank bank,Reservoir reservoir,Bounds bounds){
            this.bank=bank;this.reservoir=reservoir;this.bounds=bounds;
            this.executable=new ArrayList<>();
            for(var r:bank.rules())if(r.slotCount()>0)executable.add(r);
        }
        boolean truncated(){return truncated;}
        int firings(){return firings;}

        List<Tree> color(long color)throws Exception{
            build();
            return byColor.getOrDefault(color,List.of());
        }
        private void build()throws Exception{
            if(built)return;
            built=true;
            var random=new Random(bounds.seed());
            var leaves=new TreeMap<Long,List<Tree>>();
            for(var entry:reservoir.byColor().entrySet()){
                var list=new ArrayList<Tree>();
                for(var f:entry.getValue())list.add(new Tree(0,f.color(),f.surface(),false,List.of()));
                Collections.shuffle(list,random);
                leaves.put(entry.getKey(),list);
            }
            var byHandle=new HashMap<Long,Tree>();
            var facts=new ArrayList<CompositionRunner.Fact>();
            long next=1;
            for(var entry:leaves.entrySet()){
                for(var t:entry.getValue()){
                    byHandle.put(next,t);
                    facts.add(new CompositionRunner.Fact(next++,t.color()));
                }
            }
            if(facts.size()>3000){truncated=true;facts=new ArrayList<>(facts.subList(0,3000));}
            var derived=new TreeMap<Long,List<Tree>>();
            long deadline=System.nanoTime()+bounds.timeout().toNanos();
            int maxFills=Math.max(1,bounds.resultCap()*8);
            for(int round=0;round<FILLS_DEPTH;round++){
                if(System.nanoTime()>deadline){truncated=true;break;}
                if(Thread.currentThread().isInterrupted())throw new Chart.Cancelled();
                if(facts.isEmpty()||executable.isEmpty())break;
                long remaining=deadline-System.nanoTime();
                if(remaining<=0){truncated=true;break;}
                var response=CompositionRunner.run(executable,facts,Math.min(bounds.workerCap(),Math.max(1,bounds.resultCap())),Duration.ofNanos(remaining));
                firings+=response.firings();
                if(response.capped())truncated=true;
                int added=0;
                for(var cand:response.candidates()){
                    if(total(derived)>=maxFills){truncated=true;break;}
                    if(Thread.currentThread().isInterrupted())throw new Chart.Cancelled();
                    var rule=bank.byId().get(cand.production());
                    if(rule==null||cand.slots().size()!=rule.slotCount()||cand.color()!=rule.output())continue;
                    var slotColors=rule.slotColors();
                    var children=new ArrayList<Tree>();
                    var material=new StringBuilder();
                    int slotIdx=0;boolean ok=true;
                    for(var e:rule.elements()){
                        if(e instanceof CompositionRule.Literal lit){children.add(Tree.literal(lit.material()));material.append(lit.material());}
                        else{
                            var bt=byHandle.get(cand.slots().get(slotIdx));
                            if(bt==null||bt.color()!=slotColors.get(slotIdx)){ok=false;break;}
                            children.add(bt);
                            material.append(bt.material());
                            slotIdx++;
                        }
                    }
                    if(!ok||slotIdx!=rule.slotCount()||material.length()==0||material.length()>4096)continue;
                    var t=new Tree(rule.id(),rule.output(),material.toString(),false,children);
                    String key=rule.id()+":"+material.toString();
                    if(!derivedKeys.add(key))continue;
                    derived.computeIfAbsent(rule.output(),k->new ArrayList<>()).add(t);
                    byHandle.put(++next,t);
                    facts.add(new CompositionRunner.Fact(next,t.color()));
                    added++;
                }
                if(added==0)break;
            }
            for(var rule:bank.rules()){
                if(rule.slotCount()!=0)continue;
                derived.computeIfAbsent(rule.output(),k->new ArrayList<>()).add(new Tree(rule.id(),rule.output(),elementsConcat(rule),false,List.of()));
            }
            var out=new LinkedHashMap<Long,List<Tree>>();
            for(var entry:leaves.entrySet()){
                var all=new ArrayList<>(entry.getValue());
                all.addAll(derived.getOrDefault(entry.getKey(),List.of()));
                out.put(entry.getKey(),List.copyOf(all));
            }
            for(var entry:derived.entrySet())if(!leaves.containsKey(entry.getKey()))out.put(entry.getKey(),List.copyOf(entry.getValue()));
            byColor.putAll(out);
        }
        private static int total(Map<Long,List<Tree>> d){int n=0;for(var l:d.values())n+=l.size();return n;}
    }

    // ------------------------------------------------------------------ completion routes
    private static String elementsConcat(CompositionRule rule){
        var sb=new StringBuilder();
        for(var e:rule.elements())sb.append(((CompositionRule.Literal)e).material());
        return sb.toString();
    }
    /** One slot binding per slot element in element order: consumed exactly inside the prefix
     *  (prefix Parse) or filled from the reservoir/derivations (fill Tree, spanning the boundary
     *  when crossed). */
    private record SlotBind(Parse prefix,Tree fill){}
    private record Route(CompositionRule rule,List<SlotBind> binds){
        Route{rule=rule;binds=List.copyOf(binds);}
    }

    private void dfsRoute(CompositionRule rule,int idx,int pos,boolean gap,List<SlotBind> binds,
                          List<Route> out,int routeCap,Chart prefixChart,Fills fills)throws Exception{
        if(out.size()>=routeCap)return;
        if(Thread.currentThread().isInterrupted())throw new Chart.Cancelled();
        int L=prefixChart.material.length();
        if(idx==rule.elements().size()){
            if(gap)out.add(new Route(rule,binds));
            return;
        }
        var e=rule.elements().get(idx);
        if(e instanceof CompositionRule.Literal lit){
            String t=lit.material();int len=t.length();
            if(gap||pos==L){
                pushLiteralRoute(rule,idx,pos,true,t,binds,out,routeCap,prefixChart,fills);
                return;
            }
            int n=Math.min(len,L-pos);
            if(!prefixChart.material.regionMatches(pos,t,0,n))return;
            if(n==len){
                dfsRoute(rule,idx+1,pos+len,false,binds,out,routeCap,prefixChart,fills);
            }else{
                // prefix ends inside this literal; its remainder starts the missing region
                dfsRoute(rule,idx+1,L,true,binds,out,routeCap,prefixChart,fills);
            }
            return;
        }
        long color=((CompositionRule.Slot)e).color();
        if(gap||pos==L){
            // missing region begins at this slot: all remaining elements are reservoir fills
            for(var f:fills.color(color)){
                binds.add(new SlotBind(null,f));
                dfsRoute(rule,idx+1,pos,true,binds,out,routeCap,prefixChart,fills);
                binds.remove(binds.size()-1);
            }
            return;
        }
        // exact consumption of verified prefix material for this slot
        for(var p:parsedSpans(prefixChart,pos,color)){
            binds.add(new SlotBind(p,null));
            dfsRoute(rule,idx+1,p.end(),false,binds,out,routeCap,prefixChart,fills);
            binds.remove(binds.size()-1);
        }
        // crossed boundary: a fill whose material starts with the remaining prefix
        String tail=prefixChart.material.substring(pos);
        for(var f:fills.color(color)){
            if(f.material().startsWith(tail)){
                binds.add(new SlotBind(null,f));
                dfsRoute(rule,idx+1,L,true,binds,out,routeCap,prefixChart,fills);
                binds.remove(binds.size()-1);
            }
        }
    }
    private void pushLiteralRoute(CompositionRule rule,int idx,int pos,boolean gap,String t,List<SlotBind> binds,
                                  List<Route> out,int routeCap,Chart prefixChart,Fills fills)throws Exception{
        // Literal elements do not bind slots; their material is assembled exactly by buildCompletion.
        dfsRoute(rule,idx+1,pos,gap,binds,out,routeCap,prefixChart,fills);
    }

    private static List<Parse> parsedSpans(Chart chart,int pos,long color){
        var out=new ArrayList<Parse>();
        String m=chart.material;
        for(int q=pos+1;q<=m.length();q++){
            var list=chart.parses.get(new Span(pos,q));
            if(list==null)continue;
            for(var p:list)if(p.color()==color)out.add(p);
        }
        return out;
    }

    private Completion buildCompletion(Route route,String prefix,long targetColor,long targetProduction){
        var rule=route.rule();
        var material=assemble(route,prefix);
        var derivation=derive(rule,route,material);
        if(targetColor>0&&rule.output()!=targetColor)return null;
        if(targetProduction>0&&rule.id()!=targetProduction)return null;
        return new Completion(material,derivation,rule.output(),rule.id());
    }

    private static String assemble(Route route,String prefix){
        var rule=route.rule();
        int L=prefix.length();
        var gap=new StringBuilder();
        int pos=0;
        boolean gapStarted=false;
        int k=0;
        for(var e:rule.elements()){
            if(e instanceof CompositionRule.Literal lit){
                int len=lit.material().length();
                if(!gapStarted){
                    if(pos==L){gapStarted=true;gap.append(lit.material());}
                    else if(pos+len<=L){pos+=len;}
                    else{gapStarted=true;gap.append(lit.material().substring(L-pos));}
                }else gap.append(lit.material());
            }else{
                var b=route.binds().get(k++);
                if(!gapStarted){
                    if(b.prefix()!=null){
                        pos=b.prefix().end();
                    }else{
                        // crossed boundary: prefix consumed part of this fill
                        gapStarted=true;
                        gap.append(b.fill().material().substring(L-pos));
                    }
                }else gap.append(b.fill().material());
            }
        }
        return prefix+gap;
    }

    private Parse derive(CompositionRule rule,Route route,String material){
        var children=new ArrayList<Parse>();
        int pos=0;
        int k=0;
        for(var e:rule.elements()){
            if(e instanceof CompositionRule.Literal lit){pos+=lit.material().length();continue;}
            var b=route.binds().get(k++);
            if(b.prefix()!=null){
                children.add(b.prefix());
                pos=b.prefix().end();
            }else{
                var pc=place(b.fill(),pos);
                if(pc!=null)children.add(pc);
                pos+=b.fill().material().length();
            }
        }
        return new Parse(0,material.length(),rule.output(),true,rule.id(),children,material);
    }
    private static Parse place(Tree t,int pos){
        if(t.literal())return null;
        int end=pos+t.material().length();
        var children=new ArrayList<Parse>();
        int p=pos;
        for(var ch:t.children()){
            var pc=place(ch,p);
            if(pc!=null)children.add(pc);
            p+=ch.material().length();
        }
        return new Parse(pos,end,t.color(),true,t.production(),children,t.material());
    }
}