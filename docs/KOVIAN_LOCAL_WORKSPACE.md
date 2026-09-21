# KOVIAN Local Workspace

## Canonical local layout

The supported local KOVIAN development workspace is:

```text
D:\GitHub\
├── KOVIAN\
├── kovi-ai\
├── kovian-fitness\
└── kovian-finance\
```

All four directories are Git repositories managed locally through GitHub Desktop.

## Active development branch

`feat/local-dev-orchestration`

The local orchestrator MUST:
- inspect the current branch of every repository;
- require `feat/local-dev-orchestration` for the governed local workflow;
- never automatically checkout, reset, rebase, merge, stash, discard or overwrite user changes;
- stop and report a branch mismatch instead of changing it.

## GitHub Desktop coexistence

GitHub Desktop remains the user's Git client. Local KOVIAN automation may read Git state and create diagnostic artifacts, but it must not assume CLI credentials, store GitHub credentials, or fight GitHub Desktop's working-tree state.

Uncommitted changes are preserved. The validator reports dirty worktrees as evidence; it does not clean them.

## Repository roles

| Repository | Local path | Role |
|---|---|---|
| KOVIAN | D:\GitHub\KOVIAN | ecosystem control plane |
| KOVI AI | D:\GitHub\kovi-ai | intelligence, orchestration and KOVI DEV |
| KOVIAN Fitness | D:\GitHub\kovian-fitness | fitness domain source of truth |
| KOVIAN Finance | D:\GitHub\kovian-finance | finance domain source of truth |

## Root discovery

Preferred environment variable:

`KOVIAN_WORKSPACE_ROOT=D:\GitHub`

If it is not set, the Windows launcher may discover the workspace by looking for the four repository directories from the current script location and its parents.

The code must not hard-code `D:\GitHub` as the only valid location.

## Local execution boundary

The local orchestrator is for development and validation only.

It may:
- discover repositories;
- inspect Git state;
- start local Docker Compose services;
- execute bounded local validation;
- create validation reports and evidence;
- create an error report for governed repair intake.

It must not:
- execute production deployments;
- mutate production databases;
- expose secrets;
- automatically merge pull requests;
- automatically change branches;
- disable security controls.

## Validation flow

```text
KOVIAN launcher
      |
      v
workspace discovery
      |
      v
repository + branch guard
      |
      v
local infrastructure
      |
      v
health checks
      |
      v
validation
   /       \
PASS       FAIL
 |          |
evidence   ERROR_REPORT.md
 |          |
ready       governed KOVI repair intake
             |
             v
          revalidate
```

## Local endpoints

- KOVI AI: http://localhost:3003
- KOVIAN Fitness: http://localhost:8081
- KOVIAN Finance: http://localhost:8082

These ports are local development contracts. They do not imply production availability.

## Source of truth

This document is the canonical record of the user's local four-repository workspace. If a later chat conflicts with this document, inspect the actual local Git state before making assumptions.
