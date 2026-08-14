package dev.devagent.contribution;

import java.time.Instant;
import java.util.List;

public record ContributionAnalysis(
        String issueUrl,
        String repository,
        int issueNumber,
        String issueTitle,
        String issueState,
        List<String> labels,
        RepositorySummary repositorySummary,
        Readiness readiness,
        int readinessScore,
        List<String> blockers,
        List<String> warnings,
        ContributionBrief brief,
        Instant analyzedAt) {

    public enum Readiness { READY, NEEDS_CLARIFICATION, NOT_ACTIONABLE }

    public record RepositorySummary(
            String description,
            String defaultBranch,
            String primaryLanguage,
            String license,
            int stars,
            int forks,
            String readmeExcerpt,
            String contributingGuideUrl) {}

    public record ContributionBrief(
            String objective,
            List<String> constraints,
            List<String> recommendedActions,
            List<String> validationPlan) {}
}

