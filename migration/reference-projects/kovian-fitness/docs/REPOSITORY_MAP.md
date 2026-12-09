# Mapa da estrutura do repositório

## Visão geral
Plataforma full-stack de gestão fitness.

## Diretórios e arquivos principais
- `src/`: aplicação Java/Spring principal; `src/main` e `src/test`.
- `backend/`: serviços Python, migrations e testes auxiliares.
- `frontend/`: aplicação web, assets públicos, E2E e código React.
- `docs/`: arquitetura, domínio, segurança, decisões, QA e operação.
- `docker/`, `Dockerfile*`, `docker-compose.local.yml`: ambientes e containers.
- `.github/workflows/`: automação CI.
- `config/`, `scripts/`: configuração e utilitários.
- `pom.xml`, `.mvn/`, `mvnw*`: build Java/Maven.
- `railway.toml`, `vercel.json`: configuração de deploy.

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
