import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const projectRoot = path.resolve(__dirname, "..");

test("MCP Central de Conexões — Backend Architecture & Security Contract", () => {
  const mcpDir = path.join(projectRoot, "apps", "api", "src", "main", "java", "com", "kovian", "api", "mcp");
  assert.ok(fs.existsSync(mcpDir), "mcp backend package directory must exist");

  const requiredClasses = [
    "McpConnectionController.java",
    "McpConnectionManager.java",
    "McpOAuthService.java",
    "McpSsrfProtectionValidator.java",
    "McpDiscoveryService.java",
    "McpToolRegistry.java",
    "McpPermissionService.java",
    "McpConnectionStatus.java",
    "McpAuthType.java",
    "McpTransportType.java",
    "McpToolRiskLevel.java",
    "McpServerConnectionRecord.java",
    "McpDiscoveredToolRecord.java"
  ];

  for (const fileName of requiredClasses) {
    const filePath = path.join(mcpDir, fileName);
    assert.ok(fs.existsSync(filePath), `Class file ${fileName} must exist`);
    const content = fs.readFileSync(filePath, "utf-8");
    assert.ok(content.length > 50, `Class file ${fileName} must have content`);
  }

  // Validate SSRF Protection Validator content
  const ssrfContent = fs.readFileSync(path.join(mcpDir, "McpSsrfProtectionValidator.java"), "utf-8");
  assert.ok(ssrfContent.includes("169.254.169.254"), "SSRF validator must block cloud metadata IP");
  assert.ok(ssrfContent.includes("isSiteLocalAddress"), "SSRF validator must check private address ranges");
  assert.ok(ssrfContent.includes("isLoopbackAddress"), "SSRF validator must inspect loopback addresses");

  // Validate OAuth PKCE Service
  const oauthContent = fs.readFileSync(path.join(mcpDir, "McpOAuthService.java"), "utf-8");
  assert.ok(oauthContent.includes("SHA-256"), "OAuth service must use SHA-256 for PKCE code challenge");
  assert.ok(oauthContent.includes("code_challenge_method=S256"), "OAuth service must enforce S256 code challenge method");
  assert.ok(oauthContent.includes("HttpServer.create"), "OAuth service must establish a loopback callback HTTP listener");
  assert.ok(oauthContent.includes("WindowsDpapiCredentialVault"), "OAuth service must persist tokens in DPAPI vault");

  // Validate Controller REST Endpoints
  const controllerContent = fs.readFileSync(path.join(mcpDir, "McpConnectionController.java"), "utf-8");
  assert.ok(controllerContent.includes("TenantScoped"), "MCP Controller must be tenant scoped");
  assert.ok(controllerContent.includes("/mcp/connections"), "MCP Controller must map /mcp/connections");
  assert.ok(controllerContent.includes("oauth/initiate"), "MCP Controller must have OAuth initiation endpoint");
  assert.ok(controllerContent.includes("/discover"), "MCP Controller must have discovery endpoint");
});

test("MCP Central de Conexões — MFIT MCP Discovered Tools & Operations Contract", () => {
  const trainerMcpDir = path.join(projectRoot, "apps", "api", "src", "main", "java", "com", "kovian", "api", "trainer", "mcp");
  assert.ok(fs.existsSync(trainerMcpDir), "trainer mcp directory must exist");

  const toolsFile = path.join(trainerMcpDir, "MfitMcpTool.java");
  const opsFile = path.join(trainerMcpDir, "MfitMcpOperation.java");
  const protocolFile = path.join(trainerMcpDir, "MfitTwoPhaseProtocol.java");
  const validatorFile = path.join(trainerMcpDir, "MfitDataPlausibilityValidator.java");
  const transportFile = path.join(trainerMcpDir, "UnavailableMcpTransport.java");

  assert.ok(fs.existsSync(toolsFile), "MfitMcpTool.java must exist");
  assert.ok(fs.existsSync(opsFile), "MfitMcpOperation.java must exist");
  assert.ok(fs.existsSync(protocolFile), "MfitTwoPhaseProtocol.java must exist");
  assert.ok(fs.existsSync(validatorFile), "MfitDataPlausibilityValidator.java must exist");
  assert.ok(fs.existsSync(transportFile), "UnavailableMcpTransport.java must exist");

  const toolsContent = fs.readFileSync(toolsFile, "utf-8");
  const toolNames = [
    "MFIT_CLIENTS",
    "MFIT_GROUPS",
    "MFIT_EXERCISES",
    "MFIT_WORKOUTS",
    "MFIT_EVALUATIONS",
    "MFIT_NOTIFICATIONS",
    "MFIT_CONFIRM_CHANGE",
    "MFIT_CANCEL_SEND"
  ];
  for (const tool of toolNames) {
    assert.ok(toolsContent.includes(tool), `MfitMcpTool must contain ${tool}`);
  }

  const opsContent = fs.readFileSync(opsFile, "utf-8");
  assert.ok(opsContent.includes("CLIENTS_SEARCH"), "MfitMcpOperation must define operations");
  assert.ok(opsContent.includes("EVALUATIONS_PREVIEW_SEND"), "MfitMcpOperation must define EVALUATIONS_PREVIEW_SEND");
  assert.ok(opsContent.includes("CONFIRM_CHANGE"), "MfitMcpOperation must define CONFIRM_CHANGE");
  assert.ok(opsContent.includes("CANCEL_SEND"), "MfitMcpOperation must define CANCEL_SEND");

  // Validate Unavailable status
  const unavailContent = fs.readFileSync(transportFile, "utf-8");
  assert.ok(unavailContent.includes("UNAVAILABLE_PENDING_AUTHORIZATION"), "Transport must report UNAVAILABLE_PENDING_AUTHORIZATION");
});

test("MCP Central de Conexões — Frontend Component & Integration Contract", () => {
  const panelPath = path.join(projectRoot, "src", "components", "McpConnectionManagerPanel.tsx");
  assert.ok(fs.existsSync(panelPath), "McpConnectionManagerPanel.tsx must exist");

  const panelContent = fs.readFileSync(panelPath, "utf-8");
  assert.ok(panelContent.includes("McpConnectionManagerPanel"), "Must export McpConnectionManagerPanel");
  assert.ok(panelContent.includes("mcp.mfitpersonal.com.br/mcp"), "Must include default reference server MFIT Personal");
  assert.ok(panelContent.includes("UNAVAILABLE_PENDING_AUTHORIZATION"), "Must include status UNAVAILABLE_PENDING_AUTHORIZATION");
  assert.ok(panelContent.includes("STREAMABLE_HTTP"), "Must support Streamable HTTP transport");
  assert.ok(panelContent.includes("HTTP_SSE"), "Must support HTTP+SSE transport");

  // Verify 7 tabs
  const tabs = ["overview", "tools", "resources", "prompts", "permissions", "activity", "settings"];
  for (const tab of tabs) {
    assert.ok(panelContent.includes(`"${tab}"`), `Panel must support active tab: ${tab}`);
  }

  // Verify mount in AuthGate.tsx
  const authGatePath = path.join(projectRoot, "src", "AuthGate.tsx");
  const authGateContent = fs.readFileSync(authGatePath, "utf-8");
  assert.ok(authGateContent.includes("McpConnectionManagerPanel"), "AuthGate.tsx must import McpConnectionManagerPanel");
  assert.ok(authGateContent.includes('<McpConnectionManagerPanel'), "AuthGate.tsx must mount McpConnectionManagerPanel");

  // The technical integration manager belongs in Settings, never in the daily training workflow.
  assert.ok(authGateContent.includes('activeArea === "management"'), "MCP manager must be reachable from Settings");
  assert.ok(authGateContent.includes('data-module="management"'), "MCP manager must be grouped with Settings");
  const trainerPanelPath = path.join(projectRoot, "src", "components", "TrainerModulePanel.tsx");
  const trainerPanelContent = fs.readFileSync(trainerPanelPath, "utf-8");
  assert.ok(!trainerPanelContent.includes("McpConnectionManagerPanel"), "TrainerModulePanel must not duplicate the technical MCP manager");
});

test("MFIT connection is provisioned durably per tenant without duplicate endpoints", () => {
  const manager = fs.readFileSync(path.join(projectRoot, "apps", "api", "src", "main", "java", "com", "kovian", "api", "mcp", "McpConnectionManager.java"), "utf8");
  assert.match(manager, /ensureDefaultMfitConnection\(tenantId\)/);
  assert.match(manager, /UUID\.nameUUIDFromBytes/);
  assert.match(manager, /WHERE NOT EXISTS/);
  assert.match(manager, /lower\(server_url\) = lower\(\?\)/);
  assert.match(manager, /ON CONFLICT \(tenant_id, id\) DO NOTHING/);
  assert.match(manager, /StandardCharsets\.UTF_8/);
});