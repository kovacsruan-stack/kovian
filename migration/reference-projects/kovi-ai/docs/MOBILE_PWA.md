# KOVI AI Mobile/PWA

KOVI AI possui uma superfície móvel independente em `/app/`, servida pelo próprio backend.

A tela inicial valida `/health`. A camada de chat continua protegida por Bearer token e contexto de workspace; nenhum segredo é embutido no bundle público.

## Instalação

Com HTTPS ativo, abra `/app/` no celular e use Adicionar à Tela de Início. O service worker usa cache mínimo e não intercepta APIs de mutação.
