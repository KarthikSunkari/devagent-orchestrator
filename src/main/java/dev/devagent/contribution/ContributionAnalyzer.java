package dev.devagent.contribution;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class ContributionAnalyzer {
    private final GitHubIssueReader reader;
    private final MeterRegistry metrics;

    public ContributionAnalyzer(GitHubIssueReader reader, MeterRegistry metrics) {
        this.reader = reader;
        this.metrics = metrics;
    }

    public ContributionAnalysis analyze(String issueUrl) {
        long started = System.nanoTime();
        try {
            ContributionAnalysis analysis = build(reader.read(IssueReference.parse(issueUrl)));
            metrics.counter("devagent.contribution.analyses", "readiness", analysis.readiness().name())
                    .increment();
            return analysis;
        } catch (RuntimeException exception) {
            metrics.counter("devagent.contribution.analysis.failures",
                    "type", exception.getClass().getSimpleName()).increment();
            throw exception;
        } finally {
            Timer.builder("devagent.contribution.analysis.duration")
                    .description("Time spent analyzing public contribution issues")
                    .register(metrics)
                    .record(System.nanoTime() - started, TimeUnit.NANOSECONDS);
        }
    }

    private ContributionAnalysis build(GitHubIssueReader.IssueSnapshot snapshot) {
        var issue = snapshot.issue();
        var repository = snapshot.repository();
        List<String> blockers = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        int score = 100;

        if (!"open".equalsIgnoreCase(issue.state())) {
            blockers.add("The issue is not open.");
            score -= 70;
        }
        if (issue.pullRequest()) {
            blockers.add("The URL resolves to a pull request, not an issue.");
            score -= 70;
        }
        if (repository.archived() || repository.disabled()) {
            blockers.add("The repository is archived or disabled.");
            score -= 100;
        }
        if (issue.locked()) {
            blockers.add("The issue conversation is locked.");
            score -= 40;
        }
        if (issue.body().isBlank() || issue.body().length() < 40) {
            warnings.add("The issue description is too short for confident implementation.");
            score -= 25;
        }
        if (!issue.assignees().isEmpty()) {
            warnings.add("The issue is already assigned to: " + String.join(", ", issue.assignees()));
            score -= 10;
        }
        if (snapshot.contributingGuide().isEmpty()) {
            warnings.add("No repository contribution guide was discovered.");
            score -= 10;
        }
        score = Math.max(0, Math.min(100, score));

        ContributionAnalysis.Readiness readiness = !blockers.isEmpty()
                ? ContributionAnalysis.Readiness.NOT_ACTIONABLE
                : score >= 70 ? ContributionAnalysis.Readiness.READY
                : ContributionAnalysis.Readiness.NEEDS_CLARIFICATION;

        List<String> constraints = new ArrayList<>();
        constraints.add("Target the default branch: " + repository.defaultBranch());
        constraints.add("Keep the change scoped to issue #" + snapshot.reference().number() + ".");
        snapshot.contributingGuide().ifPresent(document ->
                constraints.add("Follow the repository contribution guide: " + document.url()));
        if (!"Unknown".equals(repository.license())) {
            constraints.add("Preserve the repository's " + repository.license() + " license requirements.");
        }

        List<String> actions = new ArrayList<>();
        if (readiness == ContributionAnalysis.Readiness.READY) {
            actions.add("Confirm the acceptance criteria in the issue and existing discussion.");
            actions.add("Clone the repository into an isolated worktree and inspect relevant code paths.");
            actions.add("Prepare the smallest implementation with regression coverage.");
            actions.add("Present the tested diff for human approval before opening a draft pull request.");
        } else if (readiness == ContributionAnalysis.Readiness.NEEDS_CLARIFICATION) {
            actions.add("Ask the maintainer for missing acceptance criteria before implementing.");
            actions.add("Confirm that no contributor is already working on the issue.");
        } else {
            actions.add("Do not begin implementation until the blocking conditions are resolved.");
        }

        List<String> validation = List.of(
                "Discover the repository's formatter, unit-test, and integration-test commands.",
                "Run the smallest relevant test set before the full verification suite.",
                "Review the final diff for secrets, unsafe commands, and unrelated changes.");

        return new ContributionAnalysis(
                snapshot.reference().url().toString(), repository.fullName(), snapshot.reference().number(),
                issue.title(), issue.state(), List.copyOf(issue.labels()),
                new ContributionAnalysis.RepositorySummary(
                        repository.description(), repository.defaultBranch(), repository.primaryLanguage(),
                        repository.license(), repository.stars(), repository.forks(),
                        snapshot.readme().map(document -> excerpt(document.content())).orElse(""),
                        snapshot.contributingGuide().map(GitHubIssueReader.Document::url).orElse("")),
                readiness, score, List.copyOf(blockers), List.copyOf(warnings),
                new ContributionAnalysis.ContributionBrief(
                        issue.title(), List.copyOf(constraints), List.copyOf(actions), validation),
                Instant.now());
    }

    private static String excerpt(String text) {
        String normalized = text.replaceAll("\\s+", " ").trim();
        return normalized.substring(0, Math.min(600, normalized.length()));
    }
}
