CREATE TABLE workflow_runs (
    id UUID PRIMARY KEY,
    repository_name VARCHAR(255) NOT NULL,
    issue_title VARCHAR(255) NOT NULL,
    issue_body TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    architecture_plan TEXT,
    patch_proposal TEXT,
    security_report TEXT,
    decision_actor VARCHAR(255),
    decision_comment TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

