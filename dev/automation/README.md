# KOVIAN Automation

Shared workflow contract:

TRIGGER -> CONDITION -> ACTION

A workflow is scoped to an owner/organization and every execution has a correlation id.

Initial trigger families:
- financial event
- fitness event
- schedule
- notification
- webhook

Initial action families:
- create notification
- publish event
- call an authorized application tool
- enqueue background work

Automation must be idempotent, auditable and permission-aware. Financial mutations always require the target domain service to enforce its own authorization and invariants.
