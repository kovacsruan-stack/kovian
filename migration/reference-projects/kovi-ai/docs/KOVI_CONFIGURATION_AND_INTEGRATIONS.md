# KOVI Configuration and Integration Center

## Product requirement

KOVI must expose an administrator-friendly Integration Center similar in concept to a plugin catalog: browse, connect, configure, scope, test, enable, disable and revoke integrations without modifying KOVI core code.

## Architecture

Integration Registry -> Provider Adapter -> Capability Contract -> Project Grant -> Tool Runtime -> Audit/Evidence.

The registry stores metadata and capability declarations. Provider adapters contain provider-specific API behavior. The model sees normalized capabilities, not raw credentials.

## Configuration scopes

- Platform
- Organization/workspace
- Project
- Environment

A capability is available only when every applicable scope grants it.

## Credential boundary

Credentials are referenced through a secret manager or encrypted secret store. Secret values must not enter model context, prompts, ordinary logs, Git repositories or evidence artifacts.

## Lifecycle

DISCOVER -> CONNECT -> CONFIGURE -> TEST -> APPROVE -> ENABLE -> USE -> ROTATE -> DISABLE -> REVOKE.

## Risk

Every integration operation declares read/write behavior, network target, data class, project scope and risk. High-impact operations require confirmation or approval according to policy.

## Desired admin UI

Integrations
- All
- Connected
- Available
- Needs attention

Each card:
- provider
- capabilities
- connection status
- scopes
- projects
- environments
- health
- last use
- permissions
- disable/revoke

## Extensibility

Adding a provider should normally require a new manifest/adapter and registration, not changes to the core orchestrator.

## Initial connector families

Git/source control, hosting/deployment, databases, cloud, storage, identity, payments, email, messaging, observability, analytics, project management, documentation, research/browser, automation, voice, image/creative, mobile distribution, DNS and secrets.

## Strategic requirement

The Integration Center is a platform capability for both KOVI's self-development and external client projects. It must support different providers per project and prevent one project's grants from leaking into another.
