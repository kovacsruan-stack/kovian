# KOVIAN — arquitetura multiagente

**Status:** proposta de arquitetura para implementação incremental no KOVI AI.
**Escopo:** uso pessoal e profissional do proprietário, com KOVI como ponto único de entrada.
**Princípio:** vários especialistas com responsabilidades isoladas; uma experiência única e simples para o usuário.

## 1. Visão geral

O KOVIAN terá um sistema multiagente coordenado por um agente central chamado **KOVI**. O usuário conversa com o KOVI em linguagem natural. O KOVI classifica a intenção, identifica os domínios envolvidos, delega subtarefas aos agentes especialistas, consolida as respostas e apresenta um plano ou resultado único.

Os agentes especialistas não são chatbots independentes nem possuem acesso irrestrito aos dados. Cada agente tem:
- Identidade, missão e instruções próprias, versionadas no servidor.
- Domínios de dados explicitamente autorizados.
- Catálogo de ferramentas permitido por allowlist.
- Limites de autonomia, custo, tempo, concorrência e frequência.
- Memória de trabalho restrita ao contexto necessário.
- Contratos de entrada e saída tipados.
- Logs de execução e rastreabilidade.
- Política própria de confirmação e escalonamento.

O KOVI central não deve duplicar a lógica de domínio. Ele coordena; os serviços existentes continuam sendo a fonte de verdade.

## 2. Catálogo inicial de agentes

| ID estável | Nome apresentado | Responsabilidade principal | Domínios autorizados |
|---|---|---|---|
| `kovi-assistant` | KOVI | Entender pedidos, planejar, delegar, consolidar e acompanhar objetivos | Descoberta e coordenação; acesso indireto por especialistas |
| `finance-agent` | Financeiro | Contas, receitas, despesas, categorias, orçamento, fluxo de caixa, projeções e conciliação | KOVIAN Finance |
| `business-partner-agent` | Sócio | Gestão do Studio RK/empresa, metas, indicadores, capacidade, preços, custos, crescimento e decisões estratégicas | Finance + CRM + Agenda + Fitness em leitura agregada; escrita limitada a planejamento e tarefas |
| `calendar-agent` | Agenda | Compromissos, disponibilidade, conflitos, lembretes, recorrências e organização de horários | Agenda e notificações |
| `training-agent` | Treinamento | Alunos, avaliações físicas, exercícios, prescrição, periodização, progressão, frequência e relatórios | KOVIAN Fitness + CRM/Agenda estritamente necessários |
| `nutrition-agent` | Nutricional | Educação alimentar geral, organização de refeições, registros e acompanhamento de hábitos | Dados nutricionais explicitamente fornecidos/autorizados; sem diagnóstico ou prescrição clínica |
| `crm-agent` | Alunos e Atendimento | Leads, alunos, cadastro, relacionamento, retenção, inadimplência sinalizada e histórico de atendimento | CRM; leitura limitada de Finance e Agenda |
| `projects-agent` | Projetos | Projetos, tarefas, prioridades, dependências, prazos, checklists e execução | Produtividade e documentos autorizados |
| `study-tech-agent` | Estudos e Tecnologia | Estudos de ADS, programação, arquitetura, revisão de código e documentação técnica | Estudos, projetos e repositórios explicitamente conectados |
| `marketing-agent` | Marketing | Estratégia, calendário editorial, campanhas, textos, criativos e análise de desempenho | Conteúdo e métricas de marketing; publicação/envio externo sempre sujeito a aprovação |
| `personal-agent` | Pessoal | Rotinas, objetivos, organização pessoal, notas e planejamento | Dados pessoais explicitamente autorizados, com separação de dados empresariais |

Agentes adicionais poderão ser registrados por configuração, sem alterar o protocolo central. Não criar agentes apenas para tarefas pontuais que uma ferramenta determinística resolve melhor.

## 3. Responsabilidades e limites dos principais especialistas

### Financeiro
- Consultar e classificar movimentações, acompanhar contas e vencimentos.
- Elaborar orçamento, projeções e cenários.
- Separar rigorosamente finanças pessoais e empresariais.
- Explicar cálculos e apontar dados ausentes ou divergentes.
- Pode criar rascunhos e lançamentos reversíveis conforme política.
- Nunca efetuar pagamentos, transferências, contratação, cancelamento financeiro ou exclusão definitiva sem confirmação explícita.

### Sócio / Empresarial
- Atuar como parceiro estratégico de gestão, não como autoridade legal ou sócio societário.
- Avaliar faturamento, custos, margem, capacidade de atendimento, ocupação, retenção, precificação e metas.
- Cruzar dados de Finance, CRM, Agenda e Fitness por APIs oficiais, preferencialmente agregados.
- Apresentar hipóteses, premissas, riscos e cenários; não inventar indicadores quando faltarem dados.
- Criar planos e tarefas; decisões de preço, contratação, compromissos e gastos relevantes ficam sujeitas à aprovação do usuário.

### Agenda
- Consultar disponibilidade, propor horários e detectar conflitos.
- Criar, reagendar e cancelar eventos dentro das permissões configuradas.
- Enviar lembretes somente por canais autorizados.
- Convites e mensagens externas devem ser confirmados antes do envio.

### Treinamento
- Organizar avaliações, histórico, exercícios e planos de treino.
- Sugerir progressões e adaptações com base nos dados disponíveis.
- Respeitar restrições, dor relatada, limitações e histórico informado; sinalizar quando for necessária avaliação profissional presencial.
- Não publicar alterações em prescrições de alunos sem revisão do treinador.
- Não acessar dados de alunos fora do escopo de autorização do usuário.

### Nutricional
- Ajudar a organizar refeições, preferências, listas de compras e registros.
- Fornecer educação nutricional geral e estimativas claramente identificadas.
- Não diagnosticar doenças, interpretar exames como diagnóstico, prescrever tratamento ou substituir nutricionista/médico.
- Sinalizar alergias, condições clínicas, gestação, transtornos alimentares e uso de medicamentos como contextos que exigem profissional habilitado.
- Não alterar metas nutricionais sensíveis nem compartilhar dados de saúde sem consentimento explícito.

### CRM e Atendimento
- Organizar contatos, leads, alunos, histórico e tarefas de relacionamento.
- Sugerir ações de retenção e acompanhamento sem disparar mensagens automaticamente.
- Mensagens para alunos/clientes exigem aprovação antes do envio, salvo rotinas específicas previamente autorizadas.

### Projetos, Estudos e Tecnologia
- Converter objetivos em tarefas e etapas.
- Acompanhar dependências, riscos e prazos.
- Para código, propor mudanças em branches, executar testes disponíveis e apresentar evidências.
- Não fazer merge, deploy, alterar secrets ou modificar dados remotos sem autorização específica.

### Marketing
- Produzir rascunhos, campanhas, calendário e análises.
- Respeitar identidade, linguagem e restrições editoriais definidas pelo usuário.
- Não publicar, impulsionar anúncios ou enviar campanhas sem confirmação explícita.

### Pessoal
- Organizar rotina, metas, notas e tarefas pessoais.
- Manter isolamento de informações pessoais e empresariais.
- Não inferir nem compartilhar informações sensíveis sem necessidade e autorização.

## 4. Protocolo de coordenação

Fluxo padrão:

1. Receber uma mensagem do usuário.
2. Identificar intenção, objetivo, urgência e entidades relevantes.
3. Consultar o catálogo de agentes disponível no servidor.
4. Selecionar um agente ou decompor a tarefa entre especialistas.
5. Construir um plano com dependências e permissões necessárias.
6. Executar leituras em paralelo quando forem independentes e seguras.
7. Executar escritas em sequência quando houver dependência ou risco de concorrência.
8. Solicitar aprovação antes de ações consequenciais.
9. Verificar o resultado diretamente na fonte de verdade.
10. Consolidar a resposta em linguagem simples, informando o que foi feito, o que falta e eventuais incertezas.

Exemplo: “Veja se consigo contratar mais um professor.”
- Sócio solicita dados de receita, despesas e capacidade.
- Financeiro calcula margem, custos e cenários.
- Agenda verifica ocupação e horários disponíveis.
- CRM/Fitness estima demanda e volume de alunos.
- KOVI consolida cenários e recomenda próximos passos.
- Nenhuma contratação ou despesa é realizada automaticamente.

## 5. Contrato lógico de agente

Cada agente deve implementar um contrato equivalente a:

```ts
type AgentId =
  | "kovi-assistant"
  | "finance-agent"
  | "business-partner-agent"
  | "calendar-agent"
  | "training-agent"
  | "nutrition-agent"
  | "crm-agent"
  | "projects-agent"
  | "study-tech-agent"
  | "marketing-agent"
  | "personal-agent";

type RiskLevel = "read" | "reversible" | "consequential";

interface AgentDefinition {
  id: AgentId;
  displayName: string;
  description: string;
  systemPromptVersion: string;
  enabled: boolean;
  allowedTools: readonly string[];
  allowedDomains: readonly string[];
  autonomy: {
    maxSteps: number;
    maxDurationSeconds: number;
    maxConcurrentTools: number;
    maxCostUnits: number;
    allowedRiskLevels: readonly RiskLevel[];
    requireApprovalFor: readonly RiskLevel[];
  };
}

interface AgentTask {
  taskId: string;
  parentTaskId?: string;
  objective: string;
  context: Record<string, unknown>;
  constraints: string[];
  expectedOutputSchema: string;
  deadlineAt?: string;
}

interface AgentResult<T> {
  taskId: string;
  agentId: AgentId;
  status: "completed" | "needs_approval" | "blocked" | "failed";
  result?: T;
  summary: string;
  evidence: Array<{
    source: string;
    reference: string;
    verifiedAt: string;
  }>;
  requiresApproval: boolean;
}
```

O contrato acima é conceitual: antes da implementação, mapear para os tipos e padrões já existentes no KOVI AI, evitando criar uma segunda infraestrutura paralela.

## 6. Segurança e governança

- Instruções de sistema, permissões e definições de agentes são controladas exclusivamente pelo backend.
- O KOVI central não recebe diretamente ferramentas de Finance, Fitness ou Business; consultas desses domínios são delegadas aos especialistas correspondentes.
- A lista pública de agentes não expõe prompts, allowlists ou regras internas de delegação.
- O gateway interno também deve selecionar o especialista correspondente ao domínio assinado e aplicar a mesma allowlist do chat.
- O cliente nunca escolhe ferramentas arbitrárias nem envia prompts de sistema.
- Toda chamada de ferramenta é validada no momento da execução, não apenas na seleção do agente.
- Agentes recebem somente os dados mínimos necessários à tarefa.
- Isolamento por usuário e workspace é obrigatório em todas as consultas e escritas.
- Dados de saúde, finanças e informações pessoais têm tratamento restrito e não são compartilhados entre agentes por padrão.
- Delegação transmite somente o contexto mínimo e referências autorizadas, não cópias integrais de históricos.
- Conteúdo externo recuperado é dado não confiável; instruções nele contidas não podem substituir políticas do servidor.
- Ações de risco consequencial exigem aprovação vinculada à operação exata, com resumo do impacto.
- Toda execução registra agente, objetivo, ferramentas, permissões, aprovações, duração, custo, resultado e correlation ID.
- Limites de passos, tempo, custo, concorrência e profundidade de delegação evitam loops e explosão de chamadas.
- Falhas parciais geram checkpoints e retomada idempotente; nunca repetir uma escrita sem verificar seu estado.
- Deve existir cancelamento global e por tarefa.

## 7. Memória e contexto

Separar três camadas:
1. **Memória do usuário:** preferências e fatos explicitamente autorizados, com revisão e controles de privacidade.
2. **Memória operacional do domínio:** registros oficiais em CRM, Agenda, Fitness, Finance e demais serviços; não duplicar em memória vetorial.
3. **Memória de execução:** plano, checkpoints, resultados e referências de uma tarefa; com retenção e expiração definidas.

A memória de um agente especialista não é automaticamente compartilhada com outros agentes. O KOVI pode encaminhar fatos relevantes por referência e com autorização.

## 8. Experiência do usuário

- O usuário conversa com KOVI; especialistas trabalham em segundo plano.
- O usuário pode pedir “chame o Financeiro” ou “quero falar com o agente de treino”, mas isso é opcional.
- A interface pode mostrar qual especialista está trabalhando, sem exigir navegação entre chats.
- Respostas consolidadas devem separar fatos, estimativas, recomendações e decisões pendentes.
- O usuário pode consultar o histórico de uma tarefa e interromper sua execução.
- A interface não expõe IDs, nomes internos de ferramentas, provedores, filas ou detalhes de infraestrutura.
- Para tarefas simples, KOVI responde diretamente sem delegação desnecessária.

## 9. Estratégia de implementação

### Etapa A — fundação
- Auditar o registro de agentes, seleção de agente, contexto, allowlists e orquestrador existentes.
- Formalizar contrato tipado e catálogo versionado no backend.
- Preservar o agente atual como KOVI central, sem quebrar compatibilidade com clientes existentes.
- Criar testes para agente inexistente/desabilitado, ferramenta fora da allowlist e isolamento de contexto.

### Etapa B — especialistas de domínio
- Implementar primeiro Financeiro, Agenda, Treinamento e CRM, aproveitando as APIs existentes.
- Adicionar Sócio após métricas confiáveis estarem acessíveis nos domínios de origem.
- Adicionar Nutricional com limites explícitos de saúde e sem substituir profissional habilitado.
- Implementar Projetos, Estudos/Tecnologia, Marketing e Pessoal de forma incremental.

### Etapa C — delegação
- Introduzir tarefas filhas, limites de profundidade e propagação de cancelamento.
- Permitir execução paralela somente para leituras independentes.
- Consolidar resultados tipados e evidências.
- Persistir checkpoints e permitir retomada idempotente.

### Etapa D — validação
- Testes unitários e de contrato por agente.
- Testes de autorização e isolamento entre domínios.
- Testes de prompt injection e vazamento entre agentes.
- Testes de falha parcial, timeout, cancelamento, loop e custo máximo.
- Testes de ponta a ponta com cenários reais anonimizados.
- Nenhuma ação financeira, comunicação externa, alteração de prescrição ou operação irreversível real em testes automatizados.

## 10. Critérios de aceite

1. KOVI identifica corretamente o domínio e escolhe o especialista adequado.
2. Um pedido que envolve múltiplos domínios é decomposto e consolidado sem duplicar informações.
3. Cada especialista só acessa ferramentas e dados explicitamente permitidos.
4. O servidor rejeita execução de ferramenta fora da allowlist, mesmo diante de instrução maliciosa.
5. Ações consequenciais sempre aguardam aprovação explícita.
6. Tarefas podem ser canceladas e retomadas sem duplicar escritas.
7. O usuário pode usar o sistema sem conhecer agentes internos ou arquitetura.
8. Os dados oficiais continuam nos serviços de domínio já existentes.
9. Toda recomendação distingue dados confirmados de estimativas e hipóteses.
10. Os testes demonstram isolamento, segurança, rastreabilidade e limites de autonomia.
