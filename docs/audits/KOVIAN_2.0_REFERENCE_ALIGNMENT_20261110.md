# KOVIAN 2.0 — Alinhamento visual Studio RK
Data: 10/11/2026

## Referências adotadas

As três imagens enviadas pelo usuário foram definidas como referências visuais para:
- Início: dashboard operacional com saudação, quatro KPIs, agenda do dia, desempenho, financeiro e Treinador Ruan IA.
- Alunos: indicadores reais, pesquisa, filtros, alternância tabela/cartões, frequência, próxima aula, ações e painel de retenção.
- Agenda & Presença: indicadores do dia, calendário dia/semana/mês, sessões em grupo, capacidade, check-in, próximas aulas e ações rápidas.

A implementação preserva o shell autenticado do KOVIAN e a identidade Studio RK. Os números ilustrativos das imagens não foram copiados para o banco ou usados como dados de demonstração na experiência autenticada.

## Ajustes aplicados nesta sessão

### Diretório de alunos
- Corrigida a normalização Unicode usada na pesquisa sem acentos. A expressão anterior escapava incorretamente o intervalo Unicode, prejudicando buscas por nomes acentuados.
- Corrigida a separação de nomes para iniciais de avatar, usando whitespace real.
- Criado `listAllCustomers`, que percorre a API tenant-scoped em páginas de 100, deduplica por ID e não declara sucesso parcial quando o limite de offset do backend é atingido.
- AuthGate passou a carregar todas as páginas disponíveis, para que os totais e a paginação local não parem silenciosamente nos primeiros 100 alunos.

### Agenda & Presença
- Os KPIs superiores agora calculam confirmações e faltas do dia selecionado, em vez de misturar totais do período com um cartão identificado como diário.
- Corrigido texto com mojibake na legenda do cartão de atendimentos.
- Mantidos filtros, calendário mensal, timeline, sessões, check-in, ações de presença/falta e navegação para as demais áreas.

### Regressão e qualidade
- Adicionados testes de contrato para normalização de nomes, paginação completa de alunos e semântica dos KPIs da agenda.
- Incluído `student-directory-reference-contract.test.mjs` no comando oficial `npm test`.

## Validação

- `npm run check`: build TypeScript/Vite aprovado, 1.631 módulos transformados.
- Suíte Node: **434 testes aprovados, 0 falhas, 0 ignorados**.
- Testes específicos de Alunos e Agenda: **18/18 aprovados**.
- `git diff --check`: aprovado.
- Nenhum dado real foi substituído por valores das imagens.
- Nenhuma migration, alteração de banco, instalação, commit ou publicação foi executada nesta sessão.

## Limitações e próximos passos

- A conferência final de fidelidade visual precisa ocorrer com a aplicação aberta em resolução de desktop equivalente às referências e em viewport móvel/tablet. A validação executada nesta sessão foi build e teste automatizado de contratos, não uma inspeção visual pixel a pixel por navegador.
- A lista de alunos continua dependente dos limites de paginação expostos pela API. Acima do limite de offset, a tela recebe erro explícito em vez de apresentar um total truncado.
- Fotos de perfil reais só devem ser exibidas quando fornecidas pelo perfil autenticado ou pelo cadastro; os dados ilustrativos das referências não são importados.

## Continuidade — Financeiro e integridade assíncrona do dashboard

### Financeiro
- Aplicado tema escuro premium em grafite/índigo/violeta ao módulo autenticado de Financeiro, preservando os fluxos e contratos existentes.
- Harmonizados navegação secundária, cartões por moeda, ações, movimentações recentes, formulários, tabelas, estados vazios e foco acessível.
- Estilos responsivos dedicados para telas menores.
- Nenhum valor ilustrativo das referências foi inserido. Os totais continuam separados por moeda e vinculados ao ledger real.
- Gráficos de forma de pagamento e métricas de conciliação não foram simulados: dependem de dados/provedores que ainda não estão integrados.

### Dashboard — concorrência entre tenants
- MyDayPanel agora usa uma geração monotônica de carregamento para invalidar respostas assíncronas obsoletas.
- Troca de workspace, identidade da API ou desmontagem do componente invalida requisições pendentes.
- Atualizações tardias não sobrescrevem dados do workspace atual nem alteram os indicadores de carregamento.
- Adicionado teste de regressão para o ciclo de vida assíncrono.

### Validação desta continuidade
- npm run check: TypeScript e Vite aprovados; 436 testes Node aprovados, 0 falhas, 0 ignorados.
- Maven Wrapper clean verify: 328 testes, 0 falhas, 0 erros, 4 ignorados.
- Contratos de plataforma: 2 produtos, 5 contratos e 33 módulos aprovados.
- git diff --check: aprovado; permanecem apenas avisos conhecidos de normalização LF/CRLF em arquivos preexistentes.
- JAR local de validação gerado em apps/api/target; não foi instalado nem copiado para a distribuição.

### Limites
- A fidelidade final ainda exige inspeção visual no WebView2 em resolução desktop e tablet/mobile.
- A API Financeira ainda precisa de resumo/paginação completa para o conjunto de documentos operacionais acima do limite por requisição.
- PostgreSQL 16 descartável: 370 testes, 0 falhas, 0 erros, 2 ignorados; migrations V1–V41, roles restritas e FORCE RLS validados. V42/V43 foram excluídas somente da cópia temporária conforme o escopo aprovado; container removido.
- Nenhuma migration, instalação, reinício de serviço, commit, push, merge ou sincronização externa foi realizada.


## Continuidade — calibração de viewport e verificação da instalação Windows (10/11/2026)

### Diagnóstico da instalação em execução
- A captura da janela real foi feita no host RUAN-NOTE, a partir do processo D:\KOVIAN\kovian-desktop.exe (PID 49008).
- A tela capturada ainda exibia a navegação anterior, controles claros no diretório de alunos e corte horizontal no conteúdo à direita.
- Foi comparado o SHA-256 do executável instalado com o executável recém-compilado no repositório: os arquivos são diferentes. Portanto, a captura representa a instalação anterior, não o código atualizado em D:\GitHub\kovian.
- O backend da instalação existente permaneceu ativo em 127.0.0.1:18741 (PID 44072). Nenhum processo foi encerrado e nenhuma pasta da instalação foi sobrescrita.

### Correção do shell e responsividade
- A causa do corte horizontal foi tratada na origem: o viewport principal combinava largura calculada com crescimento flexível, enquanto a barra lateral reservava largura fixa excessiva.
- O shell passa a reservar 216 CSS px para a sidebar em desktop e atribuir o espaço restante ao viewport principal via flex: 1 1 0, com min-width: 0 e contenção horizontal.
- A barra superior passa a distribuir busca/comandos de um lado e status/notificações/Novo Atendimento do outro, sem esconder ações exigidas pela referência.
- Os módulos Início, Alunos, Agenda e Financeiro passam a respeitar max-width: 100% e não podem forçar o viewport a crescer horizontalmente.
- Foram preservados breakpoints específicos para tablet e mobile.

### Verificação de qualidade
- npm run build: TypeScript e Vite concluídos com sucesso.
- Contratos/regressões direcionados: 76 testes aprovados, 0 falhas.
- Incluído contrato explícito para proporções do shell, contenção horizontal e presença dos elementos da barra superior.
- O instalador ainda precisa ser reconstruído com a última calibração e instalado após o encerramento voluntário da versão anterior para que a validação visual final seja feita no WebView2 com o binário correto.
- Esta continuidade não modifica registros do Studio RK, banco PostgreSQL, migrations, credenciais, instalação ativa, branch ou commits.

## Continuidade — AutoUpdater nativo e publicação de releases (10/11/2026)

### Correção de direção
- O usuário confirmou corretamente que o KOVIAN já possui AutoUpdater e não deve exigir reinstalação manual a cada alteração.
- O caminho suportado para o Studio RK é `PRIVATE_LOCAL_AUTO_UPDATE`: plugin Tauri 2, endpoint local loopback, chave pública Minisign embutida no build, ZIP NSIS assinado, download com integridade verificada e instalação mediante aprovação no próprio aplicativo.
- O perfil `PRIVATE_FIRST_INSTALL` é somente bootstrap e desativa o updater. O bundle reference v4 desta sessão foi gerado por engano com esse perfil; o arquivo foi removido da pasta de entrega e o backup técnico foi preservado. Não usar esse v4 como atualização.

### Estado real do Update Center
- GET do manifesto Tauri para `windows-x86_64`, canal BETA, consultado com currentVersion 1.0.1, 1.0.2 e 1.0.3 retornou `204 No Content` em todos os três casos: não há release mais nova publicada/visível no catálogo do backend neste momento.
- O storage local contém pacotes históricos 1.0.0 e 1.0.1 e diretórios temporários 1.0.0. A existência desses arquivos no disco não comprova publicação, aprovação ou disponibilidade no Update Center.
- O processo KOVIAN e o backend loopback permaneceram em execução. Nenhum restart foi realizado.

### Defeito de autorização encontrado e corrigido no código-fonte
- `scripts/publish-local-release.ps1` enviava `X-Kovian-Desktop-Token` para operações de `/api/platform/releases`, mas `SecurityConfig` exige `ROLE_PLATFORM_ADMIN`; o proprietário local do desktop não possui essa autoridade.
- `PlatformAdminAuthenticationFilter` só autenticava `/api/admin/**`, deixando também as rotas de `/api/platform/releases/**` sem resolução da sessão administrativa.
- O filtro agora reconhece `/api/admin/**` e `/api/platform/releases/**`, sem aceitar token OIDC de tenant nem ampliar a autoridade local do desktop.
- O publicador agora usa exclusivamente `KOVIAN_ADMIN_SESSION_TOKEN` para registrar, submeter, aprovar e publicar a release, envia `X-Kovian-Admin-Token` e falha explicitamente quando `-RegisterWithApi` é solicitado sem uma sessão administrativa real. Não aceita mais o token do desktop para escrita global.
- Regressões adicionadas em `PlatformAdminControllerTest.java` e `tests/kovian-update-center-e2e.test.mjs` para cobrir autenticação da rota de release e impedir uso do token local.

### Validação após a correção
- `PlatformAdminControllerTest`: **10/10 testes aprovados**, BUILD SUCCESS.
- Contratos Node do Update Center, storage e ciclo nativo: **17/17 testes aprovados**.
- Parser PowerShell do publicador: aprovado.
- Asserções de fonte para sessão administrativa e rotas de release: aprovadas.
- `git diff --check`: aprovado; apenas avisos conhecidos de normalização LF/CRLF em arquivos preexistentes.

### Limites e próxima publicação
- O token `PLATFORM_ADMIN` não foi obtido nem exposto nesta sessão. Portanto, nenhuma release foi cadastrada, aprovada ou publicada, e o endpoint continua retornando 204.
- A próxima build de atualização deve usar `PRIVATE_LOCAL_AUTO_UPDATE`, preservar a chave DPAPI/public key já provisionada e incrementar SemVer acima da versão instalada. O pacote publicado deve ser o ZIP Tauri assinado, não o MSI/EXE isolado.
- O ciclo operacional esperado é: build assinado -> validar assinatura/versão -> registrar e aprovar release com sessão `PLATFORM_ADMIN` -> publicar BETA -> verificar `latest.json` -> o próprio KOVIAN detecta, baixa e apresenta a aprovação para instalar.
- Não foi alterado banco PostgreSQL, nenhum dado do Studio RK, credenciais DPAPI ou a instalação ativa. Nenhum commit, push, deploy, migration ou reinício foi executado.

## Continuidade — monitor global do AutoUpdater (10/11/2026)

- A verificação automática foi movida de `AutoUpdateSettingsPanel` para o serviço `startDesktopAutoUpdateMonitor` em `src/lib/desktopUpdater.ts`, acionado pelo `AuthGate` depois que a sessão desktop autenticada disponibiliza `apiOptions`.
- O monitor consulta imediatamente no startup (respeitando `checkOnStartup`) e periodicamente segundo `periodicCheckIntervalSeconds` do Update Center. Intervalo é limitado defensivamente entre 15 minutos e 24 horas, com fallback de 6 horas.
- Antes de consultar o Tauri, valida o endpoint/chave pública do runtime nativo, o endpoint/chave pública do backend e a política de updater habilitado. Respeita canal STABLE/BETA e `postponedUntil`.
- Quando uma release assinada está disponível, o monitor baixa/verifica o pacote Tauri e mantém a referência do update em memória. Não chama instalação nem reinicia automaticamente.
- Foi criado o evento `kovian:desktop-update-staged`; o painel de Administração apenas acompanha o evento/estado em memória e apresenta a aprovação. Abrir Administração não dispara um segundo timer nem um download duplicado.
- O teste de regressão confirma que o monitor inicia na raiz autenticada, realiza staging pelo updater nativo e não instala sozinho. O painel não mantém `setInterval`.
- Validação após a refatoração: `npm run build` aprovado (TypeScript + Vite, 1.631 módulos); **44/44 testes** das suítes `auto-update-engine`, `kovian-update-center-e2e`, `updater-storage-path` e `studio-rk-updater-e2e-real`; `git diff --check` aprovado.
- A publicação ainda aguarda uma sessão válida `PLATFORM_ADMIN`. A consulta ao manifesto BETA retorna 204, então não há release nova disponível para o monitor detectar. Nenhuma instalação/reinicialização do app em uso, alteração de banco, commit ou publicação foi feita.


## Continuidade — consolidação da navegação e reconciliação dos contratos (11/11/2026)

### Ajustes aplicados via SentinelX
- A navegação lateral autenticada foi consolidada em oito áreas: Início, Alunos, Agenda & Presença, Acompanhamento, Financeiro, Comunicação, Relatórios e Administração.
- Treinos, Avaliações Físicas, Nutrição, KOVIAN IA & Decisões e Evolução Quinzenal permanecem como subáreas do Acompanhamento; a alteração remove apenas entradas duplicadas do menu principal, não os módulos.
- O badge de mensagens não lidas e os estados de navegação existentes foram preservados.
- Os contratos de navegação e UX foram atualizados para refletir a arquitetura consolidada. Também foi corrigida uma expectativa obsoleta do contrato CRM: o painel de alunos apresenta “Destaques do mês”, com métricas de comparecimento e retenção reais, e não o título antigo “Retenção de clientes”.
- O contrato do filtro de administrador foi atualizado para verificar o escopo atual de autenticação das rotas administrativas e de publicação de releases.

### Validação
- Build TypeScript/Vite: aprovado.
- Contratos direcionados de navegação, consolidação e UX Studio RK: 32/32 aprovados.
- Suíte Node completa: 440/440 aprovados, 0 falhas, 0 ignorados.
- `git diff --check`: aprovado; apenas avisos conhecidos de normalização LF/CRLF em arquivos preexistentes.
- Nenhuma migration, alteração de banco, modificação de dados do Studio RK, instalação, reinício do aplicativo, publicação de release, commit ou push foi executado.

### Pendências preservadas
- A revisão visual final ainda depende de inspeção no WebView2 real em desktop, tablet e mobile.
- A limpeza de arquivos de backup e artefatos históricos não foi executada: os 87 arquivos modificados e 215 não rastreados já existiam no working tree antes desta rodada e precisam de classificação individual antes de qualquer remoção.
- O AutoUpdater nativo foi preservado. Esta rodada não gerou nem publicou uma nova release; a disponibilidade de atualização depende de pacote assinado e release aprovada no Update Center.
