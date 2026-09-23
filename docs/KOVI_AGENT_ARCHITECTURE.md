# KOVI Agent Architecture

## Layers

```
apps
  |
core
  |
agents
  |
llms
  |
shared

KOVI extensions:
  architecture-engine
  project-factory
  qa-engine
  security-engine
  deployment-engine
  portfolio-engine
  cost-guard
  project-memory
```

## Agent roles

### Architect
Transforms requirements into a validated technical plan.

### Builder
Implements the approved plan using repository tools.

### Reviewer
Inspects diffs, contracts, tests and regressions.

### QA
Executes automated and browser validation.

### Security
Checks dependency, secret, authorization and common OWASP risks.

### DevOps
Coordinates build, deployment, smoke tests and rollback metadata.

### Portfolio
Generates durable project documentation and portfolio metadata.

## Orchestration rule

Agents do not operate as independent chatbots. The orchestrator owns task state, budgets, evidence and transitions.

Every state transition must have an explicit result:

- success
- blocked
- failed
- skipped-with-reason

## Retry policy

Retries are bounded and classified by error type. Repeating the same failed action without new evidence is prohibited.
