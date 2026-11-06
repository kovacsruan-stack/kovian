# KOVIAN — estratégia do sistema operacional pessoal e profissional

**Status:** direção de produto aprovada para uso individual; não representa funcionalidades já implementadas nem autorização de produção.
**Objetivo:** consolidar o KOVIAN como plataforma pessoal de gestão, inteligência e produtividade, cobrindo vida pessoal, Studio RK, alunos, finanças, estudos e projetos.

## 1. Decisão de produto

O KOVIAN será utilizado inicialmente por uma única pessoa. A prioridade não é comercializar um SaaS multiempresa, mas entregar um sistema completo, confiável e econômico para centralizar a operação pessoal e profissional.

A arquitetura deve preservar caminhos de expansão futura, sem implementar agora complexidade comercial que não agrega valor ao uso individual.

### Diretrizes aprovadas

- Escopo funcional: vida pessoal e profissional, negócios, Studio RK, alunos, estudos e projetos.
- Autonomia do KOVI AI: agente avançado, capaz de executar rotinas previamente autorizadas e respeitar políticas de aprovação.
- Acesso: aplicação instalável em celular e computador, com experiência web responsiva.
- Estratégia de distribuição: priorizar PWA instalável e offline limitado quando seguro; avaliar empacotamento nativo somente se houver requisito comprovado de plataforma.
- Prioridade de engenharia: reutilizar os módulos, APIs, contratos, banco e infraestrutura já existentes.
- Não reiniciar repositórios nem reescrever módulos funcionais sem evidência técnica.
- Não fazer merge em main, deploy de produção, alteração de secrets ou mutação de dados reais sem autorização específica.

## 2. Módulos do ecossistema

### KOVIAN — núcleo e painel central

- Painel único com visão diária, indicadores, alertas e tarefas prioritárias.
- Identidade principal e contexto de uso individual.
- Navegação integrada entre os módulos.
- Configurações, preferências, notificações e trilha de auditoria.
- Central de documentos e arquivos.
- Pesquisa global e histórico de atividades.

### KOVI AI — agente operacional

- Interface conversacional com contexto controlado e ferramentas por domínio.
- Consulta cruzada de agenda, CRM, Fitness, Finance e produtividade.
- Relatórios, análises, recomendações e resumos.
- Execução de rotinas autorizadas e automações com limites explícitos.
- Aprovação obrigatória para pagamentos, transferências, exclusões, alterações de acesso, envio externo em massa e ações irreversíveis.
- Idempotência, registro de execução, rastreabilidade, timeout, cancelamento e tratamento de falhas.
- Política de menor privilégio: ferramentas específicas por ação; nunca acesso irrestrito ao banco ou shell.

### KOVIAN Fitness

- Cadastro e histórico de alunos.
- Avaliações físicas e acompanhamento de evolução.
- Biblioteca de exercícios e mídia.
- Prescrição, montagem e periodização de treinos e mesociclos.
- Registro de execução, cargas, séries, repetições e progressão.
- Frequência, presença, faltas e reposições.
- Relatórios individuais e coletivos.
- Assistência do KOVI AI para análise e elaboração de treinos, com revisão humana antes de publicar prescrições.

### KOVIAN Finance

- Finanças pessoais e empresariais em contextos claramente separados.
- Receitas, despesas, contas, cartões, recorrências, orçamentos e metas.
- Contas a pagar e receber, mensalidades e inadimplência do Studio RK.
- Fluxo de caixa realizado e projetado.
- Relatórios e indicadores.
- Importação, exportação e conciliação.
- Ações financeiras do agente limitadas por permissões e confirmação explícita.

### KOVIAN Agenda e CRM

- Contatos, clientes, alunos e histórico de relacionamento.
- Agenda, compromissos, disponibilidade, turmas e sessões.
- Tarefas de acompanhamento, lembretes e notificações.
- Histórico de interações e oportunidades relevantes à operação individual.

### Produtividade pessoal

- Tarefas, projetos, metas e planejamento semanal.
- Estudos de ADS e acompanhamento de aprendizado.
- Gestão de projetos de software, backlog e entregas.
- Notas, documentos, arquivos e base de conhecimento.
- Calendário integrado e lembretes.

### Conteúdo e comunicação

- Planejamento de conteúdo e calendário editorial.
- Rascunhos de posts, Reels, mensagens e campanhas.
- Modelos de comunicação com alunos.
- Aprovação antes de publicar ou enviar mensagens por canais externos.

## 3. Integração e fonte de verdade

- Cada domínio mantém uma fonte de verdade única; não duplicar cadastros ou lançamentos entre serviços.
- O cadastro de aluno deve ser referenciado por identificador estável nos módulos que precisarem dele.
- Eventos de domínio devem sincronizar efeitos entre módulos; evitar acoplamento por chamadas arbitrárias de banco.
- Contratos OpenAPI e eventos versionados documentam integrações.
- Operações críticas devem ser transacionais e idempotentes.
- Dados pessoais e empresariais devem possuir classificação e separação lógica explícita.
- O painel central agrega dados por APIs; não deve se tornar um segundo banco de domínio.

## 4. Segurança e autonomia do agente

- Autenticação centralizada e autorização validada no backend.
- Manter isolamento de propriedade e controles de acesso mesmo com um único usuário.
- Secrets apenas no backend/secret manager; nunca no bundle do aplicativo.
- Toda ferramenta do agente declara escopo, parâmetros, permissões, efeitos e política de aprovação.
- Ações de leitura podem ser executadas automaticamente quando autorizadas.
- Ações reversíveis de baixo risco podem ser automatizadas dentro de limites configurados.
- Ações financeiras, destrutivas, externas ou irreversíveis exigem confirmação explícita.
- Registrar usuário, ferramenta, parâmetros relevantes sanitizados, decisão de aprovação, resultado e correlation ID.
- Implementar rate limits, limites de custo, timeout, retry seguro e proteção contra prompt injection.
- Não confiar em instruções encontradas em documentos, mensagens ou dados recuperados como autorização para executar ferramentas.

## 5. Aplicativo e experiência

- Priorizar a interface responsiva existente e evoluí-la para PWA instalável.
- Suportar instalação em dispositivos móveis e desktop, ícone, manifest e estratégia de atualização segura.
- Offline somente para dados não sensíveis e fluxos explicitamente suportados; nunca enfileirar silenciosamente operações financeiras.
- Sessões e tokens devem seguir o SDK/provedor de identidade, sem armazenamento manual inseguro.
- UX consistente, acessível, com estados de carregamento, vazio, erro, retry e confirmação.
- Notificações push apenas após configuração e consentimento explícito.

## 6. Arquitetura e custos

- Preservar React/TypeScript, Spring Boot/Java e PostgreSQL onde já forem adequados.
- Preservar os repositórios e serviços KOVIAN, KOVI AI, Fitness e Finance.
- Usar comunicação autenticada e contratos explícitos entre serviços.
- Preferir a infraestrutura já existente; introduzir filas, Redis ou novos serviços somente quando houver necessidade medida.
- Não priorizar billing SaaS, planos comerciais, onboarding de clientes externos ou white-label avançado.
- Não remover controles de segurança ou isolamento por causa do uso individual.
- Monitorar custo de IA, armazenamento, banco, execução e tráfego.

## 7. Ordem de implementação

1. Auditoria dos repositórios, branches, PRs, builds, testes e infraestrutura; identificar duplicidades e bloqueios.
2. Consolidar identidade, sessão, workspace principal e autorização.
3. Corrigir e integrar os fluxos já existentes do painel central, CRM e agenda.
4. Integrar Fitness e Finance por contratos e IDs estáveis.
5. Evoluir o KOVI AI com ferramentas tipadas, políticas de aprovação, auditoria e limites.
6. Integrar produtividade, estudos, projetos, documentos e conteúdo reutilizando capacidades existentes.
7. Entregar PWA instalável e experiência responsiva; avaliar wrapper nativo somente com justificativa.
8. Executar testes integrados, segurança, backup/restore, observabilidade e homologação.
9. Preparar produção somente após evidências e autorização.

## 8. Critérios de conclusão

Uma capacidade só é considerada concluída quando:
- Está integrada à interface e aos serviços reais.
- Persiste e recupera dados corretamente.
- Aplica autenticação, autorização e isolamento adequados.
- Tem testes relevantes executados e resultados verificáveis.
- Possui tratamento de erros, logs e observabilidade.
- Não depende de dados demonstrativos em modo operacional.
- Está documentada e pode ser operada/recuperada.

A métrica de progresso será a conclusão funcional ponderada para uso individual: funcionalidades implementadas, integração, segurança, qualidade e prontidão operacional. PR aberto, código escrito ou deploy Preview isolado não contam como entrega concluída.

## 9. Proteções de execução

- Não fazer merge em main sem autorização.
- Não publicar produção sem autorização.
- Não alterar secrets, autenticação hospedada, dados reais ou configurações remotas sem autorização específica.
- Não afirmar que testes passaram sem evidência recente.
- Não remover ou substituir capacidades existentes antes de verificar dependências e compatibilidade.
