# KOVIAN CRM

Centralize leads, contatos, oportunidades e próximos passos comerciais.

## Escopo inicial

- **Leads e contatos:** Organize empresas, pessoas, origem e responsável.
- **Pipeline comercial:** Acompanhe oportunidades por etapa e valor.
- **Follow-ups:** Priorize retornos e atividades por vencimento.
- **Conversão:** Visualize evolução do funil e resultados.

## Estado

Fundação inicial de frontend em React, TypeScript e Vite. A interface usa conteúdo demonstrativo. Backend, autenticação, persistência, permissões, integrações externas e testes end-to-end ainda precisam ser implementados e validados antes de produção.

## Executar localmente

```bash
npm install
npm run dev
```

Build: `npm run build`.

## Segurança e integração

- Não inserir credenciais, tokens ou dados pessoais reais.
- Implementar autorização no servidor e isolamento por organização antes de conectar dados reais.
- Definir contratos de API e estados de loading, erro e vazio para cada fluxo.
- Não publicar automaticamente; usar revisão e aprovação explícitas.
