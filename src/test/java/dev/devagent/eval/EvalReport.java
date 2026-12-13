package dev.devagent.eval;

import dev.devagent.agent.AgentWorker;
import dev.devagent.agent.DeterministicAgentWorkers;
import dev.devagent.eval.AgentEvaluator.CaseOutcome;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Renders evaluation results as Markdown and provides a CLI entry point.
 *
 * <p>Run from the test classpath, or simply run {@code ./mvnw test}: the
 * {@code AgentEvalTest} writes the report to {@code target/eval/security-report.md}.
 */
public final class EvalReport {
    private EvalReport() {
    }

    public static String markdown(String title, List<EvalResult> results) {
        StringBuilder md = new StringBuilder();
        md.append("# ").append(title).append("\n\n");
        md.append("Positive class: **security review required**. Invalid agent output earns no credit.\n\n");
        md.append("| Run | n | Precision | Recall | F1 | False-positive rate | Accuracy | Valid output | p50 ms | p95 ms |\n");
        md.append("| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |\n");
        for (EvalResult r : results) {
            md.append(String.format(Locale.ROOT, "| %s | %d | %.2f | %.2f | %.2f | %.2f | %.2f | %.2f | %.3f | %.3f |%n",
                    r.label(), r.total(), r.precision(), r.recall(), r.f1(), r.falsePositiveRate(),
                    r.accuracy(), r.validityRate(), r.latencyMillis(50), r.latencyMillis(95)));
        }
        for (EvalResult r : results) {
            md.append("\n## ").append(r.label()).append("\n\n");
            md.append(String.format(Locale.ROOT, "Confusion matrix: TP=%d FN=%d FP=%d TN=%d%n%n",
                    r.truePositives(), r.falseNegatives(), r.falsePositives(), r.trueNegatives()));
            md.append("Recall by risky category:\n\n");
            r.recallByCategory().forEach((category, value) ->
                    md.append("- ").append(category).append(": ").append(value).append('\n'));
            List<CaseOutcome> errors = r.errors();
            md.append("\nErrors (").append(errors.size()).append("):\n\n");
            for (CaseOutcome o : errors) {
                md.append("- `").append(o.evalCase().id()).append("` ")
                        .append(o.evalCase().expectedReview() ? "missed risky" : "false alarm")
                        .append(" (").append(o.evalCase().category()).append("): ")
                        .append(o.evalCase().title()).append(" -> ").append(o.verdict()).append('\n');
            }
        }
        return md.toString();
    }

    public static void write(Path path, String markdown) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, markdown);
    }

    /**
     * Compares the original keyword baseline with the current policy agent on the dev
     * and holdout splits. Architect and Coder are the deterministic workers in both runs,
     * so the comparison isolates the security agent.
     */
    public static List<EvalResult> compareSecurityAgents() {
        DeterministicAgentWorkers config = new DeterministicAgentWorkers();
        List<EvalCase> cases = EvalDataset.loadDefault();
        AgentEvaluator baseline = new AgentEvaluator(List.of(
                config.architectAgent(), config.coderAgent(), config.keywordBaselineSecurityAgent()));
        AgentEvaluator policy = new AgentEvaluator(List.of(
                config.architectAgent(), config.coderAgent(), config.securityAgent()));
        List<EvalResult> results = new java.util.ArrayList<>(List.of(
                baseline.run("keyword-baseline / dev", cases, c -> c.split() == EvalCase.Split.DEV),
                baseline.run("keyword-baseline / holdout", cases, c -> c.split() == EvalCase.Split.HOLDOUT),
                policy.run("policy-agent / dev", cases, c -> c.split() == EvalCase.Split.DEV),
                policy.run("policy-agent / holdout", cases, c -> c.split() == EvalCase.Split.HOLDOUT)));
        EvalDataset.load(EvalDataset.BLIND_RESOURCE).ifPresent(blind -> {
            results.add(baseline.run("keyword-baseline / blind", blind, c -> true));
            results.add(policy.run("policy-agent / blind", blind, c -> true));
        });
        return List.copyOf(results);
    }

    public static void main(String[] args) throws IOException {
        List<EvalResult> results = compareSecurityAgents();
        results.forEach(r -> System.out.println(r.summaryLine()));
        Path out = Path.of(args.length > 0 ? args[0] : "target/eval/security-report.md");
        write(out, markdown("DevAgent security agent evaluation", results));
        System.out.println("Report: " + out.toAbsolutePath());
    }
}
