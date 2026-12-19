package dumbmachine.discovery;

import dumbmachine.corpus.Tokenizer;
import dumbmachine.clips.CompositionRule;
import dumbmachine.fragments.Fragments;
import dumbmachine.generation.Generator;
import dumbmachine.generation.Mechanics;
import dumbmachine.persistence.Sql;
import dumbmachine.production.GrammarStore;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;

/** Minimal externally-guidable discovery over the ONE fragment/color/rule machinery (Gate H bridge).
 *
 *  <p>The search space is exactly the real machine — nothing here is a second production engine.
 *  Recognition decisions come from real {@link Mechanics} hypotheses (each ambiguous slot/color
 *  choice and each competing parse is one candidate); generation decisions come from real
 *  {@link Generator} outputs whose derivations are persisted and recursively re-explorable through
 *  {@link #childBranches}: choosing a branch exposes its real child fragments/derivations, so
 *  subsequent recursive generation decisions are made by the external director over real data.</p>
 *
 *  <p>An external {@link ScoreProvider} receives every candidate and returns an actual score (the
 *  bridge feeds it from the Ganglion headless score service). {@link #advance} ranks the real
 *  candidate set, selects (with {@code chosenIndex}, i.e. the score argmax when -1), and persists
 *  the chosen branch plus the director's oracle evidence in the {@code discovery_decisions} ledger
 *  (schema v27). When no provider is given — or every score is non-finite — advance falls back to
 *  the same bounded deterministic first choice as unguided mode under the same budgets, so guided
 *  and unguided runs stay comparable.</p>
 *
 *  <p>Oracle outcomes pass to the director as observations, not directly as Ganglion reward: the
 *  director records evidence here, and may promote verified memberships into a new grammar version
 *  via {@link #promoteMembership} (the genuine learner decision over real versioned memberships).</p>
 */
public final class Discovery {
    /** Decision kinds recorded in the ledger. */
    public enum Kind { SLOT_CHOICE, COLOR_CHOICE, GENERATION_BRANCH }

    /** One externally-visible choice: an identity plus real symbolic payload for the director to
     *  score (all symbolic meaning stays in DumbMachine/caller). */
    public record Candidate(String identity, Kind kind, Map<String,Object> payload){
        public Candidate{
            if(identity==null||identity.isBlank())throw new IllegalArgumentException("identity required");
            if(kind==null)throw new IllegalArgumentException("kind required");
            payload=payload==null?Map.of():Map.copyOf(payload);
        }
        public long longOf(String key){
            Object v=payload.get(key);
            return v instanceof Number n ? n.longValue() : -1L;
        }
        @Override public String toString(){
            return kind()+"["+identity()+"] "+payload.getOrDefault("material",payload.getOrDefault("surface",""));
        }
    }

    /** A real decision: one step of the search with its full candidate set. */
    public record Decision(int step, String sessionRef, Kind kind, String description, List<Candidate> candidates){
        public Decision{
            if(sessionRef==null||sessionRef.isBlank())throw new IllegalArgumentException("session required");
            candidates=candidates==null?List.of():List.copyOf(candidates);
        }
        public int candidateCount(){return candidates.size();}
    }

    /** External scorer boundary: actual Ganglion scores for candidates. Return NaN to decline. */
    @FunctionalInterface
    public interface ScoreProvider { double score(Candidate c); }

    /** The persisted outcome of one advance. */
    public record Chosen(long decisionId, Candidate candidate, double score, boolean guided, long derivationId){
        public Chosen{candidate=candidate==null?null:candidate;} // keep simple value
    }

    private static final int HYPOTHESIS_CAP=100;

    private Discovery(){}

    // ------------------------------------------------------------------- corpus seed
    /** The installed real small English corpus seed: a new sealed version whose memberships come
     *  from the imported word material and whose rules are the authored sequence grammar over the
     *  ONE canonical {@link CompositionRule} elements (the same shape the whole machine uses). */
    public record Corpus(long version,long stem,long ed,long ing,long past,long pres,long sent,long pastc,long rep,List<Long> stems){}

    /** The checked-in bridge corpus: real English verb stems plus the -ed/-ing suffix materials,
     *  one word per line, {@code #} comments allowed. Loaded from the classpath so both the headless
     *  process and the tests use the identical real data. */
    public static List<String> corpusWords(){
        try(var in=Discovery.class.getResourceAsStream("/discovery/corpus.txt")){
            if(in==null)throw new IllegalStateException("Missing classpath corpus /discovery/corpus.txt");
            var lines=new ArrayList<String>();
            try(var reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){
                String line;
                while((line=reader.readLine())!=null){
                    String w=line.trim();
                    if(w.isEmpty()||w.startsWith("#"))continue;
                    lines.add(w);
                }
            }
            if(lines.size()<3)throw new IllegalStateException("Corpus too small: "+lines);
            return List.copyOf(lines);
        }catch(IOException e){
            throw new IllegalStateException("Cannot read corpus: "+e.getMessage(),e);
        }
    }

    /** Import the corpus through the real data path ({@link Tokenizer#normalize} +
     *  {@link Fragments#literal}) and author the sequence grammar: past :: stem+"ed", pres :: stem+
     *  "ing", sent :: past+"!", plus a competing past rule per stem (stem literal + ed slot) so
     *  "wed" materials are genuinely ambiguous between the real past and pastc parses. */
    public static Corpus installCorpus(Connection c,List<String> words)throws SQLException{
        var g=new GrammarStore(c);
        long stem=g.color("c-stem","corpus stem color"),
             ed=g.color("c-ed","corpus -ed suffix color"),
             ing=g.color("c-ing","corpus -ing suffix color"),
             past=g.color("c-past","corpus past color"),
             pres=g.color("c-pres","corpus present color"),
             sent=g.color("c-sent","corpus sentence color"),
             pastc=g.color("c-pastc","corpus competing past color"),
             rep=g.color("c-rep","corpus hyphen compound color");
        var f=new Fragments(c);
        var stems=new ArrayList<Long>();
        var memberships=new ArrayList<GrammarStore.Membership>();
        for(String w:words){
            if(w==null||w.isBlank())throw new IllegalArgumentException("Blank corpus word");
            String norm=Tokenizer.normalize(w);
            long id=f.literal(norm);
            if(norm.equals("ed"))
                memberships.add(new GrammarStore.Membership(id,ed,GrammarStore.State.VALID,GrammarStore.Basis.OBSERVED,1,"corpus import: "+w));
            else if(norm.equals("ing"))
                memberships.add(new GrammarStore.Membership(id,ing,GrammarStore.State.VALID,GrammarStore.Basis.OBSERVED,1,"corpus import: "+w));
            else{
                memberships.add(new GrammarStore.Membership(id,stem,GrammarStore.State.VALID,GrammarStore.Basis.OBSERVED,1,"corpus import: "+w));
                stems.add(id);
            }
        }
        var rules=new ArrayList<GrammarStore.Rule>();
        rules.add(new GrammarStore.Rule("c-past",CompositionRule.source("c-past",
            List.of(new CompositionRule.Slot(stem),new CompositionRule.Literal("ed")),past),"authored corpus grammar"));
        rules.add(new GrammarStore.Rule("c-pres",CompositionRule.source("c-pres",
            List.of(new CompositionRule.Slot(stem),new CompositionRule.Literal("ing")),pres),"authored corpus grammar"));
        rules.add(new GrammarStore.Rule("c-sent",CompositionRule.source("c-sent",
            List.of(new CompositionRule.Slot(past),new CompositionRule.Literal("!")),sent),"authored corpus grammar"));
        rules.add(new GrammarStore.Rule("c-rep",CompositionRule.source("c-rep",
            List.of(new CompositionRule.Slot(past),new CompositionRule.Literal("-"),new CompositionRule.Slot(past)),rep),"authored corpus grammar"));
        for(long s:stems){
            String name="c-pastc"+s;
            String surface=Sql.string(c,"SELECT surface FROM fragments WHERE id=?",s);
            rules.add(new GrammarStore.Rule(name,CompositionRule.source(name,
                List.of(new CompositionRule.Literal(surface),new CompositionRule.Slot(ed)),pastc),"authored competing corpus parse"));
        }
        long version=g.fork(g.root(),"Gate H corpus seed",rules,List.of(),memberships);
        return new Corpus(version,stem,ed,ing,past,pres,sent,pastc,rep,List.copyOf(stems));
    }

    private static Map<String,Object> payload(Object... kv){
        if(kv.length%2!=0)throw new IllegalArgumentException("key/value pairs");
        var m=new LinkedHashMap<String,Object>();
        for(int i=0;i<kv.length;i+=2)m.put((String)kv[i],kv[i+1]);
        return Collections.unmodifiableMap(m);
    }

    // ------------------------------------------------------------------- recognition
    /** Recognition decision set: the real ambiguous slot/color choices (hypotheses) for unfamiliar
     *  material, or the competing full-coverage parses when the material is verified — both from
     *  the real Mechanics chart. Same signature as the machine's own read-only query. */
    public static Decision recognitionHypotheses(Connection c, long version, String material,
                                                Mechanics.Bounds bounds, String sessionRef, int step)throws Exception{
        var mech=new Mechanics(c);
        var r=mech.recognize(new Mechanics.RecognizeRequest(version,material,0,0,bounds));
        var out=new ArrayList<Candidate>();
        if(r.status().equals(Mechanics.STATUS_VERIFIED)){
            // Competing parses survive: every distinct production covering the material is a branch.
            var seen=new TreeSet<Long>();
            for(var p:r.fullCoverage())if(seen.add(p.production()))
                out.add(new Candidate("parse:"+p.production(),Kind.COLOR_CHOICE,payload(
                    "start",p.start(),"end",p.end(),"color",p.color(),"production",p.production(),
                    "material",material,"status",r.status(),"children",childrenJson(p))));
        }
        int n=0;
        for(var h:r.hypotheses()){
            if(++n>HYPOTHESIS_CAP)break;
            out.add(new Candidate("hyp:"+h.start()+":"+h.end()+":"+h.color(),Kind.COLOR_CHOICE,payload(
                "start",h.start(),"end",h.end(),"color",h.color(),"production",h.production(),
                "material",material,"spanMaterial",h.material(),"status",r.status())));
        }
        return new Decision(step,sessionRef,Kind.COLOR_CHOICE,
            "recognize '"+material+"' ("+r.status()+", "+r.firings()+" firings, "+out.size()+" branches)",out);
    }

    /** Recursive recognition decision: the real immediate children of a chosen full-coverage parse.
     *  Every child is a real span parse (production, color, verified, exact material) so the
     *  external director can decide per level of the parse tree, then descend again. */
    public static Decision recognitionChildren(long version, Mechanics.Parse parse,
                                              String sessionRef, int step){
        var out=new ArrayList<Candidate>();
        for(var child:parse.children())
            out.add(new Candidate("subparse:"+child.start()+":"+child.end()+":"+child.production(),
                Kind.COLOR_CHOICE,payload(
                    "start",child.start(),"end",child.end(),"color",child.color(),"production",child.production(),
                    "verified",child.verified(),"material",child.material(),"spanMaterial",child.material())));
        return new Decision(step,sessionRef,Kind.COLOR_CHOICE,
            "expand recognition parse of '"+parse.material()+"' ("+out.size()+" child branches)",out);
    }

    private static List<Map<String,Object>> childrenJson(Mechanics.Parse p){
        var out=new ArrayList<Map<String,Object>>();
        for(var child:p.children()){
            var m=new LinkedHashMap<String,Object>();
            m.put("start",child.start());m.put("end",child.end());m.put("color",child.color());
            m.put("production",child.production());m.put("verified",child.verified());
            m.put("material",child.material());
            out.add(Collections.unmodifiableMap(m));
        }
        return Collections.unmodifiableList(out);
    }

    /** A true generation branch: a real Generator output with an actual persisted derivation. */
    public static Candidate generationBranch(Generator.Output o, long version){
        long derivation=o.derivation()==null?-1L:o.derivation();
        return new Candidate("gen:"+o.fragment()+":"+derivation,Kind.GENERATION_BRANCH,payload(
            "version",version,"fragment",o.fragment(),"derivation",derivation,
            "surface",o.surface(),"color",o.color(),"tokens",o.tokens().size(),"material",o.surface()));
    }

    // ------------------------------------------------------------------- generation
    /** Generation decision set: the real bounded Generator outputs for the version, color and
     *  request bounds supplied by the director. Every output carries a real persisted derivation
     *  id, so a chosen branch is a real, durable, recursively expandable derivation. */
    public static Decision generationBranches(Connection c, Generator.Request req, long targetColor,
                                              String sessionRef, int step, int resultCap)throws Exception{
        if(resultCap<1)resultCap=1;
        var res=new Generator(c).generate(req);
        var out=new ArrayList<Candidate>();
        int n=0;
        for(var o:res.outputs()){
            if(targetColor!=0&&o.color()!=targetColor)continue;
            if(++n>resultCap)break;
            out.add(generationBranch(o,req.version()));
        }
        return new Decision(step,sessionRef,Kind.GENERATION_BRANCH,
            "generate version "+req.version()+" (pool "+req.pool()+", depth "+req.depth()+", "+res.firings()+
            " firings, "+res.candidates()+" candidates, "+out.size()+" target branches, "+res.status()+")",out);
    }

    /** Recursive generation decisions: the real children of a chosen, persisted derivation branch.
     *  Because derivations nest (derivation_children reference child derivations), expanding a
     *  branch yields further branches the external director can decide between — the subsequent
     *  recursive decisions the mandate requires. Literal leaves expose the fragment's ambiguous
     *  color choice (its memberships in the version). */
    public static Decision childBranches(Connection c, long version, long derivationId,
                                         String sessionRef, int step, int resultCap)throws Exception{
        var out=new ArrayList<Candidate>();
        var leafFragments=new TreeSet<Long>();
        try(var p=Sql.prepare(c,"SELECT child_fragment_id,child_derivation_id FROM derivation_children WHERE derivation_id=? ORDER BY position",derivationId);var r=p.executeQuery()){
            while(r.next()){
                long child=r.getLong(1);
                Object cd=r.getObject(2);
                if(cd==null){leafFragments.add(child);continue;}
                long childDerivation=((Number)cd).longValue();
                if(out.size()<resultCap)out.add(new Candidate("sub:"+child+":"+childDerivation,
                    Kind.GENERATION_BRANCH,payload("version",version,"fragment",child,"derivation",childDerivation,
                    "material",Sql.stringOrNull(c,"SELECT surface FROM fragments WHERE id=?",child))));
            }
        }
        for(long frag:leafFragments){
            try(var p=Sql.prepare(c,"SELECT color_id FROM version_memberships WHERE version_id=? AND fragment_id=? AND state='VALID' ORDER BY color_id",version,frag);var r=p.executeQuery()){
                while(r.next()&&out.size()<resultCap)
                    out.add(new Candidate("color:"+frag+":"+r.getLong(1),Kind.COLOR_CHOICE,payload(
                        "version",version,"fragment",frag,"color",r.getLong(1),
                        "material",Sql.stringOrNull(c,"SELECT surface FROM fragments WHERE id=?",frag))));
            }
        }
        return new Decision(step,sessionRef,Kind.GENERATION_BRANCH,
            "expand derivation "+derivationId+" ("+out.size()+" child branches)",out);
    }

    // ------------------------------------------------------------------- advance + persistence
    /** Advance the bounded search by choosing a candidate from a real decision set. When
     *  {@code provider} is given and {@code chosenIndex<0}, candidates are ranked by the external
     *  (Ganglion) scores and the argmax is chosen (guided). Without a provider — or when every score
     *  is non-finite — the deterministic first candidate is chosen (unguided), under identical
     *  budgets, so guided and unguided runs are comparable. The choice, rank, score and the
     *  director's oracle evidence are persisted in the discovery_decisions ledger. */
    public static Chosen advance(Connection c, String sessionRef, long version, Decision d,
                                 ScoreProvider provider, int chosenIndex, String evidence)throws SQLException{
        if(d.candidates().isEmpty())throw new IllegalStateException("Empty decision set for "+d.description());
        int index=chosenIndex>=0?Math.min(chosenIndex,d.candidates().size()-1):-1;
        double score=Double.NaN;
        boolean guided=false;
        if(provider!=null&&index<0){
            double best=Double.NEGATIVE_INFINITY;int bestI=-1;int skipped=0;
            for(int i=0;i<d.candidates().size();i++){
                double s=provider.score(d.candidates().get(i));
                if(!Double.isFinite(s)){skipped++;continue;}
                if(s>best){best=s;bestI=i;}
            }
            if(bestI>=0){index=bestI;score=best;guided=true;}
        }
        if(index<0)index=0; // unguided deterministic first, or all scores declined
        var chosen=d.candidates().get(index);
        long derivation=chosen.longOf("derivation");
        long id=Sql.insert(c,"INSERT INTO discovery_decisions("+
            "session_ref,version_id,step,kind,description,candidate_count,chosen_index,chosen_identity,score,guided,derivation_id,evidence) "+
            "VALUES(?,?,?,?,?,?,?,?,?,?,?,?) RETURNING id",
            d.sessionRef(),version,d.step(),d.kind().name(),d.description(),d.candidates().size(),
            index,chosen.identity(),guided?score:null,guided?1:0,derivation>=0?derivation:null,evidence);
        return new Chosen(id,chosen,score,guided,guided?derivation:-1L);
    }

    /** Genuine learner decision over real versioned memberships: fork a new sealed grammar version
     *  that promotes the chosen membership as OBSERVED evidence (oracle observation, not a Ganglion
     *  reward). Subsequent recognition/generation on the new version sees the promoted knowledge. */
    public static long promoteMembership(Connection c, long parentVersion, String label,
                                         long fragment, long color, String evidence)throws SQLException{
        var g=new GrammarStore(c);
        var promoted=new GrammarStore.Membership(fragment,color,GrammarStore.State.VALID,
            GrammarStore.Basis.OBSERVED,1.0,"director oracle observation: "+evidence);
        return g.fork(parentVersion,label,List.of(),List.of(),List.of(promoted));
    }
}
