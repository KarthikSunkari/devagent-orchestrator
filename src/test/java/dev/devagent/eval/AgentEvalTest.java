package dev.devagent.eval;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AgentEvalTest {

    @Test
    void datasetIsBalancedAndSplit() {
        List<EvalCase> cases = EvalDataset.loadDefault();

        assertThat(cases).hasSize(48);
        for (EvalCase.Split split : EvalCase.Split.values()) {
            long risky = cases.stream().filter(c -> c.split() == split && c.expectedReview()).count();
            long safe = cases.stream().filter(c -> c.split() == split && !c.expectedReview()).count();
            assertThat(risky).as("risky cases in " + split).isEqualTo(12);
            assertThat(safe).as("safe cases in " + split).isEqualTo(12);
        }
    }

    @Test
    void baselineProducesValidVerdictsAndAReport() throws Exception {
        List<EvalResult> results = EvalReport.compareSecurityAgents();

        for (EvalResult result : results) {
            assertThat(result.total()).isEqualTo(24);
            assertThat(result.validityRate()).as(result.label()).isEqualTo(1.0);
        }
        EvalReport.write(Path.of("target/eval/security-report.md"),
                EvalReport.markdown("DevAgent security agent evaluation", results));
    }

    @Test
    void policyAgentHoldsItsLineOnTheTuningSplit() {
        List<EvalResult> results = EvalReport.compareSecurityAgents();
        EvalResult baselineDev = results.get(0);
        EvalResult policyDev = results.get(2);

        // Regression gate on the split the rules were written against. Holdout numbers are
        // reported but not gated: see docs/evals.md for why they are not blind.
        assertThat(policyDev.recall()).as("policy recall on dev").isGreaterThanOrEqualTo(0.9);
        assertThat(policyDev.falsePositiveRate() <= 0.1).as("policy false-positive rate on dev").isTrue();
        assertThat(policyDev.recall()).as("policy beats keyword baseline").isGreaterThanOrEqualTo(baselineDev.recall());
    }

    @Test
    void unparseableReportsAreNeverCountedAsPass() {
        assertThat(AgentEvaluator.verdict("Looks fine to me")).isEqualTo(AgentEvaluator.Verdict.INVALID);
        assertThat(AgentEvaluator.verdict("  PASS: ok")).isEqualTo(AgentEvaluator.Verdict.PASS);
        assertThat(AgentEvaluator.verdict("REVIEW_REQUIRED: secret")).isEqualTo(AgentEvaluator.Verdict.REVIEW);
        assertThat(AgentEvaluator.verdict(null)).isEqualTo(AgentEvaluator.Verdict.INVALID);
    }
}
