# KOVIAN Monorepo — Plano de Centralização

> Status: planejamento aprovado para migração incremental. Nenhum repositório de origem será apagado, arquivado ou reescrito nesta fase.

## Objetivo

Consolidar o código-fonte dos produtos KOVIAN em um único repositório de referência, mantendo limites claros entre domínios, deploys independentes e histórico rastreável.

Repositório central: [kovian](https://github.com/kovacsruan-stack/kovian)

## Repositórios de origem

| Repositório | Domínio | Destino proposto |
|---|---|---|
| `kovian` | Plataforma/ecossistema e contratos | raiz, `apps/platform`, `packages/`, `contracts/`, `infra/` |
| `kovian-fitness` | Gestão fitness, alunos, treinos e operação | `apps/fitness/` |
| `kovian-finance` | Gestão financeira | `apps/finance/` |
| `kovi-ai` | IA, orquestração e serviços inteligentes | `apps/ai/` |

Os destinos são alvos de migração, não uma afirmação de que todos os diretórios já existem. A migração deverá mapear os caminhos reais de cada repositório antes de mover qualquer arquivo.

## Estrutura-alvo

```text
kovian/
├── apps/
│   ├── platform/              # Aplicação principal/ecossistema atual
│   ├── fitness/               # Produto KOVIAN Fitness
│   ├── finance/               # Produto KOVIAN Finance
│   └── ai/                    # Serviços e aplicações KOVI AI
├── packages/
│   ├── contracts/             # Tipos e contratos compartilhados
│   ├── design-system/         # Componentes e tokens compartilhados
│   ├── auth/                  # Integração de autenticação, sem segredos
│   ├── observability/         # Logging, tracing e métricas
│   └── config/                # Configurações compartilhadas
├── contracts/                 # Contratos de integração e APIs
├── infra/
│   ├── docker/
│   ├── deployment/
│   └── observability/
├── docs/
│   ├── architecture/
│   ├── migration/
│   └── security/
├── governance/
├── scripts/
└── .github/
    └── workflows/
```

## Regras arquiteturais

1. Cada produto mantém seu próprio bounded context, banco/migrations, configuração, testes e pipeline de deploy.
2. Compartilhar código somente quando houver contrato estável e pelo menos dois consumidores reais.
3. Não compartilhar entidades de domínio entre Fitness e Finance por conveniência; integrar por APIs/eventos versionados.
4. Segredos nunca entram no Git. Usar secrets do ambiente de deploy e arquivos `.env.example` com valores vazios ou fictícios.
5. Cada app deve poder ser testada, construída e implantada isoladamente.
6. Mudanças compartilhadas exigem testes de contrato e compatibilidade.
7. Não unificar bancos de dados nem migrations automaticamente.
8. Não mover artefatos gerados, caches, `node_modules`, `target/`, builds, dumps, credenciais ou dados de produção.

## Estratégia de migração com histórico

Usar `git subtree add --prefix=<destino> <remote> <branch>` para importar cada repositório, preservando o histórico de commits no grafo do repositório central. Antes de cada importação:

- clonar e manter backup local dos quatro repositórios;
- verificar branch padrão, tags, submódulos, Git LFS e tamanho dos objetos;
- executar Gitleaks no histórico completo;
- rotacionar qualquer credencial real encontrada antes da importação;
- remover arquivos gerados e dados sensíveis da árvore de trabalho;
- validar build, testes, migrations e deploy do produto importado;
- registrar o commit de origem e o commit de importação.

Não usar `git filter-repo` nem force-push nesta migração inicial. A limpeza de histórico é um procedimento separado e requer rotação de credenciais, backup e autorização explícita.

## Sequência de execução

### Fase 0 — Preparação
- [x] Identificar os quatro repositórios KOVIAN.
- [x] Definir `kovian` como repositório central.
- [x] Definir destinos e regras arquiteturais.
- [ ] Confirmar que os quatro repositórios têm backups verificáveis.
- [ ] Fazer auditoria de histórico completo com Gitleaks/TruffleHog.

### Fase 1 — Segurança
- [x] Adicionar workflow Gitleaks em `kovian`.
- [x] Adicionar workflow Gitleaks em `kovian-fitness`.
- [ ] Adicionar e validar workflow em `kovian-finance` e `kovi-ai`.
- [ ] Habilitar Secret Scanning e Push Protection nas configurações de cada repositório, quando elegível.
- [ ] Confirmar rotação de credenciais potencialmente expostas no passado.
- [ ] Revisar secrets, variáveis, artifacts e logs de Actions.

### Fase 2 — Inventário técnico
- [ ] Mapear stacks, comandos de build/teste, deploys, variáveis de ambiente e dependências externas.
- [ ] Mapear migrations e bancos por produto.
- [ ] Identificar código realmente compartilhável.
- [ ] Identificar conflitos de nomes, licenças e arquivos duplicados.

### Fase 3 — Importação incremental
- [ ] Importar KOVIAN Fitness para `apps/fitness`.
- [ ] Validar pipeline e deploy independente de Fitness.
- [ ] Importar KOVIAN Finance para `apps/finance`.
- [ ] Validar pipeline e deploy independente de Finance.
- [ ] Importar KOVI AI para `apps/ai`.
- [ ] Validar pipeline e deploy independente de IA.
- [ ] Atualizar documentação, links e automações.

### Fase 4 — Governança
- [ ] Configurar CI por caminhos afetados (path filters).
- [ ] Adotar CODEOWNERS e regras de proteção de branch.
- [ ] Definir versionamento dos contratos compartilhados.
- [ ] Publicar matriz de ownership, deploy e dependências.
- [ ] Manter os repositórios antigos como espelhos read-only por um período de transição.

## Critérios para considerar a centralização concluída

- Todos os arquivos de código necessários estão importados e rastreáveis.
- Histórico de cada origem está preservado ou documentado.
- Testes e builds dos quatro produtos passam no monorepo.
- Cada produto mantém deploy independente.
- Nenhum segredo, dado de produção ou artefato gerado foi importado.
- Documentação e links externos apontam para o repositório central.
- Os repositórios antigos só serão arquivados após validação e autorização.

## Limitações operacionais desta etapa

A integração GitHub disponível nesta sessão permite ler e alterar arquivos, mas não oferece a operação de criação de repositório nem transferência completa de árvores Git entre repositórios. Portanto, esta etapa prepara a arquitetura e os controles; a importação real dos históricos exige execução Git em ambiente com acesso aos quatro remotes. Não declarar os produtos como migrados antes dessa validação.
