package dev.devagent.mcp;

import dev.devagent.domain.WorkflowRun;
import dev.devagent.service.WorkflowService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class WorkflowMcpTools {
    private final WorkflowService service;

    public WorkflowMcpTools(WorkflowService service) { this.service = service; }

    @McpTool(name = "start_sdlc_workflow", description = "Start a gated architect-coder-security workflow")
    public WorkflowRun start(
            @McpToolParam(description = "GitHub owner/repository", required = true) String repository,
            @McpToolParam(description = "Issue title", required = true) String issueTitle,
            @McpToolParam(description = "Issue body", required = true) String issueBody) {
        return service.start(repository, issueTitle, issueBody);
    }

    @McpTool(name = "get_sdlc_workflow", description = "Read workflow state and review artifacts")
    public WorkflowRun get(
            @McpToolParam(description = "Workflow UUID", required = true) String runId) {
        return service.get(UUID.fromString(runId));
    }

    @McpTool(name = "decide_sdlc_workflow", description = "Approve or reject a workflow at its human gate")
    public WorkflowRun decide(
            @McpToolParam(description = "Workflow UUID", required = true) String runId,
            @McpToolParam(description = "true to approve; false to reject", required = true) boolean approved,
            @McpToolParam(description = "Human reviewer identity", required = true) String actor,
            @McpToolParam(description = "Review comment", required = false) String comment) {
        return service.decide(UUID.fromString(runId), approved, actor, comment);
    }
}

