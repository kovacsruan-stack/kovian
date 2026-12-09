# Auditoria de duplicatas — KOVIAN

## Grupo confirmado por hash e limpeza aplicada

Os seguintes caminhos continham o mesmo blob:
- `public/kovian-logo.jpg`
- `public/logo.jpg`
- `src/assets/kovian-logo.jpg`

A varredura textual dos arquivos de aplicação, estilos, entrypoints, service worker, manifest e READMEs não encontrou consumidores para `public/logo.jpg` nem `src/assets/kovian-logo.jpg`. Os consumidores efetivos observados apontam para `/kovian-logo.jpg` em `index.html` e `src/components/KovianLogo.tsx`.

**Removidos com segurança após rastreamento:**
- `public/logo.jpg`
- `src/assets/kovian-logo.jpg`

**Mantido como caminho canônico:**
- `public/kovian-logo.jpg`

O manifesto PWA não referencia nenhum dos caminhos JPG; o ícone principal é um SVG separado. Os READMEs não referenciam as cópias removidas.

## Configurações repetidas

`package.json` na raiz e `apps/web/package.json` não são cópias equivalentes para manutenção: a raiz contém scripts de testes e CI usados pelos workflows, enquanto o pacote aninhado é uma configuração reduzida. Ambos permanecem.

`vite.config.ts` e `apps/web/vite.config.ts` também não são equivalentes: a configuração raiz inclui chunks manuais, host/proxy e exclusões de watch; a aninhada é simplificada. Ambos permanecem.

## Limpeza de configuração anterior

Uma ocorrência duplicada de `apps/web/.vite/` foi removida de `.gitignore`; a regra permanece uma vez.

## Validação pendente

A remoção não altera imports, pois os dois caminhos removidos não tinham referências textuais nos consumidores verificados. **Validação concluída:** o workflow [KOVIAN Platform Validation #1209](https://github.com/kovacsruan-stack/kovian/actions/runs/48314075234) foi concluído com sucesso após as remoções, incluindo validação de contratos, instalação de dependências, build de produção e testes de regressão.
