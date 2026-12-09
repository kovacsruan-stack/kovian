#!/usr/bin/env bash
set -euo pipefail
docker compose -f docker-compose.local.yml up -d --build
printf '\nKOVIAN local stack is starting. Run: npm run local:validate\n'
