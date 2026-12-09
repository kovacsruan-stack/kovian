# ADR-006: Reusable Blueprints and Components

## Status
Accepted

## Decision
KOVI construction should prefer governed reusable blueprints, components, integrations and workflows over rebuilding common foundations from zero.

Blueprints are versioned assets with declared capabilities and default environment topology.

## Consequence
Commercial delivery can scale through repeatable construction patterns while preserving project-specific requirements and isolation. Blueprint reuse must never leak client data or secrets between projects.
