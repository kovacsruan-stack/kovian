# Mapa da estrutura do repositório

## Visão geral
Sistema de gestão financeira e módulos relacionados.

## Diretórios e arquivos principais
- `src/`: aplicação Java/Spring principal e testes.
- `backend/`: serviços auxiliares, migrations e testes.
- `frontend/`: interface web e E2E.
- `kovian-gestao/`: módulo/produto relacionado, com backend, src e testes próprios.
- `docs/`: arquitetura, decisões e documentação superpowers.
- `config/`, `scripts/`: configuração e automação.
- `pom.xml`, `.mvn/`, `mvnw*`: build Java/Maven.
- `Dockerfile*`, `docker-compose.local.yml`, `railway.toml`, `netlify.toml`, `vercel.json`: ambientes e deploy.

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
