# Auditoria de duplicatas — KOVIAN Fitness

## Arquivos de tradução

Há 28 pares idênticos entre `frontend/public/locales/{en,pt-BR}/` e `frontend/src/locales/{en,pt-BR}/`. A aplicação usa i18next e HTTP backend; os arquivos em public podem ser carregados por URL enquanto os de src podem servir a imports, testes ou builds. Preservar até rastrear a inicialização i18n e todas as referências.

## Logos e ícones

- `frontend/public/kovian-fitness-logo.svg` e `frontend/public/team-rk-logo.svg` são idênticos, mas representam nomes semânticos diferentes.
- `frontend/public/kovian-icon.svg`, `pwa-192.svg`, `pwa-512.svg` e `src/main/resources/static/app/icon.svg` têm o mesmo conteúdo; podem atender manifestos e contextos diferentes.

Preservar até validar os manifestos PWA, o HTML, o backend e o deploy.

## Decisão

Nenhum arquivo removido. Não consolidar migrations ou recursos estáticos do backend como parte desta limpeza.

## Rastreamento de consumo — traduções

A configuração `frontend/src/i18n/config.ts` usa `i18next-http-backend` com `loadPath: '/locales/{{lng}}/{{ns}}.json'`; portanto os arquivos em `frontend/public/locales` são recursos de runtime servidos por HTTP. Além disso, `frontend/src/test/locale-consistency.test.ts` lê diretamente `frontend/src/locales` via filesystem para validar a paridade de chaves entre idiomas. **As duas árvores têm consumidores distintos e ambas são necessárias.** Nenhum arquivo de tradução deve ser removido.

## Rastreamento de consumo — ícones

O HTML principal usa `/kovian-icon.svg` como favicon e `/pwa-192.svg` como Apple touch icon; o manifest PWA também pode apontar para os ícones próprios. Os nomes iguais em conteúdo não tornam os arquivos intercambiáveis sem revisar o manifest e os consumidores. Preservar todos os caminhos até a matriz completa de referências estar validada.
