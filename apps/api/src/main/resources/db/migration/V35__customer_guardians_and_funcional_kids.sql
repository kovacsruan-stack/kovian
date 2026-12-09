-- V35__customer_guardians_and_funcional_kids.sql
-- Studio RK: Gestão de Responsáveis, Alunos Menores e Funcional Kids
-- Permite associação segura entre responsáveis e dependentes, múltiplos dependentes por responsável,
-- contato de emergência e cadastro de crianças sem dependência indevida de e-mail próprio.

CREATE TABLE IF NOT EXISTS public.customer_guardians (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    student_id uuid NOT NULL REFERENCES public.customers(id) ON DELETE CASCADE,
    guardian_id uuid NOT NULL REFERENCES public.customers(id) ON DELETE CASCADE,
    relationship_type character varying(32) NOT NULL DEFAULT 'RESPONSIBLE',
    is_primary_contact boolean NOT NULL DEFAULT true,
    is_emergency_contact boolean NOT NULL DEFAULT true,
    emergency_phone character varying(40),
    notes text,
    created_at timestamp with time zone NOT NULL DEFAULT now(),
    updated_at timestamp with time zone NOT NULL DEFAULT now(),
    CONSTRAINT uq_customer_guardians UNIQUE (tenant_id, student_id, guardian_id),
    CONSTRAINT fk_customer_guardians_student_tenant FOREIGN KEY (tenant_id, student_id) REFERENCES public.customers(tenant_id, id) ON DELETE CASCADE,
    CONSTRAINT fk_customer_guardians_guardian_tenant FOREIGN KEY (tenant_id, guardian_id) REFERENCES public.customers(tenant_id, id) ON DELETE CASCADE,
    CONSTRAINT ck_customer_guardians_not_self CHECK (student_id <> guardian_id),
    CONSTRAINT ck_customer_guardians_rel_type CHECK (
        relationship_type::text = ANY (ARRAY[
            'RESPONSIBLE'::character varying,
            'FATHER'::character varying,
            'MOTHER'::character varying,
            'LEGAL_GUARDIAN'::character varying,
            'EMERGENCY_CONTACT'::character varying
        ]::text[])
    )
);

CREATE INDEX IF NOT EXISTS idx_customer_guardians_student
    ON public.customer_guardians (tenant_id, student_id);

CREATE INDEX IF NOT EXISTS idx_customer_guardians_guardian
    ON public.customer_guardians (tenant_id, guardian_id);

-- Hardening e Isolamento Multi-tenant estrito
ALTER TABLE public.customer_guardians ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.customer_guardians FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS kovian_tenant_isolation ON public.customer_guardians;
CREATE POLICY kovian_tenant_isolation ON public.customer_guardians
    FOR ALL
    TO public
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);

-- Concessão de privilégios para roles da aplicação
DO $grants$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_runtime') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.customer_guardians TO kovian_runtime;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_app') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.customer_guardians TO kovian_app;
    END IF;
END
$grants$;
