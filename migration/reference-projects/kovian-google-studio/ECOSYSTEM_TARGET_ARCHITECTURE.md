# KOVIAN Ecosystem Target Architecture

## Principle

The engineering repositories remain an ecosystem, while the customer-facing product is one unified Kovian white-label SaaS. The FitHub checkout is the starting application skeleton; Fitness, Gestão and Finance repositories are migration references/modules rather than separate customer-facing app shells. Cross-domain behavior uses versioned contracts.

## Canonical responsibilities

| Repository | Responsibility |
|---|---|
| kovi-ai | Intelligence, mission orchestration, autonomous development, self-healing and local execution |
| kovian | Unified white-label SaaS application plus registry, governance, architecture and release coordination |
| kovian-core | Shared contracts and reusable platform services |
| kovian-plugin-sdk | Plugin manifests, permissions and validation |
| kovian-hub | Desktop control surface, diagnostics, project launching and release operations |
| kovian-finance | Migration reference; review and adapt enterprise-finance behavior behind the central Finance domain API |
| kovian-fitness | Migration reference; retain only generic CRM, scheduling, contracts and attendance behavior |
| kovian-agent-eval-fixture | Non-production evaluation fixture |

## Runtime flow

`User -> KOVIAN Hub/ChatGPT -> KOVI Mission Gateway -> Mission Queue -> Worker -> Planner -> Agent -> Tests -> Security -> Browser QA -> Evaluate -> Release -> Memory`

KOVI remains the executor. KOVIAN remains the control plane. Domain applications own domain facts.

## Autonomy policy

- Safe: inspect, plan, test and report.
- Normal: modify source and run local validation.
- Elevated: deploy, infrastructure and external integrations.
- Critical: destructive operations, production credentials or irreversible changes.

Critical risk never receives high autonomy automatically.

## Required mission controls

Every autonomous mission should carry:
- risk
- autonomy
- max cycles
- max repairs
- max duration
- max cost
- affected paths
- idempotency key
- evidence references

## Delivery gate

1. Inspect affected domain
2. Plan smallest safe change
3. Implement
4. Run targeted tests
5. Run full applicable tests
6. Security validation
7. Browser QA when UI is affected
8. Evaluate diff and runtime evidence
9. Release only when explicitly permitted
10. Persist lessons and checkpoint

## Repository hygiene

Generated artifacts, benchmark fixtures and progressive experiments do not belong in the GitHub root. They should live in a dedicated lab/evaluation area or be archived after the experiment.

## Non-goals

- No global Git reset/revert.
- No automatic production commits.
- No silent deletion of project source.
- No replacement of KOVI AI with a second autonomous brain.


## Multiplatform layer



| Component | Responsibility |

|---|---|

| kovian-mobile | Android ARM64 client/node for the KOVIAN Mission Protocol; optimized for the Lenovo Xiaoxin Pad 2022 TB128FU |

| KOVIAN Bridge | Versioned KMP/1 gateway between ChatGPT, mobile clients and local executors |

| KOVIAN OS | Hardware-independent autonomous runtime layer; native OS image remains a separate deployment target |



### Mobile execution model



The Android device is not a second autonomous brain. It is a governed client/node that can inspect health, submit missions, receive mission results and later host ARM64-safe local capabilities. Heavy project execution remains on the authorized PC/runtime unless a mission explicitly targets the mobile node.



Target ABI for the first device: arm64-v8a. Secondary compatibility: x86_64.



Initial Android phase requires no root, bootloader unlock or ROM replacement.

