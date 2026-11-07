# KOVIAN — plano de implementação do sistema operacional pessoal

**Status:** plano técnico atualizado conforme decisões confirmadas em 06/11/2026: KOVI AI autônomo, alcance completo e acesso prioritário por app instalável. Funcionalidades só são consideradas concluídas após integração e testes.
**Base:** preservar código, serviços e infraestrutura existentes; trabalhar em branches e PRs, sem merge ou deploy de produção.
**Objetivo:** entregar um aplicativo integrado para administrar vida pessoal e profissional, Studio RK, alunos, treinamentos, finanças, agenda, estudos e projetos, com KOVI AI avançado.

## 1. Decisões de escopo

### Incluído

1. Núcleo KOVIAN: painel central, navegação, identidade, preferências, notificações, pesquisa e auditoria.
2. CRM e agenda: contatos, alunos, compromissos, sessões, disponibilidade e histórico.
3. Fitness: alunos, avaliações, biblioteca, treinos, mesociclos, execução, progressão, frequência e relatórios.
4. Finance: finanças pessoais e empresariais separadas, receitas, despesas, contas, cartões, recorrências, orçamento, metas, fluxo de caixa, mensalidades e inadimplência.
5. KOVI AI: agente autônomo e proativo para consultas entre domínios, planejamento, execução multi-etapas, rotinas recorrentes, relatórios e recomendações.
6. Produtividade: tarefas, projetos, metas, estudos, notas e documentos.
7. Conteúdo: calendário editorial, rascunhos e comunicação, com aprovação antes de publicar ou enviar externamente.
8. Aplicativo: app como experiência principal, com PWA instalável em celular e computador como primeira entrega.
9. Segurança, testes, observabilidade, backups e recuperação.

### Não priorizar agora

- Billing SaaS, planos comerciais, onboarding de clientes externos e white-label avançado.
- Infraestrutura para centenas de tenants sem necessidade medida.
- Aplicativos nativos separados para iOS/Android/desktop antes de validar a PWA.
- Novos microsserviços, filas ou bancos quando os componentes existentes atendem.
- Integrações externas pagas sem benefício operacional demonstrado.

## 2. Princípios técnicos

- Reutilizar os repositórios, contratos, APIs, migrations e componentes existentes.
- Não reescrever um módulo funcional sem auditoria de dependências e justificativa mensurável.
- Manter uma fonte de verdade por domínio; o painel agrega, não duplica.
- Autenticação centralizada; autorização e propriedade dos dados verificadas no backend.
- IDs estáveis entre serviços; nunca relacionar registros por nome ou e-mail.
- APIs e eventos versionados, autenticação serviço-a-serviço e correlation IDs.
- Escritas críticas transacionais e idempotentes.
- Datas armazenadas como instantes com timezone de negócio explícito; valores monetários com decimal exato.
- Nenhum segredo no bundle frontend, localStorage ou sessionStorage.
- Nenhum fallback silencioso de API para dados de demonstração em modo operacional.

## 3. KOVI AI — política de agente autônomo

O agente deve usar ferramentas de domínio tipadas, não SQL irrestrito nem shell irrestrito. Ao receber um objetivo, deve decompor o trabalho em etapas, selecionar ferramentas permitidas, executar a sequência, verificar os resultados e comunicar a conclusão sem exigir que o usuário dite cada passo.

### Classes de operação

- **Leitura:** pode executar automaticamente quando a identidade e o escopo estiverem autorizados.
- **Baixo risco e reversível:** executar autonomamente sob políticas e limites configurados, com registro de auditoria.
- **Proativo e recorrente:** identificar pendências e executar rotinas previamente habilitadas, respeitando horários, escopo, orçamento e limites de frequência.
- **Consequencial:** exige confirmação explícita antes da execução, incluindo pagamentos, transferências, exclusões, alterações de acesso, envio externo e operações irreversíveis.

### Requisitos por ferramenta

- Schema de entrada validado e saída tipada.
- Permissões mínimas e validação server-side de ownership.
- Política do agente selecionado aplicada pelo servidor também quando `agentId` não é informado.
- Allowlist de ferramentas por agente aplicada antes de expor ferramentas ao modelo; agentes desabilitados não podem ser selecionados.
- O cliente envia somente a nova mensagem `user`; histórico é recuperado pelo servidor e mensagens `system`/`assistant` recebidas do cliente são rejeitadas para evitar falsificação de contexto e duplicação de histórico.
- Idempotency key para ações repetíveis.
- Timeout, cancelamento, retry seguro e limites de concorrência/custo.
- Planejamento multi-etapas com estado persistido, checkpoints, retomada segura e verificação pós-execução.
- Idempotência por etapa e prevenção de duplicidade após interrupção ou retry.
- Rotinas proativas com opt-in explícito, escopo mínimo, janela de execução e mecanismo simples de pausa/cancelamento.
- Registro de ator, ferramenta, aprovação, resultado e correlation ID.
- Proteção contra prompt injection em conteúdo recuperado.
- Segredos e credenciais fora do contexto do modelo.
- Testes de autorização, duplicidade, falha parcial e confirmação.

## 4. Aplicativo — app como experiência principal

- Tratar o aplicativo instalável como canal principal de uso.
- Começar pela interface web React existente e evoluir para PWA, evitando duplicar plataformas antes de validar necessidades nativas.
- Implementar manifest, ícones, display standalone, instalação e atualização segura.
- Responsividade para celular, tablet e desktop.
- Definir cache por allowlist; não armazenar em cache respostas privadas ou sensíveis por padrão.
- Offline limitado a telas e dados explicitamente seguros.
- Nunca enfileirar operações financeiras ou destrutivas offline sem confirmação e protocolo de idempotência.
- Push notifications somente após configuração, consentimento e testes.
- Avaliar wrapper nativo somente se recursos nativos necessários não forem atendidos pela PWA.

## 5. Fases de execução e critérios de aceite

### Fase 0 — auditoria e consolidação

- Inventariar repositórios, branches, PRs abertos, bases, dependências e commits.
- Identificar PRs empilhados, conflitos, alterações redundantes e checks reais.
- Verificar build/test/lint/typecheck e estado das integrações.
- Classificar entregas em implementada, parcialmente integrada, bloqueada e ausente.
- Atualizar matriz de progresso sem contar PR aberto como concluído.

**Aceite:** inventário reproduzível, riscos priorizados e ordem segura de integração.

### Fase 1 — identidade e núcleo KOVIAN

- Consolidar login, logout, refresh e sessão.
- Resolver usuário principal e workspace no backend.
- Validar assinatura, issuer, audience, expiração e membership.
- Proteger rotas e APIs; testar usuário sem vínculo, token inválido e tentativa de acesso indevido.
- Conectar painel a dados reais, eliminando mocks em modo operacional.

**Aceite:** sessão consistente e painel sem dados falsos apresentados como reais.

### Fase 2 — CRM e agenda

- Conectar contatos/alunos, pesquisa, paginação, formulários e importação validada.
- Integrar agenda, disponibilidade, recursos, sessões e cancelamentos.
- Resolver conflitos com HTTP 409 e idempotência.
- Validar timezone e calendário local.

**Aceite:** fluxos completos persistem e são recuperados da API após reload.

### Fase 3 — Fitness

- Confirmar contratos existentes antes de criar endpoints novos.
- Integrar alunos, avaliações, biblioteca de exercícios, prescrição e mesociclos.
- Integrar histórico de execução, cargas, séries, repetições e progressão.
- Conectar presença e reposições sem duplicar o domínio de CRM/agenda.
- Relatórios com paginação e agregações no banco quando necessário.
- IA pode sugerir treinos, mas publicação exige revisão humana.

**Aceite:** ciclo completo aluno → avaliação → treino → execução → histórico, com autorização e testes.

### Fase 4 — Finance

- Preservar separação entre financeiro pessoal e empresarial.
- Conectar contas, categorias, lançamentos, cartões, recorrências, orçamentos e metas.
- Integrar mensalidades e pagamentos do Studio RK sem duplicar aluno/contrato.
- Conciliar fluxo de caixa, projeções e relatórios com dados persistidos.
- Idempotência, trilha de auditoria e precisão decimal.
- Ações financeiras do agente exigem confirmação.

**Aceite:** saldos e relatórios reconciliam com lançamentos; filtros de ownership cobertos por testes.

### Fase 5 — KOVI AI autônomo e proativo

- Definir catálogo de ferramentas por domínio e contratos tipados.
- Implementar planejador de objetivos e orquestração multi-etapas com estado persistido.
- Implementar execução autônoma de baixo risco, verificação de resultados, retomada e cancelamento.
- Implementar rotinas proativas com opt-in, agenda, limites de custo/frequência e pausa.
- Integrar consultas ao CRM, agenda, Fitness, Finance e produtividade.
- Criar fluxo de aprovação para ações consequenciais.
- Registrar histórico de execução, custo, latência, erros e decisões.
- Testar prompt injection, limites, permissões, repetição e falha parcial.
- Testar execução longa, retomada após falha, cancelamento, idempotência por etapa e prevenção de loops.

**Aceite:** o agente recebe um objetivo e conclui autonomamente um fluxo multi-etapas de baixo risco, verifica cada resultado, retoma com segurança após falha e exige aprovação antes de qualquer ação consequencial.

### Fase 6 — produtividade e conhecimento

- Reutilizar módulos existentes para tarefas, projetos, metas, estudos e notas.
- Centralizar documentos e referências com controle de acesso.
- Integrar calendário e lembretes.
- Adicionar gestão de conteúdo e rascunhos; publicação sempre passa por confirmação.

**Aceite:** tarefas e projetos podem ser consultados e atualizados pela interface e por ferramentas autorizadas do agente.

### Fase 7 — UX simples e PWA instalável

#### Princípio de produto
A experiência deve ser extremamente fácil para uma pessoa sem conhecimento técnico. O KOVIAN deve parecer uma ferramenta de trabalho simples, não um painel de infraestrutura ou um console de desenvolvedor.

#### Requisitos obrigatórios
- Navegação com nomes cotidianos e orientados a tarefas: Início, Alunos, Treinos, Agenda, Dinheiro, Tarefas, Projetos, Documentos e Assistente.
- Não expor nomenclaturas técnicas, nomes de microsserviços, banco de dados, provedores, filas, APIs, tokens ou ambientes.
- Esconder da interface recursos exclusivamente backend: sincronização, retries, filas, cache, idempotência, auditoria técnica, tracing, métricas, health checks, migrations, políticas de autorização e roteamento.
- Remover telas, menus, campos e botões que não sejam necessários para uma tarefa real do usuário.
- Cada tela deve ter uma finalidade principal, uma ação primária clara e poucas ações secundárias.
- Revelação progressiva: começar com o essencial e mostrar detalhes sob demanda.
- Preencher automaticamente dados conhecidos, usar padrões seguros e reduzir perguntas.
- Busca global e comandos em linguagem natural pelo Assistente.
- Mensagens de erro em linguagem comum, com instrução de recuperação; nunca exibir stack trace, SQL ou mensagens técnicas brutas.
- Confirmação simples e explícita para ações financeiras, destrutivas, externas ou irreversíveis.
- Layout mobile-first, acessível, com tipografia legível e áreas de toque confortáveis.
- Painel inicial com poucos indicadores úteis e próximos passos; não transformar a home em um mural de gráficos.
- Funcionalidades técnicas necessárias à operação ficam no backend e são configuradas por código/ambiente seguro, não por botões cotidianos.

#### Critérios de aceite de UX
1. Uma pessoa sem conhecimento de TI consegue concluir o fluxo sem treinamento.
2. A interface não exige escolha de serviço, provedor, ambiente, ID ou configuração técnica.
3. Campos e decisões que o backend pode resolver automaticamente não são solicitados ao usuário.
4. Não há telas sem finalidade de negócio comprovada.
5. Toda ação apresenta feedback claro e recuperável.
6. A experiência é validada em celular e desktop.

#### PWA
- Manifest, ícones, instalação e modo standalone.
- Layout responsivo, acessibilidade e navegação unificada.
- Cache seguro, atualizações e comportamento de conectividade.
- Push notifications somente se houver canal configurado e consentimento.

**Aceite:** instalação e fluxos essenciais verificados em navegadores/dispositivos suportados, com linguagem simples e sem exposição de conceitos técnicos.


### Fase 8 — homologação e operação

- Testes unitários, integração com PostgreSQL descartável, contratos e E2E.
- Testes de isolamento, ownership, idempotência e concorrência.
- Scans de dependências e análise de segurança.
- Logs estruturados, métricas, alertas e health checks.
- Backup/restore e rollback testados em ambiente não produtivo.
- Checklist de release e autorização explícita antes de produção.

**Aceite:** nenhum bloqueador crítico/alto sem mitigação, evidência de testes, backup restaurável e operação documentada.

## Diretriz de interface da primeira versão (06/11/2026)

A primeira versão operacional é focada no uso individual do responsável pelo Studio RK. A interface deve mostrar somente o que ajuda a executar a rotina diária.

- **Idioma único:** Português do Brasil. Remover seletores de idioma e não tentar trocar idioma automaticamente pelo navegador ou localização.
- **Navegação principal:** Início, Alunos, Agenda e Dinheiro.
- **Área do Cliente pausada:** remover rotas, telas, convites, chamadas de navegação e divulgação pública da área do cliente. Manter contratos e capacidades de backend preservados para uma futura reativação, sem expor a funcionalidade nesta versão.
- **Configuração avançada:** serviços, planos, identidade visual, equipe e configurações aparecem somente quando necessários à configuração inicial ou a uma tarefa específica, nunca como navegação diária.
- **Workspace:** selecionar automaticamente o único espaço autorizado. Não exibir seletor, alternância ou detalhes técnicos depois que o espaço estiver ativo.
- **Ações técnicas:** remover botões cotidianos de atualização manual de acesso, controles de idioma, status de API, nomes de provedores, IDs, endpoints e instruções de infraestrutura.
- **Mobile:** navegação inferior com quatro destinos, alvos confortáveis, sem rolagem horizontal.
- **Preservação:** esconder uma capacidade da interface não autoriza apagar tabelas, dados, contratos de API ou regras de segurança. Reativação futura exige nova decisão de produto e homologação.

**Aceite:** o usuário entra e chega diretamente ao Início; conclui as tarefas comuns sem conhecer termos como workspace, API, OIDC, tenant, provider ou ambiente; nenhuma entrada da Área do Cliente ou seletor de idioma aparece na interface.

## 6. Ordem imediata de trabalho

1. Revisar PRs existentes e a ordem das branches empilhadas.
2. Priorizar correções que bloqueiam build, testes e integração.
3. Consolidar contratos de identidade/workspace entre KOVIAN, Fitness, Finance e KOVI AI.
4. Conectar primeiro CRM/alunos e agenda, que sustentam Fitness e Finance.
5. Validar o Finance e os fluxos de aluno/treino já existentes.
6. Construir ferramentas operacionais do KOVI AI sobre contratos estáveis.
7. Só então ampliar produtividade e PWA.

## 7. Proteções

- Não fazer merge em main nem deploy de produção sem autorização.
- Não alterar Supabase hospedado, secrets, contas, dados reais ou configurações remotas sem autorização específica.
- Não declarar testes aprovados sem logs ou status recente verificável.
- Não considerar Vercel Preview success como aprovação de testes backend.
- Não executar ações reais do KOVI AI durante testes.
- Manter branches e PRs isolados, com commits pequenos e mensagens claras.

## 8. Métrica de conclusão

O progresso será calculado para o escopo individual, ponderando:
- funcionalidade implementada;
- integração real entre interface, API e persistência;
- segurança e autorização;
- testes executados;
- prontidão operacional e documentação.

Código em branch, PR aberto, tela demonstrativa ou Preview isolado não contam como entrega completa.
