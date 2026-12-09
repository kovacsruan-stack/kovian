# KOVIAN 2.0 — Renovação da experiência Studio RK — Fase 1
Data: 09/11/2026
Branch: `feat/kovian-private-windows-desktop`
Escopo desta rodada: revisão da experiência autenticada do Studio RK, preservando contratos de API, regras de negócio, permissões e dados.

## Diagnóstico consolidado

A experiência anterior misturava dois shells de navegação, carregava conteúdo técnico em telas operacionais, mantinha a Agenda centrada em busca/configuração de horários e apresentava o Financeiro como uma sequência de formulários contábeis. Havia também uma regra CSS que ocultava módulos filhos do Acompanhamento Integrado, mesmo quando a aba estava selecionada. A Administração apresentava várias áreas avançadas ao mesmo tempo.

## Implementado nesta fase

### Design system compartilhado
- Novo stylesheet `src/styles/studio-rk-redesign.css`, importado depois do legado.
- Tokens de cor, superfície, borda, sombra, tipografia, espaçamento e raios.
- Padronização de navegação, cards, indicadores, tabelas, formulários, botões, foco acessível e comportamento responsivo para módulos autenticados.
- Estilos compartilhados para dashboard, módulos de Alunos, Treinos, Avaliações, Nutrição, Comunicação, Relatórios e Student 360. A harmonização visual foi aplicada; a revisão aprofundada de cada fluxo ainda permanece.

### Agenda operacional
- Novo componente `OperationalCalendar` com visualizações Dia, Semana e Mês, navegação de período, filtro de status, indicadores e estado vazio.
- Eventos carregados pela API real, usando período selecionado, limite explícito de 200 e fuso IANA do workspace.
- Intervalo temporal half-open `[from, to)`, convertendo meia-noite local para UTC e tratando transições de horário de verão.
- Seleção de atendimento abre detalhes contextuais e mantém ações reais: confirmar, concluir, registrar falta, cancelar e abrir Aluno 360.
- Abas separadas: Calendário, Lista de atendimentos, Turmas, Reposições e Configurações. Configurações de expediente, exceções e recursos deixam de ocupar a área principal do calendário.
- Lista e calendário compartilham o mesmo conjunto de dados do período e são atualizados após mudança de status.

### Financeiro orientado a tarefas
- Separação entre Visão geral, A receber, A pagar, Contabilidade e Cobranças de alunos.
- Resumo por moeda, sem somar valores de moedas diferentes.
- Ações de criação aparecem sob demanda, conforme a área escolhida.
- Documentos filtrados por tipo; baixa parcial/total continua contextual ao documento.
- Plano de contas, lançamentos contábeis e balancete saem do fluxo operacional e ficam na área avançada.
- Assinatura da plataforma KOVIAN foi separada do financeiro do Studio e movida para Administração.
- Limites funcionais permanecem explícitos: conciliação bancária, provedores de cobrança e tributos ainda não estão integrados.

### Acompanhamento Integrado
- Removido o seletor CSS global que escondia Treinos, Avaliações e Nutrição dentro do painel integrado.
- As abas continuam conectadas aos componentes reais de Treinos, Avaliações, Nutrição, KOVIAN IA e Evolução Quinzenal.
- Estado ativo das abas acessível por `aria-pressed` e estilo de foco/seleção.

### Administração menos poluída
- Visão geral substituída por oito cartões de destino.
- Marca, Serviços/Planos, Equipe, Atualizações, MCP, Auditoria, IA/Operações e Plano KOVIAN são apresentados separadamente.
- As áreas avançadas só aparecem quando escolhidas; o retorno à Administração é único, sem uma segunda navegação duplicada.

### Correções técnicas preservadas
- A limpeza seletiva de Service Workers/caches PWA antigos no runtime Tauri continua ativa.
- Correção anterior de injeção Spring no `CustomerController` continua preservada e não foi alterada nesta rodada.
- Não foram executadas migrações no banco persistente nem mudanças nos dados de cobrança.

## Arquivos principais desta fase

- `src/components/OperationalCalendar.tsx`
- `src/lib/operational-calendar.ts`
- `src/components/TrackingHubPanel.tsx`
- `src/AuthGate.tsx`
- `src/main.tsx`
- `src/styles/studio-rk-redesign.css`
- `src/styles.css` (correção de visibilidade do Acompanhamento)
- `tests/studio-rk-ux-redesign-contract.test.mjs`
- `tests/etapa-e-consolidation-contract.test.mjs`
- `tests/unified-navigation-contract.test.mjs`

## Evidências de validação

- Contratos do redesign: 11 aprovados, 0 falhas.
- Suíte Node completa: 386 aprovados, 0 falhas.
- TypeScript project build: aprovado.
- Vite production build: aprovado; bundle final contém os módulos de Agenda, Financeiro, Administração e estilos redesign.
- Tauri Windows release build: aprovado com toolchain privada do KOVIAN; EXE gerado com 13.403.136 bytes e SHA-256 `031FFCD0E48F7FFFD5CE7D09FA68FD67DC71058DBE50ABA20DFE2D2B38733BF3`.
- O linker reportou avisos LNK4099 por PDBs ausentes do CRT; o build release concluiu com sucesso.
- O executável ainda está sem assinatura Authenticode (`NotSigned`); obter certificado Code Signing confiável antes de distribuição pública.
- Auditoria estática de botões: 0 botões sem `onClick` ou submissão de formulário em 36 arquivos TSX examinados.
- Fuso de São Paulo, semana/mês e transição de horário de verão de Nova York verificados com execução da função real de intervalo.
- 11/11 contratos específicos do redesign e 386/386 testes Node gerais passaram antes da última troca estática do import do calendário; TypeScript e Vite passaram novamente depois dessa troca.
- `git diff --check` foi validado nos arquivos tocados; a verificação global do repositório ainda pode apresentar avisos LF/CRLF em arquivos preexistentes fora do escopo.

## Limites desta fase — não declarar concluído

A renovação integral de todas as telas ainda não está concluída. Os módulos Alunos, Treinos, Avaliações, Nutrição, Comunicação, Relatórios e Student 360 receberam a primeira camada visual compartilhada, mas ainda precisam de revisão de fluxos, hierarquia, textos, filtros, estados vazios e validação funcional específica. O Dashboard, o primeiro acesso, o fluxo de login, a gestão de serviços/contratos, o portal do aluno e os fluxos administrativos também precisam de homologação de ponta a ponta.

A Agenda ainda mostra até 200 registros por período; quando a API sinalizar `hasMore`, a interface informa a limitação, mas paginação incremental e carregamento de mais eventos podem evoluir em fase posterior. O componente de evento abre o atendimento e as ações de status existentes, mas a edição detalhada/remarcação deve ser validada por fluxo próprio.

A área financeira continua limitada aos recursos efetivamente disponíveis no backend. Não foram adicionados pagamentos bancários, conciliação, emissão fiscal, cálculo tributário ou cobrança automatizada.

## Preservação e Git

- Backup dos arquivos principais antes das alterações: `D:\GitHub\kovian-preservation\complete-ux-redesign-prechange-20261109`.
- Backups de cada edição: `D:\GitHub\kovian-preservation\edit-backups`.
- Nenhum `reset`, `clean`, `stash`, descarte de mudanças, commit ou push foi executado nesta fase.
- As alterações permanecem no working tree para revisão antes de qualquer checkpoint Git.

## Próxima etapa

1. Validar o build Tauri release e preparar novo executável sem substituir o que está em uso.
2. Instalar o novo build somente após encerrar a instância desktop e preservar o executável anterior.
3. Homologar Agenda, Financeiro e Acompanhamento no WebView2 real.
4. Continuar a renovação detalhada de Alunos, Treinos, Avaliações, Nutrição, Comunicação, Relatórios, Dashboard, Student 360, primeiro acesso e fluxos administrativos.


## Continuidade — paginação e robustez da Agenda operacional — 09/11/2026 21:58 BRT

### Evolução implementada
- A Agenda deixou de parar silenciosamente nos primeiros 200 atendimentos. O limite continua explícito por requisição, mas agora existe carregamento incremental sob demanda.
- A paginação está disponível tanto na visualização Calendário quanto na Lista de atendimentos.
- Cada página usa limit=200 e offset calculado a partir dos registros já carregados.
- A concatenação remove duplicidades por ID e preserva os registros já exibidos em caso de falha na página seguinte.
- A requisição é vinculada ao tenant, intervalo UTC derivado do fuso do workspace, subárea e ciclo de atualização; respostas atrasadas de outro contexto são descartadas.
- O backend já ordena os registros por starts_at e id, garantindo paginação determinística para o mesmo conjunto de dados.
- Fusos horários inválidos agora geram estado de erro controlado, sem interromper o React; o formatador não recorre ao fuso local do computador como fallback silencioso.
- A linha do tempo mantém a faixa padrão 07:00–20:00 e se expande automaticamente para incluir atendimentos reais fora desse intervalo, respeitando o fuso do workspace.

### Validação
- npm run check: aprovado.
- TypeScript project build e Vite production build: aprovados; 1.628 módulos transformados.
- Suíte Node: 403 testes, 403 aprovados, 0 falhas.
- git diff --check: aprovado.
- Maven não foi reexecutado nesta rodada porque não houve alteração no backend Java; a última validação disponível permanece 308 testes, 0 falhas/erros e 4 ignorados.

### Operação e preservação
- A API local existente respondeu HTTP 200.
- A instância KOVIAN Desktop e o backend empacotado em D:\GitHub\KOVIAN foram identificados como processos em execução; não foram encerrados nem substituídos.
- Build Tauri Windows release concluído em diretório temporário isolado, sem bundle/instalador: EXE 13.407.232 bytes, SHA-256 68F2D6D26D62D152C3568451B49232DA73751607FCAB83E36DF61CD64DA0FECE. Foi usado --no-sign; o executável permanece sem assinatura Authenticode. Avisos LNK4099 de PDBs ausentes não impediram a compilação.
- O executável isolado não foi instalado nem iniciado; a instância desktop existente permanece intocada.
- Nenhuma migration, escrita no PostgreSQL, instalação, reinício, commit, push, merge, reset, clean ou stash foi executado.
- MFIT continua sendo exclusivamente uma plataforma externa independente; nenhuma chamada ou escrita externa foi realizada.
