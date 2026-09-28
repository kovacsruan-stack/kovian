# Produtos KOVIAN

Este diretório reúne as aplicações e os pontos de integração do ecossistema. Cada aplicação independente mantém seu próprio ciclo de desenvolvimento e configuração.

## Organização

- `kovian-gestao/`: aplicação KOVIAN Gestão existente. Preservar sua configuração e fluxo de publicação.
- `kovi-ai/`, `kovian-analytics/`, `kovian-business/`, `kovian-marketplace/`: áreas já registradas neste repositório.
- `kovian-fitness` e `kovian-finance`: continuam com seus repositórios de domínio como fonte de verdade; não duplicar seus dados ou código operacional aqui.
- Os novos produtos abaixo começam como fundações frontend independentes, com escopo MVP documentado. Isso não significa que backend, autenticação, persistência ou integrações estejam prontos.

## Novas fundações

- [KOVIAN CRM](./kovian-crm/README.md)
- [KOVIAN Agenda](./kovian-agenda/README.md)
- [KOVIAN Marketing](./kovian-marketing/README.md)
- [KOVIAN Academy](./kovian-academy/README.md)
- [KOVIAN Store](./kovian-store/README.md)
- [KOVIAN People](./kovian-people/README.md)
- [KOVI Codex](./kovi-codex/README.md)
- [KOVIAN Social Media](./kovian-social-media/README.md)
- [KOVIAN OS](./kovian-os/README.md)

## Convenções

- Não colocar segredos ou dados reais de clientes no repositório.
- Usar dados demonstrativos claramente identificados até a conexão com serviços reais.
- Respeitar isolamento por organização e permissões no backend; esconder controles na interface não é autorização.
- Mudanças entram por branch e pull request. Não publicar automaticamente a partir deste diretório.
- Antes de conectar APIs, definir contratos, tratamento de erro, estados de carregamento e estratégia de testes.
