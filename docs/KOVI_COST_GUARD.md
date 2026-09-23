# KOVI Cost Guard

KOVI must prevent uncontrolled consumption of external model, build, browser and deployment resources.

## Guard dimensions

- max agent turns per task
- max tool calls per task
- max retries per action
- max browser QA runs
- max deployment attempts
- max concurrent jobs
- optional model/token budget

## Circuit breaker

If the same action fails repeatedly with materially identical evidence, stop execution and produce a blocker report.

## Required telemetry

Each run should record:

- task id
- project id
- agent
- tool
- attempt
- duration
- outcome
- retry count
- estimated resource usage where available

No secret values should be persisted in telemetry.
