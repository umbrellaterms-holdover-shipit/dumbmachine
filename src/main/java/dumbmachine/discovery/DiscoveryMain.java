package dumbmachine.discovery;

import dumbmachine.generation.Generator;
import dumbmachine.generation.Mechanics;
import dumbmachine.oracle.Json;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.util.*;

/** Headless JSON-lines discovery process for the Gate H bridge (dumbmachine side).
 *
 *  <p>Exposes the ONE fragment/color/rule machinery to an external director through a governed
 *  interface: the director asks for the real decision set (recognition hypotheses/parses,
 *  generation branches, expansion of a chosen derivation's children), scores the candidates itself
 *  (e.g. with the Ganglion score service), and returns the scores here; {@code choose} persists the
 *  chosen branch plus the director's oracle evidence in the {@code discovery_decisions} ledger
 *  (schema v30). Without scores the same budgeted run picks the deterministic first candidate
 *  (unguided), so guided and unguided modes stay comparable. All symbolic meaning lives in the
 *  director; this machine stays domain-free over colors/rules/fragments.</p>
 *
 *  <p>Protocol: one JSON request per stdin line, one JSON response per stdout line.
 *  Ops: create (optional file path; else memory), corpus (install the checked-in corpus seed),
 *  recognize, generate, children, choose, promote, stats, hello, exit.</p>
 */
public final class DiscoveryMain {
    private Connection c;
    private final Map<String,Map<Integer,Discovery.Decision>> pending=new HashMap<>();
    private boolean closed;

    private static final Mechanics.Bounds DEFAULT_BOUNDS=new Mechanics.Bounds(8,1000,500,200,Duration.ofSeconds(30),7);
    private static final Duration OP_TIMEOUT=Duration.ofSeconds(30);

    // ------------------------------------------------------------------ request handling
    @SuppressWarnings("unchecked")
    public String handleLine(String line){
        try{
            Object raw=Json.parse(line.trim());
            if(!(raw instanceof Map<?,?> m))return err("request must be a JSON object");
            String op=text(m,"op");
            switch(op){
                case "create" -> {
                    requireOpen();
                    closeDb();
                    Object path=m.get("path");
                    c=path!=null?Database.open(Path.of(Json.text(m.get("path")))):Database.memory();
                    pending.clear();
                    return ok("create",Map.of());
                }
                case "hello" -> {
                    requireOpen();
                    return ok("hello",Map.of("schema",Database.SCHEMA_VERSION,"corpusWords",Discovery.corpusWords().size()));
                }
                case "corpus" -> {
                    requireConnection();
                    var corpus=Discovery.installCorpus(c,Discovery.corpusWords());
                    var out=new LinkedHashMap<String,Object>();
                    out.put("version",corpus.version());
                    out.put("stemColor",corpus.stem());
                    out.put("edColor",corpus.ed());
                    out.put("ingColor",corpus.ing());
                    out.put("pastColor",corpus.past());
                    out.put("presColor",corpus.pres());
                    out.put("sentColor",corpus.sent());
                    out.put("pastcColor",corpus.pastc());
                    out.put("repColor",corpus.rep());
                    out.put("stems",corpus.stems());
                    return ok("corpus",out);
                }
                case "recognize" -> {
                    requireConnection();
                    long version=reqLong(m,"version");
                    String material=text(m,"material");
                    String session=text(m,"session");
                    int step=(int)reqLong(m,"step");
                    if(step<0)throw new IllegalArgumentException("step must be >=0");
                    var d=Discovery.recognitionHypotheses(c,version,material,DEFAULT_BOUNDS,session,step);
                    return decision("recognize",d);
                }
                case "generate" -> {
                    requireConnection();
                    long version=reqLong(m,"version");
                    long color=reqLong(m,"color");
                    String session=text(m,"session");
                    int step=(int)reqLong(m,"step");
                    int resultCap=(int)optLong(m,"resultCap",30);
                    var req=new Generator.Request(version,7,(int)optLong(m,"pool",16),(int)optLong(m,"depth",4),
                        (int)optLong(m,"minTokens",1),(int)optLong(m,"maxTokens",3),
                        (int)optLong(m,"firingCap",500),resultCap,color,List.of(),Map.of(),OP_TIMEOUT);
                    var d=Discovery.generationBranches(c,req,color,session,step,resultCap);
                    return decision("generate",d);
                }
                case "children" -> {
                    requireConnection();
                    long version=reqLong(m,"version");
                    long derivation=reqLong(m,"derivation");
                    String session=text(m,"session");
                    int step=(int)reqLong(m,"step");
                    int resultCap=(int)optLong(m,"resultCap",30);
                    var d=Discovery.childBranches(c,version,derivation,session,step,resultCap);
                    return decision("children",d);
                }
                case "parseChildren" -> {
                    requireConnection();
                    long version=reqLong(m,"version");
                    String material=text(m,"material");
                    String session=text(m,"session");
                    int step=(int)reqLong(m,"step");
                    int start=(int)reqLong(m,"start");
                    int end=(int)reqLong(m,"end");
                    long production=reqLong(m,"production");
                    var r=new Mechanics(c).recognize(new Mechanics.RecognizeRequest(version,material,0,0,DEFAULT_BOUNDS));
                    Mechanics.Parse match=null;
                    for(var p:r.fullCoverage())
                        if(p.start()==start&&p.end()==end&&p.production()==production){match=p;break;}
                    if(match==null)throw new IllegalStateException("parse "+start+":"+end+":"+production+
                        " not reproduced for '"+material+"' (status "+r.status()+")");
                    var d=Discovery.recognitionChildren(version,match,session,step);
                    return decision("parseChildren",d);
                }
                case "choose" -> {
                    requireConnection();
                    String session=text(m,"session");
                    int step=(int)reqLong(m,"step");
                    var at=pending.get(session);
                    if(at==null||!at.containsKey(step))throw new IllegalStateException("No decision cached for session "+session+" step "+step);
                    var d=at.get(step);
                    List<Object> scores=(List<Object>)m.get("scores");
                    Discovery.ScoreProvider provider=null;
                    int index=(int)optLong(m,"index",-1);
                    if(scores!=null){
                        var scoreList=List.copyOf(scores);
                        provider=cand->{
                            for(int i=0;i<d.candidates().size();i++)
                                if(d.candidates().get(i).identity().equals(cand.identity()))return scoreAt(scoreList,i);
                            return Double.NaN;
                        };
                        index=-1; // scores decide the branch (guided)
                    }
                    String evidence=optString(m,"evidence");
                    var chosen=Discovery.advance(c,session,reqLong(m,"version"),d,provider,index,evidence);
                    var out=new LinkedHashMap<String,Object>();
                    out.put("decisionId",chosen.decisionId());
                    out.put("chosenIdentity",chosen.candidate().identity());
                    out.put("chosenKind",chosen.candidate().kind().name());
                    out.put("score",Double.isFinite(chosen.score())?chosen.score():null);
                    out.put("guided",chosen.guided());
                    out.put("derivation",chosen.derivationId()>=0?chosen.derivationId():null);
                    out.put("candidateCount",d.candidates().size());
                    return ok("choose",out);
                }
                case "promote" -> {
                    requireConnection();
                    long version=Discovery.promoteMembership(c,reqLong(m,"parent"),
                        optString(m,"label"),reqLong(m,"fragment"),reqLong(m,"color"),optString(m,"evidence"));
                    return ok("promote",Map.of("version",version));
                }
                case "stats" -> {
                    requireConnection();
                    String session=text(m,"session");
                    var out=new LinkedHashMap<String,Object>();
                    out.put("decisions",count("SELECT COUNT(*) FROM discovery_decisions WHERE session_ref=?",session));
                    out.put("guided",count("SELECT COUNT(*) FROM discovery_decisions WHERE session_ref=? AND guided=1",session));
                    out.put("unguided",count("SELECT COUNT(*) FROM discovery_decisions WHERE session_ref=? AND guided=0",session));
                    out.put("candidates",count("SELECT COALESCE(SUM(candidate_count),0) FROM discovery_decisions WHERE session_ref=?",session));
                    out.put("derivations",count("SELECT COUNT(DISTINCT derivation_id) FROM discovery_decisions WHERE session_ref=? AND derivation_id IS NOT NULL",session));
                    out.put("pending",pending.getOrDefault(session,Map.of()).size());
                    return ok("stats",out);
                }
                case "exit" -> {
                    closeDb();
                    return ok("exit",Map.of());
                }
                default -> throw new IllegalArgumentException("unknown op: "+op);
            }
        }catch(Throwable t){
            return err(t.getMessage()==null?t.getClass().getSimpleName():t.getMessage());
        }
    }

    // ------------------------------------------------------------------ helpers
    private String decision(String op,Discovery.Decision d){
        pending.computeIfAbsent(d.sessionRef(),k->new HashMap<>()).put(d.step(),d);
        var out=new LinkedHashMap<String,Object>();
        out.put("step",d.step());
        out.put("session",d.sessionRef());
        out.put("kind",d.kind().name());
        out.put("description",d.description());
        out.put("candidateCount",d.candidates().size());
        var arr=new ArrayList<Object>();
        for(var cand:d.candidates()){
            var c=new LinkedHashMap<String,Object>();
            c.put("identity",cand.identity());
            c.put("kind",cand.kind().name());
            c.put("payload",cand.payload());
            arr.add(c);
        }
        out.put("candidates",arr);
        return ok(op,out);
    }
    private void requireOpen(){
        if(closed)throw new IllegalStateException("process closed");
    }
    private void requireConnection(){
        requireOpen();
        if(c==null)throw new IllegalStateException("no database: send {\\\"op\\\":\\\"create\\\"} first");
    }
    private void closeDb(){
        if(c!=null){try{c.close();}catch(Throwable ignored){}c=null;}
    }
    private long count(String sql,String arg){
        try(var p=Sql.prepare(c,sql,arg);var r=p.executeQuery()){
            return r.next()?r.getLong(1):0;
        }catch(SQLException e){
            throw new IllegalStateException("stats query failed: "+e.getMessage(),e);
        }
    }
    @SuppressWarnings("unchecked")
    private static double scoreAt(List<Object> scores,int i){
        if(i<0||i>=scores.size())return Double.NaN;
        Object v=scores.get(i);
        if(!(v instanceof Number n))return Double.NaN;
        double d=n.doubleValue();
        return Double.isFinite(d)?d:Double.NaN;
    }
    private static String text(Map<?,?> m,String key){
        Object v=m.get(key);
        if(!(v instanceof String s)||s.isBlank())throw new IllegalArgumentException("missing/bad "+key+": "+v);
        return s;
    }
    private static String optString(Map<?,?> m,String key){
        Object v=m.get(key);
        return v instanceof String s&&!s.isBlank()?s:null;
    }
    private static long reqLong(Map<?,?> m,String key){
        Object v=m.get(key);
        if(!(v instanceof Number n))throw new IllegalArgumentException("missing/bad number "+key+": "+v);
        return n.longValue();
    }
    private static long optLong(Map<?,?> m,String key,long def){
        Object v=m.get(key);
        return v instanceof Number n?n.longValue():def;
    }
    private static String ok(String op,Map<String,Object> extra){
        var out=new LinkedHashMap<String,Object>();
        out.put("ok",true);
        out.put("op",op);
        out.putAll(extra==null?Map.of():extra);
        return JsonOut.write(out);
    }
    private static String err(String message){
        return JsonOut.write(Map.of("ok",false,"error",message));
    }

    // ------------------------------------------------------------------ process entry
    /** JSON-lines over stdio: one request per line in, one response per line out. */
    public static void main(String[] args)throws IOException{
        var service=new DiscoveryMain();
        try(BufferedReader in=new BufferedReader(new InputStreamReader(System.in,StandardCharsets.UTF_8));
            PrintWriter out=new PrintWriter(new OutputStreamWriter(System.out,StandardCharsets.UTF_8),true)){
            String line;
            while((line=in.readLine())!=null){
                if(line.isBlank())continue;
                String response=service.handleLine(line);
                out.println(response);
                if(line.contains("\"exit\""))break;
            }
        }
    }
}
