# Kovian

Aplicação desktop privada para Windows, de uso individual, com módulos integrados de gestão, treinamento, financeiro e inteligência artificial.

## Visão Geral

O **KOVIAN** utiliza **React + TypeScript + Vite** na interface e está sendo empacotado como aplicativo Windows com **Tauri 2**. O backend Spring Boot e o banco atual estão em fase de adaptação/auditoria para execução local. O navegador externo não é o cliente operacional pretendido.

### Funcionalidades Principais

1. **Página Institucional & Apresentação de Planos (Landing Page)**:
   - Hero com prévia interativa do painel
   - Apresentação de recursos modulares (CRM, Agenda, Financeiro)
   - Tabela de precificação e comparação de planos (Starter, Pro, Business)
   - Navegação direta para a demonstração e agendamento

2. **Painel Operacional Interativo (Demo Dashboard)**:
   - **Visão Geral**: Métricas consolidadas em tempo real (Receita recebida, Clientes cadastrados, Compromissos de hoje, Valores a receber), gráfico de receitas e resumo do dia.
   - **Clientes & CRM**: Cadastro completo, validação de duplicidade por e-mail e telefone normalizado, histórico de contatos, arquivamento e exportação CSV com sanitização contra injeção de fórmulas.
   - **Agenda & Agendamentos**: Gestão de compromissos com detecção automática de conflito de horários baseada na duração do serviço, validação de horários futuros, fluxo de status (Confirmado, Concluído, Aguardando, Cancelado).
   - **Turmas e Sessões em Grupo**: Controle de capacidade máxima, matrículas, lista de espera automática e registro de presenças (check-in).
   - **Catálogo de Serviços**: Gestão de serviços, durações (5 a 1440 min), preços e ativação/desativação preservando histórico.
   - **Planos e Contratos**: Gestão de mensalidades, periodicidades (Semanal, Mensal, Trimestral, Anual), vigências e status contratual.
   - **Financeiro**: Registro de receitas e despesas, controle de recebimentos pendentes/recebidos, apuração de saldo e exportação CSV.
   - **Identidade Visual White-Label**: Customização de nome da empresa, sigla/avatar e cor de destaque aplicada dinamicamente no tema.
   - **Backup e Restauração**: Exportação e importação de backup em formato JSON com validação estrita de integridade e integridade referencial.
   - **Busca Rápida**: Modal de busca local com atalho de teclado `⌘ K` / `Ctrl+K`.

3. **Página de Agendamento Público (Self-Service Client Booking)**:
   - Fluxo visual para seleção de serviço, data, horário e dados do cliente
   - Com API configurada, consulta disponibilidade e envia a reserva/confirmacão ao servidor
   - Sem API configurada, funciona apenas como demonstração local: horários e códigos são fictícios e não bloqueiam a agenda real
   - A persistência local do modo demo não é compartilhada entre dispositivos

4. **Autenticação & Multi-Workspace**:
   - Suporte a OIDC com Authorization Code + PKCE
   - Modo de demonstração local integrado com persistência no navegador

## Direção atual: KOVIAN Desktop privado

O produto deixou de ter como objetivo atual a distribuição SaaS. A edição ativa é privada, single-user e Windows-first. A arquitetura está documentada em [ADR-001](docs/architecture/ADR-001-KOVIAN-PRIVATE-WINDOWS-DESKTOP.md). O scaffold Tauri e o workflow inicial de build Windows foram adicionados, mas ainda não representam um instalador homologado nem um auto-updater ativo. Consulte [Desktop README](desktop/README.md).

## Estado de produção

O build do frontend e o container podem ser validados no CI, mas isso não significa que o SaaS esteja homologado para clientes reais. Antes de usar em produção, configure e teste a API, PostgreSQL, OIDC, provisionamento de workspace, isolamento entre empresas, persistência compartilhada, TLS/HSTS no proxy externo, backups/restore e testes reais de navegador. Consulte `docs/PROJECT_STATUS.md` para os bloqueios conhecidos. Não use o modo de demonstração como agenda operacional.

## Como Executar

### Pré-requisitos
- Node.js 22+
- npm

### Instalação
```bash
npm install
```

### Desenvolvimento
```bash
npm run dev
```
Acesse a aplicação em `http://localhost:3000`.

### Build de Produção
```bash
npm run build
```

### Verificação de Tipos / Lint
```bash
npm run lint
```


## Preços regionais e idioma

A landing page possui tabelas de preços propostas para Brasil (BRL), Europa (EUR), Estados Unidos (USD) e Canadá (CAD), com cobrança mensal/anual e seleção de idioma/região. Os valores em EUR, USD e CAD são apenas propostas: o checkout de assinatura continua habilitado apenas para BRL. Consulte [a documentação de preços regionais e detecção confiável de país](docs/REGIONAL_PRICING.md) antes de configurar o ambiente de produção.

## Módulo Treinador Ruan IA

O Treinador Ruan IA está sendo incorporado como módulo interno do único KOVIAN. Treinamento, alunos, avaliações, financeiro, agenda e CRM compartilham a mesma aplicação, identidade, workspace, API, banco de dados canônico, autorização e auditoria. Os repositórios históricos são referências de migração, não produtos separados.

A fundação atual apresenta o catálogo auditado do MFIT MCP, sem declarar conexão ativa. Consulte [a arquitetura e os gates de integração](docs/integrations/TRAINER_RUAN_NATIVE_MODULE.md) e a [matriz de portabilidade do domínio](docs/integrations/TRAINER_DOMAIN_PORTING_MATRIX.md).
