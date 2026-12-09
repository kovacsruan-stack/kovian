# Macroblock 10 — Controlled Retrieval/RAG

## Goal

Connect the governed Knowledge Engine to AI retrieval without creating a second knowledge database.

## Implemented

- PostgreSQL full-text retrieval over Knowledge Engine chunks.
- Retrieval only from active chunks in active APPROVED documents.
- Candidate limit of 200 and final result limit of 50.
- Optional concept, evidence-level and source-type filters.
- Context-aware reranking.
- Evidence-level weighting.
- Structured provenance for every result.
- Applicability and limitations preserved.
- Citation and matched terms preserved.
- ADMIN/TRAINER retrieval endpoint:
  POST /api/v1/knowledge/retrieval
- Frontend TypeScript retrieval contract.
- Existing AI KnowledgeRetrievalService converted into an adapter over the canonical Knowledge Engine retrieval service.
- AIRecommendationService continues to use the existing adapter, so the recommendation workflow receives governed evidence without creating a second retrieval domain.
- Unit tests cover provenance and rejection of non-approved documents.

## Retrieval response

Each result contains:

- chunk identity and content;
- evidence level;
- applicability;
- limitations;
- citation;
- ranking score;
- matched terms;
- source provenance;
- document provenance and version/status.

## Governance

DRAFT and ARCHIVED documents are never eligible for retrieval.

The retrieval layer is read-only. It cannot:

- publish AI recommendations;
- mutate workouts;
- mutate nutrition;
- execute Action Registry actions;
- bypass human review.

## Current retrieval technology

Retrieval is lexical/relational using PostgreSQL full-text search. The service boundary is intentionally independent from the retrieval implementation so semantic/vector retrieval can be added later.

No embedding provider or vector extension was introduced without production infrastructure validation.

## Architecture

Knowledge Source
→ Document
→ Chunk
→ Governance
→ Retrieval
→ Ranking
→ Provenance
→ AI Context
→ Human Review

## Validation

The code and tests were committed directly to GitHub. Maven, Testcontainers and CI were not executed in this session, so build/runtime status is not declared green.

## Next

AI Safety Engine integration: combine student context, retrieved evidence and safety rules before AI recommendations are generated or applied.
