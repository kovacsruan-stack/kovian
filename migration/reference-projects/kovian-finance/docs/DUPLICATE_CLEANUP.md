# Auditoria de duplicatas — KOVIAN Finance

## Ícones

Mesmo conteúdo em:
- `frontend/public/kovian-finance-icon.svg`
- `src/main/resources/static/app/icon.svg`
- `src/main/resources/static/app/kovian-finance-icon.svg`

A localização sugere consumidores distintos (frontend e recursos estáticos do backend). Preservar até conferir HTML, manifests PWA e pipeline de publicação.

## Bundles

`src/main/resources/static/app/assets/index-BjOhlub7.js` e `index-PccrkwVH.js` têm conteúdo idêntico apesar dos nomes hashados diferentes. Não remover até conferir referências em HTML, manifestos, service worker e deploy.

## Decisão

Nenhum arquivo removido. A confirmação por hash não identifica o consumidor nem determina qual nome é canônico.

## Rastreamento de consumo

O HTML servido pelo backend em `src/main/resources/static/app/index.html` aponta para `/app/kovian-finance-icon.svg` e para o bundle atual `/app/assets/index-DAACrcoz.js`. O HTML de desenvolvimento/build do frontend é outro entrypoint (`frontend/index.html`) e o build sai em `frontend/dist`; Netlify e Vercel publicam esse contexto separadamente. O backend Spring Boot mantém uma distribuição estática própria. Portanto, os ícones em `frontend/public` e `src/main/resources/static/app` pertencem a pipelines distintos.

O par de bundles duplicados por hash inclui um bundle antigo não referenciado pelo HTML atual. Ainda assim, não remover nesta etapa: o service worker faz cache runtime de recursos same-origin, e clientes com HTML antigo já armazenado podem depender de chunks antigos. A remoção exige uma política explícita de expiração/cache e validação do deploy, não apenas ausência no HTML atual.
