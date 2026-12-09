# KOVI Error Auto-Repair Protocol

## Signal
A failed local validation generates `artifacts/local-validation/ERROR_REPORT.md`.

## Git handoff
When `KOVI_AUTO_PUSH_ERRORS=true`, the launcher commits and pushes only the generated validation report files. This uses the operator's existing Git authentication and never stores credentials in the repository.

## KOVI consumption
KOVI DEV should treat the report as an untrusted diagnostic input:
1. verify repository and commit;
2. inspect the actual failing files and current branch;
3. reproduce the failure in the governed sandbox;
4. identify root cause;
5. create a bounded repair task;
6. apply the repair through governed development tools;
7. re-run validation;
8. capture evidence;
9. stop for human review if repair limits or critical security controls are reached.

## No automatic production mutation
A validation error must never grant production deployment authority. Repair and release remain separate approval-controlled phases.
