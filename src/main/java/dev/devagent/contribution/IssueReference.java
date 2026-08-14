package dev.devagent.contribution;

import java.net.URI;
import java.util.regex.Pattern;

public record IssueReference(String owner, String repository, int number, URI url) {
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_.-]+");

    public static IssueReference parse(String value) {
        try {
            URI uri = URI.create(value);
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || !"github.com".equalsIgnoreCase(uri.getHost())) {
                throw invalid();
            }
            String[] parts = uri.getPath().replaceAll("/+$", "").split("/");
            if (parts.length != 5 || !"issues".equals(parts[3])
                    || !NAME.matcher(parts[1]).matches() || !NAME.matcher(parts[2]).matches()) {
                throw invalid();
            }
            int number = Integer.parseInt(parts[4]);
            if (number < 1) throw invalid();
            URI canonical = URI.create("https://github.com/%s/%s/issues/%d"
                    .formatted(parts[1], parts[2], number));
            return new IssueReference(parts[1], parts[2], number, canonical);
        } catch (IllegalArgumentException exception) {
            if (exception instanceof InvalidIssueUrlException invalid) throw invalid;
            throw invalid();
        }
    }

    public String repositoryName() { return owner + "/" + repository; }

    private static InvalidIssueUrlException invalid() {
        return new InvalidIssueUrlException(
                "Expected a public GitHub issue URL such as https://github.com/owner/repo/issues/123");
    }

    public static class InvalidIssueUrlException extends IllegalArgumentException {
        public InvalidIssueUrlException(String message) { super(message); }
    }
}

