package dumbmachine.improvement;

import dumbmachine.evaluation.Benchmark;

/** Conservative development-only policy. Never uses TEST hit counts. */
public final class Promotion {
    private Promotion(){}
    public record Decision(String outcome,String reason){}
    public static Decision decide(Benchmark.Measurement parent,Benchmark.Measurement trial){
        if(!parent.profile().equals(trial.profile())||!parent.oracleVersion().equals(trial.oracleVersion()))
            return new Decision("INCONCLUSIVE","Unmatched benchmark profiles");
        if(trial.eligible()==0)return new Decision("RETAINED","Trial produced no eligible composed surfaces");
        if(!trial.fullyBinary()||parent.eligible()>0&&!parent.fullyBinary())
            return new Decision("INCONCLUSIVE","Fixed validation sample incomplete or uncertain");
        if(trial.sampled()<Math.min(10,trial.eligible())||parent.sampled()<Math.min(10,parent.eligible()))
            return new Decision("INCONCLUSIVE","Insufficient sample");
        if(trial.validity()<.80||parent.eligible()>0&&trial.validity()<parent.validity()-.05)
            return new Decision("RETAINED","Validity floor or parent-relative tolerance failed");
        double lower=trial.eligible()*bound(trial,true);
        double upper=parent.eligible()*bound(parent,false);
        if(lower>upper)return new Decision("PROMOTED",String.format(java.util.Locale.ROOT,"Estimated valid novel lower bound %.2f exceeds parent upper bound %.2f (bounded development pools)",lower,upper));
        return new Decision("RETAINED","No clear improvement in valid novel productivity under matched budgets");
    }
    private static double bound(Benchmark.Measurement m,boolean lower){
        if(m.eligible()==0)return 0;
        if(m.sampled()==m.eligible())return (double)m.sampleValidNovel()/m.sampled();
        return Benchmark.interval(m.sampleValidNovel(),m.sampled())[lower?0:1];
    }
}
