# Exercise Library 2.0 — auditoria de fontes e mídia

## Objetivo
Consolidar a biblioteca profissional do Team RK sem criar uma segunda fonte de verdade para exercícios.

## Regra arquitetural
A entidade `Exercise` continua sendo a fonte de verdade. Catálogos externos servem somente como fontes de ingestão/curadoria. Cada item importado deve preservar `external_source`, `external_id`, `source_license`, `media_type` e `media_attribution`.

Vídeos externos não devem ser baixados/copied para a infraestrutura do Team RK quando a licença da mídia não autorizar redistribuição. Links externos podem ser tratados como referências quando permitido.

## Fontes auditadas

| Fonte | Cobertura | Mídia | Licença/uso | Decisão Team RK |
|---|---:|---|---|---|
| yuhonas/free-exercise-db | 800+ | imagens em duas posições | projeto declara Public Domain / Unlicense | fonte aprovada para dados e imagens, com deduplicação |
| wrkout/exercises.json | catálogo aberto | dados | Public Domain | fonte complementar de dados |
| kinetic-place/exercises-db | 899 | execution media no schema | MIT | fonte complementar; validar a origem/licença de cada mídia antes de espelhar |
| rthepen/workout-database | catálogo multilíngue | links estruturados de YouTube com fallback | código/dataset MIT | usar estrutura/taxonomia e referências externas; não copiar vídeos do YouTube |
| shahanbutt/exercises-dataset | 1.324 | thumbnail + GIF | código/dados MIT, mídia © Gym visual | NÃO copiar mídia; somente referência de cobertura/UX |

## Comparação com as referências do produto
- MFIT: biblioteca pesquisável, mídia demonstrativa, exercícios próprios e reutilização em prescrições.
- Ion Periodization: manter como referência de produto; não atribuir funcionalidades específicas sem fonte oficial validada.
- TreinoAI: biblioteca integrada ao builder, vídeo, filtros e geração contextual.
- Prime Coaching: protocolo de treino com demonstração e acompanhamento.
- Personal Fit: biblioteca de exercícios/vídeos integrada à montagem de treino.
- Hexfit: biblioteca ampla, animações/vídeos, filtros e prescrição.
- Tecnofit: biblioteca, prescrição e experiência do aluno integradas.

## Modelo alvo
Exercise
- identidade: id, nome, descrição
- classificação: categoria, músculos primário/secundários
- curadoria: equipamento, dificuldade
- conteúdo: instruções
- mídia: videoUrl, imageUrl, mediaType, mediaAttribution
- proveniência: externalSource, externalId, sourceLicense
- operação: ativo, proprietário/criador

## Regras de ingestão
1. Normalizar nome para comparação, sem substituir o nome exibido automaticamente.
2. Deduplicar por `external_source + external_id` e depois por nome normalizado + equipamento + músculo principal.
3. Não sobrescrever exercício personalizado do treinador.
4. Não substituir mídia própria por mídia externa.
5. Registrar licença/proveniência em todo item importado.
6. Para YouTube, armazenar somente referência/ID/URL permitida; não baixar o arquivo.
7. Mídia com licença incompatível fica fora da produção.
8. Tradução PT-BR deve ser curada separadamente da identidade externa.

## Estado do Team RK em 19/09/2026
A biblioteca já possui `video_url`, `image_url`, instruções, categoria e músculos. A migration V94 adiciona proveniência, licença, tipo de mídia, atribuição, equipamento e dificuldade, sem criar uma nova tabela concorrente.

A consulta read-only ao PostgreSQL de produção via conector Render foi tentada para medir total/com vídeo/com imagem, mas o conector recebeu exigência SSL/TLS do banco e não conseguiu concluir. Portanto nenhum número de produção foi inventado.

## Próxima ingestão
Primeiro lote seguro:
1. yuhonas/free-exercise-db para catálogo + imagens permitidas.
2. wrkout/exercises.json somente para completar dados ausentes.
3. rthepen/workout-database para enriquecer taxonomia e referências externas de vídeo após matching.
4. Kinetic somente após verificação de proveniência da mídia.
5. shahanbutt/Gym visual excluído da importação de mídia.

A ingestão deve ser idempotente e auditável; nenhum dataset externo deve apagar ou alterar silenciosamente exercícios já usados em prescrições/histórico.
