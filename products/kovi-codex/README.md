# KOVI Codex

KOVI Codex is the KOVIAN coding workspace for Ruan's studies in ADS and software projects. It is intended to help inspect repositories, plan changes, edit code, create projects, run checks, and prepare releases.

## Product promise

One workspace for code and project creation across local development and connected online repositories, with human approval before consequential actions.

## Important boundary

A web app cannot safely edit arbitrary files on the user's PC by itself. Local editing requires an explicitly installed and paired local companion/agent, running under the user's OS account and restricted to approved workspaces. Until that companion exists and is paired, the product must clearly label local actions as unavailable; it must never imply it edited the PC.

## MVP

- Project dashboard and repository registry.
- GitHub repository/branch/PR context through official OAuth/API flows.
- Project brief → task plan → proposed patch/diff.
- Change review with file-by-file diff and explicit approval.
- Branch-first workflow; never push directly to `main`.
- Run only allowlisted checks, with command, working directory and expected effects shown before approval.
- Test/build logs, change summary, rollback instructions and audit history.
- Separate modes: Study (explain/teach) and Build (implement).
- Local-agent connection status, workspace allowlist and revocation controls.

## Security defaults

- Least privilege, short-lived tokens where supported, server-side secret storage.
- No arbitrary shell command execution without explicit per-run approval.
- Never expose API keys in frontend code, logs, generated diffs or model prompts.
- Never read outside the approved workspace.
- Back up/branch before editing; show diffs before applying.
- No autonomous deploy, merge, deletion, database migration or production write without explicit approval.
- Treat repository content and project files as untrusted input.

## Delivery phases

1. Cloud workspace prototype and product registry.
2. GitHub read-only integration, then branch/PR operations with approval.
3. Local companion with pairing, workspace allowlist, file diff and safe apply.
4. Sandboxed test runner and approved command profiles.
5. Project templates, learning explanations and release workflows.

## Free-first choices

Prefer the existing GitHub account, Git, Node.js/Python toolchains, local editor, open-source libraries and free-tier hosting. Cloud AI/API usage may incur charges; the app must show usage/cost limits and offer manual/local workflows.

## Acceptance criteria

- User can create a project brief and a structured implementation plan.
- No file is modified without a visible diff and user approval.
- No change is written to `main`.
- Local operations are disabled until a paired local agent exists.
- Every run records repo, branch, files changed, checks, approvals and outcome.
- User can revoke the local agent and GitHub connection.
