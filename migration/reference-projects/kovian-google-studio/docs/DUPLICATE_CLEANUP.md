# Auditoria de duplicatas — KOVIAN Google Studio

## Configurações idênticas

- `package.json` e `apps/web/package.json`;
- `vite.config.ts` e `apps/web/vite.config.ts`.

O conteúdo é idêntico, mas a duplicação pode permitir execução tanto na raiz quanto no workspace web. Antes de consolidar, verificar lockfiles, scripts, workflows, comandos documentados e configuração do deploy.

## Decisão

Preservar ambos os contextos até comprovar que apenas um é utilizado. Nenhum arquivo removido.

## Decisão após inspeção de configuração

Embora os dois pares sejam idênticos por hash, os workflows de CI do repositório e as configurações de execução devem ser tratados como possíveis consumidores de contexto raiz ou workspace. A árvore contém entrypoint `index.html` na raiz e uma aplicação em `apps/web`; sem confirmar o diretório de trabalho de cada pipeline de deploy, não é seguro apagar o par aninhado. Nenhuma configuração foi removida.
