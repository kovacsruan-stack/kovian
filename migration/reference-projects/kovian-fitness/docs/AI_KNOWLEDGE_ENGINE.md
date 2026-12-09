# AI Knowledge Engine 1.0

Data: 2026-09-19

## Objetivo

Criar uma camada única de conhecimento para a IA do Team RK/FitHub, conectando treinamento, avaliação, nutrição, esportes, populações, objetivos, restrições e evidências sem criar uma segunda fonte de verdade dos dados operacionais.

## Implementado neste bloco

### Modelo de conhecimento
- knowledge_sources
- knowledge_documents
- knowledge_chunks
- knowledge_concepts
- knowledge_evidence
- knowledge_relationships
- knowledge_chunk_concepts
- knowledge_applicability
- knowledge_restrictions

### Retrieval
Endpoint:
GET /api/v1/ai/knowledge/search

Filtros:
- q
- population
- goal
- sport
- condition
- limit

O retrieval retorna fonte, tipo, autor, ano, URL, conceito, contexto, nível de evidência, limitações e conteúdo autorizado.

### Administração
ADMIN possui endpoints para cadastrar fontes, conceitos, chunks, relações, aplicabilidade e restrições.

A ingestão integral de livros/artigos não faz parte do sistema por padrão. O conhecimento deve ser derivado somente de conteúdo permitido/licenciado, com rastreabilidade para a fonte original.

### Integração inicial da IA
AIRecommendationService agora utiliza o Knowledge Retrieval para adicionar evidências ao contexto da recomendação 360°.

## Arquitetura

Aluno 360 → Contexto → Knowledge Retrieval → Evidence/Safety Context → IA → Recomendação → revisão profissional.

O Knowledge Engine não substitui FitnessAssessment, Exercise, Nutrition, Workout, Performance ou Adherence. Esses continuam sendo fontes operacionais. O Knowledge Engine fornece conhecimento e evidência para raciocínio.

## Próxima evolução

- ingestão controlada de documentos licenciados
- extração/normalização de conceitos
- relações mais ricas
- regras de idade/objetivo/esporte/condição
- Safety Engine de primeira classe
- citações estruturadas na resposta
- versionamento e aprovação de conhecimento
- busca semântica/vector quando a infraestrutura de produção for validada
- integração com Aluno 360 e IA de prescrição


## Interface administrativa

- ADMIN possui a rota `/admin/ia-conhecimento`.
- A tela permite pesquisa contextual por tema, população, objetivo e condição.
- Resultados exibem fonte, ano, autores, nível de evidência, conceitos, conteúdo e limitações.
- A navegação administrativa recebeu a entrada `Base de conhecimento`.
- A administração de escrita permanece protegida pelos endpoints ADMIN; a interface de pesquisa foi mantida enxuta para evitar poluição visual neste primeiro bloco.
