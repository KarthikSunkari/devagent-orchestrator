package dev.devagent.api;

import dev.devagent.domain.WorkflowRun;
import dev.devagent.service.WorkflowService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WorkflowControllerTest {
    @Test
    void startsAndMapsRun() {
        WorkflowService service = mock(WorkflowService.class);
        WorkflowController controller = new WorkflowController(service);
        WorkflowRun run = WorkflowRun.start("acme/widgets", "Add endpoint", "Details");
        when(service.start("acme/widgets", "Add endpoint", "Details")).thenReturn(run);

        var response = controller.start(new WorkflowController.StartRunRequest(
                "acme/widgets", "Add endpoint", "Details"));

        assertThat(response.repository()).isEqualTo("acme/widgets");
        assertThat(response.status()).isEqualTo("RUNNING");
    }
}
