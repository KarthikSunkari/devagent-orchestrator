package dev.devagent.orchestration;

import org.bsc.langgraph4j.state.AgentState;
import org.bsc.langgraph4j.state.Channel;
import org.bsc.langgraph4j.state.Channels;

import java.util.Map;

public class WorkflowState extends AgentState {
    public static final String REPOSITORY = "repository";
    public static final String ISSUE_TITLE = "issueTitle";
    public static final String ISSUE_BODY = "issueBody";
    public static final String ARCHITECTURE_PLAN = "architecturePlan";
    public static final String PATCH_PROPOSAL = "patchProposal";
    public static final String SECURITY_REPORT = "securityReport";

    public static final Map<String, Channel<?>> SCHEMA = Map.of(
            REPOSITORY, Channels.base(() -> ""),
            ISSUE_TITLE, Channels.base(() -> ""),
            ISSUE_BODY, Channels.base(() -> ""),
            ARCHITECTURE_PLAN, Channels.base(() -> ""),
            PATCH_PROPOSAL, Channels.base(() -> ""),
            SECURITY_REPORT, Channels.base(() -> "")
    );

    public WorkflowState(Map<String, Object> data) { super(data); }

    public String text(String key) { return this.<String>value(key).orElse(""); }
}

