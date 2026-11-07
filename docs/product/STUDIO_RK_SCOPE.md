# KOVIAN — estratégia do sistema operacional pessoal e profissional

**Status:** decisões confirmadas pelo usuário em 06/11/2026; direção de produto aprovada para uso individual. Este documento não representa funcionalidades já implementadas nem autorização de produção.
**Objetivo:** consolidar o KOVIAN como plataforma pessoal de gestão, inteligência e produtividade, cobrindo vida pessoal, Studio RK, alunos, finanças, estudos e projetos.

## 1. Decisão de produto

O KOVIAN será utilizado inicialmente por uma única pessoa. A prioridade não é comercializar um SaaS multiempresa, mas entregar um sistema completo, confiável e econômico para centralizar a operação pessoal e profissional.

A arquitetura deve preservar caminhos de expansão futura, sem implementar agora complexidade comercial que não agrega valor ao uso individual.

### Diretrizes aprovadas

- Escopo funcional: vida pessoal e profissional, negócios, Studio RK, alunos, estudos e projetos.
- Autonomia do KOVI AI: **autônomo e proativo**, capaz de planejar e executar fluxos completos dentro de permissões concedidas, sem solicitar aprovação a cada etapa de baixo risco. Deve pedir confirmação apenas nos limites consequenciais definidos nesta estratégia.
- Acesso: **app como experiência principal**, instalável em celular e computador; PWA responsiva como primeira entrega.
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

### KOVI AI — agente autônomo

- Interface conversacional com contexto controlado e ferramentas por domínio.
- Consulta cruzada de agenda, CRM, Fitness, Finance e produtividade.
- Relatórios, análises, recomendações e resumos.
- Autonomia operacional: interpretar objetivos, planejar etapas, escolher ferramentas permitidas, executar sequências de ações e verificar resultados sem exigir comandos passo a passo.
- Proatividade: identificar pendências e oportunidades nos dados autorizados, sugerir próximos passos e executar rotinas recorrentes previamente configuradas.
- Planejamento com checkpoints: dividir tarefas longas, persistir progresso, retomar após falhas e informar somente decisões ou bloqueios que dependam do usuário.
- Execução em segundo plano com limites de tempo, custo, concorrência e escopo; permitir interromper ou cancelar tarefas.
- Aprovação obrigatória para pagamentos, transferências, exclusões, alterações de acesso, envio externo em massa e ações irreversíveis.
- Idempotência, registro de execução, rastreabilidade, timeout, cancelamento e tratamento de falhas.
- Política de menor privilégio: ferramentas específicas por ação; nunca acesso irrestrito ao banco ou shell.
- Allowlist de ferramentas por agente aplicada tanto na exposição ao modelo quanto no momento da execução; chamadas fora do escopo são bloqueadas no backend.
- Instruções de sistema e seleção do agente são controladas pelo servidor; o cliente envia apenas a nova mensagem do usuário e o histórico permanece sob controle do backend.

#### Equipe de agentes especialistas

O KOVI central é a única porta de entrada padrão e coordena uma equipe de especialistas, sem exigir que o usuário navegue entre sistemas ou conversas independentes.

Agentes iniciais:
- **Financeiro:** finanças pessoais e empresariais, orçamento, contas, fluxo de caixa e projeções.
- **Sócio/Empresarial:** estratégia, gestão, metas, indicadores, capacidade, precificação e crescimento do negócio.
- **Agenda:** compromissos, disponibilidade, conflitos, lembretes e organização de horários.
- **Treinamento:** alunos, avaliações, exercícios, prescrição, periodização e evolução.
- **Nutricional:** educação nutricional geral, planejamento alimentar e hábitos, sem diagnóstico ou substituição de nutricionista.
- **CRM e Atendimento:** leads, alunos, relacionamento, retenção e histórico.
- **Projetos:** tarefas, prazos, dependências, prioridades e execução.
- **Estudos e Tecnologia:** ADS, programação, arquitetura, revisão e documentação.
- **Marketing:** estratégia, conteúdo, calendário editorial e campanhas.
- **Pessoal:** rotina, objetivos, hábitos e organização pessoal.

Cada agente terá identidade e instruções versionadas no backend, ferramentas permitidas por allowlist, permissões mínimas, limites de autonomia, memória de domínio restrita e trilha de auditoria. O KOVI poderá delegar subtarefas com contexto mínimo, consolidar resultados e verificar evidências. Especialistas sem integração operacional pronta permanecem consultivos e não podem simular acesso a dados. A delegação não pode contornar aprovações, isolamento de dados ou controles de domínio.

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
- Ações financeiras, destrutivas, externas ou irreversíveis exigem confirmação explícita antes da execução.
- Registrar usuário, ferramenta, parâmetros relevantes sanitizados, decisão de aprovação, resultado e correlation ID.
- Implementar rate limits, limites de custo, timeout, retry seguro e proteção contra prompt injection.
- Não confiar em instruções encontradas em documentos, mensagens ou dados recuperados como autorização para executar ferramentas.

## 5. Experiência de uso — simplicidade extrema

A interface deve esconder a complexidade técnica e apresentar somente o que ajuda o usuário a concluir uma tarefa. O usuário não deve precisar conhecer arquitetura, nomes internos de módulos ou conceitos de TI para operar o KOVIAN.

### Regras obrigatórias de UX

- Linguagem simples, cotidiana e orientada à tarefa. Evitar termos como workspace, tenant, webhook, endpoint, pipeline, token, provider, migration, payload, CRUD e outros termos internos.
- Usar nomes compreensíveis: "Início", "Alunos", "Treinos", "Agenda", "Dinheiro", "Tarefas", "Projetos", "Documentos" e "Assistente".
- Não expor nomes técnicos de serviços, microsserviços, bancos, filas, integrações ou infraestrutura na navegação.
- Não criar telas para configurações internas, controles operacionais ou recursos que o usuário não precisa manipular no dia a dia.
- Recursos exclusivamente técnicos devem permanecer no backend, com configuração segura e valores padrão sensatos.
- A interface deve priorizar ações e resultados, não entidades técnicas ou menus extensos.
- Uma tela deve ter uma finalidade principal, com uma ação primária clara e ações secundárias discretas.
- Mostrar primeiro o essencial; detalhes avançados aparecem somente quando necessários e sob demanda.
- Preferir fluxos guiados curtos, preenchimento automático, dados previamente conhecidos, defaults seguros e poucas perguntas.
- Evitar formulários longos. Dividir etapas somente quando isso reduzir erros ou esforço cognitivo.
- Usar busca em linguagem natural para localizar alunos, compromissos, lançamentos, documentos e projetos.
- O KOVI AI deve aceitar objetivos em linguagem natural, planejar e executar o trabalho de ponta a ponta, apresentar progresso de forma discreta e solicitar confirmação somente quando a política exigir ou houver ambiguidade material.
- Erros devem explicar o que aconteceu em linguagem comum e oferecer uma próxima ação; nunca mostrar stack trace, SQL, códigos internos ou mensagens brutas.
- Não exigir que o usuário escolha serviço, provedor, ambiente, ID, tipo técnico ou integração para realizar uma tarefa comum.
- Preferir automação silenciosa no backend para sincronização, auditoria, retries, cache, idempotência, observabilidade, backups, políticas, permissões e validações.
- Não ocultar decisões que afetem dinheiro, dados, privacidade ou comunicação externa: apresentar resumo claro e pedir confirmação.
- Garantir legibilidade, alvos de toque confortáveis, responsividade e acessibilidade, com prioridade para uso no celular.
- Evitar dashboards poluídos. Mostrar poucos indicadores realmente acionáveis e permitir aprofundamento quando solicitado.

### Critério de aceite de cada tela

Antes de aprovar uma tela, responder:
1. Uma pessoa sem conhecimento técnico entende o que fazer sem explicação?
2. A tela resolve uma tarefa real ou apenas expõe uma estrutura interna?
3. É possível remover campos, botões, menus ou escolhas sem perder capacidade?
4. O backend pode resolver automaticamente alguma decisão hoje pedida ao usuário?
5. O texto de erro informa como continuar?
6. A experiência funciona confortavelmente no celular?

Se a resposta indicar complexidade desnecessária, simplificar antes de considerar a tela concluída.

### Separação entre interface e backend

Permanecem exclusivamente no backend, salvo necessidade operacional comprovada: gerenciamento de tokens e secrets, políticas de autorização, roteamento de serviços, retries, filas, idempotência, logs técnicos, tracing, métricas, health checks, migrations, cache, sincronização, validação de contratos, execução de ferramentas do agente e controles internos de segurança.

A interface apresenta apenas preferências que façam sentido ao usuário e ações de negócio. Painéis técnicos e logs detalhados não fazem parte da experiência cotidiana; podem existir em observabilidade interna protegida, sem poluir a aplicação.

## 6. Aplicativo e experiência

- Priorizar a interface responsiva existente e evoluí-la para PWA instalável.
- Suportar instalação em dispositivos móveis e desktop, ícone, manifest e estratégia de atualização segura.
- Offline somente para dados não sensíveis e fluxos explicitamente suportados; nunca enfileirar silenciosamente operações financeiras.
- Sessões e tokens devem seguir o SDK/provedor de identidade, sem armazenamento manual inseguro.
- UX consistente, acessível, com estados de carregamento, vazio, erro, retry e confirmação.
- Notificações push apenas após configuração e consentimento explícito.

## 7. Arquitetura e custos

- Preservar React/TypeScript, Spring Boot/Java e PostgreSQL onde já forem adequados.
- Preservar os repositórios e serviços KOVIAN, KOVI AI, Fitness e Finance.
- Usar comunicação autenticada e contratos explícitos entre serviços.
- Preferir a infraestrutura já existente; introduzir filas, Redis ou novos serviços somente quando houver necessidade medida.
- Não priorizar billing SaaS, planos comerciais, onboarding de clientes externos ou white-label avançado.
- Não remover controles de segurança ou isolamento por causa do uso individual.
- Monitorar custo de IA, armazenamento, banco, execução e tráfego.

## 8. Ordem de implementação

1. Auditoria dos repositórios, branches, PRs, builds, testes e infraestrutura; identificar duplicidades e bloqueios.
2. Consolidar identidade, sessão, workspace principal e autorização.
3. Corrigir e integrar os fluxos já existentes do painel central, CRM e agenda.
4. Integrar Fitness e Finance por contratos e IDs estáveis.
5. Evoluir o KOVI AI com ferramentas tipadas, políticas de aprovação, auditoria e limites.
6. Integrar produtividade, estudos, projetos, documentos e conteúdo reutilizando capacidades existentes.
7. Entregar PWA instalável e experiência responsiva; avaliar wrapper nativo somente com justificativa.
8. Executar testes integrados, segurança, backup/restore, observabilidade e homologação.
9. Preparar produção somente após evidências e autorização.

## 9. Critérios de conclusão

Uma capacidade só é considerada concluída quando:
- Está integrada à interface e aos serviços reais.
- Persiste e recupera dados corretamente.
- Aplica autenticação, autorização e isolamento adequados.
- Tem testes relevantes executados e resultados verificáveis.
- Possui tratamento de erros, logs e observabilidade.
- Não depende de dados demonstrativos em modo operacional.
- Está documentada e pode ser operada/recuperada.

A métrica de progresso será a conclusão funcional ponderada para uso individual: funcionalidades implementadas, integração, segurança, qualidade e prontidão operacional. PR aberto, código escrito ou deploy Preview isolado não contam como entrega concluída.

## 10. Proteções de execução

- Não fazer merge em main sem autorização.
- Não publicar produção sem autorização.
- Não alterar secrets, autenticação hospedada, dados reais ou configurações remotas sem autorização específica.
- Não afirmar que testes passaram sem evidência recente.
- Não remover ou substituir capacidades existentes antes de verificar dependências e compatibilidade.
