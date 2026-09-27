# KOVIAN Gestão — checklist antes da publicação

Esta lista é para a etapa de publicação no AppDeploy. O commit no GitHub, por si só, não altera o aplicativo publicado.

## Código preparado no GitHub
- [x] Snapshot completo do frontend e arquivos de configuração.
- [x] Removidos do backend versionado os cadastros reais usados anteriormente como dados iniciais.
- [x] Campo Modalidade alterado para seletor ligado ao catálogo.
- [x] Validação de salvamento exige modalidade para alunos e aulas.
- [x] Campos Aluno em Aulas/Pagamentos alterados para seletores de registros.
- [x] Controles de formulário móveis com fonte mínima de 16px para evitar zoom automático do Safari ao focar.
- [x] Cenário de QA para seleção de modalidade incluído.
- [x] Selecionar modalidade no cadastro de aluno pode preencher mensalidade e frequência do catálogo.
- [x] Selecionar aluno em pagamentos preenche o valor e sugere vencimento quando o campo está vazio.
- [x] Selecionar aluno em aulas preenche a modalidade vinculada, quando disponível.
- [x] Cabeçalho móvel compacto: nome ao lado da marca, sem e-mail e sem botão Sair duplicado.
- [x] Corrigido o reconhecimento de datas/status no filtro de pagamentos atrasados.
- [x] Cenário de regressão para preenchimento de pagamento/aula incluído em `tests/tests.json`.
- [x] Seletores de aluno em aulas e pagamentos usam o ID do cadastro, não o nome visível.
- [x] Nomes iguais são diferenciados no seletor por telefone ou sufixo do ID.
- [x] Registros antigos sem `studentId` continuam identificáveis como cadastro legado até seleção explícita.
- [x] Falha ao atualizar listas auxiliares é apresentada separadamente de um cadastro/importação já concluídos.
- [x] Suíte de QA ampliada para 15 cenários documentados em `tests/tests.json`.

## Validar no AppDeploy antes de publicar
- [ ] Aplicar as alterações do GitHub ao snapshot de origem do AppDeploy.
- [ ] Entrar com a conta Google autorizada e confirmar bloqueio de outras contas.
- [ ] Confirmar que os alunos existentes permanecem no banco e que nenhum cadastro duplicado é criado.
- [ ] Criar e editar um aluno, selecionando modalidade pelo catálogo.
- [ ] Criar/editar uma aula e selecionar aluno e modalidade.
- [ ] Abrir Pagamentos e selecionar o aluno; validar valor, vencimento e estado.
- [ ] Testar navegação em iPhone, rolagem, teclado e foco dos campos sem zoom automático.
- [ ] Testar navegação por todas as abas, botões de editar/excluir, filtros e exportação CSV.
- [ ] Conferir relatórios e geração de mensalidades sem duplicação.
- [ ] Revisar logs, erros de rede e resultados de QA/E2E.
- [ ] Publicar somente após os testes e confirmar a URL/versão publicada.

## Estado desta rodada — 2026-09-27

As alterações de código foram gravadas no repositório GitHub `kovacsruan-stack/kovian`, dentro de `products/kovian-gestao`. **Não houve publicação no AppDeploy nesta rodada.** A publicação continua bloqueada até a sincronização do snapshot, os testes com a base existente e a validação real no iPhone descritos acima.

## Dados
Não importar nem versionar dados pessoais de alunos no repositório. A validação deve usar o banco já existente e registros de teste identificáveis, removidos ao final.


## Próxima etapa — indicadores financeiros e evolução segura (2026-09-27)
- [x] Adicionar indicadores de valores recebidos no mês e cobranças integrais em aberto/vencidas ao Dashboard.
- [x] Evitar tratar pagamentos parciais como saldo integral, pois o modelo atual não registra o valor recebido parcialmente.
- [x] Documentar o roadmap de financeiro, agenda/presença, mobile, lembretes, segurança/backups e crescimento.
- [x] Adicionar cenário de regressão para os indicadores financeiros.
- [ ] Executar build/typecheck e testes de fluxo no ambiente de desenvolvimento.
- [ ] Conferir os indicadores contra registros de teste isolados e, depois, reconciliar somente leitura com a base existente.
- [ ] Não publicar, migrar ou alterar a base online sem autorização explícita.


## Financeiro — recebimentos parciais (2026-09-27)
- [x] Adicionar campo opcional de valor recebido aos pagamentos, preservando registros antigos.
- [x] Bloquear valor recebido superior ao valor original da cobrança.
- [x] Calcular saldo restante quando o recebimento estiver explicitamente informado.
- [x] Não inferir valores recebidos de pagamentos parciais legados sem esse campo.
- [x] Adicionar cenário de regressão para recebimentos parciais e saldo restante (17 cenários documentados no total).
- [ ] Executar build/typecheck e validar os cálculos com registros de teste isolados.
- [ ] Confirmar que relatórios financeiros reconciliam com os lançamentos existentes.


## Agenda, turmas e matrículas — estrutura inicial
- [x] Adicionar recursos de turmas e matrículas no modelo do backend.
- [x] Incluir campos de turma e presença no cadastro de aulas, sem migrar nem apagar registros antigos.
- [x] Implementar calendário visual semanal/mensal e seletor de turma por ID.
- [ ] Completar seletores relacionais, validações de capacidade/choque de horário e geração de ocorrências recorrentes.
- [ ] Testar CRUD com banco isolado e confirmar compatibilidade com aulas legadas.
- [ ] Não publicar no AppDeploy nem alterar dados online sem autorização explícita.


## Agenda recorrente, capacidade e chamada
- [x] Adicionar endpoint autenticado de geração de aulas recorrentes em janela de até 31 dias.
- [x] Gerar chamada inicial para matrículas ativas no período da matrícula.
- [x] Adicionar validação de conflito de horários e capacidade de turma.
- [x] Adicionar proteção contra matrícula e chamada duplicadas.
- [x] Adicionar indicador de ocupação no dashboard.
- [ ] Executar build e typecheck.
- [ ] QA em ambiente isolado: geração repetida, limite de capacidade, conflito de horários, datas de matrícula, chamadas e responsividade.
- [ ] Revisar atomicidade e paginação antes de usar com volume superior aos limites atuais.
- [ ] Integrações Finance/Fitness, lembretes e automações continuam fora desta entrega.


## Alertas operacionais
- [x] Adicionar painel in-app de cobranças próximas/atrasadas e matrículas a vencer.
- [ ] Validar os alertas com datas de teste em ambiente isolado.
- [ ] Não habilitar envio externo sem configuração e consentimento explícitos.


## Integrações KOVIAN
- [x] Documentar contratos conceituais e responsabilidades por domínio.
- [ ] Confirmar APIs/autenticação reais de Fitness e Finance.
- [ ] Implementar e testar integrações em ambiente isolado.
- [ ] Validar idempotência, retries, reconciliação, permissões e trilha de auditoria.


## Identidade visual e navegação do ecossistema
- [x] Usar o SVG oficial KOVIAN na tela de login e na barra lateral.
- [x] Manter o arquivo de logo idêntico ao asset canônico do design system.
- [x] Importar tokens visuais compartilhados.
- [x] Adicionar atalhos para KOVI AI, Fitness e Finance sem conceder acesso entre produtos.
- [x] Usar portas locais apenas em desenvolvimento e URLs explícitas no deploy.
- [ ] Configurar as três URLs públicas no ambiente de build/deploy quando os endereços estiverem definidos.
- [ ] Validar links, login, tema, foco de teclado e layout em 320px, 390px, tablet e desktop.
- [ ] Executar build e QA funcional em ambiente isolado.
- [ ] Confirmar o logo exibido visualmente em todos os produtos.


## CRM inicial — leads
- [x] Adicionar seção CRM · Leads ao painel.
- [x] Adicionar validação no backend e etapas do funil.
- [x] Adicionar campo de e-mail e data de próximo contato com controles nativos.
- [x] Adicionar cenário de QA ao arquivo de testes.
- [ ] Confirmar que a tabela `leads` existe/está habilitada no ambiente AppDeploy.
- [ ] Executar build, typecheck e QA funcional em ambiente isolado.
- [ ] Definir retenção, consentimento, acesso e exclusão antes de inserir contatos reais.
- [ ] Não enviar mensagens ou campanhas automaticamente nesta etapa.
