import { readFileSync } from 'node:fs';
import test from 'node:test';
import assert from 'node:assert/strict';

const controller = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/billing/CustomerPaymentController.java', import.meta.url), 'utf8');
const settings = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/billing/TenantPaymentSettingsController.java', import.meta.url), 'utf8');
const apiClient = readFileSync(new URL('../src/lib/api.ts', import.meta.url), 'utf8');
const panel = readFileSync(new URL('../src/CustomerPaymentsPanel.tsx', import.meta.url), 'utf8');
const liveWorkspace = readFileSync(new URL('../src/AuthGate.tsx', import.meta.url), 'utf8');

const migration = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V12__customer_payment_audit_events.sql', import.meta.url), 'utf8');

test('manual customer charges require staff role and explicit manual provider configuration', () => {
  assert.match(controller, /STAFF_ROLES = List\.of\("OWNER", "ADMIN", "MANAGER", "STAFF"\)/);
  assert.match(controller, /settings\.provider\(\)\.equals\("MANUAL"\)/);
  assert.match(controller, /settings\.chargesEnabled\(\)/);
  assert.match(settings, /provider\.equals\("MANUAL"\) \? "CONNECTED" : "PENDING_ONBOARDING"/);
  assert.match(settings, /boolean manualChargesEnabled = provider\.equals\("MANUAL"\)/);
});

test('charge reads and mutations always scope records to the resolved tenant', () => {
  assert.match(controller, /WHERE tenant_id = \?\s+AND \(\?::uuid IS NULL OR customer_id = \?\)/);
  assert.match(controller, /WHERE tenant_id = \? AND idempotency_key = \?/);
  assert.match(controller, /WHERE tenant_id = \? AND id = \?/);
  assert.match(controller, /SELECT EXISTS \(SELECT 1 FROM customers WHERE tenant_id = \? AND id = \? AND status = 'ACTIVE'\)/);
});

test('manual settlement locks the charge, rejects online charges, and is idempotent', () => {
  assert.match(controller, /FOR UPDATE/);
  assert.match(controller, /!charge\.providerCode\(\)\.equals\("MANUAL"\)/);
  assert.match(controller, /status IN \('PENDING', 'OVERDUE'\)/);
  assert.match(controller, /findEvent\(membership\.tenantId\(\), idempotencyKey\)/);
  assert.match(controller, /INSERT INTO customer_payment_events/);
});

test('audit events are tenant linked, deduplicated, and immutable in PostgreSQL', () => {
  assert.match(migration, /UNIQUE \(tenant_id, idempotency_key\)/);
  assert.match(migration, /FOREIGN KEY \(tenant_id, charge_id\)[\s\S]*REFERENCES customer_payment_charges\(tenant_id, id\)/);
  assert.match(migration, /FOREIGN KEY \(tenant_id, actor_membership_id\)[\s\S]*REFERENCES tenant_memberships\(tenant_id, id\)/);
  assert.match(migration, /BEFORE UPDATE OR DELETE ON customer_payment_events/);
});

test('typed client validates customer charges and uses tenant-scoped APIs', () => {
  assert.match(apiClient, /listCustomerPaymentCharges/);
  assert.match(apiClient, /createManualCustomerCharge/);
  assert.match(apiClient, /recordManualCustomerPayment/);
  assert.match(apiClient, /customerPaymentsPath\(tenantSlug\)/);
  assert.match(apiClient, /amountMinor > 1_000_000_000/);
});

test('authenticated finance workspace exposes manual receipt confirmation without implying online settlement', () => {
  assert.match(liveWorkspace, /<CustomerPaymentsPanel/);
  assert.match(liveWorkspace, /key=\{selected\.tenantId \+ ":" \+ selected\.tenantSlug\}/);
  assert.match(liveWorkspace, /customers=\{customers\} apiOptions=\{apiOptions\}/);
  assert.match(panel, /Confirmo que o valor foi recebido e conferido/);
  assert.match(panel, /Nenhum pagamento foi processado/);
  assert.match(panel, /Não processa cartão, Pix, boleto ou recorrência/);
  assert.match(panel, /não gera documento contábil nem lançamento no livro-razão/);
  assert.match(panel, /providerCode===\"MANUAL\"/);
});
