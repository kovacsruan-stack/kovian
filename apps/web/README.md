# Kovian Web

Primeiro shell de interface da plataforma Kovian, criado para evoluir dentro do repositório central.

## Estado atual

- Interface responsiva para desktop e mobile.
- Navegação inicial entre Visão geral, Clientes, Agenda, Financeiro e Serviços.
- Indicadores, agenda e atividade recente com dados explicitamente demonstrativos.
- Estados de interação locais para navegação, busca e avisos.
- Nenhuma autenticação, persistência ou integração de domínio é simulada como funcional.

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

## Próximas integrações

1. Identidade, organizações/tenants e permissões no servidor.
2. API e persistência reais.
3. CRM e serviços.
4. Agenda e prevenção de conflitos.
5. Financeiro através dos serviços proprietários do domínio Finance.
6. Kovi AI por ferramentas autorizadas e auditáveis.

Não utilizar os valores demonstrativos como dados de negócio. Não considerar o shell pronto para produção antes de testes automatizados, revisão de segurança e QA de navegador.
