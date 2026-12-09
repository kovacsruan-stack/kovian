# Macroblock 9 — Evidence Graph + Knowledge Governance

## Goal

Turn the Knowledge Engine foundation into a controlled evidence graph.

## Implemented

### Document governance

Knowledge documents now have:
- `DRAFT`
- `APPROVED`
- `ARCHIVED`

Rules:
- chunks can only be added while a document is DRAFT;
- a document must contain at least one active chunk before approval;
- approved documents are not edited through the ingestion flow;
- archived documents become inactive;
- a new document can reference the document it supersedes.

This creates a version chain without overwriting scientific history.

### Evidence relations

Relations now include:
- relation type;
- rationale;
- confidence from 0 to 1;
- governance status.

Relations can only connect chunks from APPROVED documents.

### Graph traversal

Added:
`GET /api/v1/knowledge/chunks/{chunkId}/graph`

The graph:
- starts from an approved evidence chunk;
- follows approved relations;
- prevents repeated nodes;
- has a maximum traversal depth of 4;
- returns nodes and edges;
- preserves the original chunk/document provenance.

### Governance endpoints

ADMIN can:
- approve a document;
- archive a document.

TRAINER/ADMIN can:
- inspect sources;
- inspect documents;
- inspect chunks;
- search evidence;
- inspect relations;
- inspect the graph.

## Architectural rule

The graph is not a second knowledge database.

The same Knowledge Engine remains the source of truth:

**Source → Document → Chunk/Evidence → Relation → Graph**

The graph does not directly prescribe training or publish AI recommendations.

## Migration

V163 adds:
- document version lineage;
- document status;
- relation status;
- relation confidence;
- indexes;
- integrity constraint for confidence.

## Next

The next macroblock should connect the approved knowledge graph to controlled Retrieval/RAG, with:
- context-aware retrieval;
- evidence ranking;
- provenance in every result;
- no retrieval from DRAFT/ARCHIVED knowledge;
- preparation for the Safety Engine.
