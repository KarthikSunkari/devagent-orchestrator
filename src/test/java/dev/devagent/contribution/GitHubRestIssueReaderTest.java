package dev.devagent.contribution;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GitHubRestIssueReaderTest {
    @Test
    void readsIssueRepositoryAndGuidance() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(once(), requestTo("https://api.github.com/repos/acme/widgets/issues/12"))
                .andRespond(withSuccess("""
                        {"title":"Add pagination","body":"Detailed acceptance criteria for pagination and tests.",
                         "state":"open","locked":false,"comments":3,
                         "labels":[{"name":"good first issue"}],"assignees":[]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo("https://api.github.com/repos/acme/widgets"))
                .andRespond(withSuccess("""
                        {"full_name":"acme/widgets","description":"Widget service","default_branch":"main",
                         "language":"Java","archived":false,"disabled":false,
                         "license":{"spdx_id":"MIT"},"stargazers_count":42,"forks_count":7}
                        """, MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo("https://api.github.com/repos/acme/widgets/readme"))
                .andRespond(withSuccess("# Widgets\nA widget service.", MediaType.TEXT_PLAIN));
        server.expect(once(), requestTo("https://api.github.com/repos/acme/widgets/community/profile"))
                .andRespond(withSuccess("""
                        {"files":{"contributing":{"url":"https://api.github.com/repos/acme/widgets/contents/CONTRIBUTING.md",
                         "html_url":"https://github.com/acme/widgets/blob/main/CONTRIBUTING.md"}}}
                        """, MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo("https://api.github.com/repos/acme/widgets/contents/CONTRIBUTING.md"))
                .andRespond(withSuccess("Run ./mvnw verify", MediaType.TEXT_PLAIN));

        GitHubRestIssueReader reader = new GitHubRestIssueReader(
                builder, "https://api.github.com", "test-token");
        var result = reader.read(IssueReference.parse("https://github.com/acme/widgets/issues/12"));

        assertThat(result.issue().title()).isEqualTo("Add pagination");
        assertThat(result.repository().license()).isEqualTo("MIT");
        assertThat(result.readme()).isPresent();
        assertThat(result.contributingGuide()).get()
                .extracting(GitHubIssueReader.Document::content).isEqualTo("Run ./mvnw verify");
        server.verify();
    }
}
