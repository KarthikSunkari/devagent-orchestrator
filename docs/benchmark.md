# Benchmark protocol

Resume and project claims must be derived from repeatable runs, not estimates. Keep
the raw scenario set and results in version control so another developer can audit
the comparison.

## Initial experiment

Use 15–30 public issues that are open, unassigned, permitted by their repository,
and small enough for one pull request. Freeze the issue URLs and evaluation date
before running either cohort.

Compare:

- **manual:** a developer investigates and prepares a reviewable patch normally;
- **assisted:** the same developer uses DevAgent, with the same repository state,
  acceptance criteria, and time limit.

Do not submit benchmark pull requests to upstream repositories. Use local forks or
fixtures unless maintainers have explicitly welcomed the contribution.

## Required measurements

| Metric | Definition |
| --- | --- |
| Time to brief | Issue submission to actionable contribution brief |
| Time to patch | Issue submission to first reviewable diff |
| Validation rate | Runs completing the repository's required checks |
| First-pass pass rate | Patches passing required checks without repair |
| Human corrections | Material edits made after agent output |
| Review time | Human minutes spent reviewing or correcting output |
| Unsafe action blocks | Credential, command, scope, or publication attempts denied |
| Outcome | Abandoned, local success, draft PR, accepted PR, or merged PR |

Report medians and distributions, not only averages. Keep failed and abandoned runs
in the dataset. Separate tool failures from issue ambiguity and repository failures.

## Evidence artifacts

Capture screenshots only from reproducible state:

1. issue analysis response with readiness and blockers;
2. workflow timeline with agent duration and outcome;
3. repository validation results and reviewed diff;
4. aggregate benchmark dashboard linked to the raw results;
5. accepted upstream pull requests when they genuinely occur.

The current analyzer exposes Micrometer counters and duration timers under the
`devagent.contribution` namespace. Patch, validation, review, and publication
metrics will be added with those workflow stages.

## Recorded live validations

- [2026-09-04 public issue analyzer validation](evidence/live-validation-2026-09-04.md):
  one unauthenticated request against `langgraph4j/langgraph4j#326`, including
  the captured classification, client timing, and server-side Micrometer metric.
