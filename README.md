# KOVIAN

Technology ecosystem control plane.

**Tagline:** Technology forged for human performance.

KOVIAN is the central repository for the KOVIAN ecosystem. It does not replace product repositories or KOVI AI. It defines how the ecosystem is organized, versioned, integrated, governed and delivered.

##

- Product portfolio and expansion roadmap: `docs/product-strategy/KOVIAN_PRODUCT_PORTFOLIO.md`

## Ecosystem

- KOVI AI — intelligence, orchestration, agent runtime and development automation
- KOVIAN Fitness — fitness domain product and source of truth
- KOVIAN Finance — financial domain product and source of truth
- KOVIAN Business — business operations and CRM
- KOVIAN Analytics — cross-domain analytics and BI
- KOVIAN Marketplace — ecosystem commerce and partner surface
- KOVI Codex — safe AI-assisted software development across local and cloud workspaces
- KOVIAN Social Media — organic social and paid-ad analytics

## Central role

This repository is the ecosystem control plane for product/repository registry, architecture and dependency maps, shared contracts, product capabilities and compatibility, environment topology, cross-product release coordination, Factory references, governance, and completion checkpoints.

KOVI AI remains the generative intelligence and orchestration layer. Domain products remain the sources of truth for their own domain facts.

## Canonical repositories

| Product | Repository | Role |
|---|---|---|
| KOVIAN | kovacsruan-stack/kovian | Ecosystem control plane |
| KOVI AI | kovacsruan-stack/kovi-ai | Intelligence/orchestration |
| KOVIAN Fitness | kovacsruan-stack/kovian-fitness | Fitness domain |
| KOVIAN Finance | kovacsruan-stack/kovian-finance | Finance domain |
| KOVI Codex | products/kovi-codex/ | Development workspace; local companion required for PC edits |
| KOVIAN Social Media | products/kovian-social-media/ | Social and paid-media analytics |

## KOVI Intelligence Architecture

KOVI is governed as an intelligence platform rather than a single model. The platform registry covers core intelligence, multi-agent orchestration, memory/knowledge, research, evaluation, simulation, proactive intelligence, computer use, digital twin, autonomous development, security and operations. Runtime implementations remain versioned and are promoted only after tests, evidence and release gates pass.
## Quality and local QA standard

Every product change follows the same delivery gate: inspect the affected domain, implement the smallest production-safe change, run automated validation, run local browser QA for user-facing flows when applicable, review the diff, and only then promote the change.

### Canonical verification order

1. Static/type/compile validation
2. Unit and integration tests
3. Security and dependency checks
4. Local runtime verification
5. Local browser QA for frontend and end-to-end flows
6. Regression review against the ecosystem contracts
7. Commit with a focused message

Local QA is mandatory for UI changes. The browser should validate the actual running application rather than relying only on source inspection or build success. Backend-only changes still require the strongest applicable automated validation.

See docs/LOCAL_QA_STANDARD.md for the reusable checklist.

## Shared visual system

All four products use the same official KOVIAN logo and synchronized design tokens. The canonical assets are:

- Official logo: `products/design-system/kovian-logo.svg`
- Design tokens: `products/design-system/tokens.css`
- Implementation guide: `docs/design-system/KOVIAN_DESIGN_SYSTEM.md`

The logo must remain byte-for-byte identical across products. Shared semantic colors, spacing, radii, focus states and accessible control sizing should stay aligned, while each product retains its own domain workflows and theme personality. Prefer local/system fonts and existing dependencies; do not add paid design or hosting services as a requirement.

- Ecosystem architecture: `docs/architecture/KOVIAN_ECOSYSTEM.md`
- Free local parity check (run from the KOVIAN workspace): `./scripts/verify-kovian-ecosystem.ps1`
