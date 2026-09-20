#!/usr/bin/env python3
"""Build a cross-repository GitHub health snapshot for the KOVIAN control plane."""
from __future__ import annotations
import json, os, re, sys, urllib.request
from datetime import datetime, timezone
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
REGISTRY=ROOT/"registry"/"repositories.yaml"
OUT=ROOT/"artifacts"/"repository-health.json"

def repositories() -> list[dict[str,str]]:
    text=REGISTRY.read_text(encoding="utf-8")
    rows=[]
    for line in text.splitlines():
        m=re.search(r"id:\s*([^,} ]+).*?github:\s*([^,} ]+).*?kind:\s*([^,} ]+).*?branch:\s*([^,} ]+)",line)
        if m:
            rows.append({"id":m.group(1),"github":m.group(2),"kind":m.group(3),"branch":m.group(4)})
    if not rows:
        raise RuntimeError("No repositories found in registry.")
    return rows

def get_json(url:str,token:str|None)->dict:
    req=urllib.request.Request(url,headers={"Accept":"application/vnd.github+json","X-GitHub-Api-Version":"2022-11-28"})
    if token:req.add_header("Authorization",f"Bearer {token}")
    with urllib.request.urlopen(req,timeout=20) as response:
        return json.load(response)

def main()->int:
    token=os.getenv("GITHUB_TOKEN")
    snapshot={"generatedAt":datetime.now(timezone.utc).isoformat(),"repositories":[]}
    failures=0
    for row in repositories():
        item={**row}
        try:
            repo=get_json(f"https://api.github.com/repos/{row['github']}",token)
            commit=get_json(f"https://api.github.com/repos/{row['github']}/commits/{row['branch']}",token)
            item.update({
                "defaultBranch":repo.get("default_branch"),
                "private":repo.get("private"),
                "archived":repo.get("archived"),
                "openIssues":repo.get("open_issues_count"),
                "latestCommit":commit.get("sha"),
                "latestCommitDate":commit.get("commit",{}).get("author",{}).get("date"),
                "latestCommitMessage":commit.get("commit",{}).get("message","").splitlines()[0][:200],
                "status":"ok",
            })
        except Exception as exc:
            failures+=1
            item.update({"status":"error","error":str(exc)[:500]})
        snapshot["repositories"].append(item)
    OUT.parent.mkdir(parents=True,exist_ok=True)
    OUT.write_text(json.dumps(snapshot,indent=2,ensure_ascii=False)+"\n",encoding="utf-8")
    print(json.dumps({"repositories":len(snapshot["repositories"]),"failures":failures,"output":str(OUT)}))
    return 0 if failures==0 else 1

if __name__=="__main__":
    sys.exit(main())
