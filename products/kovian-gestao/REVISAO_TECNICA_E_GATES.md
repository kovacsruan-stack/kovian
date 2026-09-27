# KOVIAN Gestão — revisão técnica e gates de liberação

Atualizado em 2026-09-27. Documento de revisão estática do código versionado; não representa execução de testes, auditoria de produção ou certificação de segurança.

## Estado conhecido

- As rotas de dados usam autenticação e allowlist administrativa no backend.
- O CRUD genérico expõe os recursos declarados em `TABLES`; leads foi incluído no código.
- O backend consulta listas com limite de 100 registros em diversos fluxos.
- A geração recorrente tem janela máxima de 31 dias e limites de volume, mas depende de leituras seguidas de gravações.
- O CRM armazena dados de contato e ainda precisa de política operacional de retenção, consentimento e exclusão.
- Nenhum deploy, migração ou alteração de dados online está autorizado por este trabalho.

## Bloqueadores antes de usar dados reais

### P0 — Confirmar ambiente e acesso
- [ ] Confirmar que a tabela `leads` está provisionada no ambiente de destino.
- [ ] Confirmar que todas as rotas de leitura e escrita continuam protegidas pela autenticação e allowlist.
- [ ] Confirmar que nenhum segredo, token, credencial ou dado pessoal real foi incluído em commits.
- [ ] Verificar configuração de CORS, cookies/sessão e políticas de acesso no ambiente AppDeploy.

### P0 — Integridade dos dados
- [ ] Implementar paginação ou consultas filtradas para listagens, contagens, deduplicação e validações.
- [ ] Não tratar uma resposta limitada a 100 itens como contagem total.
- [ ] Tornar geração de mensalidades, aulas recorrentes, matrículas e chamadas idempotente e segura contra concorrência.
- [ ] Avaliar restrições únicas no banco para chaves naturais relevantes; validação somente na aplicação não elimina corrida entre requisições.
- [ ] Definir comportamento de recuperação quando uma operação em lote grava parcialmente e falha.
- [ ] Testar edição quando uma tabela atinge o limite de consulta; evitar bloquear alterações válidas por causa do limite.

### P1 — Privacidade do CRM
- [ ] Definir finalidade e base/consentimento aplicável para cada origem de lead.
- [ ] Definir prazo de retenção e processo de exclusão/anonimização.
- [ ] Restringir exportação CSV a usuários autorizados e evitar arquivos com dados reais em ambientes compartilhados.
- [ ] Definir procedimento para corrigir dados, atender solicitações e registrar a origem do contato.
- [ ] Não ativar disparos, campanhas ou integrações externas sem revisão específica e autorização explícita.

### P1 — Qualidade e experiência
- [ ] Executar instalação reproduzível, build e typecheck localmente.
- [ ] Executar testes de API e CRUD com dados sintéticos em ambiente isolado.
- [ ] Validar estados de carregamento, erro, lista vazia, duplicidade e falha de rede.
- [ ] Testar layout e navegação por teclado em 320px, 390px, tablet e desktop.
- [ ] Validar importação/exportação CSV, incluindo aspas, vírgulas, acentos e conteúdo iniciado por caracteres interpretáveis como fórmulas em planilhas.
- [ ] Confirmar backup, exportação, restauração e plano de rollback antes de qualquer migração.

## Critérios mínimos para considerar pronto para publicação

1. Todos os itens P0 resolvidos e evidências registradas.
2. Build e typecheck concluídos sem erros.
3. Testes automatizados e QA manual executados em ambiente isolado.
4. Revisão do diff e confirmação de que a branch de destino está correta.
5. Aprovação explícita para publicar; publicação e alterações de dados não são parte automática desta etapa.

## Limitações desta revisão

A documentação e o código podem ser atualizados no GitHub, mas não foi executado build, typecheck, teste de integração, teste de navegador, verificação do banco AppDeploy ou deploy nesta revisão. Marque os itens somente após execução e evidência verificável.
