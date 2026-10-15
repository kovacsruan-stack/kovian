-- LOCAL E2E ONLY. Run only after the API Flyway migrations have completed against the disposable tmpfs database.
-- Keycloak realm user IDs are fixed in kc-import.json so their subjects can be bound deterministically.
BEGIN;
INSERT INTO tenants (id, slug, display_name, status) VALUES
  ('e2e10000-0000-4000-8000-000000000001', 'e2e-alpha', 'KOVIAN E2E Alpha', 'ACTIVE'),
  ('e2e10000-0000-4000-8000-000000000002', 'e2e-beta', 'KOVIAN E2E Beta', 'ACTIVE');

INSERT INTO users (id, email, display_name, status, identity_issuer, external_subject) VALUES
  ('e2e20000-0000-4000-8000-000000000001', 'e2e-owner@kovian.invalid', 'E2E Owner', 'ACTIVE', 'http://127.0.0.1:8081/realms/kovian-e2e', 'e2e00000-0000-4000-8000-000000000001'),
  ('e2e20000-0000-4000-8000-000000000002', 'e2e-member@kovian.invalid', 'E2E Member', 'ACTIVE', 'http://127.0.0.1:8081/realms/kovian-e2e', 'e2e00000-0000-4000-8000-000000000002');

INSERT INTO tenant_memberships (id, tenant_id, user_id, role, status) VALUES
  ('e2e30000-0000-4000-8000-000000000001', 'e2e10000-0000-4000-8000-000000000001', 'e2e20000-0000-4000-8000-000000000001', 'OWNER', 'ACTIVE'),
  ('e2e30000-0000-4000-8000-000000000002', 'e2e10000-0000-4000-8000-000000000002', 'e2e20000-0000-4000-8000-000000000002', 'OWNER', 'ACTIVE');
COMMIT;
