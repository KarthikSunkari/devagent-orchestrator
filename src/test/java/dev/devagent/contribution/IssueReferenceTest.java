package dev.devagent.contribution;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IssueReferenceTest {
    @Test
    void parsesAndCanonicalizesPublicIssueUrl() {
        IssueReference reference = IssueReference.parse(
                "https://github.com/spring-projects/spring-boot/issues/123/");

        assertThat(reference.owner()).isEqualTo("spring-projects");
        assertThat(reference.repository()).isEqualTo("spring-boot");
        assertThat(reference.number()).isEqualTo(123);
        assertThat(reference.url().toString())
                .isEqualTo("https://github.com/spring-projects/spring-boot/issues/123");
    }

    @Test
    void rejectsNonIssueAndNonGithubUrls() {
        assertThatThrownBy(() -> IssueReference.parse("https://example.com/acme/repo/issues/1"))
                .isInstanceOf(IssueReference.InvalidIssueUrlException.class);
        assertThatThrownBy(() -> IssueReference.parse("https://github.com/acme/repo/pull/1"))
                .isInstanceOf(IssueReference.InvalidIssueUrlException.class);
    }
}

