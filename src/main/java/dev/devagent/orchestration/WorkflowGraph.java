package dev.devagent.orchestration;

import dev.devagent.agent.AgentRequest;
import dev.devagent.agent.AgentRole;
import dev.devagent.agent.AgentWorker;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.StateGraph;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;
import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Component
public class WorkflowGraph {
    private final CompiledGraph<WorkflowState> graph;

    public WorkflowGraph(List<AgentWorker> workers) throws GraphStateException {
        Map<AgentRole, AgentWorker> byRole = new EnumMap<>(AgentRole.class);
        workers.forEach(worker -> byRole.put(worker.role(), worker));

        this.graph = new StateGraph<>(WorkflowState.SCHEMA, WorkflowState::new)
                .addNode("architect", node_async(state -> Map.of(
                        WorkflowState.ARCHITECTURE_PLAN,
                        run(byRole, AgentRole.ARCHITECT, state))))
                .addNode("coder", node_async(state -> Map.of(
                        WorkflowState.PATCH_PROPOSAL,
                        run(byRole, AgentRole.CODER, state))))
                .addNode("security", node_async(state -> Map.of(
                        WorkflowState.SECURITY_REPORT,
                        run(byRole, AgentRole.SECURITY, state))))
                .addEdge(START, "architect")
                .addEdge("architect", "coder")
                .addEdge("coder", "security")
                .addEdge("security", END)
                .compile();
    }

    public WorkflowResult execute(String repository, String title, String body) {
        Map<String, Object> input = Map.of(
                WorkflowState.REPOSITORY, repository,
                WorkflowState.ISSUE_TITLE, title,
                WorkflowState.ISSUE_BODY, body);
        WorkflowState finalState = null;
        for (var output : graph.stream(input)) {
            finalState = output.state();
        }
        if (finalState == null) throw new IllegalStateException("Workflow produced no state");
        return new WorkflowResult(
                finalState.text(WorkflowState.ARCHITECTURE_PLAN),
                finalState.text(WorkflowState.PATCH_PROPOSAL),
                finalState.text(WorkflowState.SECURITY_REPORT));
    }

    private String run(Map<AgentRole, AgentWorker> workers, AgentRole role, WorkflowState state) {
        AgentWorker worker = workers.get(role);
        if (worker == null) throw new IllegalStateException("Missing worker for " + role);
        return worker.execute(new AgentRequest(
                state.text(WorkflowState.REPOSITORY),
                state.text(WorkflowState.ISSUE_TITLE),
                state.text(WorkflowState.ISSUE_BODY),
                state.text(WorkflowState.ARCHITECTURE_PLAN),
                state.text(WorkflowState.PATCH_PROPOSAL)));
    }

    public record WorkflowResult(String architecturePlan, String patchProposal, String securityReport) {}
}

