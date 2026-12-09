# KOVI-AÍ — Inventário inicial para reconstrução

**Base analisada:** árvore Git da branch `main` em 2026-09-27.  
**Status:** inventário estrutural inicial; não é auditoria linha a linha nem validação de runtime.

## Evidências da árvore

- 604 caminhos rastreados no repositório.
- Frontend separado em `frontend/`; há manifestos Node na raiz e no frontend.
- Backend TypeScript organizado em `src/`, com serviços de chat/conversas, roteamento de provedores, ferramentas/ações, permissões, memória, integrações, limites, custos, auditoria e orquestração de projetos.
- Testes em `tests/`, além de testes em `src/` e frontend.
- Há migrações Supabase em `supabase/migrations/`.
- Há bundles/artefatos compilados rastreados e workflows GitHub Actions. Devem ser avaliados para remoção da nova linha de desenvolvimento, sem apagar histórico ou artefatos de produção antes de entender seu uso.

## Domínios identificados para decisão

| Domínio | Direção inicial |
|---|---|
| Sessão, identidade e permissões | Reescrever de forma explícita e centralizada |
| Chat e conversas | Reconstruir fluxo vertical mínimo |
| Provedores de IA | Manter interface simples de adaptador; comparar custo de manter TypeScript vs Java |
| Ferramentas/ações | Reduzir para registro tipado, allowlist, autorização, confirmação e auditoria |
| Memória/RAG | Adiar até chat persistente e política de dados estarem validados |
| Integração Fitness/Finance | API autenticada e contrato explícito; sem acesso direto ao banco alheio |
| Agentes/autonomia, execução de código, worktrees, sandbox e scheduler | Fora do primeiro MVP; avaliar isoladamente por risco e custo |
| Uso, custos, limites e auditoria | Manter controles mínimos desde o MVP |
| Supabase e migrações | Inventariar esquema/dados antes de decidir migração; não modificar banco atual |

## Decisão de arquitetura pendente

O frontend seguirá a estrutura comum React + TypeScript. Para o backend, comparar:
1. Java + Spring Boot, para uniformidade com Fitness/Finance e aprendizado ADS.
2. TypeScript, para reduzir atrito com SDKs/provedores e preservar a especialização de IA.

Critérios: simplicidade para estudar, manutenção, suporte de bibliotecas, segurança, custo de migração e esforço de testes. Não migrar linguagem antes dessa decisão.

## Próxima execução

1. Ler rotas HTTP, configuração, contratos e serviços centrais.
2. Identificar dados e tabelas realmente usados, incluindo RLS e funções RPC.
3. Separar ferramentas seguras do que permite efeitos externos/execução.
4. Construir novo MVP mínimo: sessão, conversa persistente, um provedor configurável, limites e logs sem segredos.
5. Testar isolamento entre usuários, falha de provedor, limites e persistência.

## Limitações

Não foi possível executar build/testes locais nesta etapa: o host SentinelX está offline. Nenhum teste é considerado aprovado.