# Contexto central do ecossistema KOVIAN

Este documento é a referência permanente para decisões operacionais compartilhadas entre KOVI AI, KOVIAN Fitness e KOVIAN Finance.

## Decisão registrada: GitHub Actions indisponível

**O ecossistema não dispõe de GitHub Actions para seu fluxo de trabalho.** Não planejar o projeto em torno dessa ferramenta.

É proibido, salvo solicitação explícita posterior do usuário:
- sugerir GitHub Actions como solução;
- criar, alterar ou executar workflows para tentar habilitar CI/CD;
- investigar runners, minutos, billing ou permissões de Actions;
- usar falha/ausência de Actions como bloqueio para continuar o desenvolvimento;
- voltar a pedir ao usuário que habilite Actions.

Arquivos de workflow que já existam no GitHub são legado/documentação até que o usuário informe expressamente o contrário. A existência desses arquivos não significa que a ferramenta esteja disponível.

## Estratégia padrão sem custo

- Usar o ambiente local disponível para lint, typecheck, testes, build e validações de integração.
- Usar Git/GitHub para versionamento e revisão de código, não presumir CI remoto.
- Fazer QA manual no navegador quando a conexão estiver disponível; se não estiver, registrar a limitação e usar verificações alternativas.
- Preferir dependências gratuitas, serviços locais e tiers gratuitos efetivamente disponíveis.
- Não depender de créditos pagos de Vercel, Render ou serviços semelhantes para concluir o trabalho.
- Distinguir sempre: código versionado, build validado, deploy publicado e funcionamento confirmado em produção.

## Regra de continuidade

Antes de propor uma ferramenta ou fluxo, conferir este documento e o `AGENTS.md` do repositório. Não repetir decisões já registradas. Só alterar esta decisão quando o usuário solicitar explicitamente.
