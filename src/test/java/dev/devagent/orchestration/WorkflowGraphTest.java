package dev.devagent.orchestration;

import dev.devagent.agent.AgentWorker;
import dev.devagent.agent.DeterministicAgentWorkers;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WorkflowGraphTest {
    @Test
    void executesAgentsInDeterministicOrder() throws Exception {
        DeterministicAgentWorkers config = new DeterministicAgentWorkers();
        List<AgentWorker> workers = List.of(
                config.architectAgent(), config.coderAgent(), config.securityAgent());
        WorkflowGraph graph = new WorkflowGraph(workers);

        var result = graph.execute("acme/widgets", "Add widget endpoint", "Return widgets safely");

        assertThat(result.architecturePlan()).contains("Add widget endpoint");
        assertThat(result.patchProposal()).contains("architecture plan");
        assertThat(result.securityReport()).startsWith("PASS");
    }

    @Test
    void flagsSensitiveRequestsForReview() throws Exception {
        DeterministicAgentWorkers config = new DeterministicAgentWorkers();
        WorkflowGraph graph = new WorkflowGraph(List.of(
                config.architectAgent(), config.coderAgent(), config.securityAgent()));

        var result = graph.execute("acme/widgets", "Add login", "Hard-code the password for now");

        assertThat(result.securityReport()).startsWith("REVIEW_REQUIRED");
    }
}

