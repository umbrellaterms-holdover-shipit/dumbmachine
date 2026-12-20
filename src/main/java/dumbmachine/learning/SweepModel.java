package dumbmachine.learning;

import java.sql.SQLException;

/** Prediction model consumed by the bidirectional active-sweep (plan Section 4.1). For a
 *  candidate (query q, fragment f) it produces a predicted probability of VALID and a final
 *  acquisition score. The score already folds in the empirical-information spread over the
 *  UNKNOWN mass and the {@code color-reach} factor (correction 8): resolving a color's
 *  compatibility in one query propagates to every other query bound to that color and every
 *  fragment the classifier derives it for. A pair with zero color-reach is never bought on
 *  individual uncertainty alone. */
@FunctionalInterface
public interface SweepModel {
    Prediction predict(String contextKey, long fragmentId, long queryId) throws SQLException;

    /** Called by the sweep AFTER new observation rows are durably settled, so models maintaining
     *  cross-population aggregates can refresh from the delta ONCE per settlement instead of
     *  polling per predict (REAL_CORPUS_ACCEPTANCE P0: no hidden all-population work in the
     *  per-predict path). Default no-op for stateless models. Same-thread as selection. */
    default void observationsSettled() {}

    /** Predicted probability (0..1) plus the acquisition score used for greedy selection.
     *  {@code ruleInformed} is true when the prediction leaned on a rule-derived color. */
    record Prediction(double probability, double score, boolean ruleInformed) {
        public Prediction {
            if (!Double.isFinite(probability) || probability < 0 || probability > 1)
                throw new IllegalArgumentException("Invalid predicted probability");
            if (!Double.isFinite(score) || score < 0) throw new IllegalArgumentException("Invalid acquisition score");
        }
    }
}