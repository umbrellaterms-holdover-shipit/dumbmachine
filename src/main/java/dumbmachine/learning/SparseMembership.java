package dumbmachine.learning;

import java.util.*;

/**
 * Bounded regularized logistic matrix factorization.
 * Unknown cells are not negative examples. Only binary observations enter training.
 */
public final class SparseMembership {
    public record Cell(String entity,String context,boolean valid){}
    public record Estimate(double probability,double support,double uncertainty){}
    private final Map<String,Integer> words=new TreeMap<>(),contexts=new TreeMap<>();
    private final double[][] a,b;
    private final double[] ab,bb;
    private final int[] ac,bc;
    private final int rank;
    private double intercept;
    public SparseMembership(List<Cell> cells,int rank,int epochs,long seed){
        if(rank<1||rank>16||epochs<1||epochs>200||cells.size()>50000)throw new IllegalArgumentException("Model bounds");
        this.rank=rank;
        for(var x:cells){words.computeIfAbsent(x.entity(),k->words.size());contexts.computeIfAbsent(x.context(),k->contexts.size());}
        a=new double[words.size()][rank];b=new double[contexts.size()][rank];
        ab=new double[a.length];bb=new double[b.length];ac=new int[a.length];bc=new int[b.length];
        var random=new Random(seed);
        for(var v:a)for(int k=0;k<rank;k++)v[k]=random.nextGaussian()*.1;
        for(var v:b)for(int k=0;k<rank;k++)v[k]=random.nextGaussian()*.1;
        var shuffled=new ArrayList<>(cells);
        int positives=0;
        for(var x:cells){ac[words.get(x.entity())]++;bc[contexts.get(x.context())]++;if(x.valid())positives++;}
        intercept=Math.log((positives+1.0)/(cells.size()-positives+1.0));
        for(int epoch=0;epoch<epochs;epoch++){
            Collections.shuffle(shuffled,random);
            double lr=.12/Math.sqrt(1+epoch*.1);
            for(var x:shuffled){
                int i=words.get(x.entity()),j=contexts.get(x.context());
                double e=(x.valid()?1:0)-prob(i,j);
                intercept+=lr*.1*e;
                ab[i]+=lr*(e-.02*ab[i]);bb[j]+=lr*(e-.02*bb[j]);
                for(int k=0;k<rank;k++){
                    double old=a[i][k];
                    a[i][k]+=lr*(e*b[j][k]-.02*old);
                    b[j][k]+=lr*(e*old-.02*b[j][k]);
                }
            }
        }
    }
    private double prob(Integer i,Integer j){
        double z=intercept;
        if(i!=null)z+=ab[i];if(j!=null)z+=bb[j];
        if(i!=null&&j!=null)for(int k=0;k<rank;k++)z+=a[i][k]*b[j][k];
        return 1/(1+Math.exp(-Math.max(-30,Math.min(30,z))));
    }
    public Estimate estimate(String entity,String context){
        Integer i=words.get(entity),j=contexts.get(context);
        int n=i==null?0:ac[i],m=j==null?0:bc[j];
        double support=Math.min(n,m),p=prob(i,j);
        // Shrink low-support endpoints toward uncertainty. Not a calibrated posterior.
        p=.5+(p-.5)*support/(support+3);
        return new Estimate(p,support,Committee.entropy(p));
    }
}
