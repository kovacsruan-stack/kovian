# KOVI QA Engine

## Verification order

1. static/type/compile
2. unit/integration
3. security/dependency
4. runtime health
5. browser E2E
6. regression
7. preview smoke test

## Evidence-first rule

A green build is not equivalent to a working product.

UI changes require validation against the running application. Backend changes require the strongest applicable automated validation.

## Failure handling

QA returns structured evidence:

```json
{
  "status": "passed | failed | blocked",
  "checks": [],
  "failures": [],
  "artifacts": [],
  "timestamp": ""
}
```

The orchestrator uses this evidence to decide whether to repair, retry or stop.
