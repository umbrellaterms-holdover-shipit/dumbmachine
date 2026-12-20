package dumbmachine.learning;

import dumbmachine.clips.CompositionRule;
import dumbmachine.constraints.RuleTaskService;
import dumbmachine.generation.RuleBank;
import dumbmachine.oracle.*;
import dumbmachine.persistence.Sql;
import dumbmachine.population.PopulationStore;
import dumbmachine.settings.ModelSettings;
import java.sql.Connection;
import java.time.Duration;
import java.util.*;

/**
 * Shared production runtime hooks for the {@link LearningCoordinator}, used by BOTH the primary
 * Learn workflow and the diagnostic Sweep screen (STANDALONE P1): they drive the exact same
 * coordinator/service path through the configured provider adapters, with a single optional seam
 * for offline acceptance where scripted providers are injected at the EXTERNAL INFERENCE BOUNDARY
 * only. The classifier/oracle/author are built on the caller's live, worker-owned connection (never
 * a connection that is closed when metadata is read).
 */
public final class CoordinatorRuntime {
    private CoordinatorRuntime(){}

    /** Optional offline-acceptance seam (consumed once per spec build): inject scripted providers at
     *  the external inference boundary so the production coordinator is driven through the real UI
     *  without any provider call. When empty, the configured adapters are used. Never a metric/mock
     *  on the live path. */
    private static volatile ActiveSweep.Oracle scriptedOracle;
    private static volatile LearningCoordinator.Author scriptedAuthor;
    private static volatile String scriptedOracleVersion;
    public static void injectScriptedProviders(ActiveSweep.Oracle oracle,LearningCoordinator.Author author,String oracleVersion){
        scriptedOracle=oracle;scriptedAuthor=author;scriptedOracleVersion=oracleVersion;
    }
    public static void clearScriptedProviders(){
        scriptedOracle=null;scriptedAuthor=null;scriptedOracleVersion=null;
    }
    static boolean hasScriptedOracle(){return scriptedOracle!=null;}

    /** Resolve the active learner deterministically (not silently the first row). */
    public static PopulationStore.Learner configuredLearner(Connection c)throws java.sql.SQLException{
        var ps=new PopulationStore(c);
        var learners=ps.learners(ps.defaultPopulation().id());
        if(learners.isEmpty())return null;
        return learners.stream()
            .filter(l->"READY".equals(l.state())&&l.enabled())
            .min(Comparator.comparingLong(PopulationStore.Learner::id))
            .orElse(learners.stream().filter(PopulationStore.Learner::enabled)
                .min(Comparator.comparingLong(PopulationStore.Learner::id)).orElse(learners.get(0)));
    }

    /** Build the full coordinator spec on a live, worker-owned connection (stays open for the whole
     *  run). Returns null when no active learner/context is available. */
    public static LearningCoordinator.Spec spec(Connection c,int budget,int workers,double exploration,
                                                int pool,int maxTasks,String oracleVersion)throws java.sql.SQLException{
        var context=new LearningContext(c);
        String contextKey=context.current();
        var learner=configuredLearner(c);
        if(learner==null)return null;
        long version=learner.currentVersion();
        String settingsVersion=OpenRouterOracle.versionFor(ModelSettings.current().oracleModel());
        String effOracleVersion=scriptedOracleVersion!=null?scriptedOracleVersion:settingsVersion;
        var model=model(c,contextKey,version,effOracleVersion);
        var classifier=model; // RuleInformedSweepModel implements lazy color classification via classifier()
        ActiveSweep.Oracle oracle=scriptedOracle!=null
            ?scriptedOracle
            :surface->{
                String key=ModelSettings.credential();
                var judge=OpenRouterOracle.forVersion(effOracleVersion,key);
                var q=new EvidenceStore.Query("CANDIDATE",surface,contextKey,
                    OpenRouterOracle.criterionFor(effOracleVersion),effOracleVersion);
                return switch(judge.judge(q).judgment()){
                    case VALID -> EvidenceStoreV2.Judgment.VALID;
                    case INVALID -> EvidenceStoreV2.Judgment.INVALID;
                    case UNCERTAIN -> EvidenceStoreV2.Judgment.UNCERTAIN;
                };
            };
        LearningCoordinator.Author author=scriptedAuthor!=null
            ?scriptedAuthor
            :new dumbmachine.author.CoordinatorAuthor(c);
        return new LearningCoordinator.Spec(contextKey,learner.id(),budget,workers,exploration,pool,
            maxTasks,effOracleVersion,oracle,author);
    }

    private static RuleInformedSweepModel model(Connection c,String contextKey,long version,
                                                String oracleVersion)throws java.sql.SQLException{
        var ruleBank=RuleBank.load(c,version,Set.of());
        String rulesHash=PredictionCache.rulesHash(ruleBank.rules());
        var predCache=new PredictionCache(c);
        RuleInformedSweepModel.ColorClassifier classifier=fid->{
            List<PredictionCache.Prediction> preds;
            try{preds=predCache.predictions(contextKey,version,rulesHash,fid);}
            catch(Exception e){return Collections.emptySet();}
            if(preds.isEmpty()){
                String material=Sql.string(c,"SELECT surface FROM fragments WHERE id=?",fid);
                if(material!=null){
                    try{
                        predCache.classify(contextKey,version,rulesHash,ruleBank.rules(),fid,material,
                            confidences(ruleBank),Map.of(),1000,Duration.ofSeconds(30));
                        preds=predCache.predictions(contextKey,version,rulesHash,fid);
                    }catch(Exception unavailable){preds=List.of();}
                }
            }
            var colors=new LinkedHashSet<Long>();
            for(var p:preds)colors.add(p.colorId());
            return colors;
        };
        List<Long> fragments=fragmentIds(c,contextKey);
        List<Long> queries=queryIds(c,contextKey);
        return new RuleInformedSweepModel(c,contextKey,fragments,queries,classifier);
    }
    private static Map<Long,Double> confidences(RuleBank.Bank bank){
        var m=new HashMap<Long,Double>();
        for(var r:bank.rules())m.put(r.id(),1.0);
        return m;
    }
    private static List<Long> fragmentIds(Connection c,String contextKey)throws java.sql.SQLException{
        var out=new ArrayList<Long>();
        try(var p=Sql.prepare(c,"""
            SELECT DISTINCT fragment_id FROM dm_v2_observations WHERE context_key=?
            UNION
            SELECT DISTINCT st.token_id FROM sentence_tokens st JOIN sentences s ON s.id=st.sentence_id WHERE s.split='TRAIN'
            ORDER BY 1""",contextKey);var r=p.executeQuery()){while(r.next())out.add(r.getLong(1));}
        return out;
    }
    private static List<Long> queryIds(Connection c,String contextKey)throws java.sql.SQLException{
        var out=new ArrayList<Long>();
        try(var p=Sql.prepare(c,"SELECT id FROM dm_v2_queries WHERE context_key=?",contextKey);var r=p.executeQuery()){while(r.next())out.add(r.getLong(1));}
        return out;
    }
}