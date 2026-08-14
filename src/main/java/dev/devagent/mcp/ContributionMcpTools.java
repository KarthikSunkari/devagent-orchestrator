package dev.devagent.mcp;

import dev.devagent.contribution.ContributionAnalysis;
import dev.devagent.contribution.ContributionAnalyzer;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class ContributionMcpTools {
    private final ContributionAnalyzer analyzer;

    public ContributionMcpTools(ContributionAnalyzer analyzer) { this.analyzer = analyzer; }

    @McpTool(name = "analyze_public_github_issue",
            description = "Assess a public GitHub issue for a safe open-source contribution")
    public ContributionAnalysis analyze(
            @McpToolParam(description = "Public GitHub issue URL", required = true) String issueUrl) {
        return analyzer.analyze(issueUrl);
    }
}

