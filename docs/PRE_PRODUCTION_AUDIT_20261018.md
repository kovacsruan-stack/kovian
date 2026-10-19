# KOVIAN SaaS — Auditoria pré-produção

**Data:** 18/10/2026  
**Escopo:** checkout local D:\GitHub\kovian-main  
**Objetivo:** registrar evidências reproduzíveis sem publicar, reiniciar serviços existentes ou descartar alterações locais.

## Estado do repositório

- Branch: main; HEAD: 6d4026426a15.
- Checkout com alterações locais: 37 arquivos rastreados modificados e 93 itens não rastreados no snapshot desta auditoria.
- Nenhuma alteração local foi descartada, commitada ou publicada.
- Existem cópias de segurança locais em .pre-prod-audit-backups/ e .sentinelx-backups/; não remover sem revisar.

## Validações executadas nesta sessão

| Verificação | Resultado |
|---|---|
| npm test | PASS — 175 testes, 0 falhas |
| npm run lint | PASS — tsc --noEmit |
| npm run build | PASS — Vite gerou dist/ |
| git diff --check | PASS — apenas avisos de conversão LF/CRLF do Git |
| apps\api\mvnw.cmd -f apps\api\pom.xml test -DskipITs | PASS — 177 testes, 0 falhas/erros/skips |
| Integração PostgreSQL 16 (scripts/run-postgres-integration.ps1) | PASS — 211 testes, 0 falhas/erros/skips; build Maven concluído em cópia temporária descartável |

## Recursos já presentes no checkout

- Frontend React/TypeScript com onboarding, login de empresa e cliente, painel de administrador de plataforma e seleção de idioma.
- API Spring Boot com migrations Flyway, autenticação administrativa, endpoints de agendamento público, recursos, CRM, financeiro, faturamento SaaS e branding por tenant.
- Separação de preços por região (BRL/EUR/USD/CAD), com detecção regional baseada em metadados de proxy confiável quando configurada.
- Integração Gemini server-side desativada por padrão e checkout Stripe live desativado por padrão.
- Scripts de backup/restauração PostgreSQL e integração isolada com PostgreSQL descartável.

## Bloqueadores e itens ainda não comprovados

1. **Publicação real:** não foi realizado deploy nem verificado um domínio público nesta sessão.
2. **Credenciais e provedores:** a existência de nomes de variáveis não comprova que segredos válidos estão configurados no ambiente de produção.
3. **Checkout comercial:** requer validar Stripe em modo de teste, webhooks e estados de assinatura; não habilitar cobrança real apenas por passar testes unitários.
4. **IA:** validar modelo Gemini disponível para o projeto Google, quota, custo e política de dados antes de ativar.
5. **Admin inicial:** configurar token temporário forte, provisionar o primeiro administrador e depois remover/rotacionar o token.
6. **Actuator/runtime:** confirmar endpoints de saúde no processo publicado; testes unitários não substituem teste de fumaça contra a API em execução.
7. **Integração PostgreSQL:** suíte com PostgreSQL 16 passou (211 testes); manter a verificação no CI e repetir em mudanças de schema/segurança.
8. **Privacidade e operação:** revisar política de privacidade, termos, retenção de dados, alertas, logs, suporte e restauração antes de abrir vendas.

## Próximas etapas recomendadas

1. Preservar a evidência da suíte PostgreSQL 16 (211 testes aprovados) e integrá-la ao CI.
2. Corrigir somente defeitos demonstrados por teste ou runtime, preservando todas as alterações atuais.
3. Executar uma rodada de teste de fumaça de ponta a ponta com duas organizações isoladas.
4. Configurar ambiente de staging e validar login, onboarding, agendamento, e-mail, cobrança de teste e backups.
5. Fazer deploy apenas após autorização explícita e checklist de rollback.

## Estimativa de conclusão

Estimativa técnica preliminar: **80% para um candidato de lançamento em staging**, não uma certificação de prontidão para produção. A integração PostgreSQL 16 passou; os testes end-to-end contra staging, deploy, credenciais reais, cobrança, domínio e operação ainda não estão comprovados.


## Atualização complementar — Gemini e health check (18/10/2026)

- A configuração padrão do Gemini foi atualizada de gemini-2.5-flash para gemini-3.8-flash nos arquivos de runtime, ambientes de implantação, testes e guia de publicação. A documentação oficial consultada lista o gemini-3.8-flash como modelo estável sem data de encerramento anunciada e recomenda modelos mais recentes para novos projetos; o gemini-2.5-flash continua sem data de desativação, mas o acesso está limitado a usuários que já o utilizaram ativamente. Referências: https://ai.google.dev/gemini-api/docs/deprecations e https://ai.google.dev/gemini-api/docs/models.
- A integração Gemini continua desabilitada por padrão. A mudança do identificador não substitui um teste real com uma chave válida; isso deve ser feito em staging, com limites de custo e consentimento de dados definidos.
- Verificação do processo local: /api/health e /api/health/ready retornaram HTTP 200; /api/admin/auth/status retornou HTTP 200 e informou que o bootstrap está indisponível porque o administrador já foi inicializado.
- BLOQUEADOR OBSERVADO: /actuator/health retornou HTTP 500 no processo local, apesar de /api/health/ready confirmar banco disponível. Isso precisa ser diagnosticado antes de confiar no health check de orquestração. Não reiniciei o serviço nem alterei a configuração de runtime para evitar interromper o ambiente.
- A URL raiz http://127.0.0.1:3000/ retornou 404 nesta verificação; confirmar a porta/rota correta do frontend antes de assumir indisponibilidade do Vite.
