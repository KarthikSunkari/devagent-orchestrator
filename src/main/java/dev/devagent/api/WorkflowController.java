package dev.devagent.api;

import dev.devagent.domain.WorkflowRun;
import dev.devagent.service.WorkflowService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/runs")
public class WorkflowController {
    private final WorkflowService service;

    public WorkflowController(WorkflowService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RunResponse start(@Valid @RequestBody StartRunRequest request) {
        return RunResponse.from(service.start(request.repository(), request.issueTitle(), request.issueBody()));
    }

    @GetMapping("/{id}")
    public RunResponse get(@PathVariable UUID id) { return RunResponse.from(service.get(id)); }

    @PostMapping("/{id}/decision")
    public RunResponse decide(@PathVariable UUID id, @Valid @RequestBody DecisionRequest request) {
        return RunResponse.from(service.decide(
                id, request.decision() == Decision.APPROVE, request.actor(), request.comment()));
    }

    @ExceptionHandler(WorkflowService.RunNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    Map<String, String> notFound(RuntimeException exception) { return Map.of("error", exception.getMessage()); }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String, String> conflict(RuntimeException exception) { return Map.of("error", exception.getMessage()); }

    public record StartRunRequest(
            @NotBlank String repository,
            @NotBlank String issueTitle,
            @NotNull String issueBody) {}

    public record DecisionRequest(@NotNull Decision decision, @NotBlank String actor, String comment) {}
    public enum Decision { APPROVE, REJECT }

    public record RunResponse(
            UUID id, String repository, String issueTitle, String status,
            String architecturePlan, String patchProposal, String securityReport,
            String decisionActor, String decisionComment, Instant createdAt, Instant updatedAt) {
        static RunResponse from(WorkflowRun run) {
            return new RunResponse(run.getId(), run.getRepositoryName(), run.getIssueTitle(),
                    run.getStatus().name(), run.getArchitecturePlan(), run.getPatchProposal(),
                    run.getSecurityReport(), run.getDecisionActor(), run.getDecisionComment(),
                    run.getCreatedAt(), run.getUpdatedAt());
        }
    }
}

