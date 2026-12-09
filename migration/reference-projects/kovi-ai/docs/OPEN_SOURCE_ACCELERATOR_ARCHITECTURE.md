# KOVI AI Open Source Accelerator Architecture

KOVI AI keeps ports local and exposes optional adapters for durable workflows and agent execution.

## Workflow

Current durable baseline: KOVI jobs + Supabase state.
Target accelerator: Temporal TypeScript SDK behind the same workflow port.
No business logic should depend directly on Temporal APIs.
## Agent execution

KOVI DEV owns repository policy, worktrees, evidence and release gates.
OpenHands is a reference/isolated execution candidate, not a replacement for KOVI governance.
The execution boundary must keep repository allowlists, sandbox limits, approval gates and audit records.
## Agent graph

LangGraph is an optional candidate for stateful agent graphs.
Provider routing, tool governance and commercial metering stay in KOVI AI.
Graph execution must emit KOVI job and audit events so the control plane remains authoritative.
