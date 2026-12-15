package dumbmachine.learning;

import java.util.*;

/** Noisy binary hypotheses, with abstention. Recompute from evidence to avoid double-counting on resume. */
public final class Committee {
    public enum Prediction { ALLOW, FORBID, UNKNOWN }
    public record Hypothesis(long id,double prior,Map<Long,Prediction> predictions) {
        public Hypothesis {
            if(!Double.isFinite(prior)||prior<0)throw new IllegalArgumentException("Invalid prior");
            predictions=Map.copyOf(predictions);
        }
    }
    public record Posterior(Hypothesis hypothesis,double weight){}
    public record Score(double probability,double information,double coverage){}
    private final List<Posterior> posterior;
    private final double error;
    public Committee(List<Hypothesis> hypotheses,Map<Long,EvidenceStore.Judgment> evidence,double error){
        if(!Double.isFinite(error)||error<=0||error>=.5)throw new IllegalArgumentException("Error must be between zero and one half");
        this.error=error;
        double[] logs=new double[hypotheses.size()];double max=Double.NEGATIVE_INFINITY;
        for(int i=0;i<hypotheses.size();i++){
            var h=hypotheses.get(i);double log=Math.log(h.prior());
            for(var e:evidence.entrySet()){
                if(e.getValue()==EvidenceStore.Judgment.UNCERTAIN)continue;
                var prediction=h.predictions().getOrDefault(e.getKey(),Prediction.UNKNOWN);
                log+=Math.log(prediction==Prediction.UNKNOWN?.5:((prediction==Prediction.ALLOW)==(e.getValue()==EvidenceStore.Judgment.VALID)?1-error:error));
            }
            logs[i]=log;max=Math.max(max,log);
        }
        List<Posterior> out=new ArrayList<>();
        if(Double.isFinite(max)){
            double sum=0;for(double log:logs)sum+=Math.exp(log-max);
            for(int i=0;i<logs.length;i++)out.add(new Posterior(hypotheses.get(i),Math.exp(logs[i]-max)/sum));
        }
        posterior=List.copyOf(out);
    }
    public List<Posterior> posterior(){return posterior;}
    public Score score(long query){
        double allow=0,forbid=0;
        for(var h:posterior)switch(h.hypothesis().predictions().getOrDefault(query,Prediction.UNKNOWN)){
            case ALLOW -> allow+=h.weight();
            case FORBID -> forbid+=h.weight();
            case UNKNOWN -> {}
        }
        double coverage=allow+forbid;
        if(coverage==0)return new Score(.5,0,0);
        double p=error+(1-2*error)*allow/coverage;
        return new Score(p,Math.max(0,entropy(p)-entropy(error))*coverage,coverage);
    }
    public static double entropy(double p){
        if(p<=0||p>=1)return 0;
        return -(p*Math.log(p)+(1-p)*Math.log1p(-p))/Math.log(2);
    }
}
