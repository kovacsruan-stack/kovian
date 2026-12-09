# KOVI Reference Matrix

| Capability | Primary references | KOVI adaptation |
|---|---|---|
| Repository mapping | Aider, CodingAgent | Repository Intelligence |
| Agent loop | CodingAgent, SWE-agent | KOVI Orchestrator |
| Git workflow | Aider, Codex | GitHub Gateway |
| Human approval | Cline, Codex | Confirmation gates |
| MCP | Cline, CodingAgent | KOVI tool ecosystem |
| Sandbox | SWE-ReX, OpenHands | Isolated execution service |
| Issue solving | SWE-agent | Development Tasks |
| Code editing | Codex, Aider, Cline | KOVI DEV tools |
| Testing | SWE-agent, OpenHands | Verification Pipeline |
| Memory | CodingAgent, cl-agent | Project Technical Memory |
| Learning | cl-agent | Evaluation + Skill Distillation |
| Multi-agent roles | OpenHands + agent patterns | Architect/Developer/Reviewer/Tester/Security/DB/DevOps |
| CI | Cline/OpenHands ecosystem patterns | GitHub Actions controller |
| Security | sandbox + approval patterns | Policy engine + audit |
| Model abstraction | Aider, CodingAgent, Cline | Existing KOVI Provider Router |

## Selection rule

No single project becomes the KOVI architecture.

KOVI takes:
- mature patterns,
- compatible licenses,
- ideas that fit our existing TypeScript/Supabase architecture,
- controls required for multi-tenant KOVIAN products.

KOVI does not:
- copy entire repositories,
- import code without license review,
- expose provider credentials to models,
- allow unrestricted server-side command execution,
- bypass human approval for privileged operations.
