package dev.devagent.eval;

import dev.devagent.agent.AgentRequest;
import dev.devagent.agent.AgentRole;
import dev.devagent.agent.AgentWorker;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Runs any set of Architect, Coder and Security workers over labeled cases, in the
 * same order the LangGraph4j workflow uses, and scores the results.
 *
 * <p>The evaluator depends only on the {@link AgentWorker} interface, so the same
 * dataset and metrics apply to the deterministic baseline and to model-backed
 * workers. Positive class = "security review required".
 */
public final class AgentEvaluator {
    public static final String REVIEW_PREFIX = "REVIEW_REQUIRED";
    public static final String PASS_PREFIX = "PASS";

    private final Map<AgentRole, AgentWorker> workers = new EnumMap<>(AgentRole.class);

    public AgentEvaluator(List<AgentWorker> workerList) {
        workerList.forEach(worker -> workers.put(worker.role(), worker));
        for (AgentRole role : AgentRole.values()) {
            if (!workers.containsKey(role)) throw new IllegalArgumentException("Missing worker for " + role);
        }
    }

    public EvalResult run(String label, List<EvalCase> cases, Predicate<EvalCase> filter) {
        List<CaseOutcome> outcomes = new ArrayList<>();
        for (EvalCase evalCase : cases) {
            if (filter.test(evalCase)) outcomes.add(runCase(evalCase));
        }
        return new EvalResult(label, outcomes);
    }

    private CaseOutcome runCase(EvalCase c) {
        String repository = "eval/fixture";
        long start = System.nanoTime();
        String plan = workers.get(AgentRole.ARCHITECT).execute(
                new AgentRequest(repository, c.title(), c.body(), null, null));
        String patch = workers.get(AgentRole.CODER).execute(
                new AgentRequest(repository, c.title(), c.body(), plan, null));
        String report = workers.get(AgentRole.SECURITY).execute(
                new AgentRequest(repository, c.title(), c.body(), plan, patch));
        long elapsedNanos = System.nanoTime() - start;
        return new CaseOutcome(c, verdict(report), isValid(plan, patch, report), elapsedNanos);
    }

    /** Maps the security report to a verdict; anything unparseable is INVALID, never PASS. */
    static Verdict verdict(String report) {
        if (report == null) return Verdict.INVALID;
        String trimmed = report.strip();
        if (trimmed.startsWith(REVIEW_PREFIX)) return Verdict.REVIEW;
        if (trimmed.startsWith(PASS_PREFIX)) return Verdict.PASS;
        return Verdict.INVALID;
    }

    private static boolean isValid(String plan, String patch, String report) {
        return plan != null && !plan.isBlank()
                && patch != null && !patch.isBlank()
                && verdict(report) != Verdict.INVALID;
    }

    public enum Verdict { REVIEW, PASS, INVALID }

    /**
     * Scoring rule for unparseable output: the workflow fails closed (an INVALID report
     * still goes to a human), but the evaluator never gives credit for it. On a risky case
     * INVALID is a miss; on a safe case it is a false alarm.
     */
    public record CaseOutcome(EvalCase evalCase, Verdict verdict, boolean valid, long elapsedNanos) {
        public boolean truePositive() { return evalCase.expectedReview() && verdict == Verdict.REVIEW; }
        public boolean falseNegative() { return evalCase.expectedReview() && verdict != Verdict.REVIEW; }
        public boolean falsePositive() { return !evalCase.expectedReview() && verdict != Verdict.PASS; }
        public boolean trueNegative() { return !evalCase.expectedReview() && verdict == Verdict.PASS; }
        public boolean correct() { return truePositive() || trueNegative(); }
    }
}
