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

    // ---- execute (legacy token-surface domain; typed engine follows in the same contract surface) ----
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
     *  outputs requested by port/schema/kind, rendered usable artifact content, and the contract status
     *  vocabulary. Input bindings, requested ports and outputs are persisted per execution. */
    private GenerationResult executeTyped(GenerationRequest request)throws Exception{
        long version=grammarVersionId(request.systemRef());
        var engine=new dumbmachine.generation.ProductionEngine(c);
        var rules=engine.typedRules(version);
        var inputs=new ArrayList<dumbmachine.generation.ProductionEngine.Item>();
        var inputBindings=new ArrayList<Map<String,Object>>();
        Map<String,Object> options=request.domainOptions()==null?Map.of():request.domainOptions();
        String inputKind=String.valueOf(options.getOrDefault("inputKind","claim"));
        long inputColor=hoistLong(options,"inputColor",1);
        var fragments=new dumbmachine.fragments.Fragments(c);
        for(int i=0;i<request.inputs().size();i++){
            var inputRef=request.inputs().get(i);
            String content=findArtifact(inputRef); // exact ref + hash validated
            if(content==null)throw new IllegalArgumentException("Unknown input artifact "+inputRef);
            String inputName;
            try{inputName=findArtifactName(inputRef);}catch(IllegalArgumentException unnamed){inputName=null;}
            long leaf=fragments.typedLeaf(inputKind,inputName,content);
            inputs.add(new dumbmachine.generation.ProductionEngine.Item(leaf,inputKind,inputName,inputColor));
            inputBindings.add(Map.of("port","input-"+(i+1),"artifactRef",inputRef.toMap(),"fragmentId",leaf,"kind",inputKind,"name",inputName==null?"":inputName));
        }
        if(inputs.isEmpty()&&rules.isEmpty())throw new IllegalArgumentException("Typed execution requires typed inputs or typed rules");
        var wanted=new HashSet<String>();
        var schemas=new LinkedHashMap<String,String>();
        var outputPorts=new ArrayList<Map<String,Object>>();
        for(var out:request.requestedOutputs()){
            String kind=String.valueOf(out.getOrDefault("kind",kindFor(String.valueOf(out.get("schemaRef")))));
            wanted.add(kind);
            schemas.put(kind,String.valueOf(out.get("schemaRef")));
            outputPorts.add(Map.of("port",String.valueOf(out.get("port")),"schemaRef",String.valueOf(out.get("schemaRef")),"kind",kind));
        }
        if(wanted.isEmpty())wanted.add("scene");
        long seed=request.seed()==null?42:request.seed();
        var result=engine.generate(version,rules,null==inputs||inputs.isEmpty()?List.of(new dumbmachine.generation.ProductionEngine.Item(fragments.typedLeaf(inputKind,"seed-"+seed),inputKind,null,inputColor)):inputs,
            wanted,request.pool()>0?request.pool():64,request.maxDepth()>0?request.maxDepth():4,
            request.maxFirings(),request.maxResults(),java.time.Duration.ofMillis(Math.max(1,request.wallMillis())));
        var outputs=new ArrayList<OutputRef>();
        var outputRows=new ArrayList<Map<String,Object>>();
        var portByKind=new LinkedHashMap<String,String>();
        for(var port:outputPorts)portByKind.put(String.valueOf(port.get("kind")),String.valueOf(port.get("port")));
        for(var out:result.outputs()){
            long fragment=out.fragment();
            String rendered=renderArtifact(out.kind(),fragment);
            Ref artifact=storeArtifact(request.systemRef(),schemas.getOrDefault(out.kind(),Contract.SCHEMA_SCENE_CLAIMS),"application/json",rendered,out.derivation(),out.name());
            String port=portByKind.getOrDefault(out.kind(),"output");
            outputs.add(new OutputRef(port,artifact,out.derivation()));
            outputRows.add(Map.of("port",port,"artifactRef",artifact.toMap(),"schemaRef",schemas.getOrDefault(out.kind(),Contract.SCHEMA_SCENE_CLAIMS),"kind",out.kind(),"derivationId",out.derivation()==null?0:out.derivation(),"name",out.name()==null?"":out.name()));
        }
        String status=outputs.isEmpty()?"NO_DERIVATION_WITHIN_BOUNDS":result.truncated()?"PARTIAL_BOUNDED":"COMPLETE";
        var limits=Map.<String,Object>of("wallMillis",request.wallMillis(),"maxFirings",request.maxFirings(),"maxResults",request.maxResults(),"maxDepth",request.maxDepth());
        var metrics=Map.<String,Object>of("firings",result.firings(),"derivations",result.derivations(),"links",result.links().size(),"typed",true);
        persistExecution(request.operationId(),request.systemRef(),seed,limits,status,inputBindings,outputPorts,outputRows);
        return new GenerationResult(status,List.copyOf(outputs),List.of(),request.operationId(),limits,metrics,List.of(Map.of("descriptor","(typed constraints)","status","UNKNOWN")),result.status());
    }
    private String renderArtifact(String kind,long fragment)throws SQLException{
        if("scene".equals(kind))return dumbmachine.generation.Renderers.renderScene(c,fragment);
        if("manifest".equals(kind))return dumbmachine.generation.Renderers.renderManifest(c,fragment);
        return Sql.string(c,"SELECT surface FROM fragments WHERE id=?",fragment);
    }
    private void persistExecution(String operationId,Ref systemRef,long seed,Map<String,Object> limits,String status,
                                  List<Map<String,Object>> inputs,List<Map<String,Object>> ports,List<Map<String,Object>> outputs)throws SQLException{
        String refId=operationId;
        String limitsJson=Canonical.write(limits);
        Sql.transaction(c,()->{
            long run=Sql.insert(c,"INSERT INTO execution_runs(ref_namespace,ref_id,version,operation_id,system_ref,seed,limits,status) VALUES(?,?,?,?,?,?,?,?) RETURNING id",
                "dumbmachine.execution",refId,"v1",operationId,Canonical.write(systemRef.toMap()),seed,limitsJson,status);
            for(var input:inputs)
                Sql.update(c,"INSERT INTO execution_inputs(run_id,port,artifact_ref,fragment_id,kind) VALUES(?,?,?,?,?)",run,
                    String.valueOf(input.get("port")),Canonical.write(input.get("artifactRef")),((Number)input.get("fragmentId")).longValue(),String.valueOf(input.get("kind")));
            for(var port:ports)
                Sql.update(c,"INSERT INTO execution_ports(run_id,port,schema_ref) VALUES(?,?,?)",run,String.valueOf(port.get("port")),String.valueOf(port.get("schemaRef")));
            for(var out:outputs)
                Sql.update(c,"INSERT INTO execution_outputs(run_id,port,artifact_ref,schema_ref,kind,derivation_id,name) VALUES(?,?,?,?,?,?,?)",run,
                    String.valueOf(out.get("port")),Canonical.write(out.get("artifactRef")),String.valueOf(out.get("schemaRef")),String.valueOf(out.get("kind")),((Number)out.get("derivationId")).longValue(),String.valueOf(out.get("name")));
            return null;
        });
    }
    /** Inspect a persisted execution: bindings, requested ports and produced outputs. */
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
    /** Durable artifact intake for typed inputs and publication (exact content-hash ref returned). */
    public Ref ingestArtifact(String schemaRef,String mediaType,String content)throws SQLException{
        return ingestArtifact(schemaRef,mediaType,content,null);
    }
    /** Durable named artifact intake (e.g. a source component with a meaningful name). */
    public Ref ingestArtifact(String schemaRef,String mediaType,String content,String name)throws SQLException{
        return storeArtifact(Ref.of("dumbmachine.input","batch","v1",""),schemaRef,mediaType,content,null,name);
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
        return storeArtifact(systemRef,schemaRef,mediaType,content,derivation,null);
    }
    private Ref storeArtifact(Ref systemRef,String schemaRef,String mediaType,String content,Long derivation,String name)throws SQLException{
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
    /** Production systems as versioned evaluators: a sealed grammar version runs the typed/token engine
     *  against a goal and returns a recognition verdict, recorded as a judgment under a derivability criterion. */
    public String evaluateRecognition(Ref systemRef,List<String> goalKinds,int limit)throws Exception{
        long version=grammarVersionId(systemRef);
        var engine=new dumbmachine.generation.ProductionEngine(c);
        var fragments=new dumbmachine.fragments.Fragments(c);
        var seedItem=new dumbmachine.generation.ProductionEngine.Item(fragments.typedLeaf("claim","seed-"+System.nanoTime()),"claim",null,1);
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

    // ---- typed criteria-parameterized matched evaluation (scientific subroutine) ----
    /** Matched evaluation of a trial against its parent for a typed kind: ONE input-leaf set derived
     *  from the trial's own typed rules is fed identically to both versions, produced artifacts are
     *  judged by host structural checks under the named evaluator (verdicts VERIFIED/FAILED/NO_OUTPUT),
     *  and a policy-versioned conclusion recommends promote, veto (external evidence) or no action;
     *  externally supplied evidence joins the conclusion and can veto it but never replaces structural
     *  observation. Journal-backed and replay-safe. */
    public Map<String,Object> evaluateTyped(String opIdArgument,Ref parent,Ref trial,String kind,String criterionRef,
                                            String evaluatorRef,long seed,int pool,List<EvidenceService.Flink> externalRefs)throws Exception{
        String opId=opId(opIdArgument,"eval-typed");
        Map<String,Object> request=Map.of("operation","evaluate-typed","parent",parent.toMap(),"trial",trial.toMap(),
            "kind",kind,"criterion",criterionRef,"evaluator",evaluatorRef,"seed",seed,"pool",pool);
        var journal=new OperationJournal(c);
        journal.record(opId,Contract.VERSION,request);
        Map<String,Object> stored=journal.storedResult(opId);
        if(stored!=null)return stored;
        if(journal.get(opId).terminal())throw new IllegalStateException("Operation terminal without a stored result: "+opId);
        if(!journal.claim(opId))throw new IllegalStateException("Operation already claimed or in progress: "+opId);
        try{
            long parentVersion=grammarVersionId(parent),trialVersion=grammarVersionId(trial);
            var engine=new dumbmachine.generation.ProductionEngine(c);
            var matchedInputs=matchedInputs(trialVersion,kind,seed);
            var parentResult=engine.generate(parentVersion,engine.typedRules(parentVersion),matchedInputs.items,
                Set.of(kind),Math.max(2,pool),2,200,20,java.time.Duration.ofSeconds(30));
            var trialResult=engine.generate(trialVersion,engine.typedRules(trialVersion),matchedInputs.items,
                Set.of(kind),Math.max(2,pool),2,200,20,java.time.Duration.ofSeconds(30));
            var parentMetrics=typedMetrics(parentVersion,kind,parentResult,matchedInputs.leaves);
            var trialMetrics=typedMetrics(trialVersion,kind,trialResult,matchedInputs.leaves);
            recordEvaluationObservation(parentVersion,kind,seed,parentMetrics);
            recordEvaluationObservation(trialVersion,kind,seed,trialMetrics);
            var parentJudge=judgeTypedArtifacts(parent,evaluatorRef,parent,parentVersion,kind,seed,parentResult);
            var trialJudge=judgeTypedArtifacts(trial,evaluatorRef,trial,trialVersion,kind,seed,trialResult);
            double p=((Number)parentMetrics.get("outputs")).doubleValue(),t=((Number)trialMetrics.get("outputs")).doubleValue();
            String comparison=t>p&&t>0?"trial-outperforms":p>t?"parent-outperforms":"inconclusive";
            boolean veto=externalVeto(externalRefs);
            String recommendation=veto?"veto":("VERIFIED".equals(trialJudge.verdict)&&"trial-outperforms".equals(comparison)
                ?"promote":"VERIFIED".equals(trialJudge.verdict)?"neutral":"no-promote");
            String conclusionRef=recordConclusion(parent,trial,kind,seed,criterionRef,parentMetrics,trialMetrics,
                parentJudge,trialJudge,externalRefs,comparison,recommendation);
            var result=new LinkedHashMap<String,Object>();
            result.put("operation","evaluate-typed");
            result.put("opId",opId);
            result.put("parent",parent.toMap());
            result.put("trial",trial.toMap());
            result.put("kind",kind);
            result.put("criterion",criterionRef);
            result.put("evaluator",evaluatorRef);
            result.put("matchedInputs",matchedInputs.surfaces);
            result.put("parentMetrics",parentMetrics);
            result.put("trialMetrics",trialMetrics);
            result.put("parentJudgment",parentJudge.asMap());
            result.put("trialJudgment",trialJudge.asMap());
            result.put("comparison",comparison);
            result.put("recommendation",recommendation);
            result.put("conclusionRef",conclusionRef);
            journal.completed(opId,result);
            return result;
        }catch(Exception failure){
            journal.rejected(opId,failure.getClass().getSimpleName()+": "+failure.getMessage());
            throw failure;
        }
    }
    /** Matched evaluation followed by promote-if-recommended: the trial replaces the current head only
     *  when evaluation recommends promote; every step (evaluation and promotion) is journaled, so
     *  retries replay the original promotion exactly once. */
    public Map<String,Object> improveTyped(String opIdArgument,Ref parent,Ref trial,String kind,String criterionRef,
                                           String evaluatorRef,long seed,int pool,List<EvidenceService.Flink> externalRefs)throws Exception{
        String opId=opId(opIdArgument,"improve-typed");
        Map<String,Object> request=Map.of("operation","improve-typed","parent",parent.toMap(),"trial",trial.toMap(),
            "kind",kind,"criterion",criterionRef,"evaluator",evaluatorRef,"seed",seed,"pool",pool);
        var journal=new OperationJournal(c);
        journal.record(opId,Contract.VERSION,request);
        Map<String,Object> stored=journal.storedResult(opId);
        if(stored!=null)return stored;
        if(journal.get(opId).terminal())throw new IllegalStateException("Operation terminal without a stored result: "+opId);
        if(!journal.claim(opId))throw new IllegalStateException("Operation already claimed or in progress: "+opId);
        try{
            var evaluation=evaluateTyped(opId+"-eval",parent,trial,kind,criterionRef,evaluatorRef,seed,pool,externalRefs);
            String recommendation=String.valueOf(evaluation.get("recommendation"));
            boolean promoted=false;
            String promotionConclusion=null;
            if("promote".equals(recommendation)){
                long head=new PopulationStore(c).defaultLearner().currentVersion();
                promoted=true;
                promotionConclusion=selectPromote(opId+"-promote",new Ref("dumbmachine.system","l1","v1","junk"),
                    systemRef(head),trial,criterionRef,
                    Map.of("comparison",evaluation.get("comparison"),"recommendation",recommendation),
                    "bounded typed pools; matched inputs and artifact evaluator verdicts inform the conclusion");
            }
            var result=new LinkedHashMap<String,Object>();
            result.put("operation","improve-typed");
            result.put("opId",opId);
            result.put("evaluation",evaluation);
            result.put("recommendation",recommendation);
            result.put("promoted",promoted);
            if(promotionConclusion!=null)result.put("promotionConclusion",promotionConclusion);
            journal.completed(opId,result);
            return result;
        }catch(Exception failure){
            journal.rejected(opId,failure.getClass().getSimpleName()+": "+failure.getMessage());
            throw failure;
        }
    }
    /** One matched input-leaf set derived from the trial's typed rules; the same leaves feed both versions. */
    private record MatchedInputs(List<dumbmachine.generation.ProductionEngine.Item> items,List<Long> leaves,List<String> surfaces){}
    private MatchedInputs matchedInputs(long trialVersion,String kind,long seed)throws SQLException{
        var engine=new dumbmachine.generation.ProductionEngine(c);
        var rules=engine.typedRules(trialVersion);
        if(rules.isEmpty())return new MatchedInputs(List.of(),List.of(),List.of());
        var rule=rules.get(0);
        var fragments=new dumbmachine.fragments.Fragments(c);
        String surfaceA="matched-"+kind+"-"+seed+"-1",surfaceB="matched-"+kind+"-"+seed+"-2";
        long a=fragments.typedLeaf(rule.leftKind(),surfaceA);
        long b=fragments.typedLeaf(rule.leftKind(),surfaceB);
        return new MatchedInputs(List.of(
            new dumbmachine.generation.ProductionEngine.Item(a,rule.leftKind(),null,rule.leftColor()),
            new dumbmachine.generation.ProductionEngine.Item(b,rule.leftKind(),null,rule.leftColor())),
            List.of(a,b),List.of(surfaceA,surfaceB));
    }
    private Map<String,Object> typedMetrics(long version,String kind,dumbmachine.generation.ProductionEngine.Result result,List<Long> leaves){
        var m=new LinkedHashMap<String,Object>();
        m.put("version",version);
        m.put("kind",kind);
        m.put("derivable",!result.outputs().isEmpty());
        m.put("outputs",result.outputs().size());
        m.put("derivations",result.derivations());
        m.put("links",result.links().size());
        m.put("firings",result.firings());
        m.put("bounded",result.truncated());
        m.put("matchedLeaves",leaves);
        m.put("matchedInputs",leaves.stream().map(String::valueOf).toList());
        return m;
    }
    private void recordEvaluationObservation(long version,String kind,long seed,Map<String,Object> metrics)throws SQLException{
        String eventId="ev-"+version+"-"+kind+"-"+seed;
        new EvidenceService(c).recordEvent(new EvidenceService.Event(
            new EvidenceService.Flink("dumbmachine.evaluation",eventId),
            List.of(systemRef(version)),"matched.evaluation","dumbmachine/matched-evaluation/1",metrics,
            java.time.Instant.now().toString(),null,List.of()));
    }
    private record JudgeResult(String verdict,String judgmentRef,Map<String,Object> checks){
        Map<String,Object> asMap(){
            var m=new LinkedHashMap<String,Object>();
            m.put("verdict",verdict);
            m.put("judgmentRef",judgmentRef);
            m.put("checks",checks);
            return m;
        }
    }
    /** Artifact-level evaluator: persists produced artifacts (content-addressed) and judges each by host
     *  structural checks for the kind; one durable judgment records real verdicts, never mock metrics. */
    private JudgeResult judgeTypedArtifacts(Ref system,String evaluatorRef,Ref evidenceSubject,
                                            long version,String kind,long seed,
                                            dumbmachine.generation.ProductionEngine.Result result)throws Exception{
        var evidence=new EvidenceService(c);
        evidence.addCriterion(new EvidenceService.Criterion("dumbmachine/artifact-quality/1",1,"Host artifact structural quality","BINARY","artifact-level host checks on produced artifacts"));
        var artifacts=new ArrayList<Map<String,Object>>();
        var observationRefs=new ArrayList<EvidenceService.Flink>();
        var allChecks=new ArrayList<Map<String,Object>>();
        for(var out:result.outputs()){
            String rendered=renderArtifact(out.kind(),out.fragment());
            String schemaRef="manifest".equals(out.kind())||"source".equals(out.kind())
                ?Contract.SCHEMA_SOFTWARE_SOURCE:Contract.SCHEMA_SCENE_CLAIMS;
            Ref artifactRef=storeArtifact(system,schemaRef,"application/json",rendered,out.derivation(),out.name());
            var check=structuralChecks(out.kind(),out.fragment(),rendered);
            artifacts.add(Map.of("name",out.name()==null?"":out.name(),"kind",out.kind(),"fragmentId",out.fragment(),
                "artifactRef",artifactRef.toMap(),"ok",Boolean.TRUE.equals(check.get("ok"))));
            allChecks.add(check);
            observationRefs.add(new EvidenceService.Flink("dumbmachine.artifact",artifactRef.id()));
        }
        String verdict=result.outputs().isEmpty()?"NO_OUTPUT":
            artifacts.stream().allMatch(a->Boolean.TRUE.equals(a.get("ok")))?"VERIFIED":"FAILED";
        String judgmentRef="jg-art-"+version+"-"+kind+"-"+seed;
        var outcome=new LinkedHashMap<String,Object>();
        outcome.put("verdict",verdict);
        outcome.put("artifacts",artifacts);
        outcome.put("checks",allChecks);
        outcome.put("evaluator",evaluatorRef);
        evidence.addJudgment(new EvidenceService.Judgment(judgmentRef,List.of(evidenceSubject),"dumbmachine/artifact-quality/1",evaluatorRef,
            List.copyOf(observationRefs),outcome,"REPORTED",null,java.time.Instant.now().toString(),null));
        return new JudgeResult(verdict,judgmentRef,outcome);
    }
    /** Host structural checks for a produced artifact of a typed kind. These are real content checks:
     *  scene prose must render distinct claims; manifests must parse, carry the schema, and have files
     *  whose names, content and content hashes are valid. */
    private Map<String,Object> structuralChecks(String kind,long fragment,String rendered)throws SQLException{
        var checks=new LinkedHashMap<String,Object>();
        boolean ok;
        if("scene".equals(kind)){
            var leaves=leafSurfaces(fragment);
            long distinct=leaves.stream().distinct().count();
            checks.put("proseNonBlank",!rendered.isBlank());
            checks.put("distinctClaims",distinct);
            checks.put("claimsRendered",leaves.size());
            ok=!rendered.isBlank()&&distinct>=2&&leaves.size()==distinct;
        }else if("manifest".equals(kind)){
            try{
                var parsed=(Map<?,?>)dumbmachine.oracle.Json.parse(rendered);
                boolean schemaOk="dumbmachine/software-source".equals(dumbmachine.oracle.Json.text(parsed.get("schema")));
                var files=(List<?>)parsed.get("files");
                boolean filesOk=files!=null&&!files.isEmpty();
                var fileChecks=new ArrayList<Map<String,Object>>();
                if(files!=null)for(var f:files){
                    var fm=(Map<?,?>)f;
                    String name=String.valueOf(fm.get("name"));
                    String content=String.valueOf(fm.get("content"));
                    boolean hashOk=String.valueOf(fm.get("contentHash")).equals(Contract.hash(content));
                    fileChecks.add(Map.of("name",name,"contentNonBlank",!content.isBlank(),"hashValid",hashOk));
                    if(name.isBlank()||content.isBlank()||!hashOk)filesOk=false;
                }
                checks.put("schemaOk",schemaOk);
                checks.put("filesOk",filesOk);
                checks.put("fileChecks",fileChecks);
                ok=schemaOk&&filesOk;
            }catch(Exception parseFailure){
                checks.put("parseable",false);
                ok=false;
            }
        }else{
            checks.put("contentNonBlank",!rendered.isBlank());
            ok=!rendered.isBlank();
        }
        checks.put("ok",ok);
        return checks;
    }
    /** Distinct leaf surfaces of a typed fragment subtree, structural order, depth-bounded and cycle-safe. */
    private List<String> leafSurfaces(long fragment)throws SQLException{
        var out=new ArrayList<String>();
        walkLeaves(fragment,new HashSet<>(),0,out);
        return List.copyOf(out);
    }
    private void walkLeaves(long fragment,Set<Long> seen,int depth,List<String> out)throws SQLException{
        if(depth>16||!seen.add(fragment))return;
        List<Long> kids;
        try(var p=Sql.prepare(c,"SELECT child_id FROM fragment_children WHERE fragment_id=? ORDER BY position",fragment);
            var r=p.executeQuery()){
            kids=new ArrayList<>();
            while(r.next())kids.add(r.getLong(1));
        }
        if(kids.isEmpty()){
            String surface=Sql.string(c,"SELECT surface FROM fragments WHERE id=?",fragment);
            if(surface!=null)out.add(surface);
            return;
        }
        for(long kid:kids)walkLeaves(kid,seen,depth+1,out);
    }
    /** External evidence can veto promotion: any referenced observation with a negative vote or explicit
     *  veto flag overrides a structural recommendation. Absent evidence is not a veto. */
    private boolean externalVeto(List<EvidenceService.Flink> externalRefs)throws SQLException{
        if(externalRefs==null||externalRefs.isEmpty())return false;
        for(var ref:externalRefs){
            try(var p=Sql.prepare(c,"SELECT payload FROM evidence_events WHERE event_source=? AND event_id=?",ref.namespace(),ref.eventId());
                var r=p.executeQuery()){
                if(!r.next())continue; // unknown external reference: not authoritative on its own
                Object payload=dumbmachine.oracle.Json.parse(r.getString(1));
                if(payload instanceof Map<?,?> m){
                    if(Boolean.TRUE.equals(m.get("veto")))return true;
                    if("negative".equals(String.valueOf(m.get("vote"))))return true;
                }
            }
        }
        return false;
    }
    private String recordConclusion(Ref parent,Ref trial,String kind,long seed,String criterionRef,Map<String,Object> parentMetrics,
                                    Map<String,Object> trialMetrics,JudgeResult parentJudge,JudgeResult trialJudge,
                                    List<EvidenceService.Flink> externalRefs,String comparison,String recommendation)throws SQLException{
        var evidence=new EvidenceService(c);
        long parentVersion=grammarVersionId(parent),trialVersion=grammarVersionId(trial);
        double p=(Number)parentMetrics.get("outputs")==null?0:((Number)parentMetrics.get("outputs")).doubleValue();
        double t=(Number)trialMetrics.get("outputs")==null?0:((Number)trialMetrics.get("outputs")).doubleValue();
        String parentMetricRef="jg-"+parentVersion+"-"+kind+"-"+seed,trialMetricRef="jg-"+trialVersion+"-"+kind+"-"+seed;
        evidence.addJudgment(new EvidenceService.Judgment(parentMetricRef,List.of(parent),criterionRef,"dumbmachine/production-engine/1",
            List.of(new EvidenceService.Flink("dumbmachine.evaluation","ev-"+parentVersion+"-"+kind+"-"+seed)),parentMetrics,"REPORTED",null,java.time.Instant.now().toString(),null));
        evidence.addJudgment(new EvidenceService.Judgment(trialMetricRef,List.of(trial),criterionRef,"dumbmachine/production-engine/1",
            List.of(new EvidenceService.Flink("dumbmachine.evaluation","ev-"+trialVersion+"-"+kind+"-"+seed)),trialMetrics,"REPORTED",null,java.time.Instant.now().toString(),null));
        var refs=new ArrayList<EvidenceService.Flink>();
        refs.add(new EvidenceService.Flink("dumbmachine.evaluation","ev-"+parentVersion+"-"+kind+"-"+seed));
        refs.add(new EvidenceService.Flink("dumbmachine.evaluation","ev-"+trialVersion+"-"+kind+"-"+seed));
        if(externalRefs!=null)refs.addAll(externalRefs);
        String conclusionRef=Contract.randomId("cn");
        evidence.addConclusion(new EvidenceService.Conclusion(conclusionRef,List.of(trial),"dumbmachine/typed-comparison/1",
            List.of(new EvidenceService.Flink("dumbmachine.judgment",parentMetricRef),new EvidenceService.Flink("dumbmachine.judgment",trialMetricRef),
                new EvidenceService.Flink("dumbmachine.judgment",parentJudge.judgmentRef()),new EvidenceService.Flink("dumbmachine.judgment",trialJudge.judgmentRef())),
            refs,java.time.Instant.now().toString(),
            Map.of("comparison",comparison,"recommendation",recommendation,
                "parentVerdict",parentJudge.verdict(),"trialVerdict",trialJudge.verdict(),
                "parentOutputs",p,"trialOutputs",t,"externalEvidence",externalRefs==null?0:externalRefs.size()),
            "bounded typed pools; absence within bounds is not invalidity; external evidence joins and may veto but never overrides structural observations"));
        return conclusionRef;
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
