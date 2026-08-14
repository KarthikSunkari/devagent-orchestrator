# Architecture

```mermaid
flowchart LR
    U[Public GitHub issue URL] --> I[Read-only issue analyzer]
    I --> G[GitHub issue and repository guidance]
    G --> B[Contribution readiness brief]
    B -. future approved handoff .-> A[Architect agent]
    Q[Direct API request] --> A
    A --> C[Coder agent]
    C --> S[Security agent]
    S --> H{Human approval}
    H -->|approve| P[Approved checkpoint]
    H -->|reject| R[Rejected checkpoint]
    A & C & S & H --> DB[(PostgreSQL)]
    A & C & S & H --> K[Kafka audit topic]
    M[MCP client] --> T[MCP tool boundary]
    T --> A
```

The graph is deliberately deterministic. LangGraph4j owns node ordering and shared
state; agent implementations own role-specific reasoning. The default workers are
offline and reproducible. A model-backed worker can implement `AgentWorker` without
changing orchestration, persistence, review gates, or API contracts.

No code is applied and no external repository is mutated before the human gate.
That boundary is intentional: approval records are durable and optimistic locking
prevents two reviewers from deciding the same stale run silently.

## Delivery increments

1. **Implemented:** workflow graph, REST and MCP entry points, durable runs, Kafka
   audit publisher, baseline security policy, human decision gate, tests, containers,
   and read-only public issue contribution analysis.
2. **Next:** sandboxed checkout, repository instruction discovery, and file-aware
   implementation planning.
3. **Next:** patch generation, test execution, Semgrep/CodeQL,
   signed artifacts, and a pull-request-only delivery action after approval.
4. **Later:** authenticated GitHub App ingestion, PostgreSQL-backed LangGraph
   checkpoint resume, and
   OpenTelemetry traces with cost and latency budgets.

