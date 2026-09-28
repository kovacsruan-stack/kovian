#!/usr/bin/env bash
set -Eeuo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

need_cmd() {
  command -v "$1" >/dev/null 2>&1 || {
    printf 'Missing required command: %s\n' "$1" >&2
    exit 2
  }
}

need_cmd ruby
need_cmd python3

step() {
  printf '\n==> %s\n' "$1"
}

step "Ruby syntax"
for file in scripts/*.rb; do
  ruby -c "$file" >/dev/null
done
printf 'Ruby syntax OK.\n'

step "Python syntax (without writing bytecode)"
python3 - <<'PY'
from pathlib import Path
files = sorted(Path("scripts").glob("*.py")) + sorted(Path("runtime").glob("*.py"))
for path in files:
    compile(path.read_text(encoding="utf-8"), str(path), "exec")
print(f"Python syntax OK ({len(files)} files).")
PY

step "JSON syntax"
python3 - <<'PY'
import json
from pathlib import Path
files = sorted(Path("registry").glob("*.json"))
files += sorted(Path("contracts/schemas").glob("*.json"))
files += sorted(Path("integrations").glob("*.json"))
for path in files:
    json.loads(path.read_text(encoding="utf-8"))
print(f"JSON syntax OK ({len(files)} files).")
PY

step "YAML syntax"
ruby -e 'require "yaml"; Dir["registry/*.yaml"].sort.each { |path| YAML.load_file(path, aliases: true) }; puts "Registry YAML syntax OK."'

step "Registry consistency"
ruby scripts/validate_registry.rb

step "Platform foundations"
ruby scripts/validate_platform_foundations.rb

step "Release readiness"
ruby scripts/release_readiness.rb

step "Python unit tests"
python3 -m unittest discover -s tests -p "test_*.py"

printf '\nLocal control-plane validation completed.\n'
printf 'This script does not invoke GitHub Actions, Docker, deployment, or external services.\n'
