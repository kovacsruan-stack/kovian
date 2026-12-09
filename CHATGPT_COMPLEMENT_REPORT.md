# KOVIAN 2.0 — Complemento de autenticação desktop local

## Isolamento
- Repositório principal: D:\GitHub\kovian.
- Cópia de trabalho: D:\GitHub\kovian-chatgpt.
- Branch isolada: work/chatgpt-complement-2026-11-08.
- Base: 8bc9f4b8abc4bc363f5ab748555a6cf3448dd009.
- O patch contém somente três arquivos alterados nesta frente.
- No momento da verificação, os três arquivos do repositório principal ainda correspondiam exatamente ao baseline usado para gerar o patch.

## Arquivos incluídos
1. src/lib/api.ts
   - Introduz opções discriminadas de autenticação: OIDC Bearer ou sessão Tauri local.
   - Adiciona createDesktopApiOptions.
   - Adiciona cabeçalhos desktop com token efêmero, timestamp e nonce.
   - Restringe o envio do token ao endpoint HTTP 127.0.0.1 exato e à porta da sessão Tauri.
   - Permite HTTP em produção somente no contexto Tauri e para esse loopback; mantém HTTPS obrigatório nos demais contextos.
   - Aplica o mesmo mecanismo ao upload/consulta de logo multipart.
2. apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java
   - Autoriza somente POST /api/onboarding/workspaces para DESKTOP_LOCAL_OWNER quando a autenticação desktop local estiver habilitada.
   - Não torna o endpoint público nem abre o grupo inteiro de onboarding.
3. tests/private-desktop-contract.test.mjs
   - Adiciona contrato para transporte seguro desktop e autorização do provisionamento.

## Validação
- npm run build: PASS.
- npm test: 297/297 aprovados.
- node --test tests/private-desktop-contract.test.mjs: 14/14 aprovados.
- mvnw.cmd -B -ntp -Dtest=SecurityConfigCorsTest test: 3/3 aprovados.
- mvnw.cmd -B -ntp verify: BUILD SUCCESS; 269 testes, 0 falhas, 0 erros, 3 ignorados.

## Limitações conhecidas
- Esta frente implementa o transporte de autenticação desktop no cliente API e a autorização backend para o primeiro provisionamento.
- Não altera AuthGate.tsx e não implementa o assistente visual de primeira inicialização. O Antigravity deve ligar bootstrapDesktopSession() e createDesktopApiOptions(session) no fluxo desktop.
- Não faz bootstrap de um proprietário ou workspace já existentes.
- Não liga o Auto Updater local nem publica releases.
- Os testes do Update Center com PostgreSQL foram ignorados pelo Maven; a homologação de integração continua pendente.
- O build Vite reporta um chunk principal acima de 500 kB; não bloqueou o build.

## Integração recomendada
1. No checkout principal, executar git status e confirmar se o Antigravity alterou os três arquivos do patch depois desta comparação.
2. Copiar CHATGPT_COMPLEMENT.patch para o checkout principal.
3. Executar git apply --check CHATGPT_COMPLEMENT.patch.
4. Se o check passar, revisar git apply --stat e aplicar com git apply CHATGPT_COMPLEMENT.patch.
5. Se houver conflito, não forçar aplicação; fazer merge manual com revisão dos dois fluxos.
6. Rodar novamente as suítes frontend e backend no checkout integrado.

Nenhum commit, push, merge, instalação ou alteração de banco foi executado.
