package dev.devagent.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "workflow_runs")
public class WorkflowRun {
    @Id
    private UUID id;

    @Column(nullable = false)
    private String repositoryName;

    @Column(nullable = false)
    private String issueTitle;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String issueBody;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RunStatus status;

    @Column(columnDefinition = "TEXT")
    private String architecturePlan;

    @Column(columnDefinition = "TEXT")
    private String patchProposal;

    @Column(columnDefinition = "TEXT")
    private String securityReport;

    private String decisionActor;

    @Column(columnDefinition = "TEXT")
    private String decisionComment;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    protected WorkflowRun() {}

    public static WorkflowRun start(String repositoryName, String issueTitle, String issueBody) {
        WorkflowRun run = new WorkflowRun();
        run.id = UUID.randomUUID();
        run.repositoryName = repositoryName;
        run.issueTitle = issueTitle;
        run.issueBody = issueBody;
        run.status = RunStatus.RUNNING;
        run.createdAt = Instant.now();
        run.updatedAt = run.createdAt;
        return run;
    }

    public void checkpoint(String architecturePlan, String patchProposal, String securityReport) {
        this.architecturePlan = architecturePlan;
        this.patchProposal = patchProposal;
        this.securityReport = securityReport;
        this.status = RunStatus.AWAITING_APPROVAL;
        this.updatedAt = Instant.now();
    }

    public void decide(boolean approved, String actor, String comment) {
        if (status != RunStatus.AWAITING_APPROVAL) {
            throw new IllegalStateException("Only runs awaiting approval can be decided");
        }
        this.status = approved ? RunStatus.APPROVED : RunStatus.REJECTED;
        this.decisionActor = actor;
        this.decisionComment = comment;
        this.updatedAt = Instant.now();
    }

    public void fail(String message) {
        this.status = RunStatus.FAILED;
        this.securityReport = message;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getRepositoryName() { return repositoryName; }
    public String getIssueTitle() { return issueTitle; }
    public String getIssueBody() { return issueBody; }
    public RunStatus getStatus() { return status; }
    public String getArchitecturePlan() { return architecturePlan; }
    public String getPatchProposal() { return patchProposal; }
    public String getSecurityReport() { return securityReport; }
    public String getDecisionActor() { return decisionActor; }
    public String getDecisionComment() { return decisionComment; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
