# Auditoria de duplicatas — KOVI AI

## Bundles e arquivos estáticos

Há dezenas de pares JS/CSS com nomes hashados idênticos em `app/app/` e `public/app/assets/`. O Vite em `frontend/vite.config.ts` escreve o build em `../public/app`, e `public/app/index.html` referencia `/app/assets`. A árvore `app/app/` pode ser um espelho para outro ambiente de deploy; não remover sem inspecionar pipelines e configuração de hospedagem.

Também há duplicatas entre:
- `frontend/public/icon.svg` e `public/app/icon.svg`;
- `frontend/public/locales/en/common.json` e `public/app/locales/en/common.json`;
- `frontend/public/locales/pt-BR/common.json` e `public/app/locales/pt-BR/common.json`.

Esses arquivos podem ser fonte e cópia de distribuição. Preservar até validar build, deploy e consumidores.

## Relatórios typecheck

Os relatórios `artifacts/typecheck-*.txt` têm grupos de conteúdo idêntico. São candidatos a consolidação, mas podem constituir evidência de execuções distintas. Verificar referências em CI e documentos de handoff antes de arquivar/remover.

## Decisão

Nenhum asset ou relatório foi removido. A busca de código do GitHub não retornou resultados e não é prova suficiente de ausência de uso.

## Rastreamento de build e distribuição

`frontend/vite.config.ts` define `outDir: process.env.VERCEL ? 'dist' : '../public/app'` e `emptyOutDir: false`. `public/app/index.html` referencia os bundles sob `/app/assets`. Isso comprova que `public/app` é destino de distribuição para o modo não-Vercel; os arquivos idênticos em `app/app` parecem uma cópia de release, mas nenhum deploy/pipeline foi provado como consumidor ou não consumidor. Não remover nenhum dos lados até identificar os destinos de deploy e o processo que sincroniza `app/app`.

Os relatórios em `artifacts/typecheck-*.txt` não são cópias binárias idênticas entre si nesta auditoria. São logs históricos distintos; manter como evidência até definir política de retenção e verificar referências de handoff.
