# KOVIAN Fitness — Auditoria e escopo MVP

> Estado: auditoria estática da aplicação React, rotas e navegação por papel. Nenhuma rota, dado, módulo ou integração foi apagado nesta etapa. Não usar GitHub Actions; validar localmente.

## Objetivo do MVP
Permitir que clientes acompanhem seus treinos e que profissionais gerenciem alunos, prescrições e agenda, com autenticação e permissões preservadas.

## Navegação principal observada
### Cliente
- Dashboard
- Treinos
- Agenda
- Progresso

Área de conta/secundária inclui mensagens, notificações, planos/matrículas, nutrição, treinadores, perfil e configurações.

### Personal/Trainer
- Dashboard
- Agenda
- Alunos
- Treinos

A área “Mais” contém avaliações, central de atenção, tarefas, relacionamento, mensagens, gestão, financeiro, analytics, conteúdo, automações e conta.

### Administrador
- Dashboard
- Agenda
- Alunos
- Financeiro

A área “Mais” contém centro profissional, analytics, automações, planos, exercícios, alimentos, base de conhecimento, notificações, comunicações, administração, marca e conta.

## Decisão MVP
### Manter como fluxos principais
- Login, cadastro/verificação/recuperação de conta conforme os fluxos existentes
- Dashboard por papel
- Cadastro/consulta de alunos
- Prescrição e execução de treinos
- Agenda/sessões
- Progresso e avaliações necessárias
- Perfil, permissões e logout

### Manter em “Mais”/área secundária
- Financeiro, matrículas/planos e contratos
- Mensagens e notificações
- Gestão, relatórios e analytics
- Biblioteca de exercícios/alimentos
- Automações, conteúdo, gamificação, wearables e recursos de IA
- Administração e personalização de marca

Essas áreas não devem ser excluídas apenas por estarem fora do MVP. A exposição deve depender do papel e de uso confirmado.

## Segurança e dados — não remover
- Autenticação, autorização por papel e rotas protegidas
- Isolamento entre clientes, profissionais e unidades de negócio
- Persistência de alunos, treinos, avaliações, pagamentos e histórico
- Validação de formulários, tratamento de erros e trilhas de auditoria para ações sensíveis
- Controles de evidência/segurança de recursos de câmera, pose e recomendações de IA

## Auditoria de botões e ações
Verificar cada ação por papel: criar/editar aluno, criar/atribuir treino, registrar sessão, salvar avaliação, alterar unidade, gerir cobrança e sair. Não remover ações sem confirmar handler, API, autorização e testes. Evitar botões visíveis que não executam operação real.

## Módulos e dependências
A aplicação possui grande superfície de páginas e componentes, incluindo componentes de Student 360, IA, operações profissionais, comunicação e gestão. Antes de excluir arquivos, pesquisar imports dinâmicos, rotas lazy, permissões, chamadas de API, testes, traduções e deep links. Para MVP, preferir reduzir exposição na navegação e postergar telas não essenciais.

## Validação local exigida
- `npm ci` (diretório `frontend`)
- `npm run lint`
- `npm test -- --run`
- `npm run build`
- QA por papel: cliente, treinador e administrador
- QA mobile: menu, navegação, formulários e fluxos de treino
- Validar backend, banco e autorização; frontend compilado não comprova persistência ou segurança

## Limitações desta auditoria
O inventário de rotas e navegação foi lido estaticamente. Não foi executada uma sessão autenticada para cada papel nesta etapa. Nenhum recurso foi removido nem dado alterado.
