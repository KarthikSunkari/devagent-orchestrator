package dev.devagent.contribution;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ContributionAnalyzerTest {
    @Test
    void marksDetailedOpenIssueReady() {
        var metrics = new SimpleMeterRegistry();
        ContributionAnalyzer analyzer = new ContributionAnalyzer(reference -> snapshot(
                reference, "open", false, false,
                "The pagination endpoint needs stable cursors, input validation, and regression tests."), metrics);

        ContributionAnalysis result = analyzer.analyze("https://github.com/acme/widgets/issues/12");

        assertThat(result.readiness()).isEqualTo(ContributionAnalysis.Readiness.READY);
        assertThat(result.readinessScore()).isEqualTo(100);
        assertThat(result.brief().constraints()).anyMatch(value -> value.contains("CONTRIBUTING"));
        assertThat(metrics.get("devagent.contribution.analyses").counter().count()).isEqualTo(1);
        assertThat(metrics.get("devagent.contribution.analysis.duration").timer().count()).isEqualTo(1);
    }

    @Test
    void blocksClosedOrArchivedWork() {
        ContributionAnalyzer analyzer = new ContributionAnalyzer(reference -> snapshot(
                reference, "closed", true, true, "Already completed."), new SimpleMeterRegistry());

        ContributionAnalysis result = analyzer.analyze("https://github.com/acme/widgets/issues/12");

        assertThat(result.readiness()).isEqualTo(ContributionAnalysis.Readiness.NOT_ACTIONABLE);
        assertThat(result.blockers()).hasSizeGreaterThanOrEqualTo(2);
        assertThat(result.brief().recommendedActions()).containsExactly(
                "Do not begin implementation until the blocking conditions are resolved.");
    }

    private static GitHubIssueReader.IssueSnapshot snapshot(
            IssueReference reference, String state, boolean archived, boolean locked, String body) {
        return new GitHubIssueReader.IssueSnapshot(
                reference,
                new GitHubIssueReader.Issue("Add pagination", body, state, locked, false,
                        2, List.of("good first issue"), List.of()),
                new GitHubIssueReader.Repository("acme/widgets", "Widget service", "main",
                        "Java", archived, false, "MIT", 100, 10),
                Optional.of(new GitHubIssueReader.Document(
                        "https://github.com/acme/widgets#readme", "# Widgets A useful widget service.")),
                Optional.of(new GitHubIssueReader.Document(
                        "https://github.com/acme/widgets/blob/main/CONTRIBUTING.md", "Run the tests.")));
    }
}

