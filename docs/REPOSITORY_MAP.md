# Mapa de diretórios — KOVIAN

## Papel do repositório
Aplicação e componentes da plataforma de gestão KOVIAN. Não confundir com `kovian-google-studio`, que mantém documentação, contratos e registros do ecossistema.

## Estrutura observada na branch main

| Caminho | Responsabilidade |
|---|---|
| `apps/api/` | Serviço de API Java/Spring, Docker e configuração de execução |
| `apps/web/` | Aplicação web Vite/React em workspace próprio |
| `packages/kovian-domain/` | Pacote de domínio compartilhado |
| `products/` | Produtos e verticais do ecossistema |
| `contracts/` | Contratos e definições compartilhadas |
| `integrations/` | Integrações externas e adaptadores |
| `runtime/` | Componentes de runtime |
| `registry/` | Registros e catálogos |
| `governance/` | Governança, políticas e controles |
| `roadmap/` | Planejamento e evolução |
| `deploy/` | Arquivos auxiliares de implantação |
| `scripts/` | Automação de desenvolvimento e manutenção |
| `tests/` | Testes e validações |
| `src/` | Código da aplicação na raiz Vite |
| `public/` | Recursos estáticos públicos |
| `docs/` | Documentação, arquitetura, auditorias e segurança |
| `.github/workflows/` | CI e validações automatizadas |

## Pontos de entrada

- [README principal](../README.md)
- [Instruções para agentes](../AGENTS.md)
- [Índice documental](README.md)
- [Status do projeto](PROJECT_STATUS.md)
- [Desenvolvimento local](LOCAL_DEVELOPMENT.md)
- [Arquitetura do produto](KOVIAN_PRODUCT_PLATFORM_ARCHITECTURE.md)

## Cuidados para reorganização

1. A raiz possui um Vite config/package e `apps/web/` possui configuração própria. Não remover um dos dois sem mapear scripts, lockfile, deploy e workflows.
2. O backend tem Dockerfile e Maven POM próprios; preserve o contexto de build e os caminhos relativos.
3. Pacotes em `packages/`, contratos e registros podem ser consumidos por mais de um app.
4. Assets duplicados entre `public/` e `src/assets/` só podem ser consolidados após rastrear HTML, imports, CSS e manifests. A duplicata `src/assets/kovian-logo.jpg` foi removida após rastreamento; o caminho canônico é `public/kovian-logo.jpg`.
5. `.aistudio/` contém arquivos gerados/temporários rastreados; não remover em lote sem verificar se guardam contexto necessário.

## Regra de manutenção
Ao criar ou mover uma pasta de primeiro nível, atualize esta tabela, os READMEs e os workflows que dependem do caminho.

## Descrições complementares

- [Guia de diretórios](REPOSITORY_DIRECTORY_GUIDE.md) — finalidade das pastas principais e dos subdiretórios funcionais.
- [Catálogo de arquivos da raiz](ROOT_FILE_CATALOG.md) — descrição dos arquivos de configuração e entrada da raiz.
- As áreas funcionais mantêm READMEs locais bilíngues com finalidade, conteúdo e cuidados de manutenção.
