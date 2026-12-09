# Reconstrução: fluxos prioritários e contratos de API

> Status: mapa inicial baseado na árvore do repositório `main`, no OpenAPI existente e em `src/api/http-server.ts`. Não substitui a revisão integral dos handlers, autorização e persistência. Este documento não altera a API de produção.

## Limites do produto
KOVI-AÍ é a camada de inteligência/orquestração. Não deve ser fonte de verdade nem acessar diretamente as bases de Fitness ou Finance. Integrações de domínio devem usar APIs autenticadas, identidade assinada, permissões explícitas e ferramentas permitidas.

## Superfície de API já documentada
A especificação existente `docs/openapi.yaml` descreve:
- `GET /health`: saúde do serviço.
- `POST /v1/chat`: conversa; aceita workspace, conversa e mensagens; suporta `Idempotency-Key`.
- `GET/POST /v1/api-keys`, `DELETE /v1/api-keys/{keyId}`, `POST /v1/api-keys/{keyId}/rotate`: ciclo de vida de chaves por workspace.
- `GET/POST /v1/knowledge/documents`, `DELETE /v1/knowledge/documents/{documentId}`, `POST /v1/knowledge/documents/{documentId}/reindex`: ingestão e gestão de documentos.
- `GET /v1/observability/costs` e `GET /v1/observability/audit`: custos e auditoria.
- `POST /v1/actions/{actionId}/confirm`: confirmação de ação pendente.

O servidor também contém áreas adicionais (gateway/federação de ferramentas de domínio, recomendações, memória, agentes, integrações, aprovações, jobs/eventos, projetos, pricing e orquestração). Antes de declarar cobertura completa, enumerar todos os métodos e caminhos diretamente no servidor e reconciliar com OpenAPI.

## Fluxos MVP prioritários
1. **Identidade e contexto**: validar token Supabase ou chave KOVI; derivar workspace e escopos do contexto autenticado; rejeitar divergência entre identidade e workspace solicitado.
2. **Chat**: validar payload e limites; carregar contexto autorizado; executar modelo/ferramentas permitidas; persistir/auditar; retornar resposta com request ID.
3. **Ação com aprovação**: gerar ação pendente com escopo, evidência, expiração e chave de idempotência; exigir confirmação explícita; validar novamente autorização no momento da execução; registrar resultado.
4. **Conhecimento/RAG**: ingerir documento no workspace correto; indexar; consultar apenas documentos autorizados; permitir exclusão/reindexação com auditoria.
5. **Integração Fitness/Finance**: emitir identidade de serviço assinada, com user/workspace, permissões, ferramentas permitidas, nonce e expiração; chamar somente endpoints explicitamente concedidos.
6. **Operação segura**: health check, rate limit, limites de custo, trilha de auditoria, correlação por request ID e falhas sem vazamento de segredos.

## Contratos e invariantes
- Autenticação: Bearer token; chave API com escopos mínimos. Segredos de chave são exibidos somente na criação/rotação.
- Tenant: toda leitura/escrita vinculada ao workspace derivado da identidade; nunca confiar somente em `workspaceId` enviado pelo cliente.
- Idempotência: operações mutáveis/reexecutáveis aceitam chave idempotente e não duplicam efeitos.
- Aprovação: ações de impacto externo ou alteração de dados exigem autorização explícita; confirmação não pode ser reutilizada fora do contexto.
- Integrações: negar por padrão; ferramenta, domínio, usuário e permissões devem coincidir com a identidade assinada.
- Dados: limitar tamanho de payload/documentos; não registrar conteúdo sensível ou tokens em logs.
- Erros: manter respostas consistentes para 400/401/403/404/409/429/5xx, sem stack trace ou segredo.

## Critérios de aceite
- Testes negativos de workspace cruzado, escopo insuficiente, identidade expirada/assinatura inválida e nonce reutilizado.
- Repetir requisição idempotente não duplica ação, job ou ingestão.
- Ação exige aprovação válida e registra auditoria.
- Documentação OpenAPI corresponde aos caminhos implementados.
- Nenhuma credencial real em fixtures, exemplos ou logs.

## Próxima verificação
Inventariar todos os métodos HTTP do servidor e seus guards; comparar com OpenAPI; então implementar um fluxo vertical isolado em `rebuild/foundation-2026`. Não migrar dados nem alterar serviços externos nesta fase.
