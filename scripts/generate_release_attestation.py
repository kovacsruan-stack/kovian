#!/usr/bin/env python3
import argparse
import hashlib
import hmac
import json
import os
import sys
from datetime import datetime, timezone
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
parser=argparse.ArgumentParser()
parser.add_argument("--matrix",default="artifacts/release-matrix.json")
parser.add_argument("--output",default="artifacts/release-attestation.json")
parser.add_argument("--sign",action="store_true")
args=parser.parse_args()
matrix_path=ROOT/args.matrix
matrix=json.loads(matrix_path.read_text(encoding="utf-8"))
canonical=json.dumps(matrix,sort_keys=True,separators=(",",":")).encode()
digest=hashlib.sha256(canonical).hexdigest()
attestation={"schemaVersion":1,"type":"kovian.release-attestation.v1","generatedAt":datetime.now(timezone.utc).isoformat(),"matrixSha256":digest,"status":matrix.get("status")}
if args.sign:
 key=os.environ.get("KOVIAN_RELEASE_ATTESTATION_KEY","")
 if len(key)<32:
  print("KOVIAN_RELEASE_ATTESTATION_KEY must contain at least 32 characters",file=sys.stderr);sys.exit(1)
 payload=json.dumps(attestation,sort_keys=True,separators=(",",":")).encode()
 attestation["algorithm"]="HMAC-SHA256"
 attestation["signature"]=hmac.new(key.encode(),payload,hashlib.sha256).hexdigest()
Path(ROOT/args.output).parent.mkdir(parents=True,exist_ok=True)
Path(ROOT/args.output).write_text(json.dumps(attestation,indent=2)+"\n",encoding="utf-8")
print(args.output)
