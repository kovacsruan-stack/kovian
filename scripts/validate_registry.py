#!/usr/bin/env python3
from pathlib import Path
import yaml

ROOT=Path(__file__).resolve().parents[1]
def load(name): return yaml.safe_load((ROOT/name).read_text(encoding="utf-8"))
memory=load(Path("registry/system-memory.yaml"))
monetization=load(Path("registry/monetization.yaml"))
contracts=load(Path("registry/contracts.yaml"))
integrations=load(Path("registry/integrations.yaml"))

assert memory["schemaVersion"] == 1
assert memory["status"] == "active"
assert memory["persistence"]["repository_owned"] is True
assert memory["evolution"]["policy"] == "governed-evolution"
streams=monetization["streams"]
ids=[x["id"] for x in streams]
assert len(ids) >= 40
assert len(ids) == len(set(ids))
stream_ids=set(ids)
for phase in monetization["phases"]:
    for stream_id in phase["streams"]:
        assert stream_id in stream_ids, f"Unknown monetization stream: {stream_id}"

for name,data in (("contracts",contracts),("integrations",integrations)):
    entries=data[name]
    ids=[x["id"] for x in entries]
    assert len(ids)==len(set(ids)), f"Duplicate {name} ids"
required=["kovi-fitness","kovi-finance","github","vercel","supabase"]
integration_ids={x["id"] for x in integrations["integrations"]}
for value in required: assert value in integration_ids, f"Missing integration: {value}"

anchors=memory["memory_anchors"]
for key,value in anchors.items():
    assert (ROOT/value).exists(), f"Missing memory anchor {key}: {value}"

print(f"KOVIAN registry validation OK: {len(streams)} monetization streams")
