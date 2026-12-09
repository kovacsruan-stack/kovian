# KOVI Runtime Implementation Status

## Implemented
- Sandbox policy control plane
- Runtime adapter contract
- Runtime registry
- Project runtime service
- Docker sandbox adapter
- network-deny container execution
- CPU/memory/process bounds
- output/time bounds
- governed workspace mounting
- terminal execution through Docker exec
- GitHub worktree provisioning
- CI feedback ingestion
- project evidence persistence
- release/deployment gates

## Remaining
- persistent provider registration/selection
- allowlisted-network runtime provider
- automatic sandbox provisioning from workload scheduler
- automatic evidence capture after every command
- repair loop orchestration
- preview server lifecycle
- browser runtime
- filesystem API beyond mounted workspace
- agent computer
- Kubernetes/VM providers
- production deployment adapters
- final runtime validation.

The Docker provider is intentionally disabled by default until an operator explicitly enables it.
