# Mapa da estrutura do repositório

## Visão geral
Ecossistema de IA e serviços de orquestração.

## Diretórios e arquivos principais
- `src/`: camadas de domínio, aplicação, providers, tools, permissões e infraestrutura.
- `backend/`: API/serviços Python, migrations e testes.
- `frontend/`: UI web e testes E2E.
- `app/` e `public/`: artefatos/bundles distribuídos; não presumir duplicação removível.
- `supabase/`: migrations e recursos Supabase.
- `config/`: integrações e validações.
- `tests/`: testes e fixtures.
- `artifacts/`: evidências e relatórios; revisar validade antes de arquivar.
- `scripts/`, `templates/`, `.github/`: automação, templates e CI.

## Como navegar
1. Comece pelo README principal e escolha a versão em português ou inglês.
2. Leia [o índice de documentação](README.md) e o [índice em inglês](README.en.md).
3. Leia as instruções para agentes e colaboradores em [AGENTS.md](../AGENTS.md).
4. Antes de alterar código, consulte status, arquitetura, decisões e segurança.
5. Use os comandos do AGENTS.md e confirme os scripts no manifesto real.

## Regras de manutenção
- Esta página descreve a árvore observada; não substitui manifests, código ou configuração de deploy.
- Um diretório pode conter submódulos independentes. Consulte seus READMEs e manifests antes de mover arquivos.
- Não remova arquivos com hash idêntico sem rastrear consumidores em imports, HTML, CSS, manifests, CI, Docker, deploy e runtime.
- Preserve migrations aplicadas, contratos públicos, fixtures sintéticas necessárias e arquivos exigidos por ferramentas.
- Atualize este mapa quando diretórios ou responsabilidades mudarem.

## Estado da auditoria
Mapa gerado a partir da árvore recursiva da branch main em 2026-12-09. Não houve movimentação de código nem exclusão de arquivos como parte desta documentação.
