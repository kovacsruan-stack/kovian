import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, existsSync } from 'node:fs';

test('V39 migration creates tables, indexes and tenant-isolation RLS policies for WhatsApp Evolution', () => {
  const migrationPath = new URL('../apps/api/src/main/resources/db/migration/V39__whatsapp_evolution_integration.sql', import.meta.url);
  assert.ok(existsSync(migrationPath), 'V39 migration file must exist');

  const sql = readFileSync(migrationPath, 'utf8');
  assert.match(sql, /CREATE TABLE IF NOT EXISTS public\.whatsapp_instances/);
  assert.match(sql, /CREATE TABLE IF NOT EXISTS public\.whatsapp_conversations/);
  assert.match(sql, /CREATE TABLE IF NOT EXISTS public\.whatsapp_messages/);
  assert.match(sql, /CREATE TABLE IF NOT EXISTS public\.whatsapp_outbox/);
  assert.match(sql, /CREATE TABLE IF NOT EXISTS public\.whatsapp_webhook_events/);

  // RLS validation
  assert.match(sql, /ALTER TABLE public\.whatsapp_instances ENABLE ROW LEVEL SECURITY/);
  assert.match(sql, /ALTER TABLE public\.whatsapp_instances FORCE ROW LEVEL SECURITY/);
  assert.match(sql, /ALTER TABLE public\.whatsapp_conversations ENABLE ROW LEVEL SECURITY/);
  assert.match(sql, /ALTER TABLE public\.whatsapp_conversations FORCE ROW LEVEL SECURITY/);
  assert.match(sql, /ALTER TABLE public\.whatsapp_messages ENABLE ROW LEVEL SECURITY/);
  assert.match(sql, /ALTER TABLE public\.whatsapp_messages FORCE ROW LEVEL SECURITY/);
  assert.match(sql, /ALTER TABLE public\.whatsapp_outbox ENABLE ROW LEVEL SECURITY/);
  assert.match(sql, /ALTER TABLE public\.whatsapp_outbox FORCE ROW LEVEL SECURITY/);

  // Tenant Isolation Policy
  assert.match(sql, /tenant_isolation_whatsapp_instances/);
  assert.match(sql, /tenant_isolation_whatsapp_conversations/);
  assert.match(sql, /tenant_isolation_whatsapp_messages/);
  assert.match(sql, /tenant_isolation_whatsapp_outbox/);
  assert.match(sql, /NULLIF\(current_setting\('kovian\.tenant_id', true\), ''\)::uuid/);
});

test('EvolutionApiClient enforces SSRF protection, bounded timeouts, and Brazilian mobile number normalization', () => {
  const clientSrc = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/whatsapp/EvolutionApiClient.java', import.meta.url), 'utf8');

  // SSRF defense
  assert.match(clientSrc, /Duration\.ofSeconds\(5\)/);
  assert.match(clientSrc, /Duration\.ofSeconds\(15\)/);
  assert.match(clientSrc, /followRedirects\(HttpClient\.Redirect\.NEVER\)/);
  assert.match(clientSrc, /Evolution API must use HTTPS except for localhost development/);

  // Phone normalization
  assert.match(clientSrc, /normalizeBrazilianPhone/);
  assert.match(clientSrc, /VALID_BRAZILIAN_AREA_CODES/);
  assert.match(clientSrc, /WhatsApp requires a Brazilian mobile number in E\.164 format/);

  // Endpoints
  assert.match(clientSrc, /\/instance\/create/);
  assert.match(clientSrc, /\/instance\/connect\/\{instance\}/);
  assert.match(clientSrc, /\/instance\/connectionState\/\{instance\}/);
  assert.match(clientSrc, /\/instance\/logout\/\{instance\}/);
  assert.match(clientSrc, /\/webhook\/set\/\{instance\}/);
  assert.match(clientSrc, /\/message\/sendText\/\{instance\}/);
});

test('WhatsApp controllers and services enforce tenant isolation, outbox retry, and webhook security', () => {
  const tenantController = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/whatsapp/WhatsAppTenantController.java', import.meta.url), 'utf8');
  assert.match(tenantController, /@TenantScoped/);
  assert.match(tenantController, /resolveActiveMembership/);
  assert.match(tenantController, /\/status/);
  assert.match(tenantController, /\/connect/);
  assert.match(tenantController, /\/disconnect/);
  assert.match(tenantController, /\/conversations/);
  assert.match(tenantController, /\/send/);

  const webhookController = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/whatsapp/WhatsAppWebhookController.java', import.meta.url), 'utf8');
  assert.match(webhookController, /validateWebhookAuth/);
  assert.match(webhookController, /\/api\/public\/whatsapp\/webhook/);

  const outbox = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/whatsapp/WhatsAppOutboxService.java', import.meta.url), 'utf8');
  assert.match(outbox, /MAX_RETRIES = 3/);
  assert.match(outbox, /Math\.pow\(4, newRetry\)/);
  assert.match(outbox, /idempotency_key/);
});

test('Frontend exports WhatsApp Evolution API client methods and embeds native WhatsApp UI in MessagesModulePanel', () => {
  const apiTs = readFileSync(new URL('../src/lib/api.ts', import.meta.url), 'utf8');
  assert.match(apiTs, /export function getWhatsAppStatus/);
  assert.match(apiTs, /export function connectWhatsApp/);
  assert.match(apiTs, /export function disconnectWhatsApp/);
  assert.match(apiTs, /export function listWhatsAppConversations/);
  assert.match(apiTs, /export function listWhatsAppMessages/);
  assert.match(apiTs, /export function sendWhatsAppMessage/);

  const panel = readFileSync(new URL('../src/components/MessagesModulePanel.tsx', import.meta.url), 'utf8');
  assert.match(panel, /WhatsApp Conectado \(Evolution API\)/);
  assert.match(panel, /Estado da Conexão/);
  assert.match(panel, /Transmissão Imediata/);
  assert.match(panel, /Histórico de Conversas/);
  assert.match(panel, /Enviar pelo WhatsApp \(Nativo\)/);
  assert.match(panel, /QrCode/);
});

test('V39 webhook telemetry is tenant-scoped and instance resolution is restricted to the backend', () => {
  const sql = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V39__whatsapp_evolution_integration.sql', import.meta.url), 'utf8');
  assert.match(sql, /whatsapp_webhook_events \(\s*id UUID PRIMARY KEY,\s*tenant_id UUID NOT NULL REFERENCES public\.tenants/);
  assert.match(sql, /ALTER TABLE public\.whatsapp_webhook_events ENABLE ROW LEVEL SECURITY/);
  assert.match(sql, /ALTER TABLE public\.whatsapp_webhook_events FORCE ROW LEVEL SECURITY/);
  assert.match(sql, /tenant_isolation_whatsapp_webhook_events/);
  assert.match(sql, /REVOKE ALL ON FUNCTION public\.kovian_resolve_whatsapp_tenant\(text\) FROM PUBLIC/);
  assert.match(sql, /GRANT EXECUTE ON FUNCTION public\.kovian_resolve_whatsapp_tenant\(text\) TO kovian_app/);
  assert.match(sql, /fk_whatsapp_message_conversation_tenant/);
  assert.match(sql, /fk_whatsapp_outbox_message_tenant/);

  const service = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/whatsapp/WhatsAppWebhookService.java', import.meta.url), 'utf8');
  assert.match(service, /kovian_resolve_whatsapp_tenant/);
  assert.match(service, /set_config\('kovian\.tenant_id', \?, true\)/);
  assert.match(service, /does not match the authenticated instance header/);
  assert.match(service, /if \(!eventRecorded\)/);
});