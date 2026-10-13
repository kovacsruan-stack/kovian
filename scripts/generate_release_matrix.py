#!/usr/bin/env python3
"""Observe CI state across registered repositories and emit a diagnostic release matrix."""
from __future__ import annotations

import json
import os
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
REGISTRY = ROOT / "registry" / "repositories.yaml"
REQUIRED = {"kovian", "kovi-ai", "kovian-fitness", "kovian-finance"}


def load_repositories() -> dict[str, dict[str, str]]:
    repositories: dict[str, dict[str, str]] = {}
    for line in REGISTRY.read_text(encoding="utf-8").splitlines():
        if "id:" not in line or "github:" not in line or "branch:" not in line:
            continue

        def field(name: str) -> str | None:
            match = re.search(rf"\b{name}:\s*([^,}} ]+)", line)
            return match.group(1) if match else None

        repo_id, github, branch = field("id"), field("github"), field("branch")
        validation_branch = field("validationBranch")
        if repo_id and github and branch:
            repositories[repo_id] = {
                "github": github,
                "branch": branch,
                "validationBranch": validation_branch or branch,
            }
    return repositories


def get_json(url: str, token: str) -> dict:
    request = urllib.request.Request(
        url,
        headers={
            "Authorization": f"Bearer {token}",
            "Accept": "application/vnd.github+json",
            "X-GitHub-Api-Version": "2022-11-28",
            "User-Agent": "KOVIAN-release-gate",
        },
    )
    with urllib.request.urlopen(request, timeout=15) as response:
        return json.load(response)


def main() -> int:
    repositories = load_repositories()
    missing = sorted(REQUIRED - repositories.keys())
    if missing:
        print("Release matrix blocked; registry is missing: " + ", ".join(missing), file=sys.stderr)
        return 1

    token = os.environ.get("GITHUB_TOKEN", "").strip()
    if not token:
        print("GITHUB_TOKEN (with read access to all registered repositories) is required", file=sys.stderr)
        return 1

    matrix: dict[str, dict] = {}
    failures: list[str] = []
    generated_at = datetime.now(timezone.utc).isoformat()

    for repo_id in sorted(REQUIRED):
        config = repositories[repo_id]
        repo, branch = config["github"], config["validationBranch"]
        item = {
            "branch": branch,
            "registryBranch": config["branch"],
            "observed": False,
            "run_id": None,
            "conclusion": None,
            "workflow_head_sha": None,
            "branch_head_sha": None,
            "latest_run_id": None,
            "latest_conclusion": None,
            "successfulCurrentHeadRuns": 0,
            "url": None,
            "status": "blocked",
            "error": None,
        }
        try:
            encoded_branch = urllib.parse.quote(branch, safe="")
            runs_payload = get_json(
                f"https://api.github.com/repos/{repo}/actions/runs?branch={encoded_branch}&per_page=25",
                token,
            )
            ref_payload = get_json(
                f"https://api.github.com/repos/{repo}/git/ref/heads/{encoded_branch}",
                token,
            )
            runs = runs_payload.get("workflow_runs", [])
            head_sha = ref_payload.get("object", {}).get("sha")
            successful_current = [
                run for run in runs
                if run.get("status") == "completed"
                and run.get("conclusion") == "success"
                and run.get("head_sha") == head_sha
            ]
            latest = runs[0] if runs else None
            item.update({
                "observed": bool(runs),
                "run_id": successful_current[0].get("id") if successful_current else None,
                "conclusion": successful_current[0].get("conclusion") if successful_current else None,
                "workflow_head_sha": successful_current[0].get("head_sha") if successful_current else None,
                "branch_head_sha": head_sha,
                "latest_run_id": latest.get("id") if latest else None,
                "latest_conclusion": latest.get("conclusion") if latest else None,
                "successfulCurrentHeadRuns": len(successful_current),
                "url": successful_current[0].get("html_url") if successful_current else (latest.get("html_url") if latest else None),
                "status": "ready" if head_sha and successful_current else "no-successful-current-head-run",
            })
            if not head_sha or not successful_current:
                failures.append(repo_id)
        except urllib.error.HTTPError as exc:
            # A 404 commonly means the workflow token cannot see a private sibling repository.
            item["error"] = f"GitHub API HTTP {exc.code}: {exc.reason}"
            failures.append(repo_id)
        except (urllib.error.URLError, TimeoutError, ValueError, KeyError) as exc:
            item["error"] = f"{type(exc).__name__}: {exc}"
            failures.append(repo_id)
        matrix[repo] = item

    out = ROOT / "artifacts" / "release-matrix.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    payload = {
        "schemaVersion": 4,
        "generatedAt": generated_at,
        "status": "ready" if not failures else "blocked",
        "repositories": matrix,
        "blockedRepositories": failures,
        "remediation": (
            None if not failures else
            "Configure repository secret KOVIAN_RELEASE_TOKEN with read access to every registered repository; "
            "verify that each validationBranch has a successful workflow run for its current HEAD."
        ),
    }
    out.write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")

    if failures:
        details = [
            repo_id + " (" + str(
                matrix[repositories[repo_id]["github"]].get("error")
                or "no successful CI for current HEAD"
            ) + ")"
            for repo_id in failures
        ]
        print(
            "Release matrix blocked for: " + ", ".join(details)
            + ". Diagnostic matrix written to artifacts/release-matrix.json.",
            file=sys.stderr,
        )
        return 1
    print("Release matrix passed: all registered repositories have successful CI for current branch heads.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
