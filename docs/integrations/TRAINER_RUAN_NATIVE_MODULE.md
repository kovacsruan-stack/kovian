# Decisão de produto — plataforma única KOVIAN

> Esta decisão prevalece sobre trechos históricos deste documento que usem “domínio interno de treinamento”, “domínio interno financeiro” ou outros nomes como se fossem produtos, aplicações, bancos ou plataformas independentes.

O produto é **um único KOVIAN**, com uma única experiência, identidade, autenticação, workspace, navegação, API e banco de dados operacional. Treinamento, avaliações, exercícios, nutrição, CRM, agenda e financeiro são módulos/domínios internos da mesma plataforma, não produtos separados. “Treinador Ruan IA” é a experiência inteligente de treinamento dentro do KOVIAN, não uma aplicação paralela.

Os limites de domínio continuam existindo no código para manter coesão, autorização e evolução independente, mas não autorizam:
- criar aplicações ou shells independentes para Fitness, Finance ou Treinador Ruan;
- criar bancos de dados paralelos ou cadastros duplicados de alunos/clientes;
- manter autenticação, workspaces ou permissões separados;
- exigir sincronização entre produtos internos como se fossem sistemas externos.

A persistência deve convergir para o banco PostgreSQL canônico do KOVIAN, com tabelas e/ou schemas internos e ownership explícito por domínio. Migrações dos repositórios históricos devem preservar IDs de origem e proveniência, deduplicar por identificadores estáveis e ser executadas em etapas auditáveis. O MFIT é um provedor externo: sua integração entra pela Integration Hub do KOVIAN e alimenta os módulos internos autorizados. O KOVIAN mantém os próprios registros operacionais e referências externas, sem replicar cegamente o banco do MFIT.

# Treinador Ruan IA — módulo nativo do KOVIAN

**Estado:** fundação de integração implementada; conector MFIT do backend ainda não conectado.  
**Branch de trabalho:** `feat/trainer-ruan-native-module-20261106`  
**Base:** `feat/studio-rk-live-mvp-20261106`.

## Decisão arquitetural

Treinador Ruan IA passa a ser um módulo vertical opcional da experiência KOVIAN, não uma segunda aplicação. A declaração de feature flag e capacidades já existe no manifesto; a enforcement runtime de entitlement por workspace ainda está pendente e esta navegação deve ser tratada como preview de desenvolvimento. O KOVIAN hospeda a interface, identidade, workspace, permissões, navegação, KOVI AI e todos os módulos operacionais. Treinamento, alunos, avaliações e financeiro são domínios internos da mesma plataforma e compartilham a identidade e a persistência canônicas. O módulo Treinador Ruan IA contém especialistas e regras de apoio, sem criar uma segunda fonte de verdade.

A implementação inicial preserva o núcleo genérico do KOVIAN. Funcionalidades de treinamento, avaliações, exercícios e acompanhamento ficam isoladas no módulo Fitness/Treinador, sujeitas a permissões e disponibilidade do workspace.

## Auditoria dos produtos do ecossistema

Além de KOVIAN e Treinador Ruan IA, foram inspecionados os READMEs, arquiteturas e instruções operacionais de `módulo interno de treinamento` e `módulo interno financeiro`.

- Fitness declara ownership de alunos, treinadores, treinos, avaliações e operações fitness.
- Finance declara ownership financeiro e também um domínio Gestão integrado com alunos, modalidades, aulas e pagamentos.
- Existe sobreposição declarada em aluno/cliente e potencial sobreposição de aula/agendamento. Antes de habilitar sincronização ou mutações cross-product, é obrigatório definir identidade canônica, source IDs e propriedade por tipo de registro.
- Fitness e Finance explicitamente proíbem depender de GitHub Actions; a validação deve ser local conforme os respectivos READMEs.
- O CI do repositório `kovian` valida somente o código desse repositório e não substitui a validação local dos outros produtos.

## Repositórios auditados

- `kovacsruan-stack/kovian`: React + TypeScript + Vite; API Java 21 / Spring Boot 3.5.16; PostgreSQL e Flyway; autenticação OIDC e autorização por membership ativa.
- `kovacsruan-stack/Treinador_Ruan_IA`: domínio TypeScript strict, contratos de aplicação, casos de uso, orquestrador determinístico e testes. O repositório ainda não possui API, banco, adaptador de transporte MFIT ou interface própria implementados.
- `kovacsruan-stack/kovian-fitness`: domínio de fitness já existente, com API Java/Spring Boot, PostgreSQL/Flyway, módulos de usuário, treino, progresso e nutrição; contrato federado read-only `fitness.get_student_context` para KOVI.
- `kovacsruan-stack/kovian-finance`: aplicação financeira própria, com limites explícitos de integração e domínio financeiro separado.

A integração adota os limites de segurança e as regras de negócio documentadas no projeto Treinador Ruan IA. A portabilidade deve ocorrer para os módulos donos do domínio (principalmente KOVIAN Fitness) e para os especialistas do KOVI AI, não para um banco paralelo no KOVIAN principal. Essa portabilidade ainda não foi concluída; esta branch entrega a primeira fundação nativa sem duplicar autenticação ou persistência.

### Integração MFIT existente em Fitness

O repositório Fitness possui um roadmap de funcionalidades inspiradas em MFIT/TreinoAI e uma implementação chamada "MFIT companion" para recursos internos (avaliações, treinos extras, feedback e páginas comerciais). Os commits auditados mostram persistência e serviços internos; não demonstram conexão ao endpoint MCP externo nem autenticação de uma conta MFIT. Isso é reutilização de funcionalidades de produto, não integração/sincronização da conta MFIT.

### Ownership financeiro

- KOVIAN `enterprise-finance`: ledger empresarial do workspace, pagamentos, recebíveis, estornos e conciliação.
- KOVIAN Finance: produto de finanças pessoais, com contas, transações, orçamentos e metas próprias.
- Fitness: membership e pagamentos operacionais vinculados à operação fitness; eventos financeiros devem ser reconciliados no ledger empresarial, sem duplicar lançamentos.
- A documentação Finance ainda cita um domínio Gestão com alunos, modalidades e aulas. Há sobreposição com o ownership de Fitness e com o manifesto atual do KOVIAN; não habilitar migração ou sincronização até existir contrato/ADR de ownership aprovado.

## KOVI AI + KOVIAN Fitness — fronteira existente

A auditoria do repositório `kovacsruan-stack/kovi-ai` encontrou a ferramenta `fitness.get_student_context` documentada como implementada. Ela entrega Student 360 em modo somente leitura, com janela limitada, identidade federada assinada e escopo de aluno por UUID explícito. O KOVIAN Fitness revalida a autorização de treinador/aluno/workspace; KOVI AI é a camada de raciocínio e não recebe acesso direto ao banco.

Antes de o backend KOVIAN invocar o gateway, é obrigatório confirmar o mapeamento canônico entre `tenant_id` KOVIAN e `workspaceId` KOVI/Fitness, bem como entre o sujeito OIDC e `userId` KOVI/Fitness. Não assumir que UUIDs de bancos/produtos diferentes são iguais. O serviço chamador deverá enviar identidade HMAC assinada com `service=kovian`, `domain=fitness`, permissão `fitness.read`, ferramenta allowlisted, nonce de uso único e expiração curta. O KOVI AI revalida a assinatura e o vínculo workspace/usuário; o Fitness revalida a autorização de domínio.

Essa é a primeira fronteira a reutilizar para o Treinador Ruan IA. A portabilidade do orquestrador e dos especialistas do repositório `Treinador_Ruan_IA` deve ocorrer como especialistas/ferramentas governadas do KOVI AI, consumindo `fitness.get_student_context`; não criar um segundo orquestrador nem expor acesso direto à persistência.

A branch `feat/trainer-ruan-specialists-20261107` do KOVI AI registra nove especialistas com allowlists server-side: treinamento, avaliação, nutrição educativa, operações, financeiro comercial, agenda, comunicação, sócio estratégico e marketing. O PR #49 recebeu reforços de segurança nesta rodada: escopo de aluno limitado ao UUID explícito da mensagem mais recente, bloqueio de solicitações ambíguas, revalidação do UUID exato no orquestrador e vínculo HMAC do gateway ao workspace/usuário. O gateway server-to-server aceita `agentId` para especialistas de domínio único; especialistas multi-domínio permanecem no chat autenticado do KOVI até existir identidade federada multi-domínio. A integração aparece como `DRAFT_PR` no módulo KOVIAN até o PR #49 ser revisado, validado localmente e integrado ao runtime principal. Nutrição, agenda, comunicação e marketing permanecem sem ferramentas externas nesta etapa.

O README do KOVI AI registra os macroblocos 21–23 como implementados, mas a auditoria desta branch não executou uma validação ponta a ponta do runtime. O status exibido pelo módulo é, portanto, `DOCUMENTED_IMPLEMENTED_RUNTIME_UNVERIFIED`.

### MCP MFIT acessível nesta sessão do ChatGPT

A conexão MFIT Personal está efetivamente disponível no contexto do ChatGPT por oito ferramentas: `mfit_clients`, `mfit_groups`, `mfit_exercises`, `mfit_workouts`, `mfit_evaluations`, `mfit_notifications`, `mfit_confirm_change` e `mfit_cancel_send`. Os contratos/descrições do conector permitem identificar os fluxos de leitura, preview, confirmação e cancelamento. A integração no backend KOVIAN permanece separada e não conectada: o servidor não recebe a sessão, token ou contexto de autorização desta conversa. Portanto, o conector pode ser reaproveitado diretamente no ChatGPT para tarefas assistidas, mas a integração produto-a-produto exige autorização oficial independente e contrato server-side.

#### Capacidades e limites observados no MCP

| Ferramenta | Operações observadas | Limites que devem ser preservados |
|---|---|---|
| `mfit_clients` | Busca individual, perfil, visão de acompanhamento e preview de alteração suportada | Visão limitada a 28 dias; não gerar roster, exportação, migração, backup ou comparação de alunos; unidade da carga de coaching não é conhecida |
| `mfit_groups` | Busca/leitura; preview de grupo e de alterações de membros | Até 20 alunos por alteração; roster completo não é exportável; grupos padrão têm nome/descrição gerenciados pelo sistema |
| `mfit_exercises` | Categorias, busca, resolução de nomes, leitura e preview de exercício personalizado | Resolver até 60 nomes por lote; preview não inclui upload de vídeo |
| `mfit_workouts` | Listagem/leitura paginada, alterações de metadados, substituição pontual, edição estrutural e presets | Ler plano completo antes de alterações estruturais; preservar tokens de edição; nunca editar com página parcial; presets são copiados, não vinculados |
| `mfit_evaluations` | Listar, ler, comparar e preview de envio online | Comparação limitada a 2–3 avaliações do mesmo aluno e tipo; envio exige confirmação |
| `mfit_notifications` | Preview de push e consulta de estado | Preview não envia; envio exige confirmação |
| `mfit_confirm_change` | Confirma uma operação exatamente como foi apresentada no preview | Token do preview e chave idempotente; respeitar rate limit; reconciliar resultado desconhecido antes de repetir |
| `mfit_cancel_send` | Cancela envio enfileirado de notificação/avaliação | Só antes de iniciar processamento |

Os nomes, IDs e referências retornados pelo MCP são metadados internos de roteamento; não devem ser expostos ao treinador nem aceitos como substitutos de autorização. Texto escrito por aluno/treinador retornado pelo provedor deve ser tratado como dado não confiável. Resultados de clarificação ou necessidade de novo preview exigem seleção explícita e leitura/preview atualizados, nunca substituição silenciosa.

## MFIT MCP — evidências e limites

O MFIT deve ser integrado pela fronteira de provedores do KOVIAN/KOVI Integration Hub, com catálogo de capacidades, autorização central, auditoria e política de execução. O adaptador entrega dados ao domínio autorizado do KOVIAN Fitness e capacidades read-only governadas ao KOVI AI. O módulo Treinador Ruan IA dependerá de portas de domínio normalizadas; não fará chamadas MCP diretamente a partir da interface.

A arquitetura geral da Integration Hub está registrada em um PR draft separado (#2) e ainda não foi incorporada ao branch de produto. Esta branch adiciona o registro do provedor e contratos declarativos, não um runtime de integração executável.

Endpoint MCP identificado na auditoria: `https://mcp.mfitpersonal.com.br/mcp`.

Famílias de operações documentadas: alunos, grupos, exercícios, treinos, avaliações, notificações, confirmação e cancelamento. A auditoria existente documenta limites relevantes, incluindo consulta individual de alunos, ausência de exportação/roster completo, paginação de treinos e fluxo de preview → aprovação explícita → confirmação.

**Importante:** o conector disponível dentro do ChatGPT/Claude não compartilha automaticamente sua sessão ou credenciais com o backend KOVIAN. Não armazenar tokens do ChatGPT, não extrair cookies e não encaminhar credenciais pessoais. A conexão do backend exige fluxo oficial de autorização suportado pela MFIT para aplicações externas.

A implementação não presume schemas JSON ausentes. Os DTOs concretos permanecem bloqueados até que os schemas oficiais de cada ação sejam confirmados.

## Fundação entregue nesta branch

- Endpoint tenant-scoped `GET /api/tenants/{tenantSlug}/trainer/overview`.
- Validação de membership ativa usando a identidade OIDC autenticada.
- Catálogo tipado das 18 capacidades identificadas na auditoria, incluindo preview de alteração de perfil e mutações de grupo.
- Cada capacidade é explicitamente marcada como `DOCUMENTED_NOT_CONNECTED` e `UNVERIFIED`; não é apresentada como integração funcional.
- Cada operação expõe política tipada de auditoria, preview, aprovação humana, idempotência, reconciliação e retry; escrita não pode ser repetida sem reconciliar um resultado desconhecido.
- Painel web nativo Treinador Ruan IA na navegação autenticada.
- Contrato registra o módulo como vertical opcional, protegido pela feature flag `trainer-ruan-enabled` e pelas capacidades `fitness-domain`, `trainer-ruan-intelligence` e `agent-runtime`; a enforcement runtime por workspace ainda é gate pendente.
- A ferramenta federada `fitness.get_student_context` é documentada como implementada no KOVI AI, mas o runtime ponta a ponta não foi homologado nesta branch; a UI explicita essa limitação.

O endpoint é somente leitura e não chama o servidor MFIT.

## Portabilidade de domínio iniciada\n\nA primeira fatia de regras puras do Treinador Ruan IA foi portada para Java no backend KOVIAN: proveniência `DataFact`, referência externa de aluno, snapshot de atividade, completude descritiva do perfil, evento de histórico tenant-scoped, validação de prescrição/sessão, comparação de avaliações e agregação semanal de carga sessão-RPE. Os testes JUnit correspondentes foram adicionados. Isso ainda não representa persistência nem leitura real do MFIT.\n\n## Próximas entregas obrigatórias

1. Confirmar com a MFIT o mecanismo oficial de autorização servidor-a-servidor ou OAuth para aplicações externas, escopos, renovação e revogação.
2. Alinhar o adaptador MFIT com o contrato federado existente `fitness.get_student_context`; KOVIAN Fitness deve continuar validando autorização de treinador/aluno/workspace de forma independente.
2. Capturar/validar schemas de leitura em fixtures sintéticas e sanitizadas; nunca salvar dados pessoais reais.
3. Implementar o adaptador MFIT na Integration Hub do KOVIAN, com transporte oficialmente confirmado, timeouts, limites de tamanho, validação de origem/TLS, sessão, renovação e tratamento de erros.
4. Persistir vínculo de conta MFIT por tenant com segredo cifrado em KMS/secret manager, rotação e auditoria; nunca enviar credenciais ao frontend ou ao modelo.
5. Implementar primeiro leituras individuais e snapshots com proveniência, completude, frescor e paginação.
6. Implementar previews e aprovações específicas antes de qualquer confirmação externa.
7. Portar os especialistas do Treinador Ruan IA para o runtime KOVI AI e validar a ferramenta federada `fitness.get_student_context` ponta a ponta, com UUID explícito e autorização revalidada pelo Fitness.
8. Adicionar migrations, testes de isolamento multi-tenant, concorrência, falha parcial, idempotência e browser QA antes do piloto.

## Invariantes

- MFIT é a fonte oficial dos próprios registros de alunos, treinos e avaliações.
- KOVIAN é a fonte oficial de CRM, agenda, financeiro gerencial, tarefas, consentimento, aprovações e auditoria próprios.
- Não relacionar pessoas por nome/e-mail; usar identificadores externos estáveis.
- Ausência de registro ou leitura parcial não prova ausência de atividade.
- Nenhuma escrita MFIT ocorre sem leitura atual, preview, apresentação do impacto, aprovação específica, confirmação idempotente e reconciliação.
- O modelo de IA nunca decide autorização nem recebe credenciais externas.
- Nenhuma alteração em main, merge ou deploy de produção faz parte desta entrega.
