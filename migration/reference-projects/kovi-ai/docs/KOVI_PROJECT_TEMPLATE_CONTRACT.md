# KOVI Project Template Contract

Every new commercial project created by KOVI should be instantiated from a blueprint that declares:

- project type and stack
- source repository
- environment model
- domain ownership
- validation profile
- health endpoints
- security requirements
- required approvals
- runtime providers
- deployment targets
- rollback strategy
- evidence requirements

## Bootstrap sequence

1. Create isolated project/workspace.
2. Register project blueprint.
3. Generate product specification and architecture.
4. Generate validation profile.
5. Provision repository/worktree.
6. Assign agents.
7. Execute bounded build.
8. Validate.
9. Repair failures within policy.
10. Generate review packet.
11. Evaluate release gates.
12. Request human approval when required.
13. Deliver deployment and evidence package.

## Completion

A project is implementation-complete only when its requested scope is implemented. It is release-ready only when applicable validation and release gates pass. These states must never be conflated.
