package dev.devagent.api;

import dev.devagent.contribution.ContributionAnalysis;
import dev.devagent.contribution.ContributionAnalyzer;
import dev.devagent.contribution.GitHubIssueReader;
import dev.devagent.contribution.IssueReference;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/contributions")
public class ContributionController {
    private final ContributionAnalyzer analyzer;

    public ContributionController(ContributionAnalyzer analyzer) { this.analyzer = analyzer; }

    @PostMapping("/analyze")
    public ContributionAnalysis analyze(@Valid @RequestBody AnalyzeRequest request) {
        return analyzer.analyze(request.issueUrl());
    }

    @ExceptionHandler(IssueReference.InvalidIssueUrlException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String, String> invalidUrl(RuntimeException exception) { return Map.of("error", exception.getMessage()); }

    @ExceptionHandler(GitHubIssueReader.IssueNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    Map<String, String> notFound(RuntimeException exception) { return Map.of("error", exception.getMessage()); }

    @ExceptionHandler(GitHubIssueReader.GitHubUnavailableException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    Map<String, String> unavailable(RuntimeException exception) { return Map.of("error", exception.getMessage()); }

    public record AnalyzeRequest(@NotBlank @Size(max = 500) String issueUrl) {}
}

