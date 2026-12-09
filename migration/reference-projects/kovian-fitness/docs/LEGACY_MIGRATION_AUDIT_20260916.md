# Auditoria de consolidação — projeto antigo → Team RK / FitHub

Data: 2026-09-16

## 1. Repositórios analisados

### Projeto atual

- Repositório: `kovacsruan-stack/team-rk-app`
- Branch: `main`
- HEAD auditado: `1c8e614233371207861d636c1007794dec439255`
- Backend: Spring Boot 4.0.6 / Java 21
- Frontend: React 19 / Vite / TypeScript
- Banco: PostgreSQL
- Infra: Render + Redis
- Idiomas oficiais: pt-BR e en

### Projeto anterior

- Repositório: `kovacsruan-stack/-treinador-ruan-app`
- Branch: `main`
- HEAD documentado no status de 2026-09-15: `a783de2b1ef4359e8b056c01d4fdff53f802580d`
- Backend: Node.js / Express / Prisma / PostgreSQL
- Frontend: React / TypeScript
- Deploy anterior: Vercel

O projeto anterior não deve ser copiado arquiteturalmente para o Team RK. Ele é tratado como fonte de requisitos, regras de negócio e funcionalidades que precisam ser recuperadas quando ainda não estiverem presentes no FitHub.

## 2. Conclusão executiva

Os dois projetos representam duas etapas do mesmo produto. O projeto antigo possui uma visão operacional bastante rica, principalmente em agenda, capacidade, reposições, contratos, financeiro, comunicação, ranking, PWA, calendário e IA. O Team RK já possui uma arquitetura mais modular e uma base forte de autenticação, alunos, Aluno 360°, memberships, nutrição, progresso, treinos, sessões, notificações, administração e gestão comercial.

A estratégia definida é:

1. `team-rk-app` permanece como única base de desenvolvimento.
2. `-treinador-ruan-app` permanece preservado como legado/referência.
3. Funcionalidades existentes no antigo e ausentes no novo serão migradas como requisitos, não como cópia de código.
4. Quando o novo já possui uma implementação equivalente, ela permanece como fonte de verdade.
5. Não criar domínios paralelos para aluno, sessão, treino, pagamento, nutrição ou avaliação.

## 3. Matriz funcional consolidada

| Domínio | Projeto antigo | Team RK atual | Situação da consolidação | Ação |
|---|---|---|---|---|
| Autenticação | Login JWT, perfis e recuperação | JWT, normalização de e-mail, `/users/me`, recuperação | Equivalente no novo, com arquitetura diferente | Manter Team RK |
| Cadastro de aluno | Cadastro Standard e Kids | Cadastro e perfil de cliente | Base presente | Manter e comparar regras Kids |
| Cadastro público de treinador | Não exposto na tela atual | Não exposto | Decisão de produto preservada | Não alterar |
| Aluno 360° | Não havia uma tela equivalente consolidada | Implementado | Novo é mais estruturado | Manter Team RK |
| Planos comerciais | CRUD/gestão no ManagementHub | Backend completo; UI de criação/listagem | Parcial no novo | Expor edição/ativação e gestão completa |
| Turmas | Gestão completa no ManagementHub | Backend de `TrainingClass`/groups e agenda | Backend presente; UI ainda incompleta | Criar tela própria, sem hub flutuante |
| Matrículas | Gestão no ManagementHub | Backend `ClassEnrollment` | Backend presente; UI incompleta | Criar tela própria |
| Capacidade | Turma + horário + ClassSlot | Sessões e capacidade existentes | Conceito equivalente, precisa integração final | Consolidar em sessões existentes |
| ClassSlot recorrente | Implementado | Há sessões/agenda no módulo workout; integração recorrente ainda deve ser fechada | Parcial | Implementar geração recorrente na arquitetura atual |
| Reservas | Implementadas com proteção contra overbooking | `TrainingSession`/join | Presente | Validar fluxo completo |
| Cancelamentos | Implementados | Presente no domínio de sessões | Presente | Validar integração com capacidade/waitlist |
| Waitlist | Implementada com promoção | `WaitlistServiceImpl` e controller presentes | Presente no novo | Validar promoção/notificação em fluxo real |
| Reposições | Implementadas por plano/aluno, com limites | Não há domínio equivalente consolidado identificado no Team RK atual | Ausente/pendente | Migrar regra para módulo existente, sem criar agenda paralela |
| Presença | Estados explícitos | `Attendance` + check-in | Presente | Consolidar estados e testes |
| Agenda | Agenda diária/semanal, slots, timezone | Sessões e `TrainerSessions`; agenda operacional ainda precisa ser fechada | Parcial | Criar visão de agenda baseada nas sessões existentes |
| Google Calendar | Links de eventos | Não identificado equivalente no Team RK | Ausente | Migrar como integração de calendário |
| Apple/iPhone | Exportação ICS | Não identificado equivalente no Team RK | Ausente | Migrar exportação ICS |
| Financeiro | Summary, transações, BRL/EUR e câmbio | Membership/pagamentos/analytics existentes | Base presente, mas falta equivalência total | Comparar e completar visão financeira |
| Contratos | Contrato padrão, por plano, versão e aceite | Backend de membership/contratos existente | Presente/parcial | Validar fluxo first-login/aceite |
| Notificações | Central + browser notifications | Módulo de notification e tela de notificações | Presente | Manter Team RK |
| Comunicação | Central com pagamentos, aulas, reengajamento e WhatsApp | Não há equivalente completo na UI atual | Parcial/pendente | Recuperar somente comunicação operacional necessária |
| WhatsApp | Links `wa.me`, sem armazenar credenciais | Não identificado equivalente completo | Ausente/parcial | Migrar como utilitário, sem API oficial ainda |
| Ranking | Frequência, pontos, streak, nível | Não identificado equivalente atual | Ausente/pendente | Avaliar como fase de gamificação |
| Avaliações | Backend `assessments` | `BodyMeasurement`/progress e Aluno 360° | Base presente no novo | Completar experiência |
| Nutrição | Prevista/estrutura básica | Módulo nutrition + tela | Presente no novo | Evoluir |
| Treinos | Treinador cria/atribui treinos | Prescrição completa no módulo workout | Novo está mais avançado | Manter Team RK |
| IA | Status, resumo diário, insight, mensagem e sugestão de treino | Não identificado módulo equivalente completo | Ausente/pendente | Migrar depois dos domínios-base |
| PWA | Instalável | Não confirmado como equivalente completo | Pendente de validação | Avaliar após UX mobile |
| Foto/avatar | Base64 no banco | Storage/avatar existente | Novo tem arquitetura melhor | Não copiar base64 |
| Timezone/moeda | BRL/EUR + timezone por usuário | Backend com PostgreSQL e configuração de produção | Parcial | Preservar regras do legado onde aplicáveis |
| Auditoria | Eventos de auditoria | Estrutura de auditoria presente | Presente | Manter |
| Backup/restore | Scripts + runbook | Infra/DB em transição | Pendente no novo | Criar estratégia definitiva |
| Migrations | Prisma com baseline pendente | Flyway em estado transitório | Pendente crítico | Consolidar schema antes de produção definitiva |

## 4. Funcionalidades relevantes encontradas no legado

O relatório `AUDIT_20260915.md` do projeto antigo confirma que a Fase 1 continha autenticação, alunos Standard/Kids, planos, turmas, matrículas, agenda, capacidade, reservas, waitlist, reposições, pagamentos, contratos, notificações, auditoria, ranking, integrações de calendário, PWA e IA restrita ao treinador.

Também confirma que parte da gestão ficou escondida quando o `ManagementHub` foi removido da montagem global. O componente antigo ainda contém criação/edição de turmas, capacidade por turma e horário, planos, contratos e matrícula aluno + turma + plano.

Esses requisitos são importantes para o Team RK, mas o componente antigo não deve ser reinserido como hub flutuante. A navegação atual do Team RK deve continuar sendo a referência de UX.

## 5. Gestão — o que precisa ser recuperado

O `ManagementHub.tsx` antigo implementava:

- criação e edição de turmas;
- modalidade e local;
- capacidade padrão da turma;
- capacidade específica por horário;
- múltiplos horários por turma;
- distinção Standard/Kids;
- vínculo da turma a plano;
- criação de planos;
- frequência semanal;
- ciclo mensal/trimestral/semestral/anual;
- política de reposição;
- limite mensal de reposições;
- contrato específico por plano;
- matrícula aluno + turma + plano.

No Team RK, o backend de management já possui `CommercialPlan`, `TrainingClass` e `ClassEnrollment`, além dos endpoints correspondentes. A lacuna principal é de experiência administrativa no frontend: os recursos precisam ganhar telas próprias e integradas à navegação, sem voltar ao antigo botão flutuante de Gestão.

## 6. Agenda e capacidade

O legado possui uma arquitetura explícita de:

`TrainingGroup → GroupSchedule → ClassSlot → Class → reserva/presença/waitlist`

A regra importante é que a capacidade do horário pode sobrescrever a capacidade da turma e o `ClassSlot` representa a capacidade efetiva para reservas.

No Team RK já existem `TrainingSession`, `Attendance` e `WaitlistServiceImpl`, além das telas de sessões para aluno e treinador. Portanto, não devemos importar a arquitetura Prisma literalmente. A evolução deve encaixar as regras de capacidade, recorrência, cancelamento e waitlist no domínio de sessões já existente.

## 7. Reposições

O legado contém regras específicas que não devem ser esquecidas:

- política por aluno pode sobrescrever a do plano;
- plano define política e validade;
- limite mensal pode ser habilitado por plano;
- Kids não recebe reposição por padrão;
- existe antecedência mínima;
- crédito tem validade;
- pedido, aprovação, uso e expiração são estados distintos.

Essa é uma das maiores lacunas funcionais identificadas para a consolidação. A regra deve ser implementada junto do fluxo de sessão/cancelamento, e não como uma agenda independente.

## 8. Financeiro

O legado possui uma visão financeira mais explicitamente consolidada que deve ser usada como referência de requisitos:

- receitas do dia;
- receitas do mês;
- valores pendentes;
- valores vencidos;
- BRL e EUR simultaneamente;
- moeda de consolidação do treinador;
- taxa EUR/BRL;
- transações com aluno;
- referência de integração;
- filtros por período, moeda e status.

O Team RK já possui membership, pagamentos, analytics e visão financeira no domínio atual, portanto a tarefa é verificar paridade funcional e completar apenas o que faltar.

## 9. Contratos

O legado possui:

- contratos versionados;
- contrato padrão;
- contrato específico por plano;
- aceite do aluno;
- registro auditável do aceite.

O Team RK já possui base de contratos/membership. O próximo passo é validar que a experiência de primeiro acesso e aceite está integrada ao plano/membership sem duplicar o domínio.

## 10. Comunicação

O legado tinha uma Central de Comunicação separando:

- pagamentos;
- próximos treinos;
- reengajamento;
- WhatsApp por link `wa.me`;
- mensagens prontas.

A regra de segurança do legado é boa e deve ser preservada: o sistema não armazena credenciais do WhatsApp. A integração oficial deve ser tratada como evolução posterior.

No Team RK, a comunicação não deve voltar como hub flutuante global. Se necessária, deve ser uma página/área própria com permissões claras e tradução completa.

## 11. IA

O legado possui endpoints de IA protegidos para TRAINER:

- `/ai/status`;
- `/ai/daily-summary`;
- `/ai/students/:id/insight`;
- `/ai/students/:id/message`;
- `/ai/students/:id/training-suggestion`.

A arquitetura desejada no Team RK é usar os dados existentes de Aluno 360°, treino, sessões, pagamentos, nutrição e evolução. Não criar banco paralelo para IA.

A IA deve entrar depois que os dados-base estiverem consolidados e os controles de permissão estiverem fechados.

## 12. Mobile/PWA

O legado tinha uma experiência mobile dedicada para aluno, com:

- início;
- próxima aula;
- agenda;
- treino;
- financeiro;
- notificações;
- perfil;
- contato do treinador;
- ranking;
- reposições;
- foto de perfil.

O Team RK já possui telas React separadas e layout responsivo. O objetivo não é copiar `StudentMobile.tsx`, mas garantir paridade das funções relevantes no fluxo CLIENT e validar o comportamento real em celular.

## 13. O que NÃO deve ser migrado

Não levar para o Team RK:

- arquitetura Express/Prisma;
- duplicação de entidades de aluno;
- duplicação de pagamentos;
- duplicação de sessões;
- duplicação de treinos;
- base64 de imagens como estratégia definitiva;
- hub flutuante de Gestão;
- hub flutuante de Comunicação;
- cadastro público de treinador;
- idiomas Russo/Ucraniano;
- dependência do deploy antigo da Vercel;
- `prisma db push` como estratégia de produção.

## 14. Priorização da migração

### P0 — fechamento operacional

1. Turmas com tela própria.
2. Matrículas com tela própria.
3. Agenda baseada no domínio de sessões existente.
4. Capacidade por turma/horário.
5. Fluxo sessão → reserva → cancelamento → presença.
6. Waitlist completa com promoção/notificação.
7. Reposição por plano/aluno.
8. Integração do resultado no Aluno 360°.

### P1 — operação comercial

1. CRUD completo de planos.
2. Ativação/inativação de planos.
3. Contratos e aceite first-login.
4. Visão financeira consolidada BRL/EUR.
5. Comunicação operacional.
6. WhatsApp via links.

### P2 — experiência e integrações

1. Google Calendar.
2. ICS/Apple.
3. PWA/mobile real.
4. Ranking/gamificação.
5. Foto/avatar com storage adequado.

### P3 — inteligência

1. Status da IA.
2. Resumo diário.
3. Insight do aluno.
4. Rascunho de mensagens.
5. Sugestão de treino.
6. IA integrada ao Aluno 360°.

## 15. Pendências estruturais identificadas

### Banco/migrations

O projeto antigo já registrava a necessidade de uma baseline limpa. O Team RK também está temporariamente com Flyway desabilitado e Hibernate `ddl-auto: update` no ambiente de produção devido à inconsistência encontrada no banco atual. Isso deve ser tratado como pendência de produção, não como solução definitiva.

### Testes

O legado tinha evidência de CI com PostgreSQL descartável, Prisma e build. O Team RK não deve depender do GitHub Actions neste momento devido ao limite operacional informado. A validação deve usar build local, testes disponíveis e Render/deploy/logs.

### Segurança

O legado registra vulnerabilidades HIGH pendentes. Elas não devem ser copiadas como código; devem ser reavaliadas nas dependências atuais do Team RK.

## 16. Arquitetura alvo

```text
                         TEAM RK / FITHUB
                                │
        ┌───────────────────────┼────────────────────────┐
        │                       │                        │
      CLIENT                 TRAINER                   ADMIN
        │                       │                        │
        └───────────────────────┼────────────────────────┘
                                │
       ┌────────────────────────┼─────────────────────────┐
       │                        │                         │
    Alunos                  Gestão                   Operação
       │                 Planos/Turmas              Sessões
       │                 Matrículas                 Reservas
       │                 Contratos                  Waitlist
       │                                            Presença
       │                                            Reposição
       │
       └─────────────── Aluno 360° ──────────────────────┐
                                                         │
             ┌───────────────┬───────────────┬───────────┤
             │               │               │           │
          Treinos         Nutrição        Evolução   Financeiro
             │               │               │           │
             └───────────────┴───────────────┴───────────┘
                                                         │
                                                  Comunicação
                                                         │
                                                         IA
```

## 17. Decisão final desta auditoria

O projeto antigo comprovadamente contém requisitos valiosos que ainda não estão 100% expostos no Team RK. Portanto, não devemos simplesmente encerrar o legado como descartado.

Ao mesmo tempo, o Team RK já possui uma arquitetura nova e mais adequada para continuar. A consolidação deve ocorrer de forma seletiva:

- recuperar regras;
- recuperar funcionalidades;
- recuperar requisitos de UX;
- não recuperar arquitetura duplicada;
- integrar tudo à fonte de verdade do Team RK.

## 18. Próximo lote recomendado

O próximo lote técnico deve ser:

**Gestão + Agenda operacional**

Abrangendo, em um único ciclo:

1. telas próprias de Turmas e Matrículas;
2. CRUD/ativação de planos;
3. agenda baseada nas sessões existentes;
4. capacidade por horário;
5. reservas/cancelamento/presença;
6. waitlist;
7. reposições;
8. integração desses dados no Aluno 360°;
9. PT-BR/EN;
10. permissões TRAINER/ADMIN/CLIENT;
11. documentação e validação.

O cadastro público de treinador permanece oculto.
