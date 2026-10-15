import { chromium } from '../apps/web/node_modules/playwright/index.mjs';
import assert from 'node:assert/strict';

const baseUrl = process.env.KOVIAN_E2E_WEB_URL ?? 'http://localhost:5174';
const apiUrl = process.env.KOVIAN_E2E_API_URL ?? 'http://localhost:5174';
const username = process.env.KOVIAN_E2E_USERNAME ?? 'e2e-owner';
const password = process.env.KOVIAN_E2E_PASSWORD ?? 'Local-E2E-Owner-Only-2026!';
const expectedTenant = process.env.KOVIAN_E2E_TENANT ?? 'e2e-alpha';
const forbiddenTenant = process.env.KOVIAN_E2E_FORBIDDEN_TENANT ?? 'e2e-beta';
const authorityUrl = new URL(process.env.VITE_KOVIAN_OIDC_AUTHORITY ?? 'http://127.0.0.1:8081/realms/kovian-e2e');
const appUrl = new URL(baseUrl);

const browser = await chromium.launch({ headless: true });
const consoleErrors = [];
const pageErrors = [];
const httpErrors = [];
const failedRequests = [];
try {
  const context = await browser.newContext();
  const page = await context.newPage();
  page.setDefaultTimeout(60000);
  page.setDefaultNavigationTimeout(60000);
  page.on('pageerror', error => pageErrors.push(error.message));
  page.on('console', message => { if (message.type() === 'error' && !message.text().startsWith('Failed to load resource: the server responded with a status of ')) consoleErrors.push(message.text()); });
  page.on('response', response => { if (response.status() >= 400) { const item = { status: response.status(), url: response.url() }; httpErrors.push(item); void response.text().then(body => { item.body = body.slice(0, 500); }).catch(() => {}); } });
  page.on('requestfailed', request => failedRequests.push({ url: request.url(), failure: request.failure()?.errorText ?? 'unknown' }));
  const workspaceResponse = page.waitForResponse(
    response => response.url().includes('/api/me/workspaces'),
    { timeout: 90000 },
  ).catch(error => error);

  await page.goto(baseUrl, { waitUntil: 'domcontentloaded' });
  await page.getByRole('button', { name: /^Entrar$/i }).click();
  await page.waitForURL(url => url.hostname === authorityUrl.hostname && url.port === authorityUrl.port && url.pathname.includes('/realms/kovian-e2e/protocol/openid-connect/auth'));
  await page.locator('#username').fill(username);
  await page.locator('#password').fill(password);
  await page.locator('#kc-login').click();
  await page.waitForURL(url => url.hostname === appUrl.hostname && url.port === appUrl.port && !url.pathname.includes('/protocol/openid-connect'));
  await page.getByRole('heading', { name: 'Seus dados, com acesso validado' }).waitFor();

  const response = await workspaceResponse;
  if (response instanceof Error) throw response;
  assert.equal(response.status(), 200, 'authenticated workspace discovery must return HTTP 200');
  const workspaces = await response.json();
  assert.ok(workspaces.some(workspace => workspace.tenantSlug === expectedTenant), `expected authorized workspace ${expectedTenant}`);
  assert.ok(!workspaces.some(workspace => workspace.tenantSlug === forbiddenTenant), `must not list unassigned workspace ${forbiddenTenant}`);

  const crossTenant = await page.evaluate(async ({ apiUrl, tenant }) => {
    const key = Object.keys(sessionStorage).find(item => item.startsWith('oidc.user:'));
    if (!key) throw new Error('OIDC user session was not persisted in sessionStorage');
    const user = JSON.parse(sessionStorage.getItem(key));
    if (!user?.access_token) throw new Error('OIDC access token is missing');
    const result = await fetch(`${apiUrl}/api/tenants/${tenant}/customers`, {
      headers: { Authorization: `Bearer ${user.access_token}` },
    });
    return { status: result.status, body: await result.text() };
  }, { apiUrl, tenant: forbiddenTenant });
  assert.equal(crossTenant.status, 403, `cross-tenant access must be denied (received ${crossTenant.status})`);

  const provisioning = await page.evaluate(async ({ apiUrl }) => {
    const key = Object.keys(sessionStorage).find(item => item.startsWith('oidc.user:'));
    if (!key) throw new Error('OIDC user session was not persisted in sessionStorage');
    const user = JSON.parse(sessionStorage.getItem(key));
    if (!user?.access_token) throw new Error('OIDC access token is missing');
    const headers = { Authorization: `Bearer ${user.access_token}`, 'Content-Type': 'application/json' };
    const request = {
      businessName: `E2E Workspace ${Date.now()}`,
      idempotencyKey: crypto.randomUUID(),
      businessType: 'FITNESS',
      timezone: 'America/Sao_Paulo',
      phone: '31999990000',
      website: 'https://example.test',
    };
    const create = await fetch(`${apiUrl}/api/onboarding/workspaces`, {
      method: 'POST', headers, body: JSON.stringify(request),
    });
    const createdBody = await create.json();
    const replay = await fetch(`${apiUrl}/api/onboarding/workspaces`, {
      method: 'POST', headers, body: JSON.stringify(request),
    });
    const replayBody = await replay.json();
    const conflict = await fetch(`${apiUrl}/api/onboarding/workspaces`, {
      method: 'POST', headers, body: JSON.stringify({ ...request, businessName: request.businessName + ' Alterado' }),
    });
    return {
      status: create.status, createdBody, replayStatus: replay.status, replayBody,
      conflictStatus: conflict.status,
    };
  }, { apiUrl });
  assert.equal(provisioning.status, 200, `workspace provisioning should succeed: ${JSON.stringify(provisioning.createdBody)}`);
  assert.equal(provisioning.createdBody.role, 'OWNER');
  assert.ok(provisioning.createdBody.tenantSlug.startsWith('e2e-workspace-'));
  assert.equal(provisioning.replayStatus, 200);
  assert.equal(provisioning.replayBody.tenantId, provisioning.createdBody.tenantId, 'idempotent replay must not create a second workspace');
  assert.equal(provisioning.replayBody.replayed, true);
  assert.equal(provisioning.conflictStatus, 409, 'reusing an idempotency key for changed input must conflict');

  // Exercise the actual customer-facing workspace creation form and ensure the new
  // workspace, rather than the previously selected tenant, becomes active.
  await page.getByRole('button', { name: 'Criar novo workspace' }).click();
  const workspaceForm = page.locator('form.live-workspace-create');
  await workspaceForm.getByLabel('Nome do negócio').fill(`E2E UI Workspace ${Date.now()}`);
  await workspaceForm.getByLabel('Segmento').selectOption('GENERAL');
  await workspaceForm.getByLabel('Fuso horário').selectOption('America/Sao_Paulo');
  const uiCreateResponsePromise = page.waitForResponse(
    response => response.url().includes('/api/onboarding/workspaces') && response.request().method() === 'POST',
    { timeout: 60000 },
  );
  await workspaceForm.getByRole('button', { name: 'Criar workspace e continuar' }).click();
  const uiCreateResponse = await uiCreateResponsePromise;
  assert.equal(uiCreateResponse.status(), 200, 'the workspace creation form must provision a workspace');
  const uiWorkspace = await uiCreateResponse.json();
  await page.waitForFunction(slug => document.querySelector('#workspace-choice')?.value === slug, uiWorkspace.tenantSlug);
  assert.equal(await page.locator('#workspace-choice').inputValue(), uiWorkspace.tenantSlug,
    'the newly created workspace must be selected before any preserved package intent is applied');
  await page.getByRole('heading', { name: 'Vamos deixar seu workspace pronto' }).waitFor();

  assert.ok(!httpErrors.some(item => item.url.includes('/protocol/openid-connect/token')), 'OIDC authorization-code exchange must not be replayed or rejected');
  assert.deepEqual(pageErrors, [], `uncaught browser exceptions: ${pageErrors.join('; ')}`);
  assert.deepEqual(consoleErrors, [], `browser console errors: ${consoleErrors.join('; ')}`);
  console.log(`OIDC browser E2E passed: ${username} authenticated; ${expectedTenant} listed; ${forbiddenTenant} cross-tenant request denied; self-service API and UI provisioning, selected workspace, and idempotency passed. Expected HTTP error responses observed: ${JSON.stringify(httpErrors)}`);
} catch (error) {
  console.error('OIDC browser E2E diagnostics:', JSON.stringify({ consoleErrors, pageErrors, httpErrors, failedRequests }, null, 2));
  throw error;
} finally {
  await browser.close();
}
