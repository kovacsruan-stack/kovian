> Languages / Idiomas: [Português (Brasil)](README.pt-BR.md) · [English](README.en.md)

# Kovian

Gestão integrada e white-label para negócios de serviços (clínicas, estúdios, consultorias, salões e profissionais autônomos).

## Visão Geral

O **Kovian** foi reescrito como uma aplicação web moderna em **React + TypeScript + Vite**, preservando integralmente as regras de negócio, funcionalidades e layout original do projeto.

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
   - Agendamento autônomo pelo cliente com seleção de serviço, data e horário livre
   - Reserva temporária com temporizador de contagem regressiva (hold timer)
   - Confirmação de agendamento com emissão de código único
   - Integração direta com a agenda do painel

4. **Autenticação & Multi-Workspace**:
   - Suporte a OIDC com Authorization Code + PKCE
   - Modo de demonstração local integrado com persistência no navegador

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

## Índice da documentação

Consulte o [índice em português](docs/README.md) ou o [índice em inglês](docs/README.en.md) para navegar por arquitetura de produto, contratos, registros, governança, integrações, desenvolvimento, validação e operação.

## Instruções de desenvolvimento

Antes de contribuir, leia o [AGENTS.md](AGENTS.md) e o [índice da documentação](docs/README.md). As instruções registram comandos de validação, limites de segurança e critérios para reorganizar arquivos sem quebrar o projeto.
