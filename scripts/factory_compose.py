#!/usr/bin/env python3
import argparse
import json
import re
import sys
from pathlib import Path

try:
    import yaml
except ImportError:
    print("PyYAML is required for factory composition", file=sys.stderr)
    sys.exit(2)

ROOT = Path(__file__).resolve().parents[1]
factory = yaml.safe_load((ROOT / "registry/factory.yaml").read_text(encoding="utf-8"))
templates = {item["id"]: item for item in factory["factory"]["templates"]}
components = {item["id"]: item for item in factory["factory"]["components"]}

def valid_version(value):
    return bool(re.fullmatch(r"\d+\.\d+\.\d+", str(value)))

parser = argparse.ArgumentParser(description="Compose a governed KOVIAN Factory template manifest.")
parser.add_argument("template")
parser.add_argument("--output", default="-")
args = parser.parse_args()

template = templates.get(args.template)
if not template:
    print(f"Unknown template: {args.template}", file=sys.stderr)
    sys.exit(1)
if template["status"] != "active":
    print(f"Template is not active: {args.template}", file=sys.stderr)
    sys.exit(1)
if not valid_version(template["version"]):
    print(f"Invalid template version: {template['version']}", file=sys.stderr)
    sys.exit(1)

resolved = []
for component_id in template.get("components", []):
    component = components.get(component_id)
    if not component or component["status"] != "active":
        print(f"Template references unavailable component: {component_id}", file=sys.stderr)
        sys.exit(1)
    if not valid_version(component["version"]):
        print(f"Invalid component version: {component['version']}", file=sys.stderr)
        sys.exit(1)
    resolved.append({
        "id": component_id,
        "version": component["version"],
        "ownership": component["ownership"],
    })

manifest = {
    "schemaVersion": 1,
    "template": {"id": template["id"], "version": template["version"], "domain": template["domain"]},
    "components": resolved,
    "governance": {
        "proposalApprovalRequired": True,
        "contractApprovalRequired": True,
        "deliveryEvidenceRequired": ["build", "tests", "security"],
        "humanApprovalRequiredForLearningPromotion": True,
    },
}
payload = json.dumps(manifest, indent=2) + "\n"
if args.output == "-":
    print(payload, end="")
else:
    Path(args.output).write_text(payload, encoding="utf-8")
