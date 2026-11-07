# Kovian

Aplicação desktop privada para Windows, de uso individual, com módulos integrados de gestão, treinamento, financeiro e inteligência artificial.

## Visão Geral

O **KOVIAN** utiliza **React + TypeScript + Vite** na interface e está sendo empacotado como aplicativo Windows com **Tauri 2**. O backend Spring Boot e o banco atual estão em fase de adaptação/auditoria para execução local. O navegador externo não é o cliente operacional pretendido.

### Funcionalidades Principais

1. **Painel Operacional**:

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

2. **Agendamento interno**: agenda e disponibilidade integradas ao domínio local. Recursos públicos de autoagendamento não fazem parte da edição desktop privada.

## Direção atual: KOVIAN Desktop privado

O produto deixou de ter como objetivo atual a distribuição SaaS. A edição ativa é privada, single-user e Windows-first. A arquitetura está documentada em [ADR-001](docs/architecture/ADR-001-KOVIAN-PRIVATE-WINDOWS-DESKTOP.md). O scaffold Tauri e o workflow inicial de build Windows foram adicionados, mas ainda não representam um instalador homologado nem um auto-updater ativo. Consulte [Desktop README](desktop/README.md).

## Estado de produção

O build do frontend e o container podem ser validados no CI, mas isso não significa que o SaaS esteja homologado para clientes reais. Antes de usar em produção, configure e teste a API, PostgreSQL, OIDC, provisionamento de workspace, isolamento entre empresas, persistência compartilhada, TLS/HSTS no proxy externo, backups/restore e testes reais de navegador. Consulte `docs/PROJECT_STATUS.md` para os bloqueios conhecidos. Não use o modo de demonstração como agenda operacional.

## Como Executar

### Pré-requisitos para desenvolvimento
- Windows 10/11 x64
- Node.js 22+
- Rust stable e Microsoft C++ Build Tools para compilar o desktop

### Instalação
```bash
npm install
```

### Desenvolvimento
```bash
npm run dev
```
Acesse a interface de desenvolvimento em `http://127.0.0.1:3000` (somente loopback).

### Build de Produção
```bash
npm run build
```

### Verificação de Tipos / Lint
```bash
npm run lint
```


## Módulo Treinador Ruan IA

O Treinador Ruan IA está sendo incorporado como módulo interno do único KOVIAN. Treinamento, alunos, avaliações, financeiro, agenda e CRM compartilham a mesma aplicação, identidade local, API, banco de dados canônico e auditoria. Os repositórios históricos são referências de migração, não produtos separados.

A fundação atual apresenta o catálogo auditado do MFIT MCP, sem declarar conexão ativa. Consulte [a arquitetura e os gates de integração](docs/integrations/TRAINER_RUAN_NATIVE_MODULE.md) e a [matriz de portabilidade do domínio](docs/integrations/TRAINER_DOMAIN_PORTING_MATRIX.md).
