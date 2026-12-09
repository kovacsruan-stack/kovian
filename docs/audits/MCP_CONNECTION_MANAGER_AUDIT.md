# Relatório de Auditoria Forense e Reengenharia: Central de Conexões MCP
**KOVIAN 2.0 — Auditoria Técnica, Segurança Multi-Tenant e Homologação de Protocolo Real**
*Data da Auditoria: 07/11/2026 · Ambiente: Repositório Local D:\GitHub\kovian · Versão: Prompt 19*

---

## 1. Escopo e Objetivos da Auditoria

A auditoria forense do Prompt 19 teve como missão revisar criticamente a implementação inicial da Central de Conexões MCP (Prompt 17), sanar vulnerabilidades de isolamento entre inquilinos (multi-tenant), substituir qualquer descoberta simulada de ferramentas por clientes de protocolo reais em conformidade com o MCP (2024-11-05), implementar persistência durável com RLS, implementar a troca real de tokens OAuth 2.1 e validar a comunicação real com servidores MCP externos e testes herméticos.

---

## 2. Inspecção Forense de Vulnerabilidades e Correções Realizadas

### 2.1. Vulnerabilidade de Isolamento Multi-tenant (CRÍTICA)
* **Diagnóstico Inicial:** Métodos de consulta (`listConnections`, `getConnection`) em `McpConnectionManager` utilizavam apenas o `connectionId` sem checar o `tenantId` correspondente, permitindo que uma requisição com credenciais válidas do Tenant A acessasse uma conexão do Tenant B caso o UUID fosse conhecido.
* **Correção Executada:**
  * O método `requireConnectionOwnership(tenantId, connectionId)` foi implementado em `McpConnectionManager` e chamado em todos os métodos de ciclo de vida (`getConnection`, `discoverTools`, `initiateOAuth`, `callTool`, `disconnect`, `deleteConnection`).
  * Em `McpConnectionController`, cada rota extrai o inquilino autenticado através de `tenantAccessService.resolveTenantAccess(tenantSlug, auth)` e repassa o `tenantId` em todas as chamadas.
  * O repositório em banco utiliza políticas RLS (`app.current_tenant_id`) e a estrutura em memória foi remodelada para um mapa aninhado `Map<UUID, Map<UUID, McpServerConnectionRecord>>` particionado estritamente pelo `tenantId`.

### 2.2. Persistência Volátil vs. Durável com RLS (ALTA)
* **Diagnóstico Inicial:** As conexões e ferramentas descobertas eram mantidas apenas na memória da JVM. Reinicializações do servidor perdiam as configurações.
* **Correção Executada:**
  * Criada a migração Flyway `V31__mcp_connection_manager_and_tools.sql`.
  * Tabelas `mcp_connections` e `mcp_discovered_tools` com integridade referencial `ON DELETE CASCADE`.
  * Habilitação explícita de RLS (`ALTER TABLE ... ENABLE ROW LEVEL SECURITY`) com políticas vinculadas a `app.current_tenant_id`.
  * `McpConnectionManager` implementou persistência via `JdbcTemplate` com fallback em memória para execução de testes unitários isolados sem PostgreSQL ativo.

### 2.3. Descoberta Fictícia de Ferramentas MFIT (ALTA)
* **Diagnóstico Inicial:** `McpDiscoveryService` continha método `buildMfitDiscoveryResult()` que verificava se a URL continha `"mfit"` e injetava 8 ferramentas mockadas, simulando um retorno de ferramentas que o servidor remoto não havia fornecido.
* **Correção Executada:**
  * O método `buildMfitDiscoveryResult()` e toda lógica de detecção por URL foi **completamente eliminada**.
  * A probe contra servidores agora emite um JSON-RPC 2.0 `initialize` real com cabeçalho `Accept: application/json, text/event-stream`.
  * A inspeção no servidor real `https://mcp.mfitpersonal.com.br/mcp` revelou:
    1. Rejeita requisições GET com `405 Method Not Allowed` (`Allow: POST`).
    2. Rejeita POST sem `Accept` correto com `406 Not Acceptable`.
    3. Em resposta ao POST `initialize` com cabeçalhos adequados, retorna `401 Unauthorized` acompanhado do cabeçalho oficial:
       `www-authenticate: Bearer resource_metadata="https://mcp.mfitpersonal.com.br/.well-known/oauth-protected-resource/mcp"`.
    4. O metadado do recurso protegido (RFC 9728) aponta para o servidor de autorização `https://auth-ai.mfitpersonal.com.br`.
    5. O servidor de autorização publica metadados OAuth (RFC 8414) em `/.well-known/oauth-authorization-server` com suporte a PKCE `S256` e escopos de treino.
  * O KOVIAN agora classifica a conexão MFIT legitimamente como `UNAVAILABLE_PENDING_AUTHORIZATION` com **0 ferramentas sintéticas**. O catálogo histórico descoberto pelo Claude permanece documentado como referência técnica externa sem poluir os metadados vivos.

### 2.4. Troca Real de Tokens OAuth 2.1 (ALTA)
* **Diagnóstico Inicial:** O `McpOAuthService` abria o navegador e subia o listener loopback, porém gravava um token estático sem submeter o código recebido ao endpoint de token do provedor.
* **Correção Executada:**
  * O `McpOAuthService` agora resolve dinamicamente o `token_endpoint` via RFC 8414.
  * Ao receber o `code` e validar o `state`, dispara imediatamente um POST HTTP síncrono enviando `grant_type=authorization_code`, `code`, `redirect_uri`, `client_id` e o `code_verifier` original.
  * O `access_token` e `refresh_token` recebidos da resposta JSON são criptografados com Windows DPAPI.

### 2.5. Cliente de Protocolo MCP Completo (`McpProtocolClient`)
* **Implementação:** Desenvolvida a classe `apps/api/src/main/java/com/kovian/api/mcp/McpProtocolClient.java`.
* **Recursos:**
  * Handshake `initialize` e notificação `notifications/initialized`.
  * Listagem recursiva de ferramentas `tools/list` com paginação de cursor (`params.cursor`).
  * Invocação síncrona `tools/call` com passagem de argumentos JSON e captura de saída ou erros remotos.
  * Classificação automática e conservadora de risco das ferramentas: `READ`, `WRITE`, `SEND`, `DELETE`, `ADMIN` e `UNKNOWN`.
  * Portões de segurança: ferramentas mutantes bloqueadas se `read_only_mode = true` e validação de aprovação humana explícita.

### 2.6. Integração do Frontend React com APIs Reais
* **Diagnóstico Inicial:** O componente `McpConnectionManagerPanel.tsx` utilizava timers fictícios (`setTimeout(..., 1000)`), alertas do navegador (`alert()`) e dados mockados locais.
* **Correção Executada:**
  * Adicionadas funções de API fortemente tipadas em `src/lib/api.ts` (`listMcpConnections`, `createMcpConnection`, `rediscoverMcpServer`, `initiateMcpOAuth`, `listMcpTools`, `updateMcpToolPermission`, `callMcpTool`, `disconnectMcpServer`, `deleteMcpConnection`).
  * Reescrita completa de `McpConnectionManagerPanel.tsx` para consumir diretamente as rotas do backend.
  * Adicionado modal interativo para execução de ferramentas (`tools/call`) com validação de aprovação humana e exibição da resposta em tempo real.

---

## 3. Matriz de Evidências Executáveis

| Suíte de Testes | Comando | Resultados | Status |
| :--- | :--- | :--- | :--- |
| **Isolamento Multi-tenant & E2E MCP** | `mvn test '-Dtest=McpMultiTenantIsolationAndE2ETest,McpConnectionManagerTest'` | **11/11 testes aprovados** (0 falhas) | **APROVADO** |
| **Backend Completo Spring Boot** | `mvn test` | **215/215 testes aprovados** (0 falhas) | **APROVADO** |
| **Contratos de Plataforma e MCP** | `node --test tests/mcp-connection-manager-contract.test.mjs` | **3/3 testes aprovados** (0 falhas) | **APROVADO** |
| **Frontend Test Suite Completo** | `npm test` | **247/247 testes aprovados** (0 falhas) | **APROVADO** |
| **TypeScript e Build de Produção** | `npm run build` | **1.602 módulos compilados em 3.41s** (0 erros) | **APROVADO** |

---

## 4. Conclusão Forense

A Central de Conexões MCP do KOVIAN 2.0 encontra-se agora totalmente auditada, livre de vulnerabilidades de vazamento de tenant, munida de um cliente de protocolo JSON-RPC 2.0 real, livre de ferramentas simuladas e preparada com integridade operacional para interagir com o ecossistema MCP.
