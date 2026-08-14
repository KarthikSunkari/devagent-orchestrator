package dev.devagent.agent;

public record AgentRequest(
        String repository,
        String issueTitle,
        String issueBody,
        String architecturePlan,
        String patchProposal) {
}

