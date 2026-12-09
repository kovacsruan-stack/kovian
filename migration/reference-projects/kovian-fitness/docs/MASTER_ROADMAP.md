# KOVIAN Fitness — Master Roadmap

Data de consolidação: 2026-09-19

## Objetivo

Este documento é a referência principal do roadmap funcional e arquitetural do KOVIAN Fitness. Deve ser consultado antes de iniciar novos blocos para evitar duplicação de domínio, segunda fonte de verdade ou perda de contexto entre chats.

Regra permanente: auditar primeiro, implementar blocos completos e registrar cada evolução em docs/PROJECT_EVOLUTION.md.

## Princípios permanentes
- Auditar antes de implementar.
- Reutilizar domínios e fontes de verdade existentes.
- Não criar módulos paralelos para funcionalidades já existentes.
- Backend é autoridade para autorização e regras de negócio.
- Business Unit/tenant deve permanecer isolado.
- IA não escreve CSS arbitrário.
- IA não altera prescrição automaticamente sem fluxo controlado.
- Conhecimento científico precisa de proveniência, aplicabilidade e nível de evidência.
- Conteúdo protegido por direitos autorais não deve ser copiado integralmente sem licença.
- Alterações devem preservar histórico.
- Toda tela deve ser auditada para textos, botões, estados, acessibilidade, responsividade e poluição visual.
- Não declarar build/runtime verde sem evidência real de execução.
- Benchmarks funcionais/UX: MFIT Personal, Ion Periodization, TreinoAI, Prime Coaching, Personal Fit, Hexfit e Tecnofit.

## Roadmap master

### FASE 0 — Fundação técnica e segurança
#### 0.1 Auditoria arquitetural final
- Business Unit/tenant; autorização ADMIN/TRAINER/CLIENT; isolamento; ownership; rotas; endpoints; permissões; contratos API/frontend; fontes de verdade.
#### 0.2 Banco, Flyway e CI
- Reconciliar migrations; Hibernate validate; schema real x migrations; constraints; índices; foreign keys; testes; autorização; pipeline CI; builds.
#### 0.3 Auditoria transversal UI/UX
- Botões sem nome/ação; textos estranhos; tradução; loading/empty/error; acessibilidade; responsividade; hierarquia; poluição visual; navegação; duplicidades.

### FASE 1 — Knowledge Engine / IA 2.0
#### 1.1 Knowledge Engine
- Fonte, documento, trecho, conceito, evidência, relação, aplicabilidade, restrição e citação.
- Domínios: treinamento, periodização, fisiologia, biomecânica, avaliação, nutrição, esportes, populações especiais, recuperação, comportamento, saúde e performance.
#### 1.2 Biblioteca científica
- Livros, artigos, revisões sistemáticas, meta-análises, guidelines, consensos, position stands, documentos institucionais e protocolos.
- Preservar autor, ano, população, contexto, evidência, aplicabilidade, limitações e referência.
#### 1.3 Evidence Graph
- Objetivo → População → Condição → Avaliação → Capacidade → Exercício → Prescrição → Progressão → Resultado.
#### 1.4 Retrieval/RAG
- Aluno 360 → Contexto → Knowledge Retrieval → Evidências → Safety Engine → LLM → Recomendação → Fontes.

### FASE 2 — IA de treinamento
#### 2.1 Perfil inteligente do aluno
- Idade, objetivo, experiência, modalidade, disponibilidade, equipamentos, preferências, limitações, avaliações, desempenho, aderência e feedback.
#### 2.2 Motor de prescrição
- Sessão, semana, mesociclo, macrociclo, exercícios, séries, repetições, carga, RPE/RIR, descanso, técnicas, progressão, deload e variações.
#### 2.3 Progressão inteligente
- Prescrição → execução → Performance Engine → IA; identificar progressão, estagnação, queda de desempenho, dificuldade, recuperação e necessidade de revisão.

### FASE 3 — Avaliação 2.0
#### 3.1 Anamnese Engine
- Anamnese inicial/periódica, histórico, objetivos, hábitos, sono, rotina, experiência, condições relevantes, limitações, fatores de risco e questionários.
- Integrar ao Form Builder.
#### 3.2 Assessment Library
- Testes de antropometria, composição corporal, força, resistência, potência, mobilidade, flexibilidade, equilíbrio, agilidade, velocidade, capacidade cardiorrespiratória e funcional.
- Cada teste: protocolo, população, equipamento, execução, resultado, interpretação, referência, limitações e evidência.
#### 3.3 Motor de análise
- Resultado bruto → interpretação → comparação → evolução → pontos de atenção → implicações para prescrição.
#### 3.4 Reavaliação inteligente
- Lembretes, comparação, evolução/regressão, mudança de objetivo e atualização de indicadores.

### FASE 4 — Aluno 360°
#### 4.1 Student 360 definitivo
- Perfil, anamnese, avaliações, objetivos, treino, execução, performance, aderência, nutrição, evolução, feedback, agenda, financeiro, comunicação, tarefas e IA.
#### 4.2 Timeline
- Avaliação, treino, presença/ausência, feedback, mudanças, evolução, financeiro, comunicação, formulários, tarefas e observações.
#### 4.3 Central de Atenção 2.0
- Utilizar aderência, performance, avaliações, feedback, tarefas, vencimentos, comunicação e evolução sem duplicar domínios.

### FASE 5 — Nutrição 2.0
#### 5.1 Food Knowledge Engine
- Alimentos, nutrientes, porções, preparações, refeições e equivalências.
#### 5.2 Meal Plan Builder
- Plano → Dia → Refeição → Alimento → Quantidade → Substituições.
#### 5.3 Motor de substituição alimentar
- Objetivo nutricional, calorias, macros, refeição, preferência, alergia, restrição e disponibilidade.
#### 5.4 IA alimentar
- Conectar objetivo, rotina, treino, esporte, preferências, restrições, avaliação e evolução. Situações clínicas que exigem atuação específica devem ter encaminhamento/fluxo profissional apropriado.

### FASE 6 — Esportes
#### 6.1 Sports Knowledge Base
- Corrida, futebol, ciclismo, natação, triathlon, basquete, vôlei, lutas, tênis, esportes coletivos, força e endurance.
#### 6.2 Sport Demand Engine
- Demanda energética, capacidades físicas, gestos, sistemas energéticos, riscos, testes, periodização e recuperação.
#### 6.3 Preparação esportiva
- Esporte → calendário → competição → periodização → treino → recuperação → avaliação.

### FASE 7 — Populações e contextos
#### 7.1 Idade
- Conhecimento específico por população e faixa etária.
#### 7.2 Condições/comorbidades
- Base estruturada para condições relevantes com benefícios, precauções, contraindicações, sinais de alerta, encaminhamento e nível de evidência.

### FASE 8 — Área do aluno 2.0
#### 8.1 Home inteligente
- Treino de hoje, próxima sessão, aderência, progresso, tarefas, mensagens, avaliações, evolução, plano e notificações.
#### 8.2 Execução
- Registro rápido de séries, carga, reps, RPE/RIR, descanso, feedback, substituições autorizadas e histórico.
#### 8.3 PWA/offline
- Treino offline, sincronização, fila, recuperação de conexão, instalação PWA e notificações.

### FASE 9 — Comunicação e relacionamento
#### 9.1 Communication Center
- Mensagens, templates, histórico, individual e grupos.
#### 9.2 Automação
- Faltas, ausência prolongada, avaliação vencendo, queda de aderência, aniversários e pagamentos pendentes.
#### 9.3 CRM
- Leads, contatos, conversão, follow-up, pipeline, origem, retenção e churn.

### FASE 10 — Financeiro e BI
#### 10.1 Financeiro 2.0
- Receitas, despesas, mensalidades, inadimplência, recorrência, comissões, contratos e fluxo de caixa.
#### 10.2 DRE
- Receita, custos, despesas, margem, resultado e comparação mensal.
#### 10.3 BI
- Alunos ativos, novos alunos, churn, LTV, receita recorrente, ticket médio, ocupação, aderência, frequência, retenção e performance.

### FASE 11 — Wearables e integrações
- Garmin, Polar, Fitbit, Strava, Apple Health e Google Health Connect.
- Atividade, frequência cardíaca, sono, corrida, recuperação e treino.

### FASE 12 — Comunidade
- Feed, grupos, desafios, ranking opcional, conquistas, interação, conteúdo e notificações.
- Manter experiência enxuta e evitar poluição visual.

### FASE 13 — White Label completo
- Favicon/app icon; PWA branding; página pública do treinador; domínio personalizado real; DNS verification; SSL.
- IA de identidade visual: logo → paleta → tokens → preview → aprovação → publicação.

### FASE 14 — Relatórios profissionais
- Avaliação, evolução, performance, aderência, relatório mensal, esportivo, aluno e profissional; PDF e visualização online.

### FASE 15 — IA Copilot profissional
- Identificar alunos com queda de aderência; preparar pauta da avaliação; analisar evolução; cruzar performance/aderência/avaliações; gerar recomendações contextualizadas com fontes.

### FASE 16 — Governança da IA
#### 16.1 Auditoria
- Pergunta, contexto, fontes, recomendação, usuário, data, versão da IA e versão do conhecimento.
#### 16.2 Human-in-the-loop
- IA sugere → profissional analisa → aprova/altera/rejeita → sistema registra.
#### 16.3 Confiança
- Evidência forte, moderada, limitada ou insuficiente, sempre com contexto e fonte.

### FASE 17 — Personalização e aprendizado
- A IA pode aprender preferências operacionais do treinador: formato, organização, linguagem, exercícios e templates.
- Preferência operacional não deve ser confundida com evidência científica.

### FASE 18 — Escala
- Multi-equipe, permissões avançadas, comissões, metas, franquias, múltiplas unidades, white-label avançado, API, integrações, marketplace e templates compartilháveis.

## Ordem oficial de execução
1. Fundação / Segurança / CI
2. Knowledge Engine
3. Biblioteca científica + Evidence Graph
4. RAG / Retrieval
5. IA Safety Engine
6. Anamnese + Assessment Engine
7. Aluno 360
8. IA de perfil e contexto
9. IA de prescrição
10. Nutrição 2.0
11. Substituições
12. Esportes
13. Populações/comorbidades
14. Performance + Adherence 2.0
15. Área do aluno 2.0
16. PWA/offline
17. Comunicação + automações
18. CRM
19. Financeiro + DRE
20. BI
21. Wearables
22. Comunidade
23. White Label completo
24. Relatórios
25. IA Copilot
26. Governança da IA
27. Aprendizado/preferências
28. Escala/multiunidade

## Arquitetura-alvo

Knowledge Engine → AI Reasoning + Safety → Aluno 360 → Anamnese / Avaliação / Treino / Nutrição / Esporte → Execução → Performance + Aderência → Reavaliação → Nova análise/prescrição.

## Regra de continuidade entre chats
1. Ler docs/PROJECT_EVOLUTION.md.
2. Ler docs/MASTER_ROADMAP.md.
3. Verificar o estado atual do GitHub antes de implementar.
4. Identificar o último bloco concluído.
5. Auditar o próximo bloco contra os domínios existentes.
6. Implementar o bloco inteiro.
7. Atualizar docs/PROJECT_EVOLUTION.md.
8. Atualizar este roadmap se a ordem/escopo mudar.
9. Não criar segunda fonte de verdade.
10. Não declarar validação de build/runtime sem evidência real.

## Identidade do produto

**KOVIAN** é o ecossistema tecnológico.

**KOVIAN Fitness** é o produto atualmente em implementação.

KOVI AI, KOVIAN Finance, KOVIAN Business, KOVIAN Analytics e KOVIAN Marketplace são produtos futuros. Não implementar esses produtos nesta fase.

## Estado na consolidação
Último grande bloco registrado: Builder / Periodização Visual 2.0.
Direção atual: Assessment/Anamnese Engine 2.0 — testes, protocolos, resultados, interpretação e vínculo com o Knowledge Engine. Knowledge Engine 1.0/1.1 e Student Context Engine já possuem fundação implementada.
A implementação do Knowledge Engine deve começar com auditoria dos módulos atuais de IA, avaliação, nutrição e exercícios, além das migrations existentes.