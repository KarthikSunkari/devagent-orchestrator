package dev.devagent.contribution;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.util.List;
import java.util.Optional;

@Component
public class GitHubRestIssueReader implements GitHubIssueReader {
    private static final String JSON = "application/vnd.github+json";
    private static final String RAW = "application/vnd.github.raw+json";
    private final RestClient client;

    @Autowired
    public GitHubRestIssueReader(
            @Value("${devagent.github.api-url:https://api.github.com}") String apiUrl,
            @Value("${devagent.github.token:}") String token) {
        this(RestClient.builder(), apiUrl, token);
    }

    GitHubRestIssueReader(RestClient.Builder builder, String apiUrl, String token) {
        RestClient.Builder configured = builder.clone()
                .baseUrl(apiUrl)
                .defaultHeader(HttpHeaders.ACCEPT, JSON)
                .defaultHeader(HttpHeaders.USER_AGENT, "devagent-orchestrator")
                .defaultHeader("X-GitHub-Api-Version", "2026-03-10");
        if (!token.isBlank()) configured.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        this.client = configured.build();
    }

    @Override
    public IssueSnapshot read(IssueReference reference) {
        try {
            String base = "/repos/%s/%s".formatted(reference.owner(), reference.repository());
            IssuePayload issue = required(base + "/issues/" + reference.number(), IssuePayload.class);
            RepositoryPayload repository = required(base, RepositoryPayload.class);
            URI readmeUrl = URI.create("https://github.com/%s/%s#readme"
                    .formatted(reference.owner(), reference.repository()));
            Optional<Document> readme = optionalRaw(base + "/readme", readmeUrl);
            Optional<Document> contributing = communityProfile(base)
                    .flatMap(profile -> profile.files() == null
                            ? Optional.empty() : Optional.ofNullable(profile.files().contributing()))
                    .flatMap(link -> optionalRaw(URI.create(link.url()), URI.create(link.htmlUrl())));

            return new IssueSnapshot(
                    reference,
                    new Issue(issue.title(), nullToEmpty(issue.body()), issue.state(), issue.locked(),
                            issue.pullRequest() != null, issue.comments(), names(issue.labels()),
                            users(issue.assignees())),
                    new Repository(repository.fullName(), nullToEmpty(repository.description()),
                            repository.defaultBranch(), nullToEmpty(repository.language()),
                            repository.archived(), repository.disabled(),
                            repository.license() == null ? "Unknown" : repository.license().spdxId(),
                            repository.stars(), repository.forks()),
                    readme,
                    contributing);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new IssueNotFoundException(reference);
        } catch (RestClientException exception) {
            throw new GitHubUnavailableException("GitHub API request failed", exception);
        }
    }

    private Optional<CommunityProfilePayload> communityProfile(String base) {
        try {
            return Optional.ofNullable(required(base + "/community/profile", CommunityProfilePayload.class));
        } catch (HttpClientErrorException.NotFound ignored) {
            return Optional.empty();
        }
    }

    private <T> T required(String path, Class<T> type) {
        return client.get().uri(path).retrieve().body(type);
    }

    private Optional<Document> optionalRaw(String path, URI publicUrl) {
        return optionalRaw(URI.create(path), publicUrl);
    }

    private Optional<Document> optionalRaw(URI apiUri, URI publicUrl) {
        try {
            String content = client.get().uri(apiUri)
                    .accept(MediaType.parseMediaType(RAW)).retrieve().body(String.class);
            return Optional.of(new Document(publicUrl.toString(), nullToEmpty(content)));
        } catch (HttpClientErrorException.NotFound ignored) {
            return Optional.empty();
        }
    }

    private static List<String> names(List<LabelPayload> labels) {
        return labels == null ? List.of() : labels.stream().map(LabelPayload::name).toList();
    }

    private static List<String> users(List<UserPayload> users) {
        return users == null ? List.of() : users.stream().map(UserPayload::login).toList();
    }

    private static String nullToEmpty(String value) { return value == null ? "" : value; }

    private record IssuePayload(
            String title, String body, String state, boolean locked, int comments,
            List<LabelPayload> labels, List<UserPayload> assignees,
            @JsonProperty("pull_request") Object pullRequest) {}
    private record LabelPayload(String name) {}
    private record UserPayload(String login) {}
    private record RepositoryPayload(
            @JsonProperty("full_name") String fullName,
            String description,
            @JsonProperty("default_branch") String defaultBranch,
            String language,
            boolean archived,
            boolean disabled,
            LicensePayload license,
            @JsonProperty("stargazers_count") int stars,
            @JsonProperty("forks_count") int forks) {}
    private record LicensePayload(@JsonProperty("spdx_id") String spdxId) {}
    private record CommunityProfilePayload(CommunityFiles files) {}
    private record CommunityFiles(FileLink contributing) {}
    private record FileLink(String url, @JsonProperty("html_url") String htmlUrl) {}
}
