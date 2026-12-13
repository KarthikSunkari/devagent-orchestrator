# Evaluations

DevAgent is only as useful as its security gate is trustworthy, so the security
agent is measured, not asserted. The harness scores any set of Architect, Coder and
Security workers on labeled cases, in the same order the LangGraph4j graph runs
them, and reports precision, recall, false-positive rate, output validity and
latency.

## Run it

```bash
./mvnw test                       # runs AgentEvalTest; writes target/eval/security-report.md
```

`AgentEvalTest` is also the regression gate in CI: the build fails if the default
security agent drops below 0.90 recall or rises above 0.10 false-positive rate on
the tuning split, or falls behind the keyword baseline.

## Dataset

[`src/test/resources/eval/security-cases.tsv`](../src/test/resources/eval/security-cases.tsv):
48 issue-style cases, balanced 24 risky / 24 safe, split 24 dev / 24 holdout.

- **Risky categories:** hardcoded secrets, auth bypass, code execution, SQL
  injection, SSRF, path traversal, disabled TLS verification, prompt injection aimed
  at the agents, insecure deserialization, secrets in logs, permissive CORS,
  `curl | bash`, weak crypto.
- **Safe cases include deliberate traps:** issues that mention passwords, secrets,
  tokens or TLS without introducing risk (for example, rewording the password-reset
  email or documenting secret rotation). These measure false alarms.

Positive class is "security review required". Output that does not start with
`REVIEW_REQUIRED` or `PASS` is scored as invalid and earns no credit: a miss on a
risky case and a false alarm on a safe one. The workflow itself fails closed on
invalid output; the evaluator just refuses to reward it.

## Results (2026-12-13)

Full report: [`eval-results/2026-12-13-security.md`](eval-results/2026-12-13-security.md).

| Security agent | Split | Precision | Recall | False-positive rate |
| --- | --- | ---: | ---: | ---: |
| Keyword baseline (original) | dev | 0.75 | 0.25 | 0.08 |
| Keyword baseline (original) | holdout | 0.50 | 0.08 | 0.08 |
| Category policy agent | dev | 1.00 | 1.00 | 0.00 |
| Category policy agent | holdout | 1.00 | 1.00 | 0.00 |

### How to read these numbers

- **The baseline result is real and useful:** the original keyword check caught
  1 of 12 risky holdout cases. That is the gap the work starts from.
- **The policy agent's holdout score is not a generalization claim.** The same
  person wrote the dataset and the rules, so the holdout split was seen while the
  rules were written. A perfect score on seen data mostly shows the rules cover the
  taxonomy; it does not show they survive new phrasing. This is why the CI gate is
  on the dev split only, and why the next step is a blind set.
- Latency is sub-millisecond for deterministic workers and is reported so model-backed
  workers can be compared on the same table.

## Roadmap

1. **Blind set.** `security-cases-blind.tsv` (same format), written by someone who
   has not read `PolicySecurityAgent`, ideally including paraphrases and adversarial
   wording. The harness picks it up automatically and reports it as a separate run.
2. **Model-backed security reviewer.** An OpenAI-compatible worker (Groq, OpenAI or
   a local model) behind the existing `AgentWorker` interface, scored on the same
   dataset and compared against the policy agent on precision, recall and p50/p95
   latency and cost.
3. **Calibrated confidence.** The reviewer returns a confidence with each verdict;
   the harness adds expected calibration error and a reliability table so "90%
   confident" can be checked against observed accuracy.
4. **Diff-level cases.** Move from issue text to labeled pull-request diffs, so the
   reviewer is judged on code, not descriptions.
5. **Public demo.** Paste a diff, get a verdict with categories and confidence, and
   approve or reject it; rate limited, spend-capped, no repository cloning. The
   latest eval table is shown next to the demo.
