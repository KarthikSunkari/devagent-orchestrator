package dev.devagent.agent;

public interface AgentWorker {
    AgentRole role();
    String execute(AgentRequest request);
}

