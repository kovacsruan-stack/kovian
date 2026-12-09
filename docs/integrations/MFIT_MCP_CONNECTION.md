# Manual de Integração: Servidor MCP MFIT Personal
**KOVIAN 2.0 — Especificação de Conexão, Auditoria Viva do Servidor e Protocolo Real**
*Data: 07/11/2026 · Referência Técnica: Inspecção Viva do Endpoint + Auditoria Forense MCP Claude · Versão: Prompt 19*

---

## 1. Informações Básicas do Provedor

* **Nome do Servidor:** MFIT Personal MCP Server
* **URL Oficial:** `https://mcp.mfitpersonal.com.br/mcp`
* **Transporte Homologado:** Streamable HTTP (MCP Versão `2024-11-05`)
* **Mecanismo de Autenticação:** Bearer Token via OAuth 2.1 (RFC 9728 / RFC 8414)
* **Papel no Ecossistema:** Portal externo do aluno (fichas de treino, avaliações físicas e notificações push). O Treinador Ruan IA permanece o núcleo nativo de inteligência e prescrição no KOVIAN.

---

## 2. Inspecção Forense em Tempo Real do Servidor Oficial

Durante os testes do Prompt 19, o KOVIAN executou sondagens ativas contra o endpoint de produção `https://mcp.mfitpersonal.com.br/mcp`:

1. **Métodos HTTP Permitidos:**
   * Requisições `GET` recebem código HTTP `405 Method Not Allowed` com cabeçalho `Allow: POST`. O servidor opera exclusivamente via POST JSON-RPC 2.0.
2. **Negociação de Conteúdo:**
   * Requisições POST sem cabeçalhos de aceitação adequados recebem `406 Not Acceptable`.
   * Cabeçalhos exigidos: `Content-Type: application/json` e `Accept: application/json, text/event-stream`.
3. **Descoberta de Recurso Protegido (RFC 9728):**
   * Ao receber a probe `initialize` não autenticada, o servidor responde com código `401 Unauthorized` e o cabeçalho:
     ```http
     WWW-Authenticate: Bearer resource_metadata="https://mcp.mfitpersonal.com.br/.well-known/oauth-protected-resource/mcp"
     ```
4. **Metadados do Recurso Protegido:**
   * Consulta ao endpoint de metadados revela a infraestrutura de identidade do provedor:
     ```json
     {
       "resource": "https://mcp.mfitpersonal.com.br/mcp",
       "authorization_servers": [
         "https://auth-ai.mfitpersonal.com.br"
       ],
       "scopes_supported": [
         "clients:read", "clients:write",
         "workouts:read", "workouts:write",
         "evaluations:read", "evaluations:write",
         "notifications:send"
       ]
     }
     ```
5. **Metadados do Servidor de Autorização (RFC 8414):**
   * Consulta a `https://auth-ai.mfitpersonal.com.br/.well-known/oauth-authorization-server` revela:
     * `authorization_endpoint`: endpoint de login web do treinador.
     * `token_endpoint`: endpoint de troca de código por access token.
     * `code_challenge_methods_supported`: `["S256"]` (PKCE obrigatório).

---

## 3. Política de Transparência Radical (Zero Ferramentas Falsas)

Ao contrário de abordagens que simulam ferramentas na interface quando não há credenciais, o KOVIAN 2.0 adota uma postura de estrita integridade técnica:

1. **Status Oficial:** `UNAVAILABLE_PENDING_AUTHORIZATION`
2. **Ferramentas Ativas Exibidas:** **0 ferramentas**. Nenhuma ferramenta fictícia é injetada no banco de dados ou no registro de IA enquanto uma autenticação válida não for estabelecida.
3. **Catálogo de Referência (Auditoria Claude):** As 8 ferramentas e 31 operações identificadas na auditoria externa permanecem registradas na documentação técnica do sistema para fins de planejamento e governança prévia.

---

## 4. Mapa das 8 Ferramentas e 31 Operações Documentadas (Referência Externa)

| # | Ferramenta MCP | Operações Disponíveis | Nível de Risco | Portão de Governança KOVIAN |
| :-: | :--- | :--- | :--- | :--- |
| **1** | `mfit_clients` | `search`, `get`, `coaching_overview`, `preview_change` | `READ` / `WRITE` | Requer aprovação para `preview_change` |
| **2** | `mfit_groups` | `search`, `get`, `preview_change` | `READ` / `WRITE` | Requer aprovação para `preview_change` |
| **3** | `mfit_exercises` | `list_categories`, `search`, `resolve_names`, `get`, `preview_change` | `READ` / `WRITE` | Requer aprovação para `preview_change` |
| **4** | `mfit_workouts` | `list`, `get`, `preview_change`, `preview_metadata`, `preview_session_metadata`, `preview_exercise_replacement`, `preset_search`, `preset_get`, `preset_preview_change`, `preset_apply_preview` | `WRITE` | **Aprovação Humana Obrigatória** |
| **5** | `mfit_evaluations` | `list`, `get`, `compare`, `preview_send`, `status` | `READ` / `WRITE` | Requer aprovação para `preview_send` |
| **6** | `mfit_notifications` | `preview_send`, `status` | `SEND` | **Aprovação Humana Obrigatória** |
| **7** | `mfit_confirm_change` | `confirm` | `WRITE` | **Aprovação Humana Obrigatória** (Fase 2) |
| **8** | `mfit_cancel_send` | `cancel` | `DELETE` | **Aprovação Humana Obrigatória** |

---

## 5. Como Operar a Conexão no KOVIAN

1. Acesse o painel **Configurações → Servidores MCP** ou abra o módulo **Treinador** e selecione a seção de Central MCP.
2. A conexão pré-configurada para **MFIT Personal** (`https://mcp.mfitpersonal.com.br/mcp`) estará visível com o status `UNAVAILABLE_PENDING_AUTHORIZATION`.
3. Ao disponibilizar credenciais oficiais:
   * Clique em **Autenticar OAuth** para iniciar o fluxo PKCE S256 no navegador ou insira o Bearer token emitido pelo suporte oficial da MFIT.
   * O token será armazenado com criptografia no cofre **Windows DPAPI**.
   * O KOVIAN executará o handshake `initialize` seguido de `tools/list` paginado, registrando todas as ferramentas dinamicamente na tabela `mcp_discovered_tools`.

## Integração nativa com o KOVIAN 2.0 — atualização 09/11/2026

O registro padrão MFIT Personal é provisionado de forma persistente por tenant pelo McpConnectionManager, com chave determinística e operação idempotente. O painel Treinador Ruan consulta o estado real da conexão e o cofre DPAPI por MCP_TOKEN_<connectionId>; cadastro da conexão, token armazenado e handshake conectado são estados distintos.

As notas de reconciliação são armazenadas em chave JSONB própria, sem exigir uma nova migration fora do limite V1–V41 aprovado. A fila de operações usa chave idempotente com conflito tratado no banco, limite de 64 KB por prévia e aprovação humana separada. A reconciliação pode marcar conflito ou rejeição, mas não aprovar escrita. O cancelamento consulta a operação pelo tenant e identificador, sem depender da paginação da lista.

Limitação explícita: não há chamada ao MFIT no momento da criação de prévia local. O transporte real só deve ser habilitado após validar o registro OAuth do cliente KOVIAN, o token emitido pelo provedor, a descoberta das ferramentas e os schemas reais de cada operação. Nenhuma chamada mfit_confirm_change deve ser disparada sem prévia real, token de confirmação do provedor e confirmação humana específica.
