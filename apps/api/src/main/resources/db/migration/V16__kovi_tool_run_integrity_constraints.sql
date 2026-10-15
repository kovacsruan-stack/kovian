-- Defense in depth: enforce KOVI approval and idempotency invariants in PostgreSQL.
-- A mutation must be approved by a different membership than the requester.
ALTER TABLE kovi_tool_runs
    ADD CONSTRAINT ck_kovi_tool_runs_independent_approval
    CHECK (approved_by_membership_id IS NULL OR approved_by_membership_id <> requested_by_membership_id);

-- Keep malformed/blank keys and non-SHA-256 request fingerprints out of the ledger.
ALTER TABLE kovi_tool_runs
    ADD CONSTRAINT ck_kovi_tool_runs_idempotency_key_nonblank
    CHECK (idempotency_key ~ '[^[:space:]]');

ALTER TABLE kovi_tool_runs
    ADD CONSTRAINT ck_kovi_tool_runs_request_hash_sha256
    CHECK (request_hash ~ '^[0-9a-f]{64}$');
