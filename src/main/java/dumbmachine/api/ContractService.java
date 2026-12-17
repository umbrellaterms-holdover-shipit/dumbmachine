package dumbmachine.api;

import dumbmachine.author.AuthorStore;
import dumbmachine.evaluation.Benchmark;
import dumbmachine.generation.Generator;
import dumbmachine.persistence.Sql;
import dumbmachine.population.PopulationStore;
import dumbmachine.production.GrammarStore;
import java.sql.*;
import java.time.Duration;
import java.util.*;

/** Public headless contract surface. Boundaries are canonical JSON maps; no numeric DB ids leak out.
 *  The typed execution/evaluation surface was retired with the rejected typed engine; this service
 *  exposes the one unified fragment/color/production machine (legacy token-surface execute, matched
 *  English evaluation, evidence, CAS promotion). Historical typed executions remain readable via
 *  {@link #inspectExecution(String)} and artifact/content refs stay exact and immutable. */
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
        @SuppressWarnings("unchecked")
        public static GenerationResult fromMap(Map<?,?> raw){
            var outputs=new ArrayList<OutputRef>();
            if(raw.get("outputs") instanceof List<?> list)for(Object x:list)if(x instanceof Map<?,?> m)
                outputs.add(new OutputRef(dumbmachine.oracle.Json.text(m.get("port")),Ref.parse((Map<?,?>)m.get("artifactRef")),
                    m.get("derivationRef")==null?null:Long.valueOf(m.get("derivationRef").toString())));
            var intermediates=new ArrayList<Ref>();
            if(raw.get("intermediateRefs") instanceof List<?> list)for(Object x:list)if(x instanceof Map<?,?> m)intermediates.add(Ref.parse(m));
            var limits=new LinkedHashMap<String,Object>();
            if(raw.get("effectiveLimits") instanceof Map<?,?> m)for(var e:m.entrySet())limits.put(String.valueOf(e.getKey()),e.getValue());
            var metrics=new LinkedHashMap<String,Object>();
            if(raw.get("workMetrics") instanceof Map<?,?> m)for(var e:m.entrySet())metrics.put(String.valueOf(e.getKey()),e.getValue());
            var constraints=new ArrayList<Map<String,Object>>();
            if(raw.get("constraintResults") instanceof List<?> list)for(Object x:list)if(x instanceof Map<?,?> m){
                var row=new LinkedHashMap<String,Object>();for(var e:m.entrySet())row.put(String.valueOf(e.getKey()),e.getValue());constraints.add(row);
            }
            return new GenerationResult(dumbmachine.oracle.Json.text(raw.get("status")),List.copyOf(outputs),List.copyOf(intermediates),
                dumbmachine.oracle.Json.text(raw.get("executionRef")),limits,metrics,constraints,
                dumbmachine.oracle.Json.text(raw.get("diagnostics")));
        }
    }

    public Map<String,Object> capabilities()throws SQLException{
        var m=new LinkedHashMap<String,Object>();
        m.put("contractVersion",Contract.VERSION);
        m.put("majorVersion",Contract.MAJOR_VERSION);
        m.put("operations",List.of("capabilities/describe","create","fork","modify","recombine","execute","evaluate","startLearning","submitObservation","select","promote","inspect"));
        m.put("schemas",List.of(
            Map.of("ref",Contract.SCHEMA_TOKEN_SURFACE,"kind","linear tokens")));
        m.put("suspendedSchemas",List.of(Contract.SCHEMA_SCENE_CLAIMS,Contract.SCHEMA_SOFTWARE_SOURCE));
        m.put("evaluatorKinds",List.of("OPENROUTER","FAKE","EXTERNAL"));
        m.put("criteria",new EvidenceService(c).criteria());
        m.put("domains",List.of(Contract.DOMAIN_GRAMMAR_ENGLISH));
        m.put("operationStates",Contract.States.ALL.stream().sorted().toList());
        m.put("generationStatuses",List.of("COMPLETE","PARTIAL_BOUNDED","NO_DERIVATION_WITHIN_BOUNDS","TIMEOUT_UNKNOWN","INVALID_REQUEST","EXECUTION_FAILED","CANCELLED"));
        m.put("constraintStatuses",List.of("SATISFIED","UNMET","PARTIAL","UNKNOWN"));
        return m;
    }

    // ---- systems ----
    @FunctionalInterface private interface SystemWork { ProductionSystem run()throws Exception; }
    @FunctionalInterface private interface ConclusionWork { String run()throws Exception; }
    private static String opId(String provided,String prefix){
        return provided==null||provided.isBlank()?Contract.randomId(prefix):provided;
    }
    private ProductionSystem mutateSystem(String opIdArgument,String prefix,Object request,SystemWork work)throws Exception{
        String opId=opId(opIdArgument,prefix);
        var journal=new OperationJournal(c);
        journal.record(opId,Contract.VERSION,request);
        Map<String,Object> stored=journal.storedResult(opId);
        if(stored!=null)return ProductionSystem.fromMap(stored);
        if(journal.get(opId).terminal())throw new IllegalStateException("Operation terminal without a stored result: "+opId);
        if(!journal.claim(opId))throw new IllegalStateException("Operation already claimed or in progress: "+opId);
        try{
            var system=work.run();
            journal.completed(opId,system.toMap());
            return system;
        }catch(Exception failure){
            journal.rejected(opId,failure.getClass().getSimpleName()+": "+failure.getMessage());
            throw failure;
        }
    }
    private String mutateConclusion(String opIdArgument,Object request,ConclusionWork work)throws Exception{
        String opId=opId(opIdArgument,"promote");
        var journal=new OperationJournal(c);
        journal.record(opId,Contract.VERSION,request);
        Map<String,Object> stored=journal.storedResult(opId);
        if(stored!=null)return dumbmachine.oracle.Json.text(stored.get("conclusionRef"));
        if(journal.get(opId).terminal())throw new IllegalStateException("Operation terminal without a stored result: "+opId);
        if(!journal.claim(opId))throw new IllegalStateException("Operation already claimed or in progress: "+opId);
        try{
            String conclusion=work.run();
            journal.completed(opId,Map.of("conclusionRef",conclusion));
            return conclusion;
        }catch(Exception failure){
            journal.rejected(opId,failure.getClass().getSimpleName()+": "+failure.getMessage());
            throw failure;
        }
    }
    public long grammarVersionId(Ref ref)throws SQLException{
        String id=ref.id();
        if(!id.startsWith("g"))throw new IllegalArgumentException("Not a system ref: "+ref);
        long version;
        try{version=Long.parseLong(id.substring(1));}catch(NumberFormatException e){throw new IllegalArgumentException("Not a system ref: "+ref);}
        if(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",version)!=1)throw new IllegalArgumentException("Unknown sealed version "+version);
        if(!ref.version().equals("v1"))throw new IllegalArgumentException("Unknown system ref version for exact admission: "+ref.version());
        if(!ref.contentHash().isBlank()&&!ref.contentHash().equals(systemHash(version)))
            throw new IllegalArgumentException("System ref content hash mismatch: "+ref);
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
    public ProductionSystem createSystem(Ref parent,long learnerId,String label)throws Exception{
        return createSystem(null,parent,learnerId,label);
    }
    public ProductionSystem createSystem(String opIdArgument,Ref parent,long learnerId,String label)throws Exception{
        long parentVersion=parent==null?new GrammarStore(c).root():grammarVersionId(parent);
        var request=new LinkedHashMap<String,Object>();
        request.put("operation","create");
        request.put("parent",parent==null?null:parent.toMap());
        request.put("learner",learnerId);
        request.put("label",label==null?"":label);
        return mutateSystem(opIdArgument,"create",request,()->{
            long version=Sql.transaction(c,()->new GrammarStore(c).forkInTransaction(parentVersion,label,List.of(),List.of(),List.of()));
            if(learnerId>0){
                try{new PopulationStore(c).setHeadInTransaction(learnerId,version);}
                catch(SQLException ignored){/* learner reparenting is optional for a raw create */}
            }
            return system(version);
        });
    }
    public ProductionSystem fork(Ref parent,String label)throws Exception{
        return fork(null,parent,label);
    }
    public ProductionSystem fork(String opIdArgument,Ref parent,String label)throws Exception{
        Map<String,Object> request=Map.of("operation","fork","parent",parent.toMap(),"label",label==null?"":label);
        return mutateSystem(opIdArgument,"fork",request,()->
            system(Sql.transaction(c,()->new GrammarStore(c).forkInTransaction(grammarVersionId(parent),label,List.of(),List.of(),List.of()))));
    }
    /** External proposal patch; provenance links the producing author-run attempt. */
    public ProductionSystem modify(Ref parent,String proposalJson,String model,Long attemptRefHint)throws Exception{
        return modify(null,parent,proposalJson,model,attemptRefHint);
    }
    public ProductionSystem modify(String opIdArgument,Ref parent,String proposalJson,String model,Long attemptRefHint)throws Exception{
        long parentVersion=grammarVersionId(parent);
        Map<String,Object> request=Map.of("operation","modify","parent",parent.toMap(),"model",model==null?"":model);
        return mutateSystem(opIdArgument,"modify",request,()->{
            var store=new AuthorStore(c);
            long run=store.begin(parentVersion,model==null||model.isBlank()?"external/proposal":model,proposalJson);
            store.complete(run,proposalJson,0,0,0L,null);
            long trial=store.stage(run); // staging is its own atomic transaction; never mutates the parent
            return system(trial);
        });
    }
    public ProductionSystem recombine(Ref recipient,Ref donor,Set<GrammarStore.MembershipKey> memberships,
                                      Set<Long> ruleIds,String label)throws Exception{
        return recombine(null,recipient,donor,memberships,ruleIds,label);
    }
    public ProductionSystem recombine(String opIdArgument,Ref recipient,Ref donor,Set<GrammarStore.MembershipKey> memberships,
                                      Set<Long> ruleIds,String label)throws Exception{
        Map<String,Object> request=Map.of("operation","recombine","recipient",recipient.toMap(),"donor",donor.toMap(),"label",label==null?"":label);
        return mutateSystem(opIdArgument,"recombine",request,()->
            system(new GrammarStore(c).recombine(grammarVersionId(recipient),grammarVersionId(donor),memberships,ruleIds,label).trial()));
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

    // ---- execute: the one unified token-surface generation path (typed dispatch retired) ----
    public GenerationResult execute(GenerationRequest request)throws Exception{
        var journal=new OperationJournal(c);
        journal.record(request.operationId(),request.contractVersion(),request.toMap());
        // Contract replay: a completed operation returns its stored result without re-dispatching work.
        Map<String,Object> stored=journal.storedResult(request.operationId());
        if(stored!=null)return GenerationResult.fromMap(stored);
        if(journal.get(request.operationId()).terminal())
            throw new IllegalStateException("Operation is terminal without a stored result; inspect and reconcile: "+request.operationId());
        if(!journal.claim(request.operationId()))
            throw new IllegalStateException("Operation is already claimed or in progress; inspect status: "+request.operationId());
        try{
            // Retired typed-request shapes are rejected explicitly; they are never reinterpreted
            // as English requests. Historical typed executions stay readable via inspectExecution.
            boolean typedShape=!request.inputs().isEmpty()||request.requestedOutputs().stream().anyMatch(o->!String.valueOf(o.get("schemaRef")).equals(Contract.SCHEMA_TOKEN_SURFACE));
            if(typedShape)throw new IllegalArgumentException(
                "Typed execution is retired with the rejected typed engine; this request shape (inputs or a non-token schema) cannot be dispatched. "
                +"Historical typed executions remain readable via inspectExecution; convert deliberately to a token-surface or new unified version before reuse.");
            GenerationResult generationResult=executeLegacy(request);
            journal.completed(request.operationId(),generationResult.toMap());
            return generationResult;
        }catch(Exception failure){
            journal.rejected(request.operationId(),failure.getClass().getSimpleName()+": "+failure.getMessage());
            throw failure;
        }
    }
    /** Inspect a persisted (historical typed) execution: bindings, requested ports and produced outputs. */
    public Map<String,Object> inspectExecution(String executionRef)throws SQLException{
        String refId=executionRef;
        var out=new LinkedHashMap<String,Object>();
        try(var p=Sql.prepare(c,"SELECT id,system_ref,seed,status,limits FROM execution_runs WHERE ref_id=? ORDER BY id DESC LIMIT 1",refId);var r=p.executeQuery()){
            if(!r.next())throw new IllegalArgumentException("Unknown execution: "+executionRef);
            long run=r.getLong(1);
            out.put("executionRef",executionRef);
            out.put("systemRef",dumbmachine.oracle.Json.parse(r.getString(2)));
            out.put("seed",r.getLong(3));
            out.put("status",r.getString(4));
            out.put("limits",dumbmachine.oracle.Json.parse(r.getString(5)));
            var inputs=new ArrayList<Map<String,Object>>();
            try(var q=Sql.prepare(c,"SELECT port,artifact_ref,fragment_id,kind FROM execution_inputs WHERE run_id=? ORDER BY port",run);var rows=q.executeQuery()){
                while(rows.next())inputs.add(Map.of("port",rows.getString(1),"artifactRef",dumbmachine.oracle.Json.parse(rows.getString(2)),"fragmentId",rows.getLong(3),"kind",rows.getString(4)));
            }
            out.put("inputs",inputs);
            var ports=new ArrayList<Map<String,Object>>();
            try(var q=Sql.prepare(c,"SELECT port,schema_ref FROM execution_ports WHERE run_id=? ORDER BY port",run);var rows=q.executeQuery()){
                while(rows.next())ports.add(Map.of("port",rows.getString(1),"schemaRef",rows.getString(2)));
            }
            out.put("ports",ports);
            var outs=new ArrayList<Map<String,Object>>();
            try(var q=Sql.prepare(c,"SELECT port,artifact_ref,schema_ref,kind,derivation_id,name FROM execution_outputs WHERE run_id=? ORDER BY port,artifact_ref",run);var rows=q.executeQuery()){
                while(rows.next())outs.add(Map.of("port",rows.getString(1),"artifactRef",dumbmachine.oracle.Json.parse(rows.getString(2)),"schemaRef",rows.getString(3),"kind",rows.getString(4),"derivationId",rows.getLong(5),"name",rows.getString(6)==null?"":rows.getString(6)));
            }
            out.put("outputs",outs);
        }
        return out;
    }
    /** Durable artifact intake (exact content-hash ref returned). */
    public Ref ingestArtifact(String schemaRef,String mediaType,String content)throws SQLException{
        return storeArtifact(Ref.of("dumbmachine.input","batch","v1",""),schemaRef,mediaType,content,null);
    }
    /** Durable named artifact intake (e.g. a source component with a meaningful name). */
    public Ref ingestArtifact(String schemaRef,String mediaType,String content,String name)throws SQLException{
        return storeArtifactNamed(Ref.of("dumbmachine.input","batch","v1",""),schemaRef,mediaType,content,null,name);
    }
    /** Artifact name for a ref (null when unnamed), after content-hash validation. */
    public String findArtifactName(Ref ref)throws SQLException{
        if(!ref.namespace().equals(Contract.NAMESPACE_ARTIFACTS))throw new IllegalArgumentException("Not an artifact ref: "+ref);
        String name;
        try(var p=Sql.prepare(c,"SELECT name FROM artifacts WHERE ref_namespace=? AND ref_id=? AND version=? ORDER BY id DESC LIMIT 1",
            ref.namespace(),ref.id(),ref.version());var r=p.executeQuery()){
            name=r.next()?r.getString(1):null;
        }
        if(name==null)throw new IllegalArgumentException("Unknown artifact: "+ref);
        return name;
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
        return storeArtifactNamed(systemRef,schemaRef,mediaType,content,derivation,null);
    }
    private Ref storeArtifactNamed(Ref systemRef,String schemaRef,String mediaType,String content,Long derivation,String name)throws SQLException{
        String refId=Contract.randomId("a");
        String hash=Contract.hash(content);
        return Sql.transaction(c,()->{
            long id=Sql.insert(c,"INSERT INTO artifacts(ref_namespace,ref_id,version,content_hash,schema_ref,media_type,content,derivation_id,name) VALUES(?,?,?,?,?,?,?,?,?) RETURNING id",
                Contract.NAMESPACE_ARTIFACTS,refId,"v1",hash,schemaRef,mediaType,content,derivation,name);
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
    /** Expected-head CAS promotion with a policy-versioned scientific conclusion. Journal-backed and replay-safe. */
    public String selectPromote(Ref learner,Ref expectedHead,Ref newHead,String policyRef,Object conclusionResult,
                                String limitations)throws Exception{
        return selectPromote(null,learner,expectedHead,newHead,policyRef,conclusionResult,limitations);
    }
    public String selectPromote(String opIdArgument,Ref learner,Ref expectedHead,Ref newHead,String policyRef,
                                Object conclusionResult,String limitations)throws Exception{
        long learnerId;
        try{learnerId=Long.parseLong(learner.id().startsWith("l")?learner.id().substring(1):learner.id());}catch(NumberFormatException e){throw new IllegalArgumentException("Invalid learner ref");}
        long expected=grammarVersionId(expectedHead);
        long trial=grammarVersionId(newHead);
        Map<String,Object> request=Map.of("operation","promote","learner",learner.toMap(),"expectedHead",expectedHead.toMap(),
            "newHead",newHead.toMap(),"policy",policyRef,"result",conclusionResult,"limitations",limitations==null?"":limitations);
        return mutateConclusion(opIdArgument,request,()->{
            var store=new PopulationStore(c);
            Sql.transaction(c,()->{
                if(Sql.update(c,"UPDATE learners SET current_version=?,updated_at=CURRENT_TIMESTAMP WHERE id=? AND current_version=?",trial,learnerId,expected)!=1)
                    throw new IllegalStateException("Stale head CAS conflict for learner "+learnerId);
                return null;
            });
            String conclusionRef=Contract.randomId("cn");
            new EvidenceService(c).addConclusion(new EvidenceService.Conclusion(conclusionRef,List.of(newHead),policyRef,
                List.of(),List.of(),java.time.Instant.now().toString(),conclusionResult,limitations==null?"":limitations));
            return conclusionRef;
        });
    }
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
    /** Exact artifact access: validates the immutable ref (version + content hash) before returning content. */
    public String findArtifact(Ref ref)throws SQLException{
        if(!ref.namespace().equals(Contract.NAMESPACE_ARTIFACTS))throw new IllegalArgumentException("Not an artifact ref: "+ref);
        if(!ref.version().equals("v1"))throw new IllegalArgumentException("Unknown artifact version: "+ref);
        String content;
        try(var p=Sql.prepare(c,"SELECT content FROM artifacts WHERE ref_namespace=? AND ref_id=? AND version=? ORDER BY id DESC LIMIT 1",
            ref.namespace(),ref.id(),ref.version());var r=p.executeQuery()){
            content=r.next()?r.getString(1):null;
        }
        if(content==null)throw new IllegalArgumentException("Unknown artifact: "+ref);
        if(!Contract.hash(content).equals(ref.contentHash()))
            throw new IllegalArgumentException("Artifact content hash mismatch: "+ref);
        return content;
    }
}