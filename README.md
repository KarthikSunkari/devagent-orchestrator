# DevAgent Orchestrator

A deterministic, human-gated multi-agent workflow for software delivery. The
current MVP proves the control plane: an Architect, Coder, and Security worker run
in a LangGraph4j graph; PostgreSQL stores durable review artifacts; Kafka carries
audit events; REST and MCP expose the workflow; a person must approve or reject the
result.

> **Scope:** this release produces a patch *proposal*. It intentionally does not
> execute generated code or push changes into a target repository. That delivery
> action belongs after sandboxing, real static analysis, and GitHub App permissions.

## Why this is feasible

The stack is viable on Java 17: Spring Boot supplies the API and operations layer,
LangGraph4j supplies explicit state/edges, Spring AI supplies a standard MCP server,
and Kafka/PostgreSQL separate events from durable workflow state. The hard problem
is not calling an LLM; it is safely constraining tools, credentials, execution, and
approval. This repository makes those boundaries visible and testable.

## Run it

Prerequisites: Docker Desktop. No model API key is required.

```bash
./mvnw test
docker compose up --build
```

Start a workflow:

```bash
curl -s http://localhost:8080/api/v1/runs \
  -H 'Content-Type: application/json' \
  -d '{
    "repository": "acme/widgets",
    "issueTitle": "Add a widget endpoint",
    "issueBody": "Return widgets with pagination and input validation"
  }'
```

The response is `AWAITING_APPROVAL` and includes all three review artifacts. Decide
the run using its `id`:

```bash
curl -s -X POST http://localhost:8080/api/v1/runs/RUN_ID/decision \
  -H 'Content-Type: application/json' \
  -d '{"decision":"APPROVE","actor":"reviewer@example.com","comment":"Reviewed"}'
```

Health is available at `GET /actuator/health`. The stateless MCP endpoint is
provided by Spring AI and exposes `start_sdlc_workflow`, `get_sdlc_workflow`, and
`decide_sdlc_workflow`.

## Repository map

- `agent` — pluggable role workers; deterministic by default
- `orchestration` — LangGraph4j state and graph
- `domain` — durable workflow aggregate and optimistic lock
- `events` — Kafka or local audit publisher
- `api` / `mcp` — REST and Model Context Protocol entry points
- [`docs/architecture.md`](docs/architecture.md) — trust boundaries and roadmap

## Engineering choices

- Generated output cannot bypass the human decision gate.
- The application starts locally with H2 and logged audit events; Compose switches
  it to PostgreSQL and Kafka.
- Agent workers are interfaces, keeping future model providers replaceable.
- CI runs the full Maven verification lifecycle on every pull request.
- Secrets and `.env` files are ignored; `.env.example` contains safe placeholders.

## License

MIT

