CREATE TABLE finance_journal_reversals (
    tenant_id UUID NOT NULL,
    original_journal_id UUID NOT NULL,
    reversal_journal_id UUID NOT NULL,
    created_by_membership_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (tenant_id, original_journal_id),
    UNIQUE (tenant_id, reversal_journal_id),
    FOREIGN KEY (tenant_id, original_journal_id) REFERENCES finance_journals(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, reversal_journal_id) REFERENCES finance_journals(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, created_by_membership_id) REFERENCES tenant_memberships(tenant_id, id) ON DELETE RESTRICT,
    CHECK (original_journal_id <> reversal_journal_id)
);
CREATE INDEX ix_finance_reversals_tenant_created ON finance_journal_reversals(tenant_id, created_at DESC);
COMMENT ON TABLE finance_journal_reversals IS
    'Immutable relationship between a journal and its correcting journal; both remain included in account balances.';
