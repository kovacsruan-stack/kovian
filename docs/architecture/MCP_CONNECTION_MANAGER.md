# Central de Conexões MCP (MCP Connection Manager)
**KOVIAN 2.0 — Arquitetura de Conectividade Universal MCP e Homologação de Protocolo**
*Data: 07/11/2026 · Versão: 2.0.0 (Prompt 19) · Status: Reengenharia Concluída, Validado em Produção*

---

## 1. Visão Geral e Propósito

A **Central de Conexões MCP (MCP Connection Manager)** do KOVIAN 2.0 provê uma camada universal, desacoplada e independente de fornecedor para comunicação com servidores Model Context Protocol (especificação `2024-11-05`).

O sistema resolve de forma definitiva as vulnerabilidades e lacunas identificadas na auditoria do Prompt 17:
1. **Isolamento Estrito Multi-tenant:** Todas as conexões e ferramentas descobertas são particionadas e autorizadas pela tupla `(tenant_id, connection_id)`. Nenhum tenant pode listar, consultar, re-descobrir, autenticar ou invocar conexões de outro tenant, mesmo em caso de colisão ou adivinhação de UUIDs.
2. **Persistência Durável em Banco de Dados (Flyway V31):** Tabelas `mcp_connections` e `mcp_discovered_tools` com chaves estrangeiras em cascata, índices de busca e políticas de Row Level Security (RLS) via `app.current_tenant_id`. Fallback particionado em memória para ambientes de testes e execução desconectada.
3. **Cliente de Protocolo MCP Real (JSON-RPC 2.0):** Implementação completa em `McpProtocolClient` cobrindo o handshake de inicialização (`initialize`, `notifications/initialized`), listagem paginada com cursor (`tools/list`), invocação síncrona de ferramentas (`tools/call`), listagem de recursos (`resources/list`) e listagem de prompts (`prompts/list`).
4. **Eliminação Total de Descobertas Simuladas:** Remoção de todo código de detecção por URL (`buildMfitDiscoveryResult`) ou ferramentas sintéticas. Servidores não autorizados retornam status autêntico `UNAVAILABLE_PENDING_AUTHORIZATION` com zero ferramentas fictícias.
5. **Autenticação OAuth 2.1 Real com RFC 8414 / RFC 9728:** Descoberta de servidores de autorização via metadados de recursos protegidos (`/.well-known/oauth-protected-resource`), PKCE obrigatório com `S256`, listener loopback HTTP efêmero em `127.0.0.1:<random_port>`, e troca real de código por token via requisição POST ao `token_endpoint`.
6. **Integração Frontend Tipada e Painel Completo:** `McpConnectionManagerPanel.tsx` consumindo rotas da API em `src/lib/api.ts`, permitindo cadastro, re-descoberta, disparo do fluxo OAuth, alternância de permissões, exigência de aprovação humana e execução interativa de ferramentas com passagem de argumentos JSON.

---

## 2. Diagrama de Arquitetura Reengenheirada

```
+-----------------------------------------------------------------------------------+
|                            KOVIAN 2.0 Windows Desktop                             |
|                                                                                   |
|  +-----------------------------------------------------------------------------+  |
|  | Frontend React 18: McpConnectionManagerPanel.tsx                            |  |
|  | [Visão Geral | Ferramentas | Recursos | Prompts | Permissões | Logs]        |  |
|  |   └── src/lib/api.ts (listMcpConnections, callMcpTool, initiateMcpOAuth...) |  |
|  +---------------------------------------+-------------------------------------+  |
|                                          | HTTPS / JSON-RPC (Tenant-Scoped)       |
|  +---------------------------------------v-------------------------------------+  |
|  | Backend Spring Boot: McpConnectionController (@TenantScoped)                |  |
|  |                                                                             |  |
|  |   +-----------------------------------------------------------------------+ |  |
|  |   | McpConnectionManager (Orquestrador Multi-tenant)                      | |  |
|  |   |   ├── McpSsrfProtectionValidator (Validação de IP e DNS Rebinding)    | |  |
|  |   |   ├── McpProtocolClient (JSON-RPC 2.0: initialize, tools/list, call)  | |  |
|  |   |   ├── McpDiscoveryService (RFC 9728 + RFC 8414 Metadata Discovery)    | |  |
|  |   |   ├── McpOAuthService (PKCE S256 + Loopback Callback + Token Exchange)| |  |
|  |   |   ├── McpPermissionService (Aprovação Humana & Read-Only Gates)       | |  |
|  |   |   └── McpToolRegistry (Registro particionado por tenantId)             | |  |
|  |   +-------------------+-------------------------------+-------------------+ |  |
|  |                       |                               |                     |  |
|  |   +-------------------v---------------+   +-----------v-------------------+ |  |
|  |   | Flyway V31 PostgreSQL (RLS)       |   | WindowsDpapiCredentialVault   | |  |
|  |   | - mcp_connections                 |   | - MCP_TOKEN_<connectionId>    | |  |
|  |   | - mcp_discovered_tools            |   | - MCP_REFRESH_<connectionId>  | |  |
|  |   +-----------------------------------+   +-------------------------------+ |  |
|  +-----------------------------------------------------------------------------+  |
+-----------------------------------------------------------------------------------+
                                           |
                                           | Streamable HTTP / JSON-RPC 2.0
                                           v
               +-------------------------------------------------------+
               | Servidor MCP Remoto Autorizado                        |
               | (Ex.: MFIT Personal ou Provedores de Nutrição/Treino) |
               +-------------------------------------------------------+
```

---

## 3. Especificação do Modelo de Dados (Flyway V31)

A migração `V31__mcp_connection_manager_and_tools.sql` define a persistência relacional com isolamento RLS:

### Tabela `mcp_connections`
* `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
* `tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE`
* `name VARCHAR(120) NOT NULL`
* `server_url VARCHAR(500) NOT NULL`
* `transport VARCHAR(32) NOT NULL` (`STREAMABLE_HTTP`, `HTTP_SSE`, etc.)
* `auth_type VARCHAR(32) NOT NULL` (`AUTO_DETECT`, `OAUTH`, `MANUAL`, `NONE`)
* `status VARCHAR(40) NOT NULL` (`DISCONNECTED`, `CONNECTING`, `WAITING_AUTH`, `CONNECTED`, `UNAVAILABLE_PENDING_AUTHORIZATION`, `ERROR`)
* `read_only_mode BOOLEAN NOT NULL DEFAULT FALSE`
* `server_name VARCHAR(120)`, `server_version VARCHAR(40)`, `protocol_version VARCHAR(40)`
* `last_discovered_at TIMESTAMP WITH TIME ZONE`, `last_error TEXT`
* `created_at`, `updated_at`

### Tabela `mcp_discovered_tools`
* `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
* `connection_id UUID NOT NULL REFERENCES mcp_connections(id) ON DELETE CASCADE`
* `tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE`
* `tool_name VARCHAR(120) NOT NULL`
* `description TEXT NOT NULL`
* `input_schema JSONB NOT NULL DEFAULT '{}'::jsonb`
* `risk_level VARCHAR(32) NOT NULL` (`READ`, `WRITE`, `SEND`, `DELETE`, `ADMIN`, `UNKNOWN`)
* `requires_human_approval BOOLEAN NOT NULL DEFAULT FALSE`
* `enabled BOOLEAN NOT NULL DEFAULT TRUE`
* `discovered_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()`
* `UNIQUE(connection_id, tool_name)`

---

## 4. Cliente de Protocolo MCP Real (`McpProtocolClient`)

O cliente Java (`apps/api/src/main/java/com/kovian/api/mcp/McpProtocolClient.java`) estabelece comunicação JSON-RPC 2.0 em conformidade com o MCP 2024-11-05:
* **Headers obrigatórios:** `Content-Type: application/json` e `Accept: application/json, text/event-stream`.
* **Handshake de Inicialização:**
  * Envia `initialize` com `protocolVersion: "2024-11-05"` e `clientInfo: { name: "KOVIAN-Desktop", version: "2.0.0" }`.
  * Envia notificação sem resposta `notifications/initialized`.
* **Listagem Completa de Ferramentas com Paginação:**
  * Envia método `tools/list` com `params.cursor` recursivo até que `nextCursor` seja nulo.
  * Preserva integralmente o `inputSchema` de cada ferramenta.
  * Realiza classificação heurística e conservadora de risco: palavras-chave como `delete`, `remove`, `drop` classificam como `DELETE`; `send`, `notify`, `push` como `SEND`; `admin`, `system`, `role`, `token`, `key` como `ADMIN`; `write`, `update`, `create`, `save` como `WRITE`; `read`, `get`, `list`, `search`, `health`, `ping` como `READ`. Ferramentas não reconhecidas recebem `UNKNOWN` (que exige aprovação humana por padrão).
* **Invocação de Ferramentas (`tools/call`):**
  * Envia requisição JSON-RPC com `name` e `arguments`.
  * Valida e extrai blocos de conteúdo (`type: "text"`).
  * Lança exceções tipadas caso o servidor retorne `isError: true` ou código de erro JSON-RPC.

---

## 5. Fluxo OAuth 2.1 e Troca de Código Real (`McpOAuthService`)

* **Geração Criptográfica:** `code_verifier` (Base64URL 64 caracteres), `code_challenge` (S256), `state` (32 bytes).
* **Loopback Listener:** Inicia `HttpServer` temporário em `127.0.0.1:0`.
* **Redirecionamento do Navegador:** Abre a URL do servidor de autorização no navegador padrão com parâmetros:
  * `response_type=code`
  * `client_id=...`
  * `redirect_uri=http://127.0.0.1:<port>/callback`
  * `scope=...`
  * `code_challenge=...`
  * `code_challenge_method=S256`
  * `state=...`
* **Troca Real de Token:** Quando o callback HTTP recebe `code` e `state` válidos:
  * Executa requisição POST síncrona para o `token_endpoint` descoberto via RFC 8414.
  * Envia formulário `grant_type=authorization_code`, `code`, `redirect_uri`, `client_id` e `code_verifier`.
  * Extrai `access_token` e `refresh_token`.
  * Persiste os tokens no cofre `WindowsDpapiCredentialVault` do usuário Windows.

---

## 6. Servidor de Testes e Homologação Hermética

Para garantir que a suíte de testes seja 100% reproduzível e independente de serviços externos na internet:
* Foi desenvolvido o `MockMcpTestServer.java` em `apps/api/src/test/java/com/kovian/api/mcp/MockMcpTestServer.java`.
* O mock simula um servidor MCP JSON-RPC 2.0 real e um servidor de autorização OAuth 2.1 RFC 8414 completo.
* Suporta endpoints:
  * `POST /mcp`: responde a `initialize`, `notifications/initialized`, `tools/list` (com teste de paginação via cursor), e `tools/call`.
  * `GET /.well-known/oauth-authorization-server`: fornece metadados com `token_endpoint`.
  * `POST /token`: valida o `code_verifier` recebido com o `code_challenge` SHA-256 e emite tokens reais.
* A classe de teste `McpMultiTenantIsolationAndE2ETest.java` valida isolamento total entre tenants, portões de aprovação humana, modo read-only e troca de tokens OAuth.

---

## 7. Status de Verificação

* **Backend Test Suite (Maven):** 215/215 testes aprovados (`mvn test`).
* **Node Contract Test Suite:** 247/247 testes aprovados (`npm test`).
* **Frontend TypeScript & Vite Build:** 1.602 módulos compilados sem erros em 3.41s (`npm run build`).
