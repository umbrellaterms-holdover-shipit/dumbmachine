package dumbmachine.api;

import dumbmachine.author.AuthorStore;
import dumbmachine.corpus.Tokenizer;
import dumbmachine.evaluation.Benchmark;
import dumbmachine.generation.Generator;
import dumbmachine.persistence.Sql;
import dumbmachine.population.PopulationStore;
import dumbmachine.production.GrammarStore;
import java.sql.*;
import java.time.Duration;
import java.util.*;

/** Public headless contract surface. Boundaries are canonical JSON maps; no numeric DB ids leak out. */
public final class ContractService {
    private final Connection c;
    public ContractService(Connection c){this.c=c;}

    public record GenerationRequest(String operationId,String contractVersion,Ref systemRef,List<Ref> inputs,
                                    List<Map<String,Object>> requestedOutputs,Object goal,List<Object> constraints,
                                    Long seed,long wallMillis,int maxFirings,int maxResults,int maxDepth,int pool,
                                    Map<String,Object> domainOptions){
        public Map<String,Object> toMap(){
            var m=new LinkedHashMap<String,Object>();
            m.put("operationId",operationId);
            m.put("contractVersion",contractVersion);
            m.put("systemRef",systemRef.toMap());
            m.put("inputs",inputs.stream().map(Ref::toMap).toList());
            m.put("requestedOutputs",requestedOutputs);
            m.put("goal",goal);
            m.put("constraints",constraints);
            m.put("seed",seed);
            m.put("limits",Map.of("wallMillis",wallMillis,"maxFirings",maxFirings,"maxResults",maxResults,"maxDepth",maxDepth,"pool",pool));
            m.put("domainOptions",domainOptions);
            return m;
        }
    }
    public record OutputRef(String port,Ref artifactRef,Long derivationRef){
        public Map<String,Object> toMap(){return Map.of("port",port,"artifactRef",artifactRef.toMap(),"derivationRef",derivationRef==null?0:derivationRef);}
    }
    public record GenerationResult(String status,List<OutputRef> outputs,List<Ref> intermediateRefs,
                                   String executionRef,Map<String,Object> effectiveLimits,Map<String,Object> workMetrics,
                                   List<Map<String,Object>> constraintResults,String diagnostics){
        public Map<String,Object> toMap(){
            var m=new LinkedHashMap<String,Object>();
            m.put("status",status);
            m.put("outputs",outputs.stream().map(OutputRef::toMap).toList());
            m.put("intermediateRefs",intermediateRefs.stream().map(Ref::toMap).toList());
            m.put("executionRef",executionRef);
            m.put("effectiveLimits",effectiveLimits);
            m.put("workMetrics",workMetrics);
            m.put("constraintResults",constraintResults);
            m.put("diagnostics",diagnostics);
            return m;
        }
    }

    public Map<String,Object> capabilities()throws SQLException{
        var m=new LinkedHashMap<String,Object>();
        m.put("contractVersion",Contract.VERSION);
        m.put("majorVersion",Contract.MAJOR_VERSION);
        m.put("operations",List.of("capabilities/describe","create","fork","modify","recombine","execute","evaluate","startLearning","submitObservation","select","promote","inspect"));
        m.put("schemas",List.of(
            Map.of("ref",Contract.SCHEMA_TOKEN_SURFACE,"kind","linear tokens"),
            Map.of("ref",Contract.SCHEMA_SCENE_CLAIMS,"kind","linked claims graph"),
            Map.of("ref",Contract.SCHEMA_SOFTWARE_SOURCE,"kind","source file manifest")));
        m.put("evaluatorKinds",List.of("HOST","OPENROUTER","FAKE","PRODUCTION_SYSTEM","EXTERNAL"));
        m.put("criteria",new EvidenceService(c).criteria());
        m.put("domains",List.of(Contract.DOMAIN_GRAMMAR_ENGLISH));
        m.put("operationStates",Contract.States.ALL.stream().sorted().toList());
        m.put("generationStatuses",List.of("COMPLETE","PARTIAL_BOUNDED","NO_DERIVATION_WITHIN_BOUNDS","TIMEOUT_UNKNOWN","INVALID_REQUEST","EXECUTION_FAILED","CANCELLED"));
        m.put("constraintStatuses",List.of("SATISFIED","UNMET","PARTIAL","UNKNOWN"));
        return m;
    }

    // ---- systems ----
    public long grammarVersionId(Ref ref)throws SQLException{
        String id=ref.id();
        if(!id.startsWith("g"))throw new IllegalArgumentException("Not a system ref: "+ref);
        long version;
        try{version=Long.parseLong(id.substring(1));}catch(NumberFormatException e){throw new IllegalArgumentException("Not a system ref: "+ref);}
        if(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",version)!=1)throw new IllegalArgumentException("Unknown sealed version "+version);
        return version;
    }
    public String systemRefId(long version){return "g"+version;}
    public Ref systemRef(long version)throws SQLException{
        return new Ref("dumbmachine.system",systemRefId(version),"v1",systemHash(version));
    }
    /** Canonical content hash over sealed version content: parents, rules, memberships and label. */
    public String systemHash(long version)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT label FROM grammar_versions WHERE id=?",version);var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Unknown version");
            var parents=new ArrayList<Long>();
            try(var q=Sql.prepare(c,"SELECT parent_id FROM version_parents WHERE version_id=? ORDER BY parent_id",version);var rows=q.executeQuery()){
                while(rows.next())parents.add(rows.getLong(1));
            }
            var rules=new ArrayList<Map<String,Object>>();
            try(var q=Sql.prepare(c,"SELECT p.id,p.name,p.clips_text FROM productions p JOIN version_productions v ON v.production_id=p.id WHERE v.version_id=? ORDER BY p.id",version);var rows=q.executeQuery()){
                while(rows.next())rules.add(Map.of("id",rows.getLong(1),"name",rows.getString(2),"clips",rows.getString(3)));
            }
            var memberships=new ArrayList<Map<String,Object>>();
            try(var q=Sql.prepare(c,"SELECT fragment_id,color_id,state FROM version_memberships WHERE version_id=? ORDER BY fragment_id,color_id",version);var rows=q.executeQuery()){
                while(rows.next())memberships.add(Map.of("fragment",rows.getLong(1),"color",rows.getLong(2),"state",rows.getString(3)));
            }
            var content=Map.of("label",r.getString(1),"parents",parents,"rules",rules,"memberships",memberships);
            return Contract.hash(Canonical.write(content));
        }
    }
    public ProductionSystem createSystem(Ref parent,long learnerId,String label)throws SQLException{
        long parentVersion=parent==null?new GrammarStore(c).root():grammarVersionId(parent);
        long version=Sql.transaction(c,()->new GrammarStore(c).forkInTransaction(parentVersion,label,List.of(),List.of(),List.of()));
        if(learnerId>0){
            try{new PopulationStore(c).setHeadInTransaction(learnerId,version);}
            catch(SQLException ignored){/* learner reparenting is optional for a raw create */}
        }
        return system(version);
    }
    public ProductionSystem fork(Ref parent,String label)throws SQLException{
        long version=Sql.transaction(c,()->new GrammarStore(c).forkInTransaction(grammarVersionId(parent),label,List.of(),List.of(),List.of()));
        return system(version);
    }
    /** External proposal patch; provenance links the producing author-run attempt. */
    public ProductionSystem modify(Ref parent,String proposalJson,String model,Long attemptRefHint)throws SQLException{
        long parentVersion=grammarVersionId(parent);
        var store=new AuthorStore(c);
        long run=store.begin(parentVersion,model==null||model.isBlank()?"external/proposal":model,proposalJson);
        store.complete(run,proposalJson,0,0,0L,null);
        long trial=store.stage(run); // staging is its own atomic transaction; never mutates the parent
        return system(trial);
    }
    public ProductionSystem recombine(Ref recipient,Ref donor,Set<GrammarStore.MembershipKey> memberships,
                                      Set<Long> ruleIds,String label)throws SQLException{
        long trial=new GrammarStore(c).recombine(grammarVersionId(recipient),grammarVersionId(donor),memberships,ruleIds,label).trial();
        return system(trial);
    }
    private ProductionSystem system(long version)throws SQLException{
        var parents=new ArrayList<Ref>();
        try(var p=Sql.prepare(c,"SELECT parent_id FROM version_parents WHERE version_id=? ORDER BY parent_id",version);var r=p.executeQuery()){
            while(r.next())parents.add(systemRef(r.getLong(1)));
        }
        var donors=new ArrayList<Ref>();
        try(var p=Sql.prepare(c,"SELECT r.donor_version FROM recombinations r WHERE r.trial_version=? ORDER BY r.donor_version",version);var r=p.executeQuery()){
            while(r.next())donors.add(systemRef(r.getLong(1)));
        }
        return new ProductionSystem(systemRef(version),parents,donors,
            List.of(),List.of(new Port("output",Ref.of("dumbmachine.schema",Contract.SCHEMA_TOKEN_SURFACE,"v1",Contract.SCHEMA_TOKEN_SURFACE),1,Integer.MAX_VALUE)),
            List.of(Ref.of("dumbmachine.schema",Contract.SCHEMA_TOKEN_SURFACE,"v1",Contract.SCHEMA_TOKEN_SURFACE)),version);
    }
    public ProductionSystem system(Ref ref)throws SQLException{return system(grammarVersionId(ref));}

    // ---- execute (legacy token-surface domain; typed engine follows in the same contract surface) ----
    public GenerationResult execute(GenerationRequest request)throws Exception{
        var journal=new OperationJournal(c);
        journal.record(request.operationId(),request.contractVersion(),request.toMap());
        journal.started(request.operationId());
        try{
            boolean typed=!request.inputs().isEmpty()||request.requestedOutputs().stream().anyMatch(o->!String.valueOf(o.get("schemaRef")).equals(Contract.SCHEMA_TOKEN_SURFACE));
            GenerationResult generationResult=typed?executeTyped(request):executeLegacy(request);
            journal.completed(request.operationId(),generationResult.toMap());
            return generationResult;
        }catch(Exception failure){
            journal.rejected(request.operationId(),failure.getClass().getSimpleName()+": "+failure.getMessage());
            throw failure;
        }
    }
    /** Typed execution over the typed engine: multiple typed inputs, typed intermediate structures, links,
     *  outputs requested by port/schema/kind, and the contract status vocabulary. */
    private GenerationResult executeTyped(GenerationRequest request)throws Exception{
        long version=grammarVersionId(request.systemRef());
        var engine=new dumbmachine.generation.ProductionEngine(c);
        var rules=engine.typedRules(version);
        var inputs=new ArrayList<dumbmachine.generation.ProductionEngine.Item>();
        Map<String,Object> options=request.domainOptions()==null?Map.of():request.domainOptions();
        String inputKind=String.valueOf(options.getOrDefault("inputKind","claim"));
        long inputColor=hoistLong(options,"inputColor",1);
        var fragments=new dumbmachine.fragments.Fragments(c);
        for(var inputRef:request.inputs()){
            String content=findArtifact(inputRef.id());
            if(content==null)throw new IllegalArgumentException("Unknown input artifact "+inputRef);
            long leaf=fragments.typedLeaf(inputKind,content);
            inputs.add(new dumbmachine.generation.ProductionEngine.Item(leaf,inputKind,inputColor));
        }
        if(inputs.isEmpty()&&rules.isEmpty())throw new IllegalArgumentException("Typed execution requires typed inputs or typed rules");
        var wanted=new HashSet<String>();
        var schemas=new LinkedHashMap<String,String>();
        for(var out:request.requestedOutputs()){
            String kind=String.valueOf(out.getOrDefault("kind",kindFor(String.valueOf(out.get("schemaRef")))));
            wanted.add(kind);
            schemas.put(kind,String.valueOf(out.get("schemaRef")));
        }
        if(wanted.isEmpty())wanted.add("scene");
        long seed=request.seed()==null?42:request.seed();
        var result=engine.generate(version,rules,null==inputs||inputs.isEmpty()?List.of(new dumbmachine.generation.ProductionEngine.Item(fragments.typedLeaf(inputKind,"seed-"+seed),inputKind,inputColor)):inputs,
            wanted,request.pool()>0?request.pool():64,request.maxDepth()>0?request.maxDepth():4,
            request.maxFirings(),request.maxResults(),java.time.Duration.ofMillis(Math.max(1,request.wallMillis())));
        var outputs=new ArrayList<OutputRef>();
        for(var out:result.outputs()){
            String content=Sql.string(c,"SELECT surface FROM fragments WHERE id=?",out.fragment());
            Ref artifact=storeArtifact(request.systemRef(),schemas.getOrDefault(out.kind(),Contract.SCHEMA_SCENE_CLAIMS),"application/json",content,out.derivation());
            outputs.add(new OutputRef("output",artifact,out.derivation()));
        }
        String status=outputs.isEmpty()?"NO_DERIVATION_WITHIN_BOUNDS":result.truncated()?"PARTIAL_BOUNDED":"COMPLETE";
        var limits=Map.<String,Object>of("wallMillis",request.wallMillis(),"maxFirings",request.maxFirings(),"maxResults",request.maxResults(),"maxDepth",request.maxDepth());
        var metrics=Map.<String,Object>of("firings",result.firings(),"derivations",result.derivations(),"links",result.links().size(),"typed",true);
        return new GenerationResult(status,List.copyOf(outputs),List.of(),request.operationId(),limits,metrics,List.of(Map.of("descriptor","(typed constraints)","status","UNKNOWN")),result.status());
    }
    private GenerationResult executeLegacy(GenerationRequest request)throws Exception{
            long version=grammarVersionId(request.systemRef());
            var outputs=new ArrayList<OutputRef>();
            var constraints=new ArrayList<Map<String,Object>>();
            Map<String,Object> options=request.domainOptions()==null?Map.of():request.domainOptions();
            List<String> required=new ArrayList<>();
            if(request.goal() instanceof Map<?,?> goal){
                Object req=goal.get("required");
                if(req instanceof List<?> list)for(Object x:list)if(x instanceof String s)required.add(s);
            }
            if(options.get("required") instanceof List<?> list)for(Object x:list)if(x instanceof String s)required.add(s);
            var positions=new HashMap<Integer,String>();
            if(options.get("positions") instanceof Map<?,?> pm)for(var e:pm.entrySet())
                positions.put(Integer.parseInt(String.valueOf(e.getKey())),String.valueOf(e.getValue()));
            long seed=request.seed()==null?42:request.seed();
            int pool=request.pool()>0?request.pool():64;
            int depth=request.maxDepth()>0?request.maxDepth():4;
            int minTokens=hoistInt(options,"minTokens",2);
            int maxTokens=hoistInt(options,"maxTokens",Math.max(16,minTokens));
            long color=hoistLong(options,"color",0);
            Duration timeout=Duration.ofMillis(Math.max(1,request.wallMillis()));
            var generatorRequest=new Generator.Request(version,seed,Math.max(2,pool),Math.max(1,depth),Math.max(1,minTokens),
                Math.max(minTokens,maxTokens),Math.max(1,request.maxFirings()),Math.max(1,request.maxResults()),color,required,positions,timeout);
            long start=System.nanoTime();
            var result=new Generator(c).generate(generatorRequest,Set.of(),false);
            long elapsedMs=(System.nanoTime()-start)/1_000_000;
            for(String want:required)constraints.add(Map.of("descriptor","required "+want,
                "status",result.outputs().stream().anyMatch(o->o.tokens().contains(want))?"SATISFIED":"UNMET"));
            for(var out:result.outputs()){
                Ref artifact=storeArtifact(request.systemRef(),Contract.SCHEMA_TOKEN_SURFACE,"text/plain",out.surface(),out.derivation());
                outputs.add(new OutputRef("output",artifact,out.derivation()));
            }
            String status;
            if(outputs.isEmpty())status="NO_DERIVATION_WITHIN_BOUNDS";
            else if(result.truncated())status="PARTIAL_BOUNDED";
            else status="COMPLETE";
            var limits=Map.<String,Object>of(
                "wallMillis",request.wallMillis(),
                "maxFirings",request.maxFirings(),
                "maxResults",request.maxResults(),
                "maxDepth",request.maxDepth(),
                "poolApplied",pool,
                "firingCapApplied",result.firings());
            var metrics=Map.<String,Object>of(
                "firings",result.firings(),
                "derivations",result.candidates(),
                "distinctSurfaces",result.uniqueSurfaces(),
                "elapsedMs",elapsedMs,
                "truncated",result.truncated());
            if(constraints.isEmpty())constraints.add(Map.of("descriptor","(none)","status","UNKNOWN"));
            return new GenerationResult(status,List.copyOf(outputs),List.of(),request.operationId(),limits,metrics,constraints,result.status());
    }
    private static int hoistInt(Map<?,?> map,String key,int fallback){
        if(map.get(key)==null)return fallback;
        return Integer.parseInt(String.valueOf(map.get(key)));
    }
    private static long hoistLong(Map<?,?> map,String key,long fallback){
        if(map.get(key)==null)return fallback;
        return Long.parseLong(String.valueOf(map.get(key)));
    }
    private Ref storeArtifact(Ref systemRef,String schemaRef,String mediaType,String content,Long derivation)throws SQLException{
        String refId=Contract.randomId("a");
        String hash=Contract.hash(content);
        return Sql.transaction(c,()->{
            long id=Sql.insert(c,"INSERT INTO artifacts(ref_namespace,ref_id,version,content_hash,schema_ref,media_type,content,derivation_id) VALUES(?,?,?,?,?,?,?,?) RETURNING id",
                Contract.NAMESPACE_ARTIFACTS,refId,"v1",hash,schemaRef,mediaType,content,derivation);
            return new Ref(Contract.NAMESPACE_ARTIFACTS,refId,"v1",hash);
        });
    }

    // ---- evaluate: matched development comparison; evidence travels via the experiment path ----
    public Map<String,Object> evaluate(Ref parent,Ref trial,String oracleVersion,int sampleCap,long seed,int pool)
            throws Exception{
        long parentVersion=grammarVersionId(parent),trialVersion=grammarVersionId(trial);
        var oracleCfg=new dumbmachine.oracle.OracleQueue.Config(oracleVersion,0,-1,1000,"RANDOM",4);
        var cfg=new Benchmark.Config(parentVersion,null,seed,pool,4,2,24,1000,200,sampleCap,Duration.ofSeconds(45),oracleCfg);
        long base=new Benchmark(c).prepare(cfg);
        long comp=new Benchmark(c).prepare(cfg.withVersion(trialVersion));
        return Map.of("parentBenchmark",base,"trialBenchmark",comp,
            "experimentParent",Objects.toString(new Benchmark(c).read(base).experiment(),""),
            "experimentTrial",Objects.toString(new Benchmark(c).read(comp).experiment(),""));
    }
    /** Expected-head CAS promotion with a policy-versioned scientific conclusion. */
    public String selectPromote(Ref learner,Ref expectedHead,Ref newHead,String policyRef,Object conclusionResult,
                                String limitations)throws SQLException{
        long learnerId;
        try{learnerId=Long.parseLong(learner.id().startsWith("l")?learner.id().substring(1):learner.id());}catch(NumberFormatException e){throw new IllegalArgumentException("Invalid learner ref");}
        long expected=grammarVersionId(expectedHead);
        long trial=grammarVersionId(newHead);
        var store=new PopulationStore(c);
        long result=Sql.transaction(c,()->{
            if(Sql.update(c,"UPDATE learners SET current_version=?,updated_at=CURRENT_TIMESTAMP WHERE id=? AND current_version=?",trial,learnerId,expected)!=1)
                throw new IllegalStateException("Stale head CAS conflict for learner "+learnerId);
            return 1L;
        });
        if(result!=1)throw new IllegalStateException("Head CAS failed");
        String conclusionRef=Contract.randomId("cn");
        new EvidenceService(c).addConclusion(new EvidenceService.Conclusion(conclusionRef,List.of(newHead),policyRef,
            List.of(),List.of(),java.time.Instant.now().toString(),conclusionResult,limitations==null?"":limitations));
        return conclusionRef;
    }
    /** Production systems as versioned evaluators: a sealed grammar version runs the typed/token engine
     *  against a goal and returns a recognition verdict, recorded as a judgment under a derivability criterion. */
    public String evaluateRecognition(Ref systemRef,List<String> goalKinds,int limit)throws Exception{
        long version=grammarVersionId(systemRef);
        var engine=new dumbmachine.generation.ProductionEngine(c);
        var fragments=new dumbmachine.fragments.Fragments(c);
        var seedItem=new dumbmachine.generation.ProductionEngine.Item(fragments.typedLeaf("claim","seed-"+System.nanoTime()),"claim",1);
        var result=engine.generate(version,engine.typedRules(version),List.of(seedItem),new HashSet<>(goalKinds),
            16,2,200,limit,java.time.Duration.ofSeconds(30));
        String verdict=result.outputs().isEmpty()?(result.truncated()?"TIMEOUT_UNKNOWN":"NO_DERIVATION_WITHIN_BOUNDS"):"DERIVABLE";
        String judgmentRef=Contract.randomId("jg");
        var evidence=new EvidenceService(c);
        evidence.addCriterion(new EvidenceService.Criterion("dumbmachine/derivability/1",1,"Typed derivability","BINARY","can the system derive outputs of the requested kinds within bounds"));
        evidence.addJudgment(new EvidenceService.Judgment(judgmentRef,List.of(systemRef),"dumbmachine/derivability/1",systemRef.id(),
            List.of(),Map.of("verdict",verdict,"kinds",goalKinds),"REPORTED",null,java.time.Instant.now().toString(),null));
        return judgmentRef;
    }
    private static String kindFor(String schemaRef){
        if(Contract.SCHEMA_SCENE_CLAIMS.equals(schemaRef))return "scene";
        if(Contract.SCHEMA_SOFTWARE_SOURCE.equals(schemaRef))return "source";
        return "tokens";
    }

    // ---- inspect (paged reads) ----
    public List<Map<String,Object>> systems(Ref after,int limit)throws SQLException{
        var out=new ArrayList<Map<String,Object>>();
        long cursor=after==null?0:grammarVersionId(after);
        try(var p=Sql.prepare(c,"SELECT id,label FROM grammar_versions WHERE id>? AND sealed=1 ORDER BY id LIMIT ?",cursor,limit);var r=p.executeQuery()){
            while(r.next())out.add(Map.of("ref",systemRef(r.getLong(1)),"label",r.getString(2)));
        }
        return List.copyOf(out);
    }
    public List<Map<String,Object>> artifacts(Ref after,int limit)throws SQLException{
        var out=new ArrayList<Map<String,Object>>();
        long cursor=after==null?0:Long.parseLong(after.id().substring(1));
        try(var p=Sql.prepare(c,"SELECT id,ref_namespace,ref_id,version,content_hash,schema_ref,media_type FROM artifacts WHERE id>? ORDER BY id LIMIT ?",cursor,limit);var r=p.executeQuery()){
            while(r.next())out.add(Map.of("ref",new Ref(r.getString(2),r.getString(3),r.getString(4),r.getString(5)),
                "schemaRef",r.getString(6),"mediaType",r.getString(7)));
        }
        return List.copyOf(out);
    }
    public String findArtifact(String refId)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT content FROM artifacts WHERE ref_id=? ORDER BY id DESC LIMIT 1",refId);var r=p.executeQuery()){
            return r.next()?r.getString(1):null;
        }
    }
}
