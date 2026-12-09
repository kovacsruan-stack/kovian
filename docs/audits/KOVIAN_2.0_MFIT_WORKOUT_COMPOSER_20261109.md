# KOVIAN 2.0 — Auditoria local do fluxo de fichas MFIT
Data: 2026-11-09
Repositório: D:\GitHub\kovian
Branch: feat/kovian-private-windows-desktop
HEAD de referência: 20296a22a1df299a83ca9ae5603d1af7dd9bc4a8

## Implementado nesta sessão

- Composer nativo de fichas no Treinador Ruan IA.
- Seleção de aluno e configuração de nome, divisão e fase do mesociclo.
- Inclusão/remoção de até 40 exercícios por ficha.
- Prescrição por exercício: séries, repetições, intensidade, descanso e nota de progressão.
- Persistência da ficha como DRAFT no backend KOVIAN; não ativa automaticamente.
- Prévia local MFIT construída a partir do conteúdo real da ficha salva.
- Identificação explícita providerPreviewExecuted=false, sem alegar que o servidor MFIT foi consultado.
- Exibição das prescrições completas para revisão do treinador.
- Aprovação humana registrada como APPROVED_PENDING_TRANSPORT.
- Estado de aprovação MFIT só aceita operações PREVIEWED; atualizações concorrentes retornam conflito.
- Reconciliação consulta a operação por tenant_id + id, sem depender da janela dos últimos 50 registros.
- Reconciliação bloqueia estados terminais e operações não pendentes.
- Backend valida limites de exercícios e prescrições.
- Ativação de treino KOVIAN só aceita ficha não vazia em estado DRAFT.
- Interface bloqueia submissões duplicadas e limpa o estado sensível ao trocar de workspace.
- Testes de contrato adicionados para composer, limites, aprovação e transições de estado.

## Validação executada no Windows

- Frontend: npm run check — build TypeScript/Vite aprovado; 370 testes Node aprovados.
- Contratos de plataforma: node scripts/validate-platform-contracts.mjs — 5 contratos e 33 módulos registrados.
- Backend: Maven test — 307 testes, 0 falhas, 0 erros, 4 ignorados.
- git diff --check — aprovado.
- API local existente: GET http://127.0.0.1:18741/api/health — HTTP 200.

## Limitações e gates ainda abertos

- O conector MFIT disponível nesta sessão do ChatGPT não equivale a uma credencial disponível ao backend local do KOVIAN.
- O fluxo servidor-a-servidor OAuth/MCP do MFIT ainda não foi homologado com autorização oficial independente para o KOVIAN.
- Portanto, a prévia produzida nesta etapa é local e baseada na ficha KOVIAN; não é uma prévia retornada pelo provedor MFIT.
- A aprovação registra intenção autorizada, mas não dispara escrita externa. A operação permanece APPROVED_PENDING_TRANSPORT.
- Confirmação real no MFIT, leitura posterior e reconciliação com estado remoto continuam bloqueadas até a homologação do transporte e das credenciais.
- O aplicativo desktop atualmente em execução continua usando o binário previamente instalado. O instalador não foi reconstruído nem reinstalado nesta sessão, para não sobrescrever artefatos 1.0.3 existentes sem uma versão de release aprovada.

## Integridade do repositório

O checkout já estava com alterações locais antes desta sessão. Na auditoria final continuam presentes 75 arquivos rastreados modificados e 186 itens não rastreados. Nenhuma limpeza, reset, commit, push ou merge foi executado. As alterações preexistentes foram preservadas.

## Estimativa de progresso

Fluxo nativo KOVIAN + preparação MFIT: aproximadamente 48% concluído.
O percentual não representa o KOVIAN inteiro. A maior parte restante depende de autorização oficial do provedor, transporte MCP servidor-a-servidor, prévia real, confirmação idempotente no MFIT e reconciliação por leitura posterior.
## Continuidade técnica — endurecimento do conector MCP (sessão adicional)

- Corrigida a provisão do registro MFIT no caminho com banco de dados: cada tenant recebe a conexão padrão persistida, com ID determinístico, INSERT com WHERE NOT EXISTS e ON CONFLICT DO NOTHING. A URL oficial não é duplicada se já houver conexão registrada.
- O status do painel Treinador Ruan passou a consultar a conexão MCP real do tenant e a existência da credencial DPAPI MCP_TOKEN_<connectionId>. A UI não declara conexão autenticada apenas porque existe um cadastro.
- Sem migration adicional: a nota de reconciliação é persistida em chave JSONB própria dentro de preview_payload, preservando o resumo original e mantendo compatibilidade com o escopo aprovado V1–V41.
- Criação de prévia agora valida resumo (1–400 caracteres), limita payload a 64 KB e usa ON CONFLICT (tenant_id, idempotency_key) DO NOTHING para evitar duplicação concorrente.
- Reconciliação não pode mais aprovar uma escrita pendente. Somente a rota de confirmação humana faz essa transição.
- Notas de conflito/rejeição deixam de sobrescrever o resumo original da operação.
- Atualizações de reconciliação usam condição de estado e verificam concorrência.
- Cancelamento é idempotente e consulta o registro pelo ID e tenant, sem depender da janela dos últimos 50 itens.
- Adicionados testes de contrato para estado MCP, cancelamento e governança da reconciliação.

O handshake e as chamadas reais do provedor MFIT continuam bloqueados até que a autorização independente e o cadastro OAuth de cliente sejam comprovados. O token da sessão do ChatGPT não é reutilizado.

## Compatibilidade com o gate de migração do Desktop

A auditoria do PostgreSQL local confirmou que o banco persistente do Desktop permanece no Flyway V38. O gate de release e os scripts de migração controlada continuam limitados a V41; V42 segue fora do escopo aprovado. Não executei nenhuma migração nem alterei dados persistentes. O preflight recusou corretamente a tentativa de avaliar V43 como versão aprovada. As alterações MFIT desta sessão foram ajustadas para usar somente estruturas existentes até V41, sem introduzir V43.
Validação final após os últimos ajustes: Maven 308 testes, 0 falhas, 0 erros, 4 ignorados; frontend 381 testes, 0 falhas; contratos de plataforma 5/5 e 33 módulos; build Vite aprovado.
## Verificação somente leitura do PostgreSQL persistente

O preflight oficial foi executado contra o container local kovian-local-persistent-postgres-1:
- Flyway instalado: V38.
- Histórico de migrações com falhas: 0.
- Relações públicas: 77; tabelas públicas verificadas: 76.
- Tabelas sem RLS: 0.
- Tabelas com RLS sem FORCE RLS: 0.
- Escopo aprovado do Desktop: V41.
- Migration executada: não.
- Dados persistentes alterados: não.

A atualização do banco permanece uma operação separada, que exige backup, restore verificado, aprovação explícita e janela controlada. O código do conector MFIT não amplia esse escopo.
