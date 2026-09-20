#!/usr/bin/env python3
import json, os, re, sys, urllib.request
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
registry=(ROOT/"registry"/"repositories.yaml").read_text()
repos=re.findall(r'github:\s*([^,\s}]+)',registry)
required={"kovacsruan-stack/kovi-ai","kovacsruan-stack/kovian-fitness","kovacsruan-stack/kovian-finance","kovacsruan-stack/kovian"}\nmain_only={"kovacsruan-stack/kovian-fitness","kovacsruan-stack/kovian-finance","kovacsruan-stack/kovian"}
token=os.environ.get("GITHUB_TOKEN","")
if not token:
    print("GITHUB_TOKEN is required",file=sys.stderr); sys.exit(1)
def get(url):
    req=urllib.request.Request(url,headers={"Authorization":f"Bearer {token}","Accept":"application/vnd.github+json","X-GitHub-Api-Version":"2022-11-28"})
    with urllib.request.urlopen(req,timeout=15) as r:return json.load(r)
matrix={}
failures=[]
for repo in sorted(required):
    runs=get(f"https://api.github.com/repos/{repo}/actions/runs?branch={"main" if repo in main_only else "main"}&per_page=10").get("workflow_runs",[])
    latest=next((r for r in runs if r.get("status")=="completed"),None)
    matrix[repo]={
        "observed": bool(latest),
        "run_id": latest.get("id") if latest else None,
        "conclusion": latest.get("conclusion") if latest else None,
        "head_sha": latest.get("head_sha") if latest else None,
        "url": latest.get("html_url") if latest else None,
    }
    if not latest or latest.get("conclusion")!="success":
        failures.append(repo)
out=ROOT/"artifacts"/"release-matrix.json"
out.parent.mkdir(parents=True,exist_ok=True)
out.write_text(json.dumps({"schemaVersion":1,"status":"ready" if not failures else "blocked","repositories":matrix,"blockedRepositories":failures},indent=2)+"\n")
if failures:
    print("Release matrix blocked; missing successful CI evidence:",", ".join(failures),file=sys.stderr)
    sys.exit(1)
print("Release matrix passed: all registered repositories have observed successful CI.")
