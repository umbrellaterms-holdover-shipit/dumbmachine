package dumbmachine;

import dumbmachine.discovery.Discovery;
import dumbmachine.discovery.DiscoveryMain;
import dumbmachine.generation.Generator;
import dumbmachine.generation.Mechanics;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.time.Duration;
import java.util.*;

/** Gate H bridge (DumbMachine side): the additive externally-guidable discovery interface over the
 *  ONE fragment/color/rule machinery. Real imported English corpus, real Mechanics hypotheses and
 *  competing parses as recognition candidates, real bounded Generator outputs (persisted
 *  derivations) as generation branches, recursive branch expansion in both directions, guided
 *  (external-score argmax) and unguided (deterministic first) advance under the same budgets, the
 *  v27 discovery_decisions ledger with oracle evidence, genuine membership promotion, and the
 *  headless JSON-lines protocol. Pure Java + native CLIPS worker; no mock, no provider calls. */
public final class DiscoveryTest {
    private static void check(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static final Duration TIMEOUT=Duration.ofSeconds(30);
    private static final Mechanics.Bounds BOUNDS=new Mechanics.Bounds(8,1000,500,200,TIMEOUT,7);

    private static long first(Connection c,String sql,Object...args)throws SQLException{return Sql.number(c,sql,args);}

    // ------------------------------------------------------------------ corpus + recognition
    private static long corpusAndRecognition(Connection c)throws Exception{
        var corpus=Discovery.installCorpus(c,Discovery.corpusWords());
        long version=corpus.version();
        check(corpus.stems().size()==10,"expected 10 corpus stems, got "+corpus.stems().size());
        var mech=new Mechanics(c);
        var jumped=mech.recognize(new Mechanics.RecognizeRequest(version,"jumped",0,0,BOUNDS));
        check(jumped.status().equals(Mechanics.STATUS_VERIFIED),"unseen composed 'jumped' must verify: "+jumped.status());
        // "walked" is genuinely ambiguous: the real past rule and the competing literal past rule.
        var r=Discovery.recognitionHypotheses(c,version,"walked",BOUNDS,"session-rec",0);
        check(r.kind()==Discovery.Kind.COLOR_CHOICE,"recognition decision must be COLOR_CHOICE");
        check(r.candidateCount()>=2,"Walker parses must compete: "+r.description());
        List<String> parsePayloads=new ArrayList<>();
        Discovery.Candidate past=null,pastc=null;
        for(var cand:r.candidates()){
            if(cand.identity().startsWith("parse:")){
                parsePayloads.add(cand.identity());
                long color=(Long)cand.payload().get("color");
                if(color==corpus.past()&&past==null)past=cand;
                if(color==corpus.pastc()&&pastc==null)pastc=cand;
            }
        }
        check(past!=null&&pastc!=null,"both past and competing past parses must be real candidates: "+parsePayloads);
        check(past.payload().get("children") instanceof List<?> children&&!children.isEmpty(),
            "chosen parse payload must carry its real children");
        // Unknown stem word yields a hypothesis for the stem interval (never automatic membership).
        var hyp=Discovery.recognitionHypotheses(c,version,"zumped",BOUNDS,"session-rec",1);
        check(!hyp.candidates().isEmpty(),"expected an unknown-span hypothesis");
        var h0=hyp.candidates().get(0);
        check(h0.identity().startsWith("hyp:"),"hypothesis candidate identity: "+h0.identity());
        check(h0.payload().get("color").equals(corpus.stem())&&h0.payload().get("spanMaterial").equals("zump"),
            "hypothesis must target the unknown stem interval, got "+h0.payload());
        // Recursive recognition: expand the chosen real parse into its real child parses.
        var children=Discovery.recognitionChildren(version,parseOf(c,version,"walked",past),"session-rec",2);
        check(children.candidateCount()>=1,"past parse of 'walked' must expose its stem child: "+children.description());
        Set<String> materials=new TreeSet<>();
        for(var cand:children.candidates())materials.add(String.valueOf(cand.payload().get("material")));
        check(materials.contains("walk"),"recognition children materials: "+materials);
        // A hyphen compound material parses through the two-slot c-rep rule: its parse has two real
        // past-word children, so descending gives a second genuinely ambiguous recursive choice.
        var repD=Discovery.recognitionHypotheses(c,version,"walked-jumped",BOUNDS,"session-rec",3);
        Discovery.Candidate repParse=null;
        for(var cand:repD.candidates())
            if(cand.identity().startsWith("parse:")&&((Number)cand.payload().get("color")).longValue()==corpus.rep())repParse=cand;
        check(repParse!=null,"hyphen compound must parse through c-rep: "+repD.description());
        var repChildren=Discovery.recognitionChildren(version,parseOf(c,version,"walked-jumped",repParse),"session-rec",4);
        check(repChildren.candidateCount()==2,"compound parse must expose both past children, got "+repChildren.description());
        Set<String> parts=new TreeSet<>();
        for(var cand:repChildren.candidates())parts.add(String.valueOf(cand.payload().get("material")));
        check(parts.contains("walked")&&parts.contains("jumped"),"compound child materials: "+parts);
        return version;
    }
    private static Mechanics.Parse parseOf(Connection c,long version,String material,Discovery.Candidate cand)throws Exception{
        // Reproduce the machine's deterministic recognition to resolve the real parse tree (the
        // same reproduce path DiscoveryMain.parseChildren uses over the wire).
        var r=new Mechanics(c).recognize(new Mechanics.RecognizeRequest(version,material,0,0,BOUNDS));
        long start=((Number)cand.payload().get("start")).longValue();
        long end=((Number)cand.payload().get("end")).longValue();
        long production=((Number)cand.payload().get("production")).longValue();
        for(var p:r.fullCoverage())
            if(p.start()==start&&p.end()==end&&p.production()==production)return p;
        throw new AssertionError("parse not reproduced for "+cand.identity());
    }

    // ------------------------------------------------------------------ generation recursion
    private static long generationAndRecursion(Connection c,long version)throws Exception{
        var memo=memoCorpus(c);
        var req=new Generator.Request(version,7,16,4,1,3,500,40,memo.sent(),List.of(),Map.of(),TIMEOUT);
        var d=Discovery.generationBranches(c,req,memo.sent(),"session-gen",0,40);
        check(d.kind()==Discovery.Kind.GENERATION_BRANCH,"generation decision kind");
        check(!d.candidates().isEmpty(),"sentence generation must yield real branches: "+d.description());
        long chosenDerivation=-1;
        for(var cand:d.candidates()){
            long derivation=cand.longOf("derivation");
            check(derivation>=0,"every generation branch must carry a persisted derivation, got "+cand.identity());
        }
        // Guided advance: the external provider's argmax wins and is persisted with evidence.
        // The ranking is a real deterministic criterion over the actual output set (surface length);
        // the assertion is on the argmax relationship, not on any particular generated sentence.
        int bestI=-1;double best=-1;
        for(int i=0;i<d.candidates().size();i++){
            String surface=String.valueOf(d.candidates().get(i).payload().get("surface"));
            double s=surface.length();
            if(s>best){best=s;bestI=i;}
        }
        check(bestI>=0,"no scoreable branch");
        Discovery.ScoreProvider provider=cand->String.valueOf(cand.payload().get("surface")).length();
        var chosen=Discovery.advance(c,"session-gen",version,d,provider,-1,"oracle: longest surface wins");
        check(chosen.guided(),"scores must guide the choice");
        check(chosen.score()==best,"chosen branch must be the argmax, got score "+chosen.score()+" want "+best);
        check(chosen.candidate().identity().equals(d.candidates().get(bestI).identity()),"argmax identity mismatch");
        check(chosen.derivationId()==d.candidates().get(bestI).longOf("derivation"),"chosen derivation must be the persisted one");
        check(Sql.string(c,"SELECT chosen_identity FROM discovery_decisions WHERE session_ref='session-gen' AND step=0")
            .equals(d.candidates().get(bestI).identity()),"ledger must record the chosen branch");
        check(first(c,"SELECT guided FROM discovery_decisions WHERE session_ref='session-gen' AND step=0")==1,"ledger guided flag");
        check(Sql.string(c,"SELECT evidence FROM discovery_decisions WHERE session_ref='session-gen' AND step=0")
            .contains("longest surface wins"),"oracle evidence must be persisted");
        chosenDerivation=chosen.derivationId();
        // Recursive generation: expand the chosen derivation's real children and decide again.
        var kids=Discovery.childBranches(c,version,chosenDerivation,"session-gen",1,40);
        check(!kids.candidates().isEmpty(),"expanding a chosen derivation must yield child branches: "+kids.description());
        boolean sawSub=false;
        for(var cand:kids.candidates())
            if(cand.identity().startsWith("sub:")&&cand.longOf("derivation")>=0)sawSub=true;
        check(sawSub,"a composed child must carry its own persisted derivation (recursive generation)");
        var kidChoice=Discovery.advance(c,"session-gen",version,kids,null,0,"unguided child choice");
        check(!kidChoice.guided(),"no provider -> unguided deterministic first choice");
        check(first(c,"SELECT COUNT(*) FROM discovery_decisions WHERE session_ref='session-gen'")==2,"two persisted generation decisions");
        return chosenDerivation;
    }
    private record Memo(long sent,long past,long pastc,long stem,long rep){}
    private static Memo memoCorpus(Connection c)throws SQLException{
        var names=new HashMap<String,Long>();
        try(var p=Sql.prepare(c,"SELECT name,id FROM colors");var r=p.executeQuery()){
            while(r.next())names.put(r.getString(1),r.getLong(2));
        }
        return new Memo(names.get("c-sent"),names.get("c-past"),names.get("c-pastc"),names.get("c-stem"),names.get("c-rep"));
    }

    // ------------------------------------------------------------------ promotion
    private static void promotion(Connection c,long version)throws Exception{
        long stemFrag=first(c,"SELECT id FROM fragments WHERE surface='jump'");
        var memo=memoCorpus(c);
        long promoted=Discovery.promoteMembership(c,version,"promote jump to raw past evidence",stemFrag,memo.past(),"director saw 'jumped'");
        check(promoted!=version,"promotion must fork a new version");
        check(first(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=? AND fragment_id=? AND color_id=? AND state='VALID' AND basis='OBSERVED'",
            promoted,stemFrag,memo.past())==1,"promoted membership must be OBSERVED in the new version");
    }

    // ------------------------------------------------------------------ headless protocol
    private static void protocol()throws Exception{
        var svc=new DiscoveryMain();
        check(svc.handleLine("{\"op\":\"recognize\",\"version\":1,\"material\":\"x\",\"session\":\"s\",\"step\":0}")
            .contains("\"ok\":false"),"operation before create must fail honestly");
        check(svc.handleLine("{\"op\":\"nope\"}").contains("\"ok\":false"),"unknown op must fail");
        String hello=svc.handleLine("{\"op\":\"create\"}");
        check(hello.contains("\"ok\":true"),"create failed: "+hello);
        check(svc.handleLine("{\"op\":\"hello\"}").contains("\"schema\":"+Database.SCHEMA_VERSION),"schema version not reported as 32");
        String corpusResp=svc.handleLine("{\"op\":\"corpus\"}");
        check(corpusResp.contains("\"ok\":true"),"corpus install failed: "+corpusResp);
        long version=longIn(corpusResp,"\"version\":");
        check(version>0,"corpus version must be valid");
        String rec=svc.handleLine("{\"op\":\"recognize\",\"version\":"+version+
            ",\"material\":\"walked\",\"session\":\"proto\",\"step\":0}");
        check(rec.contains("\"candidateCount\":2"),"expected competing parses over the wire: "+rec);
        String chosen=svc.handleLine("{\"op\":\"choose\",\"version\":"+version+
            ",\"session\":\"proto\",\"step\":0,\"scores\":[5,0],\"evidence\":\"protocol oracle\"}");
        check(chosen.contains("\"guided\":true"),"score-guided choose over the wire: "+chosen);
        check(chosen.contains("\"chosenIdentity\":\"parse:"),"chosen parse identity in response: "+chosen);
        String stats=svc.handleLine("{\"op\":\"stats\",\"session\":\"proto\"}");
        check(stats.contains("\"decisions\":1")&&stats.contains("\"guided\":1")&&stats.contains("\"candidates\":2"),
            "stats over the wire: "+stats);
        check(svc.handleLine("{\"op\":\"exit\"}").contains("\"ok\":true"),"exit failed");
    }
    private static long longIn(String json,String after){
        int i=json.indexOf(after);
        check(i>=0,"missing "+after+" in "+json);
        int j=i+after.length();
        int k=j;
        while(k<json.length()&&Character.isDigit(json.charAt(k)))k++;
        return Long.parseLong(json.substring(j,k));
    }

    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            long version=corpusAndRecognition(c);
            generationAndRecursion(c,version);
            promotion(c,version);
            check(first(c,"SELECT COUNT(*) FROM discovery_decisions")==2,"two decisions persisted (recognition queries are read-only)");
            check(first(c,"SELECT COUNT(*) FROM discovery_decisions WHERE guided=1")==1,"one guided + one unguided");
        }
        protocol();
        System.out.println("PASS: Gate H discovery bridge (recognition + generation recursion, durable ledger, protocol)");
    }
}
