# Auditoria de integrações por plugins — 2026-10-17

## Escopo e segurança

Verificação somente de leitura realizada por conectores de Vercel, Supabase, Stripe, Resend e SentinelX. Nenhuma conta foi criada, nenhum recurso remoto foi alterado, nenhum deploy foi disparado e nenhuma credencial foi lida ou registrada.

A arquitetura canônica exige que integrações sigam os estados `declared -> configured -> reachable -> verified -> enabled`. A existência de um projeto ou variável não comprova uma integração operacional.

## Resultado observado nos conectores

| Provedor | Evidência observada | Situação / próximo passo |
|---|---|---|
| Vercel — `kovian-fitness` | Projeto encontrado; último deployment retornou `READY`; o projeto reportou `live=false`; proteção SSO ativa | Deployment de preview pronto, não comprova produção. Confirmar domínio, variáveis e fluxo de autenticação antes de publicar. |
| Vercel — `kovian-finance` | Deployment `dpl_8NgbcLfFERbcemG7epmrLot798cg` falhou em build; erros TypeScript em `src/lib/api.ts` (tipo `FinanceDebt` ausente e `CARD_PAYMENT` incompatível com `FinanceTransaction`) e chaves duplicadas em `src/i18n/config.ts`; projeto `live=false` | É outro repositório (`kovian-finance`), não o monorepo local unificado. Não corrigir nem publicar sem solicitação específica. |
| Supabase — `Kovi` | Projeto encontrado com estado `INACTIVE` | Não usar como dependência operacional até o proprietário confirmar que deseja reativá-lo e validar a finalidade. |
| Supabase — `Fitness e Finance` | Projeto encontrado com estado `ACTIVE_HEALTHY` | É um projeto saudável, mas sua finalidade, permissões, RLS e relação com o KOVIAN unificado ainda precisam ser confirmadas antes de conectá-lo ao app. |
| Resend | Nenhum domínio configurado; nenhum webhook configurado | Envio transacional não está pronto para produção. É necessário um domínio autorizado/verificado e um remetente apropriado. |
| Stripe | A sessão do conector apresentou uma conta chamada `linktr.ee`, em modo live | Não usar essa conta para o KOVIAN. A conta correta do KOVIAN não foi identificada; não houve escrita, cobrança nem alteração de modo. Selecionar explicitamente a conta correta e usar modo de teste primeiro. |
| Render — workspace `My Workspace` | Workspace `tea-daht8q7qj5pc73afbrt0` inspecionado somente para leitura. Serviços existentes: `fithub-api` e `fithub-web` (repositório `kovian-fitness`), `kovian-finance-web` (repositório separado `kovian-finance`), `kovi-ai-web` e projetos antigos do Treinador Ruan. Não foi encontrado serviço chamado KOVIAN SaaS apontando para `D:\GitHub\kovian-main`. PostgreSQL `team-ruan-db-beta` está suspenso por billing; Redis `fithub-redis` aparece disponível. | Não conectar o KOVIAN unificado a recursos de outros produtos sem confirmar arquitetura e tenancy. PostgreSQL suspenso requer decisão do proprietário sobre faturamento; nenhuma mudança foi feita. |
| SentinelX — integrações auxiliares | Nenhuma integração salva para Cloudflare, Telegram ou Resend | Não há aliases de integração salvos no SentinelX; isso é separado das conexões dos plugins de Vercel, Supabase, Stripe e Resend. |

## Limitações e riscos prioritários

1. O projeto unificado local contém alterações locais substanciais: 37 arquivos modificados e 80 não rastreados no snapshot, sem alterações staged. Preservar tudo; não executar limpeza/reset nem criar commit.
2. A API local tem uma base de integração Stripe, mas a documentação declara que o fluxo não está aprovado para vendas live e que faltam testes end-to-end, idempotência de criação de checkout, reconciliação e enforcement completo de entitlements.
3. A documentação declara que a tela de pagamentos do dashboard é demonstração local e não está conectada à API de configurações de pagamento.
4. A arquitetura de KOVI/Supabase é opcional e deve falhar de forma segura sem credenciais. Não conectar o projeto Supabase inativo automaticamente.
5. Nenhuma publicação deve ocorrer antes de corrigir o deployment Vercel com erro, definir OIDC real, validar domínio/HTTPS, segredos, backups restauráveis, observabilidade e testes de autorização multi-tenant.

## Próximas ações seguras

- [x] Workspace Render confirmado e inspecionado somente para leitura.
- [ ] Identificar explicitamente a conta Stripe correta para KOVIAN; começar em test mode e não ativar cobrança live.
- [ ] Escolher domínio e remetente autorizados para Resend; depois configurar e verificar DNS e testar envio.
- [x] Inspecionar logs do build Vercel de Finance em modo somente leitura; erros TypeScript localizados no repositório financeiro separado.
- [ ] Decidir se o projeto Supabase `Kovi` deve permanecer inativo ou ser reativado; não agir sem autorização.
- [ ] Usar o script `scripts/check-external-integrations.ps1` para verificar variáveis presentes no ambiente de processo e health checks locais sem revelar valores de segredos.

## Observação de escopo sobre o Stripe

O conector Stripe retornou apenas a conta `linktr.ee` (`livemode=false`) nesta sessão. Ela foi deliberadamente excluída da integração do KOVIAN. Não há conta correta selecionável identificada até o momento; não foram criados produtos/preços, não houve chamadas de escrita nem pagamentos. O proprietário precisa conectar/selecionar a conta Stripe correta do KOVIAN antes de configurar chaves de teste.

## Critério de conclusão

Esta auditoria não declara integrações prontas. Ela registra o estado observado via conectores e fornece próximos passos seguros. A integração só deve ser marcada como operacional após configuração explícita, teste de conectividade, validação funcional e revisão de segurança.
