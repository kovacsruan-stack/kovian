#!/usr/bin/env python3
import json
import re
import sys
from datetime import datetime, timezone

REQUIRED = {"event_id", "event_type", "subject_id", "tenant_id", "occurred_at", "source", "schema_version"}

def fail(message):
    print(f"ANALYTICS EVENT INVALID: {message}", file=sys.stderr)
    sys.exit(1)

payload = json.load(sys.stdin)
missing = sorted(REQUIRED - payload.keys())
if missing:
    fail("missing fields: " + ", ".join(missing))
if payload["schema_version"] != "kovian.event.v1":
    fail("unsupported schema_version")
for key in ("event_id", "subject_id", "tenant_id", "source"):
    if not isinstance(payload[key], str) or not payload[key] or len(payload[key]) > 200:
        fail(f"invalid {key}")
if not re.fullmatch(r"[a-z0-9][a-z0-9._:-]{1,127}", payload["event_type"]):
    fail("invalid event_type")
try:
    occurred = datetime.fromisoformat(payload["occurred_at"].replace("Z", "+00:00"))
except ValueError:
    fail("occurred_at must be ISO-8601")
if occurred > datetime.now(timezone.utc):
    fail("occurred_at cannot be in the future")
print("Analytics event contract valid.")
