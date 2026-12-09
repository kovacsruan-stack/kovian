# KOVI AI implementation status

This document separates implemented foundations from workstation validation.

## Runtime foundations
- Agent registry and agent routing foundation
- Durable job runtime
- Durable versioned event persistence
- Durable approval engine with explicit approval and one-time consumption
- Governed integration registry with operation allowlists
- n8n execution adapter
- Integration idempotency through KOVI Idempotency-Key
- Integration audit logging
- Local n8n Compose runtime
- Domain-owned Fitness and Finance federation boundaries

## External integration catalog
- Email
- WhatsApp
- Telegram
- Google Calendar
- Signed webhooks

These integrations execute through n8n and remain disabled unless the n8n runtime is configured.

## Validation
GitHub workflow lookup did not return a run for the latest changes. Local workstation typecheck, tests, build and Compose smoke tests remain the validation gate.


## 2026-09-24 — governed local execution hardening
- Restricted local `code.run_checks` to an explicit command family and safe subcommand set instead of accepting arbitrary executable names.
- Added validation coverage for package installation and unknown `npx` executables while retaining approved `npm run <script>` execution.
- Hardened repository/file containment checks with path-relative validation to prevent prefix-collision escapes.
- These controls preserve the approval and permission gates while reducing the command-injection and path-traversal surface of workstation execution.

**Current implementation scope estimate: 99%**

Remaining work is primarily provider-backed E2E, workstation validation, deployment/runtime evidence and production operations.
