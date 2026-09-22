# KOVIAN Operational Completion Model

This document defines the completion model used for ecosystem status reporting.

## Principle

Implementation scope and operational readiness are different measurements. A project must not be reported as 95% or 99% complete solely because source code, contracts or documentation exist.

## Operational dimensions

| Dimension | Weight |
|---|---:|
| Core/domain behavior | 15 |
| Security and authorization | 10 |
| Integrations and federation | 10 |
| Real execution/runtime | 15 |
| Automated verification | 15 |
| Failure handling and recovery | 10 |
| CI/CD and release evidence | 10 |
| Observability and operations | 5 |
| Data/privacy/backup/DR | 5 |
| Documentation and governance | 5 |
| **Total** | **100** |

## Evidence rules

A dimension receives credit only when the implementation is present and the available evidence supports it.

- Source-only implementation is not runtime evidence.
- A test file is not a passing test.
- A configured CI workflow is not a successful CI run.
- A connector definition is not a verified connector.
- A deployment adapter is not a deployed environment.
- A roadmap checkbox does not establish production readiness.

## KOVI AI special gate

KOVI AI is considered operationally complete only when it can execute the governed development loop across registered repositories:

1. inspect repository;
2. create durable task;
3. plan coherent implementation;
4. obtain required approval;
5. create isolated branch/workspace;
6. implement changes;
7. execute bounded verification;
8. diagnose failures;
9. perform bounded repair cycles;
10. collect evidence;
11. inspect CI;
12. prepare a draft PR/release;
13. stop and request human approval when required.

The loop must be demonstrated against at least one Fitness and one Finance change before the ecosystem reports this capability as complete.

## Reporting rule

Every project status report should expose both implementation scope percent and operational completion percent.

Never substitute one for the other.
