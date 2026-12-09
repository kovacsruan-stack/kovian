# Velora + KOVIAN — Consolidação de Relacionamento e Operação

**Escopo:** Studio RK  
**Status:** Especificação de integração nativa; não representa integração externa já homologada.  
**Arquitetura canônica:** KOVIAN mantém os dados e a inteligência; WhatsApp é o canal de relacionamento; MFIT é o ambiente externo de execução quando houver transporte servidor-a-servidor oficialmente disponível.

## 1. Decisões preservadas

- Velora é a camada de relacionamento e operação do Studio RK, incorporada ao KOVIAN; não deve criar um segundo cadastro de alunos nem uma segunda fonte de verdade.
- O KOVIAN é o histórico longitudinal e o sistema de registro canônico.
- O WhatsApp é canal de comunicação e entrega de links/avisos, não banco de dados nem motor de regras.
- O MFIT continua sendo a plataforma externa de execução/consulta de treinos, condicionada a credenciais e API/MCP oficial acessível ao backend.
- O acompanhamento quinzenal, as avaliações, os documentos alimentares, os treinos e os avisos devem convergir para o Aluno 360°.
- A operação nutricional é conduzida pelo treinador; a validação de prescrição alimentar é presencial por nutricionista parceira. Não criar login obrigatório para a nutricionista.
- Pacotes do Studio RK devem admitir configurações flexíveis; faltas seguem a regra comercial definida pelo Studio e pagamentos Pix são registrados como recebimentos confirmados manualmente até existir integração bancária homologada.

## 2. Fluxo operacional alvo

1. **Convite quinzenal:** KOVIAN agenda a solicitação e gera link público de uso único, com validade limitada.
2. **Coleta:** aluno responde check-in e informa medidas/observações; consentimento e validação de campos são obrigatórios.
3. **Registro:** respostas, avaliações e histórico ficam vinculados ao aluno e tenant no KOVIAN.
4. **Comparação:** motor determinístico calcula deltas e sinaliza pontos que exigem atenção; IA pode produzir minuta explicável, nunca decisão clínica autônoma.
5. **Revisão humana:** treinador revisa, edita, aprova ou rejeita a recomendação. Nenhuma alteração de treino é aplicada automaticamente.
6. **Documento:** relatório/PDF é gerado a partir dos dados persistidos e só pode ser marcado como aprovado após revisão humana. Conteúdo nutricional permanece minuta até validação presencial da nutricionista.
7. **Execução externa:** alterações de treino aprovadas podem ser preparadas em preview MFIT; transporte só ocorre após confirmação de API/credenciais oficiais e reconciliação.
8. **Comunicação:** WhatsApp envia aviso/link pelo outbox, com idempotência, opt-out e histórico; envio real continua desligado até homologação e autorização operacional.

## 3. Reaproveitamento obrigatório — sem duplicação

| Necessidade Velora | Componente KOVIAN canônico |
|---|---|
| Cadastro, histórico e contexto do aluno | Customers + Student 360° |
| Agenda, presença e reposição | Scheduling + Session Attendance + Makeup Credit Ledger |
| Pacotes e recorrência | Memberships / planos e regras comerciais existentes; completar lacunas sem novo cadastro paralelo |
| Cobranças e Pix | Financeiro do cliente / lançamentos e recebimentos manuais auditáveis |
| Avaliações e medidas | Trainer Physical Assessments + KOVIAN IA Evolução |
| Acompanhamento quinzenal | Trainer Wellness Checkins + Public Assessment Forms |
| Anamnese e consentimento | Trainer Anamnesis + token público |
| Minutas de treino e aprovação | Trainer Recommendation Service + Workout Plans |
| Nutrição e validação | Nutrition Module + aprovação humana / validação externa presencial |
| Relatórios e PDFs | Trainer Evolution Reports + camada documental |
| Mensagens e avisos | WhatsApp Evolution + transactional outbox |
| Execução/consulta de treino externo | MFIT Integration Adapter + reconciliation ledger |

## 4. Contratos de segurança e integridade

- Toda leitura/escrita de dados de aluno é tenant-scoped e protegida por RLS.
- Links públicos armazenam somente hash SHA-256; token deve ser single-use, não expirado e do tipo correspondente à rota.
- O consumo do token deve ocorrer atomicamente antes dos writes dentro da mesma transação; falha de persistência reverte o consumo.
- Rate limiting para formulários públicos deve ser distribuído/persistente e baseado em identificadores não sensíveis; não depender apenas de memória local.
- Recomendações concorrentes devem usar transições condicionais por status/versionamento para impedir dupla aprovação.
- PDFs e documentos precisam de autorização tenant-scoped, URLs de download temporárias e auditoria.
- Mensagens externas devem ser criadas em outbox antes do transporte; retries idempotentes e dead-letter observável.
- Nenhum webhook pode confiar apenas em um nome de instância quando uma credencial global compartilhada permite falsificação.
- Não registrar tokens, chaves, dados clínicos completos ou payloads sensíveis em logs.

## 5. Estado técnico observado nesta auditoria

**Já existentes no código:** Student 360°, avaliações físicas, check-ins, anamnese pública, tokens de avaliação, motor determinístico de evolução, recomendações com revisão humana, módulo de nutrição, MFIT preview/reconciliation, WhatsApp Evolution/outbox e áreas de presença/financeiro.

**Hardening aplicado nesta rodada:** consumo do token público passou a exigir tipo esperado, validade temporal e uso único atômico; rotas de anamnese/check-in reivindicam o token antes de persistir e retornam conflito quando já usado, expirado ou incompatível. TTL de emissão limitado a 5 minutos–30 dias e tipos aceitos restritos a ANAMNESIS/CHECKIN.

**Validação executada:** migrações V1–V41 aplicadas em PostgreSQL 16.15 descartável; 339 testes Maven executados, 0 falhas, 0 erros, 1 skip. O banco local persistente e Supabase não foram alterados.

## 6. Pendências antes de declarar Velora operacional

1. Implementar rate limiting distribuído nos endpoints públicos e testar abuso/concorrência.
2. Tornar transições de aprovação de recomendação atomicamente condicionais (status PENDING) e testar corrida entre revisores.
3. Homologar geração, armazenamento, autorização e entrega de PDF com dados reais do aluno e consentimento.
4. Completar reconciliação MFIT com transporte servidor-a-servidor oficial; não reutilizar sessão MCP do ChatGPT.
5. Substituir autenticação Evolution global compartilhada por segredo/assinatura verificável por instância suportada pelo provedor.
6. Definir e testar regras de pacotes, faltas, reposições e recebimentos Pix no ledger canônico, sem duplicar Membership/Financeiro.
7. Validar o fluxo ponta a ponta no Studio RK com envio externo desabilitado durante homologação.

## 7. Limites de execução

- Migração V42 permanece fora do escopo aprovado e não foi aplicada. O gate de integração PostgreSQL remove V42 da cópia temporária de teste e valida somente V1–V41.
- Nenhum envio real de WhatsApp, escrita MFIT, deploy, alteração Supabase, primeiro acesso Studio RK, instalação ou publicação foi executado nesta rodada.