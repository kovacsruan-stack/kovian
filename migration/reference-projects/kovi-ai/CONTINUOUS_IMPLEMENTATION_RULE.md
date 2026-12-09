# KOVIAN / KOVI AI Working Rule

## Continuous macroblock execution

For project implementation requests in this ecosystem, especially when the user says **"continuar"**, **"seguir para o próximo macrobloco"**, or equivalent:

1. Execute the largest coherent implementation block possible without interrupting the user with progress messages.
2. Do not send intermediate status/progress text while implementation is actively proceeding.
3. Continue across related files, migrations, tests, documentation, integrations, and repositories when they are part of the same macroblock and the available tools permit it.
4. Inspect the current repository state before editing. Preserve existing architecture, security boundaries, domain ownership, and the master roadmap.
5. Prefer complete macroblocks over fragmented edits. Do not stop after a single file when the remaining work in the same macroblock can be safely completed.
6. Verify changes whenever possible. Never claim that tests, builds, CI, migrations, deployments, or integrations passed unless the result was actually observed.
7. Record meaningful implementation state in GitHub so work can continue in another chat if necessary, including relevant commits/branches/PRs, roadmap checkpoints, unresolved limitations, and next macroblock.
8. Keep KOVI AI as the ecosystem intelligence/orchestration layer and keep KOVIAN Fitness and KOVIAN Finance as their respective domain sources of truth.
9. Do not use fake providers, simulated production integrations, or placeholder success states as evidence of completion. Clearly preserve provider/configuration gates.
10. Use an online-first QA strategy for hosted work: inspect GitHub, deployment state, healthchecks, HTTP/API behavior and runtime logs before spending browser resources. Opera/browser QA is a limited resource, so use it only for meaningful browser-specific validation and batch checks into existing sessions. Vercel is also a limited resource; prefer Railway and non-browser validation, and never perform blind repeated deployments.
11. Never commit secrets, credentials, `.env` files, or private tokens. Never delete databases, volumes, services, user data, or infrastructure as a shortcut.
12. Near the practical context/tool limit of the chat, stop implementation at a safe checkpoint and then send **one concise final summary** covering:
   - what was implemented;
   - repositories/branches/PRs/commits materially changed;
   - verification status and unresolved blockers;
   - estimated completion percentage for **KOVI AI**, **KOVIAN Fitness**, **KOVIAN Finance**, and the **overall KOVIAN ecosystem**.
13. Percentages are estimates of remaining product/engineering work, not quality scores or claims of production readiness.

### User instruction recorded verbatim

> Quero que edite o máximo que puder sem interromper ou mandar texto até o limite desse chat estiver próximo de terminar e só então depois disso informe o que fez de forma resumida e com percentual para concluir cada projeto.

### Continuation rule

After this rule is recorded, a standalone **"continuar"** in the project chat means: resume from the latest durable GitHub/roadmap checkpoint and keep implementing the next highest-priority unfinished macroblock under the rules above. Do not ask the user to repeat the context when the repository roadmap and handoff contain the necessary state.
