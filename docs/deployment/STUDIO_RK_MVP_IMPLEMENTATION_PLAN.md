# KOVIAN — plano de implantação do MVP Studio RK

**Status:** planejamento técnico executável; implementação funcional ainda não concluída.  
**Base de trabalho:** branch privada de piloto, sem alterações em produção ou no Supabase hospedado.  
**Objetivo:** colocar em operação, com segurança, os módulos de alunos, agenda, presença/reposições e financeiro para um único workspace do Studio RK.

## 1. Decisões de escopo

### Incluído no MVP

1. Alunos: cadastro, edição, consulta, arquivamento e importação CSV validada.
2. Agenda: calendário, agendamentos, disponibilidade, prevenção de conflitos e cancelamento.
3. Presença/reposições: sessões, lista de alunos, chamada, créditos e reserva de reposição.
4. Financeiro: contratos/mensalidades, contas a receber, pagamentos, despesas e visão de caixa baseada em lançamentos confirmados.
5. Acesso: uma identidade OWNER, autenticação real e autorização validada pela API.

### Fora do MVP

- Fichas de treino, prescrição ou periodização de exercícios.
- Módulo nutricional.
- SaaS multiempresa comercial, billing da plataforma e white-label avançado.
- Integrações de pagamento automático e disparos externos sem uma etapa própria de autorização e homologação.

## 2. Estado técnico observado na branch de piloto

| Camada | Evidência existente | Situação |
|---|---|---|
| Frontend | `src/App.tsx` exporta o dashboard demonstrativo e contém dados de exemplo e persistência em `localStorage`. | Não serve como fonte de dados reais. |
| Entrada/autenticação | `src/AuthGate.tsx` usa `oidc-client-ts` e configurações OIDC por ambiente. | OIDC existente; Supabase Auth não está conectado de ponta a ponta. |
| Cliente HTTP | `src/lib/api.ts` injeta autenticação via opções do chamador e declara contratos tipados para recursos do domínio. | Reutilizar; não ler tokens de armazenamento do browser. |
| Alunos | `CustomerController` expõe operações tenant-scoped para consulta, criação, edição e importação. | Backend existente; precisa de integração e testes ponta a ponta. |
| Agenda | `BookingController`, `SchedulableResourceController`, `ScheduledSessionController` e `TenantAvailabilityController`. | Regras de disponibilidade e agendamento existentes; validar o fluxo de negócio real. |
| Presença/reposição | `MakeupCreditController` e endpoints de sessões/matrículas. | Ledger de créditos existe; confirmar chamada e ciclo completo na interface. |
| Financeiro | `EnterpriseFinanceController`, documentos, journals, contas e saldo. | Base contábil existe; falta comprovar o fluxo operacional de mensalidade e recebimento na interface. |
| Banco | Flyway V1–V28 no baseline observado, PostgreSQL e políticas RLS/tenant. | Toda evolução deve ser migration versionada e validada em PostgreSQL descartável. |

A existência de controllers, métodos ou tipos não significa que o módulo esteja pronto para uso real. A conclusão depende de integração de interface, autorização, testes de persistência e comportamento transacional.

## 3. Arquitetura de destino

```text
Browser
  └─ React + Supabase Auth
       └─ access token (memória do SDK; renovação controlada)
            └─ Spring Boot Resource Server
                 ├─ valida assinatura, issuer, audience e expiração
                 ├─ resolve membership ativo no servidor
                 ├─ autoriza papel e operação
                 ├─ define contexto tenant para a transação
                 └─ PostgreSQL + RLS + auditoria
```

Regras obrigatórias:

- O frontend nunca decide ou concede o tenant. O slug é somente um seletor; a API valida a membership ativa associada ao `sub` do JWT.
- Não confiar em e-mail, role do browser, tenant enviado no body ou feature flag como autorização.
- Não armazenar bearer tokens manualmente em `localStorage` ou `sessionStorage`.
- Não usar service-role key, senha de banco ou segredo no bundle Vite.
- Erros de rede, 401, 403 ou falha de API nunca podem resultar em fallback para dados demonstrativos.
- Toda query operacional deve ser tenant-scoped e toda escrita deve respeitar autorização, auditoria e constraints do banco.
- Horários devem ser persistidos como instantes com timezone do Studio RK explicitamente configurado; não assumir UTC como horário de exibição.
- Valores financeiros devem usar `BigDecimal` no backend e representação decimal segura; não usar ponto flutuante para cálculo contábil.
- Escritas financeiras, chamada e movimentação de créditos devem ser transacionais e idempotentes quando houver risco de repetição.

## 4. Sequência de execução

### Fase 0 — fundação segura de identidade

- Confirmar no painel Supabase o provider JWT ativo, issuer, audience e algoritmo/chaves, sem alterar configuração hospedada.
- Revisar o endpoint de identidade da API e a resolução de membership.
- Implementar o fluxo de login Supabase no frontend em substituição planejada ao OIDC, sem coexistência ambígua de sessões.
- Criar procedimento administrativo controlado para a primeira conta OWNER e associação ao workspace Studio RK.
- Testar token válido, token expirado, issuer/audience incorretos, usuário sem membership, membership inativa e papel insuficiente.

**Aceite:** somente a conta OWNER autorizada consegue acessar dados; ausência de configuração ou membership resulta em negação.

### Fase 1 — alunos

- Adaptar listagem, pesquisa, filtros, paginação e formulários ao contrato de `CustomerController`.
- Preservar IDs UUID do servidor; não usar nomes como chave relacional.
- Implementar estados de carregamento, vazio, erro, retry e salvamento.
- Validar e-mail, telefone, limites e duplicidade no servidor.
- CSV: pré-visualização, relatório de linhas rejeitadas e confirmação antes de importar.

**Aceite:** criar, editar, pesquisar, arquivar e importar; recarregar a página mantém os dados vindos da API.

### Fase 2 — agenda

- Consumir serviços, recursos, horários de funcionamento, exceções e disponibilidade.
- Criar e editar agendamentos com chave de idempotência.
- Exibir horário na timezone do Studio RK e persistir instante ISO-8601.
- Tratar conflitos HTTP 409 sem duplicar agendamentos.
- Validar cancelamento, reagendamento e estados permitidos.

**Aceite:** dois agendamentos concorrentes não ocupam indevidamente o mesmo recurso/horário; atualização do calendário reflete o banco.

### Fase 3 — presença e reposições

- Listar sessões e matrículas por data/turma.
- Registrar chamada com status permitido e trilha de auditoria.
- Definir política operacional de falta, cancelamento e reposição antes de conceder crédito.
- Consultar saldo e histórico do ledger de créditos.
- Reservar/resgatar crédito com idempotência e bloqueio transacional.
- Não gerar crédito automaticamente só por cancelar uma aula.

**Aceite:** chamada é persistida; saldo não fica negativo em concorrência; repetição de requisição não duplica crédito nem presença.

### Fase 4 — financeiro essencial

- Definir o contrato operacional de mensalidade: competência, vencimento, valor, desconto, status, pagamento parcial e estorno.
- Relacionar cobrança ao aluno e contrato por IDs.
- Usar documentos/lançamentos do backend; não gravar valores diretamente no browser.
- Distinguir previsto, pendente, recebido, vencido, cancelado e estornado.
- Registrar autor, data, origem e chave de idempotência.
- Não ativar gateway, checkout ou cobrança automática no MVP.

**Aceite:** criar cobrança, registrar recebimento, listar pendências e reconciliar totais com os documentos/lançamentos do banco.

### Fase 5 — homologação privada

- Testes unitários e integração com PostgreSQL descartável.
- Testes de autorização e isolamento tenant com pelo menos dois tenants sintéticos.
- E2E dos quatro fluxos principais em Preview protegido por SSO.
- Backup/restore testado em ambiente descartável e auditoria de operações.
- Revisão de acessibilidade, responsividade e erros de rede.
- Checklist de rollback documentado.

**Aceite:** todos os testes obrigatórios passam; nenhum dado de demonstração é confundido com dado real; sem falhas críticas ou altas abertas.

## 5. Contratos funcionais mínimos

### Alunos

- `GET /api/tenants/{tenantSlug}/customers`
- `POST /api/tenants/{tenantSlug}/customers`
- `PATCH /api/tenants/{tenantSlug}/customers/{customerId}`
- `POST /api/tenants/{tenantSlug}/customers/import-csv`

### Agenda

- `/api/tenants/{tenantSlug}/bookings`
- `/api/tenants/{tenantSlug}/availability` e endpoints de recursos/horários existentes — confirmar paths exatos no OpenAPI antes de conectar.
- Usar endpoints de sessão quando o fluxo for aula/turma recorrente, não criar duplicidade conceitual com booking.

### Presença/reposições

- Endpoints de sessões/matrículas/check-in existentes — confirmar contratos e estados no OpenAPI.
- `/api/tenants/{tenantSlug}/customers/{customerId}/makeup-credits`
- Grants e redemptions devem usar chave de idempotência e autorização de staff/owner.

### Financeiro

- Endpoints de contas, journals, documentos e relatórios do `EnterpriseFinanceController`.
- Antes de ligar o frontend, confirmar se existe endpoint de mensalidade operacional ou se será necessário um adaptador de domínio específico.

## 6. Riscos e bloqueios conhecidos

1. O projeto Supabase restaurado não tinha usuários Auth nem registros operacionais nas tabelas principais na última auditoria. A configuração Auth/issuer/audience ainda precisa ser verificada.
2. A branch do piloto mantém um dashboard demonstrativo. O modo privado atual não é uma aplicação operacional e não deve receber dados reais.
3. A PR de autenticação Supabase existente adiciona endpoint de identidade, mas documenta que o frontend ainda usa OIDC e que membership provisioning/E2E não estão concluídos.
4. Há uma proposta separada de otimização RLS (V29), ainda não aplicada ao Supabase hospedado. Não aplicar migration remota como parte deste MVP.
5. CI pode não executar jobs por indisponibilidade de runner/créditos. Não declarar testes aprovados sem saída real de execução local ou CI.

## 7. Proteções desta execução

- Branch de trabalho isolada da branch de piloto.
- Não fazer merge em `main`.
- Não publicar produção nem acionar deploy de produção.
- Não alterar Supabase hospedado, Auth, usuários, secrets, migrations remotas ou dados.
- Não alterar Render/Vercel settings nem variáveis existentes.
- Previews, se gerados automaticamente pelo GitHub/Vercel, devem permanecer privados e ser tratados como homologação.
- Toda mudança de infraestrutura remota ou provisionamento da primeira conta OWNER exige autorização específica.

## 8. Próxima fatia de implementação

A primeira entrega de código deve ser a autenticação real e o bootstrap seguro do workspace OWNER. Depois disso, conectar alunos primeiro, pois os demais módulos dependem da identidade do aluno. Em seguida, agenda, chamada/reposições e financeiro.

A interface demonstrativa deve permanecer explicitamente separada até que cada tela seja substituída por dados da API e os testes de integração passem.
