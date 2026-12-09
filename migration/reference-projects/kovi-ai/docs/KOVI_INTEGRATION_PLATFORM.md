# KOVI Integration Platform

## Goal

Provide a plugin-like configuration surface where an administrator can connect, enable, disable and govern integrations without changing core KOVI code.

## Integration model

Each integration declares:
- id and version
- provider
- category
- capabilities
- required scopes
- credential type
- secret references
- webhook requirements
- network endpoints
- allowed project scopes
- supported operations
- risk level
- approval requirements
- health status
- audit policy

## Categories

- AI model providers
- AI gateways
- Git and source control
- hosting and deployment
- databases
- cloud infrastructure
- storage
- authentication/identity
- payments
- email
- messaging
- analytics/observability
- issue/project management
- documentation
- design/creative
- search/research
- browser/remote computer
- mobile build/distribution
- automation/workflows
- communication/voice
- domain/DNS
- secrets/configuration

## UX

The future KOVI settings area should expose:

Integrations -> Browse -> Connect -> Configure scopes -> Test connection -> Enable for projects -> Disable/Revoke.

Connection credentials must never be stored in prompts, chat history, ordinary logs or model context. Use secret references.

## Project controls

A connected integration can be:
- platform-wide
- workspace-scoped
- project-scoped
- disabled for a project

Projects receive only explicitly granted capabilities.

## Tool contract

KOVI should see normalized capabilities rather than provider-specific implementation details. Provider adapters translate normalized actions into provider APIs.

## Security

No integration is trusted merely because it is installed. Network access, actions, scopes, write permissions and production impact remain governed independently.

## Extensibility

New integrations should be addable through versioned adapters/manifest metadata without changing KOVI's core orchestration model.
