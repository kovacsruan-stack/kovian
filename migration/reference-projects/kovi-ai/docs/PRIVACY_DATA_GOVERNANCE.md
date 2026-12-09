# KOVI AI — Privacy & Data Governance

## Data classes
- Identity and workspace metadata.
- Conversation/context data.
- Governed memory.
- Knowledge/RAG documents and provenance.
- Audit and operational telemetry.
- Credentials and provider secrets, which must never enter memory or knowledge.

## Controls
- Memory persistence is governed before storage.
- Consent-required memory requires explicit consent.
- Retention is bounded by memory class.
- Credential-like, medical/health, political-preference, sexual and financial-account patterns are rejected at the memory boundary.
- Knowledge ingestion requires authenticated workspace scope and professional role.
- Deletion is user/workspace scoped.
- RAG retrieval is bounded and carries provenance/citation metadata.

## Required product work before 1.0
- Formal privacy policy and terms.
- User data export/correction workflow where applicable.
- Retention/deletion lifecycle for all persistent telemetry.
- Data processor inventory and subprocessors.
- Final LGPD legal review.
