# Auditoria de duplicatas — KOVIAN

## Grupo confirmado por hash

- `public/kovian-logo.jpg`
- `public/logo.jpg`
- `src/assets/kovian-logo.jpg`

Os três caminhos têm conteúdo binário idêntico. O HTML raiz e `src/components/KovianLogo.tsx` apontam para `/kovian-logo.jpg`, que é o caminho público canônico observado. Os outros dois caminhos permanecem preservados até que a busca de referências seja concluída em todo o código, estilos, scripts, documentação e deploy.

## Configurações repetidas

`package.json` na raiz e `apps/web/package.json` são idênticos. O entrypoint Vite observado está na raiz. Não remover a configuração aninhada sem validar todos os workflows, Dockerfiles, deploys e instruções de execução.

## Limpeza concluída

Uma ocorrência duplicada de `apps/web/.vite/` foi removida de `.gitignore`; a regra permanece uma vez.

## Critério para remoção

Só remover depois de provar ausência de referências e executar build/testes aplicáveis. A busca de código retornou vazia e incompleta, portanto não foi considerada prova de ausência de uso.