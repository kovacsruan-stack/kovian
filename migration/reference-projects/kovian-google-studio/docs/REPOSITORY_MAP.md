# Mapa da estrutura do repositório

## Visão geral
Workspace de especificações e contratos do ecossistema KOVIAN.

## Diretórios e arquivos principais
- `apps/web/`: aplicação web/workspace; validar relação com configuração da raiz antes de alterações.
- `products/`: documentação e escopo por produto.
- `contracts/`: schemas e eventos.
- `registry/`: registros e contratos catalogados.
- `integrations/`: definições de integrações.
- `governance/`, `roadmap/`: governança e planejamento.
- `src/`: código compartilhado/configuração da workspace.
- `tests/`: validações e testes.
- `docs/`: documentação, auditorias e decisões.
- `package.json`, `vite.config.ts`, `tsconfig.json`: configuração de workspace; não assumir duplicidade entre raiz e apps/web.

## Como navegar
1. Comece pelo README principal e escolha a versão em português ou inglês.
2. Leia os índices em [português](README.md) e [inglês](README.en.md).
3. Leia as [instruções para agentes e colaboradores](../AGENTS.md).
4. Antes de alterar código, consulte status, arquitetura, decisões e segurança.
5. Confirme os comandos no manifesto real antes de executar.

## Regras de manutenção
- Esta página descreve a árvore observada; não substitui manifests, código ou configuração de deploy.
- Um diretório pode conter submódulos independentes. Consulte READMEs e manifests antes de mover arquivos.
- Não remova arquivos com hash idêntico sem rastrear consumidores em imports, HTML, CSS, manifests, CI, Docker, deploy e runtime.
- Preserve migrations aplicadas, contratos públicos, fixtures sintéticas necessárias e arquivos exigidos por ferramentas.
- Atualize este mapa quando diretórios ou responsabilidades mudarem.

## Estado da auditoria
Mapa baseado na árvore recursiva da branch main em 2026-12-09. Nenhum código foi movido ou excluído por esta documentação.
