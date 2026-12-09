import { readFileSync } from 'node:fs';
import test from 'node:test';
import assert from 'node:assert/strict';

const migration = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V15__saas_billing_foundation.sql', import.meta.url), 'utf8');
const controller = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/billing/SaasBillingController.java', import.meta.url), 'utf8');
const docs = readFileSync(new URL('../docs/SAAS_BILLING_FOUNDATION.md', import.meta.url), 'utf8');

test('SaaS billing stays separate from tenant operational finance and blocks cross-tenant invoices', () => {
  assert.match(migration, /CREATE TABLE saas_plans/);
  assert.match(migration, /CREATE TABLE saas_subscriptions/);
  assert.match(migration, /CREATE TABLE saas_invoices/);
  assert.match(migration, /FOREIGN KEY \(tenant_id, subscription_id\) REFERENCES saas_subscriptions\(tenant_id, id\)/);
  assert.match(migration, /CREATE TABLE saas_payment_events/);
  assert.match(migration, /uq_saas_invoice_provider_id ON saas_invoices\(billing_provider, provider_invoice_id\)/);
  assert.match(migration, /status NOT IN \('VERIFIED', 'PROCESSED'\) OR signature_verified = TRUE/);
  assert.match(migration, /VALUES \('FREE', 1/);
});

test('SaaS API is tenant-authorized, admin-only for subscription mutation, and does not fake paid checkout', () => {
  assert.match(controller, /resolveActiveMembership\(auth, tenantSlug\)/);
  assert.match(controller, /Set\.of\("OWNER", "ADMIN"\)/);
  assert.match(controller, /FOR UPDATE/);
  assert.match(controller, /priceAmount\(\)\.compareTo\(BigDecimal\.ZERO\) > 0/);
  assert.match(controller, /SERVICE_UNAVAILABLE/);
  assert.match(controller, /no charge was attempted/);
  assert.match(controller, /SAAS_SUBSCRIPTION_STARTED/);
});

test('billing documentation explicitly lists provider and entitlement release gates', () => {
  assert.match(docs, /Mercado Pago checkout/);
  assert.match(docs, /HMAC signature/);
  assert.match(docs, /Enforce entitlements server-side/);
});
