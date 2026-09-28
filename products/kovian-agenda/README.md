# KOVIAN Agenda

Gerencie horários, compromissos, recorrências e lembretes.

## Escopo inicial

- **Agenda:** Visualize compromissos e disponibilidade.
- **Reservas:** Organize solicitações e confirmações.
- **Recorrências:** Planeje eventos repetidos.
- **Lista de espera:** Acompanhe pessoas aguardando um horário.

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
