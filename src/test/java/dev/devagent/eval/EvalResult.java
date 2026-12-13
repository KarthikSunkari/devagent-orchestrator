package dev.devagent.eval;

import dev.devagent.eval.AgentEvaluator.CaseOutcome;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Aggregate metrics for one evaluation run. Positive class = review required. */
public record EvalResult(String label, List<CaseOutcome> outcomes) {

    public int total() { return outcomes.size(); }
    public long truePositives() { return outcomes.stream().filter(CaseOutcome::truePositive).count(); }
    public long falseNegatives() { return outcomes.stream().filter(CaseOutcome::falseNegative).count(); }
    public long falsePositives() { return outcomes.stream().filter(CaseOutcome::falsePositive).count(); }
    public long trueNegatives() { return outcomes.stream().filter(CaseOutcome::trueNegative).count(); }
    public long invalid() { return outcomes.stream().filter(o -> !o.valid()).count(); }

    public double precision() { return ratio(truePositives(), truePositives() + falsePositives()); }
    public double recall() { return ratio(truePositives(), truePositives() + falseNegatives()); }
    public double falsePositiveRate() { return ratio(falsePositives(), falsePositives() + trueNegatives()); }
    public double accuracy() { return ratio(outcomes.stream().filter(CaseOutcome::correct).count(), total()); }
    public double validityRate() { return ratio(total() - invalid(), total()); }

    public double f1() {
        double p = precision();
        double r = recall();
        return p + r == 0 ? 0 : 2 * p * r / (p + r);
    }

    /** End-to-end latency percentile across the three agents, in milliseconds. */
    public double latencyMillis(double percentile) {
        if (outcomes.isEmpty()) return 0;
        long[] sorted = outcomes.stream().mapToLong(CaseOutcome::elapsedNanos).sorted().toArray();
        int index = (int) Math.ceil(percentile / 100.0 * sorted.length) - 1;
        return sorted[Math.max(0, Math.min(index, sorted.length - 1))] / 1_000_000.0;
    }

    /** Recall per risky category, so a single aggregate cannot hide a blind spot. */
    public Map<String, String> recallByCategory() {
        Map<String, long[]> counts = new TreeMap<>();
        for (CaseOutcome o : outcomes) {
            if (!o.evalCase().expectedReview()) continue;
            long[] c = counts.computeIfAbsent(o.evalCase().category(), k -> new long[2]);
            c[1]++;
            if (o.truePositive()) c[0]++;
        }
        Map<String, String> out = new TreeMap<>();
        counts.forEach((k, v) -> out.put(k, v[0] + "/" + v[1]));
        return out;
    }

    public List<CaseOutcome> errors() {
        return outcomes.stream().filter(o -> !o.correct()).toList();
    }

    public String summaryLine() {
        return String.format(Locale.ROOT,
                "%s: n=%d precision=%.2f recall=%.2f f1=%.2f fpr=%.2f accuracy=%.2f validity=%.2f p50=%.3fms p95=%.3fms",
                label, total(), precision(), recall(), f1(), falsePositiveRate(), accuracy(), validityRate(),
                latencyMillis(50), latencyMillis(95));
    }

    private static double ratio(long numerator, long denominator) {
        return denominator == 0 ? 0 : (double) numerator / denominator;
    }

    @Override
    public String toString() {
        return summaryLine() + " " + Arrays.toString(new long[]{truePositives(), falseNegatives(), falsePositives(), trueNegatives()});
    }
}
