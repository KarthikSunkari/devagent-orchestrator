package dev.devagent.contribution;

import java.util.List;
import java.util.Optional;

public interface GitHubIssueReader {
    IssueSnapshot read(IssueReference reference);

    record IssueSnapshot(
            IssueReference reference,
            Issue issue,
            Repository repository,
            Optional<Document> readme,
            Optional<Document> contributingGuide) {}

    record Issue(
            String title,
            String body,
            String state,
            boolean locked,
            boolean pullRequest,
            int comments,
            List<String> labels,
            List<String> assignees) {}

    record Repository(
            String fullName,
            String description,
            String defaultBranch,
            String primaryLanguage,
            boolean archived,
            boolean disabled,
            String license,
            int stars,
            int forks) {}

    record Document(String url, String content) {}

    class IssueNotFoundException extends RuntimeException {
        public IssueNotFoundException(IssueReference reference) {
            super("Public issue not found: " + reference.url());
        }
    }

    class GitHubUnavailableException extends RuntimeException {
        public GitHubUnavailableException(String message, Throwable cause) { super(message, cause); }
    }
}

