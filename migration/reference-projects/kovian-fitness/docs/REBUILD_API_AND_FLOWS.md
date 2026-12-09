# Reconstrução: fluxos prioritários e contratos de API

> Status: mapa estrutural inicial baseado na árvore de `main` e em controllers selecionados. O produto tem uma superfície extensa; validar cada controller, DTO, regra de autorização e migration antes de fechar o inventário. Não altera a API de produção.

## Limites do produto
KOVIAN Fitness é fonte de verdade para profissionais, alunos, avaliações, treinos, execução, presença, progresso e dados associados. KOVI-AÍ pode solicitar ações por API autorizada, mas não deve acessar diretamente o banco.

## Domínios identificados na estrutura
- Identidade/perfil: autenticação, conta, perfil de aluno e treinador, grupos.
- Treino: planos, templates, exercícios, sessões, execução, registros, feedback, aderência e progressão.
- Avaliação e progresso: avaliações físicas, protocolos, acompanhamento.
- Nutrição e conhecimento: planos/monitoramento, substituições, contexto para IA.
- Operação: dashboard, calendário, comunicação, notificações, arquivos e mídia.
- Gestão/comercial: mensalidades/pagamentos, contratos, automações, retenção e permissões.
- IA: recomendações, histórico, aprovações, catálogo de ações, auditoria e endpoints internos.

## Fluxos MVP prioritários
1. **Autenticação e sessão**: autenticar; identificar papel (ADMIN, TRAINER, CLIENT); bloquear rotas e ações sem permissão.
2. **Cadastro e perfil do aluno**: criar perfil; consultar `/api/v1/profile/client/me`; atualizar dados próprios; permitir gestão por profissional somente com autorização.
3. **Prescrição de treino**: profissional autorizado cria/edita plano e exercícios; valida titularidade do plano; atribui ao aluno.
4. **Execução e progresso**: aluno consulta treino atribuído, registra execução/séries/feedback; dados vinculados ao próprio aluno e plano.
5. **Avaliação**: registrar avaliação com protocolo e histórico; preservar versões e rastreabilidade.
6. **Cobrança/adesão**: acompanhar estado de membership/pagamentos; webhooks validados e idempotentes; nunca confiar em status enviado pelo frontend.
7. **Integração com KOVI-AÍ**: fornecer somente contexto mínimo autorizado; comandos mutáveis passam por catálogo/validação e, quando necessário, aprovação.

## Contratos de API a preservar/definir
- Perfil: `GET /api/v1/profile/client/me`, `POST /api/v1/profile/client`, `PUT /api/v1/profile/client/me`; gestão de alunos separada e com papel profissional.
- Treinos: manter recursos separados para plano, exercícios, atribuição e execução; documentar DTOs e estados de cada transição após revisão completa de `WorkoutPlanController` e controllers correlatos.
- Autorização: papel + propriedade do recurso. Papel isolado não basta quando o recurso pertence a outro profissional/aluno.
- Paginação: limites máximos e ordenação estável; validar filtros e tamanho de página.
- Webhooks: verificar assinatura, janela temporal, replay e idempotência.
- Arquivos: validar tipo, tamanho, propriedade e URL de acesso; não expor objetos de outros alunos.
- Erros: resposta padronizada sem dados pessoais, stack traces ou detalhes internos.

## Invariantes de domínio
- Um aluno só acessa seus próprios dados, exceto acesso explicitamente autorizado por profissional/admin.
- Um treinador só altera alunos/planos sob seu escopo autorizado.
- Execuções concluídas e avaliações históricas não devem ser silenciosamente sobrescritas.
- Pagamentos e eventos externos devem tolerar repetição sem duplicar efeitos.
- A remoção/desativação deve respeitar retenção, histórico e dependências.
- Dados de saúde/avaliação exigem minimização, controle de acesso e auditoria.

## Critérios de aceite
- Testes de acesso cruzado entre dois alunos e entre dois treinadores.
- Testes para estados inválidos de plano/atribuição/execução.
- Testes de replay em webhook e operações de pagamento.
- Testes de upload e autorização de mídia.
- Compatibilidade de contratos documentada antes de substituir endpoints legados.

## Próxima verificação
Gerar inventário completo de `@RequestMapping`/métodos HTTP, DTOs, guards `@PreAuthorize`, entidades e migrations. Priorizar primeiro perfil + prescrição/atribuição de treino + execução, sem remover os demais módulos.
