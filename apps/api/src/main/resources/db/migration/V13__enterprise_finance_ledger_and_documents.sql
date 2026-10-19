CREATE TABLE finance_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(160) NOT NULL,
    account_type VARCHAR(24) NOT NULL CHECK (account_type IN ('ASSET','LIABILITY','EQUITY','REVENUE','EXPENSE')),
    currency CHAR(3) NOT NULL CHECK (currency ~ '^[A-Z]{3}$'),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, id),
    UNIQUE (tenant_id, code)
);

CREATE TABLE finance_journals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    idempotency_key VARCHAR(160) NOT NULL,
    description VARCHAR(500) NOT NULL,
    currency CHAR(3) NOT NULL CHECK (currency ~ '^[A-Z]{3}$'),
    occurred_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'POSTED' CHECK (status IN ('POSTED','REVERSED')),
    created_by_membership_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, id),
    UNIQUE (tenant_id, idempotency_key),
    FOREIGN KEY (tenant_id, created_by_membership_id) REFERENCES tenant_memberships(tenant_id, id)
);

CREATE TABLE finance_journal_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    journal_id UUID NOT NULL,
    account_id UUID NOT NULL,
    direction VARCHAR(6) NOT NULL CHECK (direction IN ('DEBIT','CREDIT')),
    amount NUMERIC(19,4) NOT NULL CHECK (amount > 0),
    memo VARCHAR(240),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (tenant_id, journal_id) REFERENCES finance_journals(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, account_id) REFERENCES finance_accounts(tenant_id, id) ON DELETE RESTRICT
);

CREATE INDEX ix_finance_journals_tenant_occurred ON finance_journals(tenant_id, occurred_at DESC, id);
CREATE INDEX ix_finance_lines_tenant_account ON finance_journal_lines(tenant_id, account_id, created_at);

COMMENT ON TABLE finance_journals IS 'Immutable posted journal headers; correct errors with explicit reversal entries, never silent edits.';
COMMENT ON TABLE finance_journal_lines IS 'Double-entry lines; API requires total debits to equal total credits before posting.';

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

CREATE TABLE finance_documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    kind VARCHAR(16) NOT NULL CHECK (kind IN ('RECEIVABLE','PAYABLE')),
    idempotency_key VARCHAR(120) NOT NULL,
    reference VARCHAR(80),
    counterparty_name VARCHAR(160) NOT NULL,
    customer_id UUID,
    description VARCHAR(500) NOT NULL,
    currency CHAR(3) NOT NULL CHECK (currency ~ '^[A-Z]{3}$'),
    total_amount NUMERIC(19,4) NOT NULL CHECK (total_amount > 0),
    due_date DATE NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN','PARTIALLY_SETTLED','SETTLED','VOID')),
    control_account_id UUID NOT NULL,
    offset_account_id UUID NOT NULL,
    accrual_journal_id UUID,
    created_by_membership_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, id),
    UNIQUE (tenant_id, idempotency_key),
    UNIQUE (tenant_id, reference),
    FOREIGN KEY (tenant_id, customer_id) REFERENCES customers(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, control_account_id) REFERENCES finance_accounts(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, offset_account_id) REFERENCES finance_accounts(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, accrual_journal_id) REFERENCES finance_journals(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, created_by_membership_id) REFERENCES tenant_memberships(tenant_id, id) ON DELETE RESTRICT,
    CHECK (control_account_id <> offset_account_id)
);

CREATE TABLE finance_document_settlements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    document_id UUID NOT NULL,
    idempotency_key VARCHAR(120) NOT NULL,
    amount NUMERIC(19,4) NOT NULL CHECK (amount > 0),
    occurred_at TIMESTAMPTZ NOT NULL,
    cash_account_id UUID NOT NULL,
    journal_id UUID,
    created_by_membership_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, id),
    UNIQUE (tenant_id, idempotency_key),
    FOREIGN KEY (tenant_id, document_id) REFERENCES finance_documents(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, cash_account_id) REFERENCES finance_accounts(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, journal_id) REFERENCES finance_journals(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, created_by_membership_id) REFERENCES tenant_memberships(tenant_id, id) ON DELETE RESTRICT
);

CREATE INDEX ix_finance_documents_tenant_status_due ON finance_documents(tenant_id, status, due_date, created_at DESC);
CREATE INDEX ix_finance_settlements_tenant_document ON finance_document_settlements(tenant_id, document_id, occurred_at DESC);

COMMENT ON TABLE finance_documents IS
    'Tenant-scoped receivables/payables. Accruals and settlements post balanced immutable journals; documents do not claim provider/bank settlement.';
COMMENT ON TABLE finance_document_settlements IS
    'Idempotent settlement allocations linked to balanced ledger journals; no external payment is implied.';
