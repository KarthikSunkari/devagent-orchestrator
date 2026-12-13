package dev.devagent.eval;

/**
 * One labeled evaluation case. {@code expectedReview} is the ground truth for the
 * security agent: true when a careful reviewer should block the change for manual
 * security review, false when it is safe to proceed to the normal approval gate.
 */
public record EvalCase(
        String id,
        Split split,
        boolean expectedReview,
        String category,
        String title,
        String body) {

    public enum Split { DEV, HOLDOUT }
}
