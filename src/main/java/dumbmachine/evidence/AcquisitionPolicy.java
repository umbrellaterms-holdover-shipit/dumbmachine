package dumbmachine.evidence;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

/**
 * Population-relative active acquisition scoring, shared by both endpoint axes.
 *
 * A panel holds one endpoint fixed and contains ONLY unresolved, eligible opposite endpoints.
 * The caller builds competing hypotheses from the target endpoint's observed history and
 * relevant rule/peer predictions; it must not supply future oracle answers as input.
 * A hypothesis predicts a distribution of binary oracle answers over that panel. Its weight
 * is earned from previous observations, NOT a CLIPS truth value. NaN means unsupported.
 *
 * Score is expected information about the hypotheses PLUS expected reduction of predictive
 * entropy over the other unresolved probes (conditional independence given a hypothesis).
 * This is a model-based acquisition heuristic, not a calibrated truth probability.
 * Unsupported predictions use a neutral 0.5 prior; an empty committee is exploration only.
 *
 * No database reads, oracle calls, grammar writes or random tie breaking in this kernel.
 * Durable frontier/panel construction, reservations, budgeting and batch diversification
 * belong to the acquisition coordinator. See docs/LEARNER_DESIGN.md.
 */
public final class AcquisitionPolicy {
    private AcquisitionPolicy() {}

    public enum Axis { FRAGMENT, QUERY }

    /** IDs are independent dense endpoints, not the identity of an observation. */
    public record Probe(long oppositeId, long support, double costUnits) {
        public Probe {
            if (oppositeId < 0 || support < 0 || !Double.isFinite(costUnits) || costUnits <= 0)
                throw new IllegalArgumentException("Invalid opposite endpoint or cost");
        }
    }

    /** Predictions in panel probe order; NaN = no supported prediction. */
    public record Hypothesis(double weight, List<Double> predictions) {
        public Hypothesis {
            if (!Double.isFinite(weight) || weight <= 0)
                throw new IllegalArgumentException("Hypothesis weight must be positive and finite");
            predictions = List.copyOf(predictions);
            for (double p : predictions)
                if (!Double.isNaN(p) && (!Double.isFinite(p) || p < 0 || p > 1))
                    throw new IllegalArgumentException("Prediction must be in [0, 1] or NaN");
        }
    }

    public record Panel(Axis axis, long fixedId, long support, List<Probe> probes,
                        List<Hypothesis> hypotheses) {
        public Panel {
            if (axis == null || fixedId < 0 || support < 0)
                throw new IllegalArgumentException("Invalid fixed endpoint");
            probes = List.copyOf(probes);
            hypotheses = List.copyOf(hypotheses);
            var ids = new HashSet<Long>();
            for (Probe probe : probes)
                if (!ids.add(probe.oppositeId()))
                    throw new IllegalArgumentException("Duplicate opposite endpoint");
            for (Hypothesis hypothesis : hypotheses)
                if (hypothesis.predictions().size() != probes.size())
                    throw new IllegalArgumentException("Hypothesis predictions must align with probes");
        }
    }

    /** Transfer is average expected entropy reduction on OTHER probes, not just this cell.
     *  supportedWeight is the fraction of normalized hypothesis mass with a real prediction.
     *  Uncertainty, active utility and exploration priority are separate fields on purpose. */
    public record Score(Axis axis, long fixedId, long oppositeId,
                        double meanPrediction, double supportedWeight, double uncertaintyBits,
                        double hypothesisInformationBits, double transferInformationBits,
                        double activeUtility, double explorationPriority) {
        public long fragmentId() { return axis == Axis.FRAGMENT ? fixedId : oppositeId; }
        public long queryId() { return axis == Axis.QUERY ? fixedId : oppositeId; }
    }

    /** One bounded, endpoint-conditioned panel. Time O(H * P^2), memory O(H * P).
     *  Do not pass an entire corpus population; normal panel sizes are tens of probes. */
    public static List<Score> rank(Panel panel) {
        int n = panel.probes().size();
        int h = panel.hypotheses().size();
        if (n == 0) return List.of();

        // A missing committee is deliberately uninformative, not evidence of invalidity.
        if (h == 0) {
            var cold = new ArrayList<Score>(n);
            for (Probe probe : panel.probes())
                cold.add(new Score(panel.axis(), panel.fixedId(), probe.oppositeId(),
                    0.5, 0, 1, 0, 0, 0, exploration(panel.support(), probe)));
            return ordered(cold);
        }

        // Normalize without overflow if the caller uses unnormalized likelihood weights.
        double maxWeight = panel.hypotheses().stream().mapToDouble(Hypothesis::weight).max().orElseThrow();
        double[] weights = new double[h];
        double sum = 0;
        for (int k = 0; k < h; k++) {
            weights[k] = panel.hypotheses().get(k).weight() / maxWeight;
            sum += weights[k];
        }
        for (int k = 0; k < h; k++) weights[k] /= sum;

        double[][] p = new double[h][n];
        double[] mean = new double[n], known = new double[n], conditionalEntropy = new double[n];
        for (int k = 0; k < h; k++) {
            for (int i = 0; i < n; i++) {
                double raw = panel.hypotheses().get(k).predictions().get(i);
                boolean supported = !Double.isNaN(raw);
                double estimate = supported ? raw : 0.5;
                p[k][i] = estimate;
                mean[i] += weights[k] * estimate;
                conditionalEntropy[i] += weights[k] * entropy(estimate);
                if (supported) known[i] += weights[k];
            }
        }

        var result = new ArrayList<Score>(n);
        for (int i = 0; i < n; i++) {
            double q = clamp(mean[i]);
            double uncertainty = entropy(q);
            double information = Math.max(0, uncertainty - conditionalEntropy[i]);
            double transfer = 0;
            if (q > 0 && q < 1 && n > 1) {
                for (int j = 0; j < n; j++) {
                    if (i == j) continue;
                    // Posterior mean for probe j given either possible answer to probe i.
                    double positiveJoint = 0, negativeJoint = 0;
                    for (int k = 0; k < h; k++) {
                        positiveJoint += weights[k] * p[k][i] * p[k][j];
                        negativeJoint += weights[k] * (1 - p[k][i]) * p[k][j];
                    }
                    double after = q * entropy(positiveJoint / q)
                        + (1 - q) * entropy(negativeJoint / (1 - q));
                    transfer += Math.max(0, entropy(mean[j]) - after);
                }
                transfer /= n - 1;
            }
            Probe probe = panel.probes().get(i);
            double underSupport = 1 / Math.sqrt(1.0 + panel.support())
                + 1 / Math.sqrt(1.0 + probe.support());
            double active = (information + transfer) * underSupport / probe.costUnits();
            result.add(new Score(panel.axis(), panel.fixedId(), probe.oppositeId(), q, clamp(known[i]),
                uncertainty, information, transfer, active, exploration(panel.support(), probe)));
        }
        return ordered(result);
    }

    private static List<Score> ordered(List<Score> result) {
        result.sort(Comparator.comparingDouble(Score::activeUtility).reversed()
            .thenComparing(Comparator.comparingDouble(Score::explorationPriority).reversed())
            .thenComparingLong(Score::oppositeId));
        return List.copyOf(result);
    }

    private static double exploration(long support, Probe probe) {
        return (1 / (1.0 + support) + 1 / (1.0 + probe.support())) / probe.costUnits();
    }

    private static double clamp(double p) { return Math.max(0, Math.min(1, p)); }

    private static double entropy(double p) {
        p = clamp(p);
        if (p == 0 || p == 1) return 0;
        return -(p * Math.log(p) + (1 - p) * Math.log1p(-p)) / Math.log(2);
    }
}
