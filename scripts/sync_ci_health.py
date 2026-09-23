#!/usr/bin/env python3
"""Build a bounded cross-repository GitHub Actions health snapshot."""
from __future__ import annotations
import json, os, re, sys, urllib.error, urllib.parse, urllib.request
from datetime import datetime, timezone
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]; REGISTRY=ROOT/"registry"/"repositories.yaml"; OUT=ROOT/"artifacts"/"ci-health.json"
def repositories():
    text=REGISTRY.read_text(encoding="utf-8"); rows=[]
    for line in text.splitlines():
        m=re.search(r"id:\s*([^,} ]+).*?github:\s*([^,} ]+).*?branch:\s*([^,} ]+)(?:.*?validationBranch:\s*([^,} ]+))?",line)
        if m: rows.append({"id":m.group(1),"github":m.group(2),"branch":m.group(3),"validationBranch":m.group(4) or m.group(3)})
    if not rows: raise RuntimeError("No repositories found in registry.")
    return rows
def get_json(url,token):
    req=urllib.request.Request(url,headers={"Accept":"application/vnd.github+json","X-GitHub-Api-Version":"2022-11-28","User-Agent":"KOVIAN-control-plane-ci-health"})
    if token:req.add_header("Authorization",f"Bearer {token}")
    with urllib.request.urlopen(req,timeout=20) as response:return json.load(response)
def normalize_run(run):
    return {k:v for k,v in {"id":run.get("id"),"name":run.get("name"),"status":run.get("status"),"conclusion":run.get("conclusion"),"headSha":run.get("head_sha"),"createdAt":run.get("created_at"),"updatedAt":run.get("updated_at"),"htmlUrl":run.get("html_url")}.items()}
def main():
    token=os.getenv("GITHUB_TOKEN"); snapshot={"schemaVersion":2,"generatedAt":datetime.now(timezone.utc).isoformat(),"repositories":[]}; failures=0
    for row in repositories():
        item={**row}
        try:
            branch=urllib.parse.quote(row["validationBranch"],safe="")
            payload=get_json(f"https://api.github.com/repos/{row['github']}/actions/runs?branch={branch}&per_page=5",token)
            item["runs"]=[normalize_run(r) for r in payload.get("workflow_runs",[])]; item["latest"]=item["runs"][0] if item["runs"] else None
            if item["latest"] is None:
                item["status"]="no-runs"
            elif item["latest"].get("status") != "completed":
                item["status"]="in-progress"
            elif item["latest"].get("conclusion") == "success":
                item["status"]="ok"
            else:
                item["status"]="failing"
        except (urllib.error.URLError,TimeoutError,ValueError,KeyError) as exc:
            failures+=1; item.update({"status":"error","error":str(exc)[:500],"runs":[],"latest":None})
        snapshot["repositories"].append(item)
    statuses=[item.get("status") for item in snapshot["repositories"]]
    snapshot["summary"]={"ok":statuses.count("ok"),"inProgress":statuses.count("in-progress"),"failing":statuses.count("failing"),"noRuns":statuses.count("no-runs"),"errors":statuses.count("error"),"healthy":all(v=="ok" for v in statuses)}
    OUT.parent.mkdir(parents=True,exist_ok=True); OUT.write_text(json.dumps(snapshot,indent=2,ensure_ascii=False)+"\n",encoding="utf-8")
    print(json.dumps({"repositories":len(snapshot["repositories"]),"failures":failures,"output":str(OUT)}))
    return 0
if __name__=="__main__": sys.exit(main())
