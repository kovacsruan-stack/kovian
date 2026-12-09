# KOVI-AÍ — Fundação da reconstrução

**Status:** planejamento técnico inicial; não representa implementação nem validação de runtime.  
**Branch:** `rebuild/foundation-2026`  
**Regra de segurança:** `main` permanece intacta; este documento não autoriza apagar dados, segredos, módulos ou histórico.

## 1. Papel do produto

KOVI-AÍ é a camada de inteligência e automação do ecossistema. Não é dono dos dados de Fitness ou Finance. Ele coordena modelos, contexto autorizado e ferramentas com escopo explícito.

## 2. Princípios obrigatórios

- Autenticação e autorização são verificadas no servidor; o modelo nunca decide permissões.
- Cada chamada de ferramenta passa por validação de esquema, autorização, limites e auditoria.
- Segredos e chaves de provedores permanecem exclusivamente no servidor.
- Acesso a dados de outros produtos ocorre por contratos de API autorizados, nunca por acesso irrestrito ao banco.
- Ações com efeitos externos ou mutações sensíveis exigem confirmação explícita.
- Custos, quotas, idempotência, erros e limites de taxa fazem parte do desenho inicial.
- A experiência mobile deve ser funcional desde o primeiro fluxo.

## 3. MVP reconstruído

1. Sessão e perfil do usuário.
2. Workspace e controle de acesso.
3. Conversas persistentes com estados claros de carregamento, vazio e erro.
4. Registro tipado de ferramentas, inicialmente com ferramentas seguras e limitadas.
5. Seleção de provedor por configuração, com fallback controlado.
6. Histórico de execução, consumo e auditoria.
7. Configuração de integrações sem expor credenciais ao cliente.

Adiar agentes autônomos, automações agendadas complexas, multimodalidade e SDKs até que os fluxos básicos estejam confiáveis.

## 4. Arquitetura proposta

- Frontend: React + TypeScript, componentes acessíveis e estados de interface padronizados.
- API: manter a tecnologia de backend existente enquanto uma avaliação de código e custo não justificar mudança.
- Domínios internos: identidade/autorização, conversas, orquestração, provedores, ferramentas, memória, uso e auditoria.
- Persistência: PostgreSQL como fonte durável; cache apenas para dados reconstruíveis.
- Integrações: adaptadores isolados e contratos versionados.

## 5. Critérios de aceite

- Usuário não consegue ler conversas ou workspaces alheios.
- Ferramenta rejeita parâmetros inválidos e chamadas não autorizadas.
- Falha de provedor resulta em erro recuperável, sem duplicar ações.
- Segredos não aparecem em respostas, logs ou bundles do frontend.
- Conversas persistem após recarregar e apresentam estados de erro/vazio.
- Limites de uso e custo são aplicados no servidor.

## 6. Plano de validação

Sem GitHub Actions. Executar, quando o ambiente de validação estiver disponível: diff check, lint, typecheck, testes unitários, testes de API, build e QA de navegador/mobile. Registrar cada comando e resultado real. Publicar código no GitHub não equivale a teste ou deploy.

## 7. Próxima etapa

Inventariar rotas, contratos, serviços, modelos de dados, dependências e testes existentes. Classificar cada módulo como **reaproveitar**, **reescrever**, **adiar** ou **investigar** antes de qualquer remoção.