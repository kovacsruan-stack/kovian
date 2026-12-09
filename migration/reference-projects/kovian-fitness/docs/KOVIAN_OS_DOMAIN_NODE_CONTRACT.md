# KOVIAN OS Domain Application Contract

Fitness is a first-class KOVIAN OS application.

## Exposed capability classes
- student context (bounded/read-only);
- training and assessment context;
- scheduling/notification capabilities;
- AI decision provenance;
- approved domain actions.

## Execution boundary
KOVIAN OS Nodes may host the Fitness application/runtime, but Nodes do not own Fitness data. All domain writes remain inside Fitness services.

## Agent boundary
Agent capabilities must be:
- declared;
- scoped;
- permission checked;
- auditable;
- provenance-linked where AI influences a decision.

## Safety boundary
Safety engine, LGPD controls, tenant isolation and human approval remain authoritative.

## Commercial builder boundary
KOVI DEV can create or modify Fitness code through governed repository workflows. It cannot bypass Fitness service boundaries.
