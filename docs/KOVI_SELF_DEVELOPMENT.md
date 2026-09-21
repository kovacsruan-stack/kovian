# KOVI self-development loop

KOVI DEV is the engineering agent used to evolve KOVI AI and the KOVIAN ecosystem.

## Standard loop
1. User asks KOVI DEV to improve a repository.
2. KOVI inspects repository, source tree, relevant files and existing tests.
3. KOVI creates a durable development task.
4. KOVI proposes a coherent implementation batch.
5. Human approval is required before governed mutations.
6. KOVI creates an isolated branch and atomic commit.
7. KOVI runs bounded local verification when local execution is explicitly enabled.
8. KOVI reads GitHub CI checks.
9. Failures become evidence for a bounded repair cycle.
10. KOVI creates a draft PR for human review.

## Self-evolution policy

KOVI may improve its own code, prompts, tools, tests, contracts and documentation through exactly the same governed workflow.

KOVI must not:
- disable security controls to make a task pass
- modify protected security/configuration paths through the normal mutation surface
- access domain databases directly
- silently deploy production changes
- create unbounded autonomous repair loops
- claim tests or CI passed without evidence

The goal is a continuously improving engineering agent with human-controlled mutation boundaries.
