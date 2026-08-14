package dev.devagent.service;

import dev.devagent.domain.WorkflowRun;
import dev.devagent.domain.WorkflowRunRepository;
import dev.devagent.events.AuditEventPublisher;
import dev.devagent.orchestration.WorkflowGraph;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class WorkflowService {
    private final WorkflowRunRepository repository;
    private final WorkflowGraph graph;
    private final AuditEventPublisher events;

    public WorkflowService(WorkflowRunRepository repository, WorkflowGraph graph, AuditEventPublisher events) {
        this.repository = repository;
        this.graph = graph;
        this.events = events;
    }

    @Transactional
    public WorkflowRun start(String repositoryName, String title, String body) {
        WorkflowRun run = repository.save(WorkflowRun.start(repositoryName, title, body));
        events.publish(AuditEventPublisher.AuditEvent.now(run.getId(), "RUN_STARTED", "system"));
        try {
            var result = graph.execute(repositoryName, title, body);
            run.checkpoint(result.architecturePlan(), result.patchProposal(), result.securityReport());
            events.publish(AuditEventPublisher.AuditEvent.now(run.getId(), "APPROVAL_REQUESTED", "system"));
        } catch (RuntimeException exception) {
            run.fail(exception.getMessage());
            events.publish(AuditEventPublisher.AuditEvent.now(run.getId(), "RUN_FAILED", "system"));
        }
        return repository.save(run);
    }

    @Transactional(readOnly = true)
    public WorkflowRun get(UUID id) {
        return repository.findById(id).orElseThrow(() -> new RunNotFoundException(id));
    }

    @Transactional
    public WorkflowRun decide(UUID id, boolean approved, String actor, String comment) {
        WorkflowRun run = get(id);
        run.decide(approved, actor, comment);
        events.publish(AuditEventPublisher.AuditEvent.now(
                id, approved ? "RUN_APPROVED" : "RUN_REJECTED", actor));
        return repository.save(run);
    }

    public static class RunNotFoundException extends RuntimeException {
        public RunNotFoundException(UUID id) { super("Workflow run not found: " + id); }
    }
}

