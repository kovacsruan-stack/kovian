# KOVIAN Gestão

Aplicação web administrativa do ecossistema KOVIAN para gestão de alunos, modalidades, aulas, pagamentos e relatórios.

## Estrutura
- `src/`: interface React + TypeScript e estilos responsivos.
- `backend/`: rotas da API e suporte a eventos realtime do AppDeploy.
- `tests/tests.json`: cenários de QA.
- `appdeploy.auth-login.json`: configuração do login Google.
- `manifest.webmanifest` e `kovian-icon.svg`: recursos PWA.

## Desenvolvimento
O projeto usa Vite, React e TypeScript. A execução local requer Node.js e as dependências listadas em `package.json`, além do SDK do AppDeploy para autenticação/API. Os serviços de backend e banco de dados dependem do ambiente AppDeploy configurado.

## Dados e segurança
- Dados reais de alunos, pagamentos e aulas não devem ser versionados no Git.
- Segredos, tokens, credenciais e bancos de produção ficam fora do repositório.
- O backend restringe o acesso administrativo ao e-mail autorizado e protege as rotas de dados.
- Para restaurar ou migrar dados, use os recursos administrativos/exportações da aplicação; não inclua dados pessoais neste diretório.

## Fonte e publicação
Este diretório contém uma cópia versionada do snapshot de código do AppDeploy. Alterações no GitHub não publicam automaticamente o aplicativo; a publicação online é uma etapa separada.
