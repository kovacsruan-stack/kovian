# KOVIAN Gestão — checklist antes da publicação

Esta lista é para a etapa de publicação no AppDeploy. O commit no GitHub, por si só, não altera o aplicativo publicado.

## Código preparado no GitHub
- [x] Snapshot completo do frontend e arquivos de configuração.
- [x] Removidos do backend versionado os cadastros reais usados anteriormente como dados iniciais.
- [x] Campo Modalidade alterado para seletor ligado ao catálogo.
- [x] Campos Aluno em Aulas/Pagamentos alterados para seletores de registros.
- [x] Controles de formulário móveis com fonte mínima de 16px para evitar zoom automático do Safari ao focar.
- [x] Cenário de QA para seleção de modalidade incluído.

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

## Dados
Não importar nem versionar dados pessoais de alunos no repositório. A validação deve usar o banco já existente e registros de teste identificáveis, removidos ao final.
