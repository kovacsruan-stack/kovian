#!/usr/bin/env python3
import json
import os
import re
import sys
import urllib.parse
import urllib.request
from datetime import datetime, timezone
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
registry_text = (ROOT / "registry" / "repositories.yaml").read_text(encoding="utf-8")
repositories = {}
for line in registry_text.splitlines():
    if "id:" not in line or "github:" not in line or "branch:" not in line:
        continue
    def field(name):
        match = re.search(rf"\b{name}:\s*([^,}} ]+)", line)
        return match.group(1) if match else None
    repo_id = field("id"); github = field("github"); branch = field("branch"); validation_branch = field("validationBranch")
    if repo_id and github and branch:
        repositories[repo_id] = {"github":github,"branch":branch,"validationBranch":validation_branch or branch}
required={"kovian","kovi-ai","kovian-fitness","kovian-finance"}
missing=sorted(required-repositories.keys())
if missing:
    print("Release matrix blocked; registry is missing: "+", ".join(missing),file=sys.stderr); sys.exit(1)
token=os.environ.get("GITHUB_TOKEN","")
if not token:
    print("GITHUB_TOKEN is required",file=sys.stderr); sys.exit(1)
def get_json(url):
    request=urllib.request.Request(url,headers={"Authorization":f"Bearer {token}","Accept":"application/vnd.github+json","X-GitHub-Api-Version":"2022-11-28","User-Agent":"KOVIAN-release-gate"})
    with urllib.request.urlopen(request,timeout=15) as response: return json.load(response)
matrix={}; failures=[]; generated_at=datetime.now(timezone.utc).isoformat()
for repo_id in sorted(required):
    config=repositories[repo_id]; repo=config["github"]; branch=config["validationBranch"]
    runs=get_json(f"https://api.github.com/repos/{repo}/actions/runs?branch={urllib.parse.quote(branch,safe='')}&per_page=25").get("workflow_runs",[])
    head_sha=get_json(f"https://api.github.com/repos/{repo}/git/ref/heads/{urllib.parse.quote(branch,safe='')}").get("object",{}).get("sha")
    successful_current=[r for r in runs if r.get("status")=="completed" and r.get("conclusion")=="success" and r.get("head_sha")==head_sha]
    latest=runs[0] if runs else None
    matrix[repo]={"branch":branch,"registryBranch":config["branch"],"observed":bool(runs),"run_id":successful_current[0].get("id") if successful_current else None,"conclusion":successful_current[0].get("conclusion") if successful_current else None,"workflow_head_sha":successful_current[0].get("head_sha") if successful_current else None,"branch_head_sha":head_sha,"latest_run_id":latest.get("id") if latest else None,"latest_conclusion":latest.get("conclusion") if latest else None,"successfulCurrentHeadRuns":len(successful_current),"url":successful_current[0].get("html_url") if successful_current else (latest.get("html_url") if latest else None)}
    if not head_sha or not successful_current: failures.append(repo)
out=ROOT/"artifacts"/"release-matrix.json"; out.parent.mkdir(parents=True,exist_ok=True)
out.write_text(json.dumps({"schemaVersion":3,"generatedAt":generated_at,"status":"ready" if not failures else "blocked","repositories":matrix,"blockedRepositories":failures},indent=2)+"\n",encoding="utf-8")
if failures:
    print("Release matrix blocked; successful CI must exist for current branch heads: "+", ".join(failures),file=sys.stderr); sys.exit(1)
print("Release matrix passed: all registered repositories have successful CI for current branch heads.")