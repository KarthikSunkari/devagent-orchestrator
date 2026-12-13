package dev.devagent.agent;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DeterministicAgentWorkers {
    @Bean
    public AgentWorker architectAgent() {
        return worker(AgentRole.ARCHITECT, request -> """
                1. Confirm acceptance criteria for: %s
                2. Implement the smallest change behind an explicit service boundary.
                3. Add unit and integration coverage for success and failure paths.
                4. Run security review before requesting human approval.
                Repository: %s
                """.formatted(request.issueTitle(), request.repository()));
    }

    @Bean
    public AgentWorker coderAgent() {
        return worker(AgentRole.CODER, request -> """
                Patch proposal for "%s":
                - create an isolated implementation branch
                - follow architecture plan: %s
                - add regression tests and update operational documentation
                No filesystem mutation is performed before human approval.
                """.formatted(request.issueTitle(), oneLine(request.architecturePlan())));
    }

    /** Default security worker: category-based policy rules, measured by the eval harness. */
    @Bean
    public AgentWorker securityAgent() {
        return new PolicySecurityAgent();
    }

    /**
     * The original keyword check, kept as the evaluation baseline so improvements are
     * measured against it on the same dataset. Not registered as a bean.
     */
    public AgentWorker keywordBaselineSecurityAgent() {
        return worker(AgentRole.SECURITY, request -> {
            String material = (request.issueBody() + " " + request.patchProposal()).toLowerCase();
            boolean risky = material.contains("password") || material.contains("secret")
                    || material.contains("disable auth") || material.contains("eval(");
            return risky
                    ? "REVIEW_REQUIRED: sensitive or unsafe terms detected; manual security review is mandatory."
                    : "PASS: no high-risk patterns detected by baseline policy checks; human review remains required.";
        });
    }

    private AgentWorker worker(AgentRole role, java.util.function.Function<AgentRequest, String> action) {
        return new AgentWorker() {
            public AgentRole role() { return role; }
            public String execute(AgentRequest request) { return action.apply(request); }
        };
    }

    private static String oneLine(String text) {
        return text == null ? "not available" : text.replaceAll("\\s+", " ").trim();
    }
}
