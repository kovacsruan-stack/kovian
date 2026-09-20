#!/usr/bin/env python3
import hashlib
import hmac
import json
import os
import sys
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
attestation=json.loads((ROOT/"artifacts/release-attestation.json").read_text(encoding="utf-8"))
key=os.environ.get("KOVIAN_RELEASE_ATTESTATION_KEY","")
signature=attestation.pop("signature",None)
algorithm=attestation.pop("algorithm",None)
if algorithm!="HMAC-SHA256" or not signature or len(key)<32:
 print("Release attestation cannot be verified",file=sys.stderr);sys.exit(1)
payload=json.dumps(attestation,sort_keys=True,separators=(",",":")).encode()
expected=hmac.new(key.encode(),payload,hashlib.sha256).hexdigest()
if not hmac.compare_digest(signature,expected):
 print("Release attestation signature mismatch",file=sys.stderr);sys.exit(1)
print("Release attestation signature valid.")
