# KOVIAN OS Reference Registry

Canonical registry for projects relevant to the KOVIAN OS layer.

## High-priority references

| Project | Area | Status | Intended adoption |
|---|---|---|---|
| SomaOS | Agent-native OS / desktop | STUDIED | Human + agent unified interface, Agent API, app model |
| AnythingLLM Open Computer | Agent computer | STUDIED | Isolated computer/runtime concept |
| ClawDesk | Persistent agent workspace | STUDIED | Node/workspace/device model |
| AgentOS (Akk525) | Agent software OS | STUDIED | lifecycle, execution and observability |
| Mobius | Agent platform / distributed workspace | STUDIED | project/team/device/compute coordination |
| AgentOS (Jongtae) | Agent runtime OS | STUDIED | boot/runtime/capability/evidence model |
| AgentOS (SapienXai) | Agent control plane | STUDIED | workers, memory, tools, approvals and scheduling |
| SerenityOS | Traditional OS | REFERENCE | kernel, process, filesystem and desktop research |
| Cosmos | OS/kernel development | REFERENCE | kernel and hardware abstraction research |

## Existing KOVIAN references that also influence OS

- Open SWE
- sandboxd
- Kube Foundry
- theFactory
- Codex
- Cline
- OpenHands
- SWE-agent
- mini-SWE-agent
- Aider
- AOSSIE CodingAgent
- FactoryOS
- Singulary
- Machinist

## Adoption rule

The KOVIAN implementation must prefer:
1. native implementation;
2. compatible permissive-license components after review;
3. architectural adaptation;
4. source reuse only after explicit license/security review.

External repositories never override KOVIAN security, domain ownership or governance.

## Priority queue

P0:
- real sandbox provider;
- agent computer;
- worktree provisioning;
- node identity;
- node capability discovery.

P1:
- browser/terminal/file runtime;
- CI repair loop;
- desktop workspace;
- universal command bar;
- activity/evidence center.

P2:
- multi-node scheduler;
- mobile node;
- app marketplace;
- Business/Analytics domains.

## 2026-09-21 implementation status

The research set is now registered as a durable OS reference registry. The following ideas have already been translated into KOVIAN-native foundations:
- agent-native OS/application model;
- governed agent computer abstraction;
- persistent workspace/node concept;
- node registration and heartbeat;
- capability discovery;
- workload scheduling foundation;
- human + agent application manifests;
- evidence/governance integration.

Reference projects remain architectural inputs. KOVIAN implementation is original and follows the ecosystem's security, domain ownership and approval model.


## Code adoption boundary

The current OS implementation adapts architecture patterns from SomaOS, Open Computer, ClawDesk and AgentOS-family projects into KOVIAN-native contracts. No external repository is treated as a drop-in authority. Source reuse remains subject to license and security review.
