# KOVI-AI — Auditoria e escopo MVP

> Estado: auditoria estática do código na branch `main`. Nenhuma rota, dado, módulo ou integração foi apagado nesta etapa. Não usar GitHub Actions; validar localmente.

## Objetivo do MVP
Entregar um assistente de IA utilizável com conversa, histórico e navegação clara, mantendo as proteções de segurança, governança, limites de custo e tratamento de falhas existentes.

## Superfície principal observada
- Visão geral (`/`)
- Conversa (`/chat`), com nova conversa, histórico, envio e nova tentativa
- Projetos (`/projects`)
- Navegação secundária recolhida por padrão: código, desenvolvimento, pesquisa, automações e configurações
- Atalhos de ecossistema para Fitness e Finance quando as URLs estão configuradas/disponíveis

## Decisão MVP
### Manter visível
- Conversa e histórico
- Nova conversa
- Visão geral e projetos
- Busca/navegação e seletor de idioma
- Indicadores básicos de disponibilidade e erros recuperáveis

### Manter disponível, mas fora do foco principal
- Código, desenvolvimento, pesquisa, automações e configurações
- Recursos de agentes, projetos e integrações que já estejam ligados aos fluxos existentes

### Adiar da experiência principal
- Expor todos os controles de orquestração, autonomia, integrações e governança ao usuário casual
- Criar novas telas para métricas ou configurações que possam ficar em áreas avançadas
- Novos provedores, integrações e funcionalidades experimentais antes do fluxo de conversa estar estável

## Segurança e dados — não remover
- Autenticação/sessão e limites de acesso
- Aprovações para operações sensíveis
- Proteção de chaves e segredos
- Limites de uso/custo, validação de entradas e auditoria
- Isolamento de execução/sandbox e controles de ferramentas
- Persistência de conversas/projetos e tratamento explícito de falhas

## Auditoria de botões e ações
Manter apenas ações com comportamento real. Antes de remover qualquer botão, verificar handlers, chamadas de API, testes e referências. Estados de carregamento, erro, retry e confirmação não são decoração: preservar.

## Módulos e dependências
Não apagar módulos de backend por parecerem “avançados”. Mapear referências, rotas, registros de ferramentas, injeção de dependências e testes antes de considerar remoção. Preferir desativar exposição na navegação ou atrás de configuração a excluir código.

## Validação local exigida
- `npm ci` (diretório `frontend`)
- `npm run lint`
- `npm test -- --run`
- `npm run build`
- QA manual de conversa, histórico, projetos, navegação mobile, idioma e estados de erro
- Verificar separadamente API/backend e persistência; build do frontend não comprova esses fluxos

## Limitações desta auditoria
Esta é uma auditoria estática do inventário e dos pontos de entrada, não uma prova de que todos os fluxos funcionam em produção. Não foram removidos dados, rotas ou funcionalidades. A próxima fase deve medir uso real e cobertura de dependências antes de desativar módulos.
