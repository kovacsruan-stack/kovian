# KOVI Reference Intelligence

This document defines the open-source projects we study as architectural references. Reference does not mean copying implementation. Every reused code fragment must be reviewed against its license and attribution requirements.

## Coding agents

### OpenAI Codex
Official repository: https://github.com/openai/codex
Study:
- agent runtime and tool architecture
- sandbox and approval boundaries
- repository-aware coding workflow
- terminal/tool execution
- extensibility

### Cline
Repository: https://github.com/cline/cline
Study:
- TypeScript agent architecture
- IDE/CLI/desktop execution
- human-in-the-loop approval
- MCP integration
- tool/plugin lifecycle
- multi-provider model support

### OpenHands
Repository: https://github.com/All-Hands-AI/OpenHands
Study:
- software-development agent architecture
- runtime isolation
- tool execution
- web/API interaction
- long-running development sessions

### SWE-agent
Repository: https://github.com/SWE-agent/SWE-agent
Study:
- Agent-Computer Interface
- issue-to-patch workflow
- repository exploration
- structured tool feedback
- benchmark/evaluation methodology

### mini-SWE-agent
Repository: https://github.com/SWE-agent/mini-swe-agent
Study:
- minimal agent loop
- simple tool surface
- low orchestration complexity
- SWE-bench evaluation

### Aider
Repository: https://github.com/Aider-AI/aider
Study:
- codebase mapping
- Git-aware editing
- diff/commit workflow
- repository context management
- model/provider abstraction

### AOSSIE CodingAgent
Repository: https://github.com/AOSSIE-Org/CodingAgent
Study:
- model-agnostic agent design
- persistent multi-tier memory
- project scratchpad
- goal -> plan -> execute -> observe loop
- Git and MCP integration

### cl-agent
Repository: https://github.com/dattgoswami/cl-agent
Study:
- episode capture
- replay
- skill distillation
- evaluation
- continual-learning patterns
- separation between inspectable symbolic memory and model training

## KOVI design synthesis

The KOVI implementation should combine useful patterns without becoming a clone:

1. Repository Intelligence
   - map repository structure
   - identify stack
   - read architecture/docs
   - retrieve relevant files
   - search symbols and code

2. Agent Loop
   - understand
   - plan
   - execute
   - observe
   - test
   - repair
   - verify
   - summarize

3. Tool Boundary
   - GitHub
   - filesystem
   - sandbox
   - terminal
   - Supabase
   - tests
   - CI
   - observability

4. Approval Boundary
   - read: automatic
   - isolated analysis: automatic
   - branch creation: confirm
   - source writes: confirm
   - PR creation: confirm
   - database destructive operation: confirm
   - merge/deploy: explicit human approval

5. Memory
   - project architecture
   - technical decisions
   - successful fixes
   - recurring failures
   - test knowledge
   - dependency knowledge
   - project-specific conventions

6. Evaluation
   - typecheck
   - lint
   - unit tests
   - integration tests
   - security checks
   - migration verification
   - CI status
   - diff review

## KOVIAN-specific rule

KOVI DEV must remain provider-neutral. The coding agent can use Gemini, OpenRouter, Groq, local models, OpenAI-compatible providers, or future providers through the existing provider router.

The model is replaceable. The KOVI development runtime, permissions, memory, audit, repository controls and verification pipeline are the durable platform.

## License policy

Before reusing source code:
- identify the repository license;
- verify compatibility with KOVIAN's intended distribution;
- preserve required notices/attribution;
- prefer patterns and architectural ideas over copying implementation;
- do not import code when licensing is unclear.

## Priority for implementation

P0:
- sandboxed execution
- task state
- test/build/lint runner
- diff analysis
- GitHub Actions status
- secure command allowlist

P1:
- multi-file atomic changes
- code review agent
- security review agent
- project memory
- reusable skills

P2:
- continual learning/evaluation
- autonomous repair loops
- benchmark harness
- model routing specialized for coding tasks
