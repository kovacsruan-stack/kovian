-- Additive release approval audit metadata. Existing release rows remain unchanged.
ALTER TABLE public.software_releases
    ADD COLUMN IF NOT EXISTS approved_at timestamp with time zone,
    ADD COLUMN IF NOT EXISTS approved_by character varying(128);

CREATE INDEX IF NOT EXISTS idx_software_releases_approval
    ON public.software_releases (status, approved_at DESC)
    WHERE status IN ('READY_FOR_REVIEW', 'APPROVED');