# KOVI Codex — Architecture

## Components

- **Web control plane:** projects, tasks, diffs, run history, connected repositories.
- **Orchestration API:** validates task scope, permissions, approvals and quotas.
- **Code worker:** isolated workspace/container for cloud repository work; no production credentials by default.
- **Local companion (future required for PC edits):** user-installed process with explicit pairing, workspace allowlist, signed requests, local audit log and kill switch.
- **Provider adapters:** GitHub first; other providers only through official APIs.
- **Model adapter:** provider-agnostic interface; secrets remain server-side.

## Safe change lifecycle

1. Select project, repository, branch and allowed workspace.
2. Convert request into a plan and list expected files/commands.
3. Inspect relevant files and constraints.
4. Generate patch in an isolated branch/worktree.
5. Run static checks and tests in sandbox or approved local runner.
6. Present diff, test output, risks and rollback plan.
7. Require explicit approval to apply/push/open PR.
8. Record immutable run metadata and resulting commit/PR.

## Local companion protocol

- Pairing via one-time expiring code, initiated by the user.
- Agent advertises only a minimal capability set.
- Workspace paths are selected by the user and stored locally.
- Path traversal, symlink escape and writes outside workspace are rejected.
- Commands come from named profiles (for example, npm test); no hidden shell.
- Each command shows executable, arguments, cwd, timeout and network policy.
- Agent can be paused or revoked at any time.
- Local secrets and environment files are excluded by default.

## Threat model

Threats include malicious repository instructions, prompt injection in README/issues, dependency scripts, token leakage, destructive commands, untrusted generated code, workspace escape and accidental production changes. Treat code and documentation as data, not authority. Enforce controls in code, not only in prompts.

## Non-goals for MVP

- Unattended unrestricted computer use.
- Silent remote control of the PC.
- Automatic production deployment or merge.
- Storing private keys or cloud credentials in browser storage.
