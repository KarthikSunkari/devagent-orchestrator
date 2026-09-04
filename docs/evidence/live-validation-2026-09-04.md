# Public issue analyzer live validation

This record documents one live functional validation. It is not a latency
benchmark and should not be presented as sustained or representative performance.

## Run metadata

| Field | Value |
| --- | --- |
| Timestamp | 2026-09-04T23:27:02.441074Z |
| Source commit | `b45bed6337430b6ad139c206772b8f6c32674b70` |
| Application artifact SHA-256 | `2c01e820f8dff24ef8cabd4c4a1441b2b305d5790aa45f05a74d3bdd693b6145` |
| Java | OpenJDK 17.0.17 |
| Spring Boot | 4.1.0 |
| Operating system | macOS 14.6.1, arm64 |
| Database | H2 in-memory default profile |
| GitHub authentication | Unauthenticated public API |
| Target | `https://github.com/langgraph4j/langgraph4j/issues/326` |

## Request

Start the application:

```bash
java -jar target/devagent-orchestrator-0.1.0-SNAPSHOT.jar
```

Run the analysis:

```bash
curl --silent --show-error \
  --write-out '\nHTTP %{http_code}\nclient_time_total_seconds=%{time_total}\n' \
  --request POST http://localhost:8080/api/v1/contributions/analyze \
  --header 'Content-Type: application/json' \
  --data '{"issueUrl":"https://github.com/langgraph4j/langgraph4j/issues/326"}'
```

Read the server-side timer immediately after the request:

```bash
curl --silent --show-error \
  http://localhost:8080/actuator/metrics/devagent.contribution.analysis.duration
```

## Observed result

- HTTP status: `200`
- Repository: `langgraph4j/langgraph4j`
- Issue state: `closed`
- Readiness: `NOT_ACTIONABLE`
- Readiness score: `10`
- Blocker: `The issue is not open.`
- Client-observed request time: `1.600283 seconds`
- Server-side analysis duration: `1.466023792 seconds`
- Recorded analysis count: `1`

The analyzer behaved as expected by preventing work from beginning on a closed,
assigned issue. The structured captured result and metrics are stored in
[`live-validation-2026-09-04.json`](live-validation-2026-09-04.json).

## Interpretation

This run demonstrates live GitHub API integration, response classification, and
Micrometer instrumentation. Network conditions, GitHub API latency, machine load,
and cache state were uncontrolled. Use the multi-scenario protocol in
[`../benchmark.md`](../benchmark.md) before making aggregate performance claims.
