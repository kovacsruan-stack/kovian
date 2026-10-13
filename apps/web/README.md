# Kovian Web

Shell responsivo e protótipo interativo da experiência unificada Kovian, desenvolvido no repositório central.

## Funcionalidades demonstrativas

- Navegação entre visão geral, CRM, agenda, financeiro, serviços, relatórios e configurações.
- Cadastro local de clientes e pesquisa por nome, e-mail ou telefone.
- Criação de agendamentos com verificação básica de conflito por data/horário e alteração de status.
- Lançamentos demonstrativos de receita/despesa, com validação de valor, status e totais calculados.
- Catálogo demonstrativo de serviços e indicadores derivados dos registros locais.
- Persistência apenas no `localStorage` do navegador para facilitar a validação do fluxo.
- Layout responsivo, formulários acessíveis e avisos explícitos para ações ainda não integradas.

## Limites importantes

Esta aplicação ainda **não é uma aplicação de produção**. Os dados iniciais são fictícios e o estado salvo localmente não é compartilhado entre usuários ou dispositivos. Não há autenticação, autorização real, API, banco de dados do servidor, multi-tenancy, isolamento entre empresas, integração bancária, envio de notificações ou conexão real com Kovi AI. A verificação de conflitos da agenda é local e não protege contra concorrência de múltiplos usuários.

Os lançamentos financeiros são demonstrativos: não atualizam banco, ledger contábil ou sistemas de pagamento. Não utilizar os totais como registros oficiais.

## Desenvolvimento

```bash
npm install
npm run dev
```

## Validação

```bash
npm run typecheck
npm run build
```

## Próximas etapas de engenharia

1. Identidade, organizações/tenants, membership, papéis e permissões verificados no servidor.
2. API e persistência reais com isolamento por tenant e migrações versionadas.
3. CRM e catálogo de serviços com validação, auditoria e testes.
4. Agenda com prevenção transacional de conflitos, idempotência e regras de recorrência.
5. Integração financeira via serviços proprietários do domínio Finance, mantendo ledger e invariantes.
6. White-label com marca/domínio e módulos habilitados por tenant.
7. Kovi AI via ferramentas autorizadas, contexto tenant-aware, aprovação para ações de impacto e trilha de auditoria.
8. Testes automatizados, segurança, isolamento entre tenants e QA de navegador antes de qualquer release de produção.
