# KOVIAN Local Execution

## Start point

The user already has all four repositories cloned through GitHub Desktop and checked out to:

`feat/local-dev-orchestration`

No clone or branch setup is required.

## First command

From PowerShell:

```powershell
cd D:\GitHub\KOVIAN
.\scripts\kovian-local.ps1 state
```

Or from Command Prompt:

```bat
cd /d D:\GitHub\KOVIAN
scripts\kovian-local.bat state
```

The state command is read-only. It reports the discovered workspace, branch, commit and dirty state.

## Start local infrastructure

```powershell
.\scripts\kovian-local.ps1 up
```

The launcher only starts repositories that contain `docker-compose.local.yml`. It never changes Git state.

## Full validation

```powershell
.\scripts\kovian-local.ps1 validate
```

Validation is bounded and local. A failure creates:

```text
D:\GitHub\KOVIAN\artifacts\local-validation\latest.json
D:\GitHub\KOVIAN\artifacts\local-validation\ERROR_REPORT.md
```

The error report is intended to be committed and pushed through GitHub Desktop. A GitHub workflow can then turn the report into a governed repair-intake issue.

## Important safety behavior

The launcher does not:
- clone repositories;
- checkout another branch;
- reset or clean a worktree;
- stash or discard changes;
- merge or rebase;
- deploy production;
- mutate production databases;
- store GitHub credentials.

If a repository is on the wrong branch, the launcher stops and reports the mismatch.

## Completion boundary

The launcher is infrastructure for local development and validation. Passing local validation is evidence for the next governed engineering step; it is not production authorization.
