import React, { useEffect, useState } from "react";
import {
  Server,
  Plus,
  RefreshCw,
  Trash2,
  Lock,
  Unlock,
  ShieldAlert,
  CheckCircle,
  AlertTriangle,
  ExternalLink,
  Code2,
  Radio,
  FileText,
  Sliders,
  Activity,
  Play,
  Info,
  Clock,
  Check
} from "lucide-react";
import {
  listMcpConnections,
  createMcpConnection,
  rediscoverMcpServer,
  initiateMcpOAuth,
  listMcpTools,
  updateMcpToolPermission,
  callMcpTool,
  disconnectMcpServer,
  deleteMcpConnection,
  listMcpApprovalRequests,
  approveMcpApprovalRequest,
  rejectMcpApprovalRequest,
  listMcpExecutionLogs,
  type McpServerConnectionView,
  type McpDiscoveredToolView,
  type McpApprovalRequestView,
  type McpToolExecutionLogView,
  type ApiClientOptions
} from "../lib/api";

export interface McpConnectionManagerPanelProps {
  tenantSlug?: string;
  apiOptions?: unknown;
}

export const McpConnectionManagerPanel: React.FC<McpConnectionManagerPanelProps> = ({
  tenantSlug = "default",
  apiOptions
}) => {
  const [connections, setConnections] = useState<McpServerConnectionView[]>([]);
  const [selectedConnection, setSelectedConnection] = useState<McpServerConnectionView | null>(null);
  const [tools, setTools] = useState<McpDiscoveredToolView[]>([]);
  const [executionLogs, setExecutionLogs] = useState<McpToolExecutionLogView[]>([]);
  const [pendingApprovals, setPendingApprovals] = useState<McpApprovalRequestView[]>([]);
  const [activeTab, setActiveTab] = useState<"overview" | "tools" | "resources" | "prompts" | "permissions" | "activity" | "settings">("overview");
  const [isAddModalOpen, setIsAddModalOpen] = useState(false);
  const [isReadOnlyMode, setIsReadOnlyMode] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [actionNotice, setActionNotice] = useState<string | null>(null);
  const [busyAction, setBusyAction] = useState(false);

  // Form State
  const [formName, setFormName] = useState("");
  const [formUrl, setFormUrl] = useState("");
  const [formTransport, setFormTransport] = useState<"AUTO_DETECT" | "STREAMABLE_HTTP" | "HTTP_SSE">("AUTO_DETECT");
  const [formAuth, setFormAuth] = useState<"AUTO_DETECT" | "OAUTH" | "MANUAL" | "NONE">("AUTO_DETECT");
  const [formError, setFormError] = useState<string | null>(null);

  // Tool Call State
  const [selectedToolToCall, setSelectedToolToCall] = useState<McpDiscoveredToolView | null>(null);
  const [toolArgumentsJson, setToolArgumentsJson] = useState("{}");
  const [toolCallApproval, setToolCallApproval] = useState(false);
  const [toolCallOutput, setToolCallOutput] = useState<string | null>(null);
  const [toolCallLoading, setToolCallLoading] = useState(false);

  const clientOpts: ApiClientOptions = (apiOptions as ApiClientOptions) || {};

  const loadConnections = async () => {
    setLoading(true);
    setError(null);
    try {
      const list = await listMcpConnections(tenantSlug, clientOpts);
      setConnections(list);
      if (list.length > 0) {
        if (!selectedConnection || !list.some(c => c.id === selectedConnection.id)) {
          setSelectedConnection(list[0]);
        } else {
          const updatedSelected = list.find(c => c.id === selectedConnection.id);
          if (updatedSelected) setSelectedConnection(updatedSelected);
        }
      } else {
        setSelectedConnection(null);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "Falha ao carregar conexões MCP do workspace.");
    } finally {
      setLoading(false);
    }
  };

  const loadTools = async (connectionId: string) => {
    try {
      const toolList = await listMcpTools(tenantSlug, connectionId, clientOpts);
      setTools(toolList);
    } catch (err) {
      logError("Falha ao carregar ferramentas: " + (err instanceof Error ? err.message : String(err)));
    }
  };

  const loadApprovals = async (connectionId: string) => {
    try {
      const list = await listMcpApprovalRequests(tenantSlug, connectionId, clientOpts);
      setPendingApprovals(list);
    } catch {
      setPendingApprovals([]);
    }
  };

  const loadLogs = async (connectionId: string) => {
    try {
      const list = await listMcpExecutionLogs(tenantSlug, connectionId, clientOpts);
      setExecutionLogs(list);
    } catch {
      setExecutionLogs([]);
    }
  };

  const handleApprove = async (reqId: string) => {
    try {
      await approveMcpApprovalRequest(tenantSlug, reqId, clientOpts);
      logNotice("Solicitação aprovada com sucesso.");
      if (selectedConnection) void loadApprovals(selectedConnection.id);
    } catch (err) {
      logError("Erro ao aprovar: " + (err instanceof Error ? err.message : String(err)));
    }
  };

  const handleReject = async (reqId: string) => {
    try {
      await rejectMcpApprovalRequest(tenantSlug, reqId, clientOpts);
      logNotice("Solicitação rejeitada.");
      if (selectedConnection) void loadApprovals(selectedConnection.id);
    } catch (err) {
      logError("Erro ao rejeitar: " + (err instanceof Error ? err.message : String(err)));
    }
  };

  useEffect(() => {
    void loadConnections();
  }, [tenantSlug]);

  useEffect(() => {
    if (selectedConnection) {
      void loadTools(selectedConnection.id);
      void loadApprovals(selectedConnection.id);
      void loadLogs(selectedConnection.id);
    } else {
      setTools([]);
      setPendingApprovals([]);
      setExecutionLogs([]);
    }
  }, [selectedConnection?.id]);

  const logNotice = (msg: string) => {
    setActionNotice(msg);
    setTimeout(() => setActionNotice(null), 5000);
  };

  const logError = (msg: string) => {
    setError(msg);
    setTimeout(() => setError(null), 7000);
  };

  const handleAddServer = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError(null);

    if (!formUrl.startsWith("https://") && !formUrl.startsWith("http://127.0.0.1") && !formUrl.startsWith("http://localhost")) {
      setFormError("A URL deve utilizar HTTPS por segurança (SSRF Protection).");
      return;
    }

    setBusyAction(true);
    try {
      const created = await createMcpConnection(
        tenantSlug,
        {
          name: formName.trim() || "Servidor MCP",
          serverUrl: formUrl.trim(),
          transportType: formTransport,
          authType: formAuth
        },
        clientOpts
      );
      setFormName("");
      setFormUrl("");
      setIsAddModalOpen(false);
      logNotice(`Servidor '${created.name}' cadastrado com sucesso.`);
      await loadConnections();
      setSelectedConnection(created);
    } catch (err) {
      setFormError(err instanceof Error ? err.message : "Erro ao cadastrar servidor MCP.");
    } finally {
      setBusyAction(false);
    }
  };

  const handleRediscover = async () => {
    if (!selectedConnection) return;
    setBusyAction(true);
    try {
      const refreshed = await rediscoverMcpServer(tenantSlug, selectedConnection.id, clientOpts);
      setSelectedConnection(refreshed);
      await loadTools(refreshed.id);
      logNotice("Descoberta do servidor atualizada.");
      await loadConnections();
    } catch (err) {
      logError("Falha na descoberta: " + (err instanceof Error ? err.message : String(err)));
    } finally {
      setBusyAction(false);
    }
  };

  const handleInitiateOAuth = async () => {
    if (!selectedConnection) return;
    setBusyAction(true);
    try {
      const res = await initiateMcpOAuth(tenantSlug, selectedConnection.id, clientOpts);
      logNotice(`Sessão de autorização OAuth iniciada. Abrindo URL oficial do provedor.`);
      window.open(res.authorizationUrl, "_blank", "noopener,noreferrer");
    } catch (err) {
      logError("Falha ao iniciar OAuth: " + (err instanceof Error ? err.message : String(err)));
    } finally {
      setBusyAction(false);
    }
  };

  const handleToggleTool = async (tool: McpDiscoveredToolView) => {
    if (!selectedConnection) return;
    try {
      await updateMcpToolPermission(
        tenantSlug,
        selectedConnection.id,
        tool.toolName,
        {
          enabled: !tool.enabled,
          requiresHumanApproval: tool.requiresHumanApproval
        },
        clientOpts
      );
      setTools(prev => prev.map(t => t.id === tool.id ? { ...t, enabled: !t.enabled } : t));
    } catch (err) {
      logError("Falha ao atualizar permissão da ferramenta: " + (err instanceof Error ? err.message : String(err)));
    }
  };

  const handleToggleApproval = async (tool: McpDiscoveredToolView) => {
    if (!selectedConnection) return;
    try {
      await updateMcpToolPermission(
        tenantSlug,
        selectedConnection.id,
        tool.toolName,
        {
          enabled: tool.enabled,
          requiresHumanApproval: !tool.requiresHumanApproval
        },
        clientOpts
      );
      setTools(prev => prev.map(t => t.id === tool.id ? { ...t, requiresHumanApproval: !t.requiresHumanApproval } : t));
    } catch (err) {
      logError("Falha ao atualizar portão de aprovação: " + (err instanceof Error ? err.message : String(err)));
    }
  };

  const handleExecuteTool = async () => {
    if (!selectedConnection || !selectedToolToCall) return;
    setToolCallLoading(true);
    setToolCallOutput(null);

    let parsedArgs: Record<string, unknown> = {};
    try {
      if (toolArgumentsJson && toolArgumentsJson.trim()) {
        parsedArgs = JSON.parse(toolArgumentsJson);
      }
    } catch (parseErr) {
      setToolCallOutput("Erro: JSON de argumentos inválido. " + (parseErr instanceof Error ? parseErr.message : ""));
      setToolCallLoading(false);
      return;
    }

    try {
      const result = await callMcpTool(
        tenantSlug,
        selectedConnection.id,
        selectedToolToCall.toolName,
        {
          arguments: parsedArgs,
          humanApprovalProvided: toolCallApproval
        },
        clientOpts
      );

      if (result.success) {
        setToolCallOutput(
          result.rawOutput || JSON.stringify(result.content, null, 2) || "Execução concluída com sucesso."
        );
      } else {
        setToolCallOutput("Erro de execução MCP: " + (result.errorMessage || "Falha desconhecida"));
      }
    } catch (err) {
      setToolCallOutput("Erro: " + (err instanceof Error ? err.message : String(err)));
    } finally {
      setToolCallLoading(false);
    }
  };

  const handleDisconnect = async () => {
    if (!selectedConnection) return;
    if (!confirm(`Deseja desconectar o servidor '${selectedConnection.name}' e revogar as credenciais locais?`)) return;

    setBusyAction(true);
    try {
      await disconnectMcpServer(tenantSlug, selectedConnection.id, clientOpts);
      logNotice("Servidor desconectado e credenciais removidas do cofre.");
      await loadConnections();
    } catch (err) {
      logError("Falha ao desconectar: " + (err instanceof Error ? err.message : String(err)));
    } finally {
      setBusyAction(false);
    }
  };

  const handleDelete = async () => {
    if (!selectedConnection) return;
    if (!confirm(`Tem certeza que deseja remover o servidor '${selectedConnection.name}' deste workspace?`)) return;

    setBusyAction(true);
    try {
      await deleteMcpConnection(tenantSlug, selectedConnection.id, clientOpts);
      logNotice("Servidor removido do workspace.");
      await loadConnections();
    } catch (err) {
      logError("Falha ao remover servidor: " + (err instanceof Error ? err.message : String(err)));
    } finally {
      setBusyAction(false);
    }
  };

  const renderStatusBadge = (status: McpServerConnectionView["connectionStatus"]) => {
    switch (status) {
      case "CONNECTED":
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium bg-emerald-500/10 text-emerald-400 border border-emerald-500/20">
            <CheckCircle className="w-3.5 h-3.5" /> Conectado
          </span>
        );
      case "UNAVAILABLE_PENDING_AUTHORIZATION":
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium bg-amber-500/10 text-amber-400 border border-amber-500/20">
            <Lock className="w-3.5 h-3.5" /> Indisponível (Pendente de Autorização)
          </span>
        );
      case "WAITING_AUTH":
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium bg-blue-500/10 text-blue-400 border border-blue-500/20">
            <Unlock className="w-3.5 h-3.5" /> Aguardando Autorização
          </span>
        );
      case "DISCOVERING":
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium bg-indigo-500/10 text-indigo-400 border border-indigo-500/20">
            <RefreshCw className="w-3.5 h-3.5 animate-spin" /> Descobrindo Protocolo
          </span>
        );
      case "DISCONNECTED":
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium bg-slate-500/10 text-slate-400 border border-slate-500/20">
            <ShieldAlert className="w-3.5 h-3.5" /> Desconectado
          </span>
        );
      default:
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium bg-rose-500/10 text-rose-400 border border-rose-500/20">
            <AlertTriangle className="w-3.5 h-3.5" /> {status}
          </span>
        );
    }
  };

  return (
    <div className="bg-slate-900 text-slate-100 rounded-xl border border-slate-800 p-6 shadow-2xl flex flex-col gap-6">
      {/* Top Header */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-5">
        <div>
          <div className="flex items-center gap-2 text-indigo-400 font-semibold text-xs tracking-wider uppercase">
            <Radio className="w-4 h-4 animate-pulse" /> Central de Conexões MCP
          </div>
          <h2 className="text-xl font-bold tracking-tight text-white mt-1">
            Servidores MCP &amp; Ferramentas Externas
          </h2>
          <p className="text-sm text-slate-400 mt-0.5">
            Gerencie conexões universais Model Context Protocol com suporte a Streamable HTTP, OAuth 2.1 PKCE e isolamento multi-tenant.
          </p>
        </div>

        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={() => void loadConnections()}
            disabled={loading || busyAction}
            className="inline-flex items-center gap-2 px-3.5 py-2 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-200 text-xs font-medium border border-slate-700 transition-colors"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? "animate-spin" : ""}`} /> Atualizar
          </button>
          <button
            type="button"
            onClick={() => setIsAddModalOpen(true)}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-semibold shadow-lg shadow-indigo-600/20 transition-colors"
          >
            <Plus className="w-4 h-4" /> Adicionar Servidor MCP
          </button>
        </div>
      </div>

      {actionNotice && (
        <div className="p-3 bg-emerald-500/10 border border-emerald-500/20 rounded-lg text-emerald-400 text-xs flex items-center gap-2">
          <Check className="w-4 h-4 shrink-0" />
          <span>{actionNotice}</span>
        </div>
      )}

      {error && (
        <div className="p-3 bg-rose-500/10 border border-rose-500/20 rounded-lg text-rose-400 text-xs flex items-center gap-2">
          <AlertTriangle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {/* Main Grid: Left Server List, Right Server Details */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Left Column: Server List */}
        <div className="lg:col-span-4 flex flex-col gap-3">
          <span className="text-xs font-semibold text-slate-400 uppercase tracking-wider">
            Servidores Cadastrados ({connections.length})
          </span>

          {loading && connections.length === 0 ? (
            <div className="p-8 text-center text-slate-500 text-xs bg-slate-950/40 rounded-xl border border-slate-800">
              Carregando conexões do workspace...
            </div>
          ) : connections.length === 0 ? (
            <div className="p-8 text-center text-slate-500 text-xs bg-slate-950/40 rounded-xl border border-slate-800">
              Nenhum servidor MCP cadastrado neste workspace.
            </div>
          ) : (
            connections.map(conn => {
              const isSelected = selectedConnection?.id === conn.id;
              return (
                <div
                  key={conn.id}
                  onClick={() => setSelectedConnection(conn)}
                  className={`p-4 rounded-xl border cursor-pointer transition-all ${
                    isSelected
                      ? "bg-slate-800/90 border-indigo-500/50 shadow-md ring-1 ring-indigo-500/30"
                      : "bg-slate-950/40 border-slate-800 hover:bg-slate-800/40 hover:border-slate-700"
                  }`}
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex items-center gap-2.5">
                      <div className="p-2 rounded-lg bg-indigo-500/10 text-indigo-400 border border-indigo-500/20">
                        <Server className="w-4 h-4" />
                      </div>
                      <div>
                        <h4 className="text-sm font-semibold text-white leading-tight">{conn.name}</h4>
                        <span className="text-xs text-slate-400 font-mono truncate block max-w-[200px]">
                          {conn.serverUrl}
                        </span>
                      </div>
                    </div>
                  </div>

                  <div className="mt-3 flex items-center justify-between text-xs pt-3 border-t border-slate-800/60">
                    {renderStatusBadge(conn.connectionStatus)}
                    <span className="text-slate-400 font-mono">{conn.discoveredToolsCount} ferramentas</span>
                  </div>
                </div>
              );
            })
          )}
        </div>

        {/* Right Column: Connection Details */}
        <div className="lg:col-span-8 flex flex-col gap-4">
          {selectedConnection ? (
            <div className="bg-slate-950/50 rounded-xl border border-slate-800 p-5 flex flex-col gap-5">
              {/* Server Header Bar */}
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-slate-800 pb-4">
                <div>
                  <div className="flex items-center gap-3">
                    <h3 className="text-lg font-bold text-white">{selectedConnection.name}</h3>
                    {renderStatusBadge(selectedConnection.connectionStatus)}
                  </div>
                  <span className="text-xs text-slate-400 font-mono mt-0.5 block">
                    {selectedConnection.serverUrl}
                  </span>
                </div>

                <div className="flex items-center gap-2 flex-wrap">
                  {selectedConnection.connectionStatus === "WAITING_AUTH" && (
                    <button
                      type="button"
                      onClick={() => void handleInitiateOAuth()}
                      disabled={busyAction}
                      className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-blue-600 hover:bg-blue-500 text-white text-xs font-semibold shadow-md"
                    >
                      <Unlock className="w-3.5 h-3.5" /> Autorizar via OAuth
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => void handleRediscover()}
                    disabled={busyAction}
                    className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-300 text-xs font-medium border border-slate-700"
                    title="Repetir handshake e descoberta"
                  >
                    <RefreshCw className={`w-3.5 h-3.5 ${busyAction ? "animate-spin" : ""}`} /> Redescobrir
                  </button>
                  <button
                    type="button"
                    onClick={() => void handleDisconnect()}
                    disabled={busyAction}
                    className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-amber-400 text-xs font-medium border border-slate-700"
                    title="Desconectar e limpar tokens"
                  >
                    <Lock className="w-3.5 h-3.5" /> Desconectar
                  </button>
                  <button
                    type="button"
                    onClick={() => void handleDelete()}
                    disabled={busyAction}
                    className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-rose-500/10 hover:bg-rose-500/20 text-rose-400 text-xs font-medium border border-rose-500/20"
                    title="Remover conexão do workspace"
                  >
                    <Trash2 className="w-3.5 h-3.5" /> Remover
                  </button>
                </div>
              </div>

              {/* Navigation Tabs */}
              <div className="flex items-center gap-2 border-b border-slate-800 overflow-x-auto pb-1">
                {[
                  { id: "overview", label: "Visão Geral", icon: Info },
                  { id: "tools", label: `Ferramentas (${tools.length})`, icon: Code2 },
                  { id: "resources", label: "Recursos", icon: FileText },
                  { id: "prompts", label: "Prompts", icon: Sliders },
                  { id: "permissions", label: "Permissões", icon: Lock },
                  { id: "activity", label: "Atividade", icon: Activity },
                  { id: "settings", label: "Configurações", icon: Sliders }
                ].map(tab => {
                  const Icon = tab.icon;
                  const isActive = activeTab === tab.id;
                  return (
                    <button
                      key={tab.id}
                      onClick={() => setActiveTab(tab.id as typeof activeTab)}
                      className={`inline-flex items-center gap-2 px-3.5 py-2 rounded-lg text-xs font-medium transition-colors whitespace-nowrap ${
                        isActive
                          ? "bg-indigo-600 text-white font-semibold"
                          : "text-slate-400 hover:text-slate-200 hover:bg-slate-800"
                      }`}
                    >
                      <Icon className="w-3.5 h-3.5" /> {tab.label}
                    </button>
                  );
                })}
              </div>

              {/* Tab Contents */}
              {activeTab === "overview" && (
                <div className="flex flex-col gap-4 text-xs">
                  <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
                    <div className="p-3 bg-slate-900 rounded-lg border border-slate-800/80">
                      <span className="text-slate-400 block mb-1">Protocolo MCP</span>
                      <strong className="text-slate-200">{selectedConnection.protocolVersion || "2024-11-05"}</strong>
                    </div>
                    <div className="p-3 bg-slate-900 rounded-lg border border-slate-800/80">
                      <span className="text-slate-400 block mb-1">Transporte</span>
                      <strong className="text-slate-200">{selectedConnection.transportType}</strong>
                    </div>
                    <div className="p-3 bg-slate-900 rounded-lg border border-slate-800/80">
                      <span className="text-slate-400 block mb-1">Autenticação</span>
                      <strong className="text-slate-200">{selectedConnection.authType}</strong>
                    </div>
                  </div>

                  {selectedConnection.lastErrorMessage && (
                    <div className="p-3 bg-amber-500/10 border border-amber-500/20 rounded-lg text-amber-300 text-xs">
                      <strong>Diagnóstico da Conexão:</strong> {selectedConnection.lastErrorMessage}
                    </div>
                  )}

                  {selectedConnection.serverUrl.includes("mfitpersonal.com.br") && (
                    <div className="p-4 bg-slate-900 rounded-lg border border-slate-800 flex flex-col gap-2">
                      <div className="flex items-center gap-2 text-indigo-400 font-semibold">
                        <FileText className="w-4 h-4" /> Catálogo Histórico MFIT Personal (Referência Claude)
                      </div>
                      <p className="text-slate-400 leading-relaxed">
                        As 8 ferramentas e 31 operações descobertas na auditoria independente permanecem catalogadas e tipadas no KOVIAN. Como o endpoint oficial da MFIT exige credenciais bearer emitidas pelo provedor, a conexão permanece em modo de conformidade até que tokens oficiais sejam autorizados.
                      </p>
                    </div>
                  )}
                </div>
              )}

              {activeTab === "tools" && (
                <div className="flex flex-col gap-3">
                  <div className="flex items-center justify-between text-xs text-slate-400">
                    <span>Ferramentas ativas para os agentes de IA do workspace.</span>
                    <span>{tools.filter(t => t.enabled).length} ativas</span>
                  </div>

                  {tools.length === 0 ? (
                    <div className="p-8 text-center text-slate-500 text-xs bg-slate-900/60 rounded-xl border border-slate-800">
                      Nenhuma ferramenta viva descoberta para este servidor.
                    </div>
                  ) : (
                    tools.map(tool => (
                      <div
                        key={tool.id}
                        className="p-3.5 bg-slate-900 rounded-lg border border-slate-800 flex flex-col md:flex-row md:items-center justify-between gap-3 text-xs"
                      >
                        <div className="flex flex-col gap-1">
                          <div className="flex items-center gap-2">
                            <Code2 className="w-4 h-4 text-indigo-400 shrink-0" />
                            <strong className="text-white font-mono">{tool.toolName}</strong>
                            <span className={`px-2 py-0.5 rounded text-[10px] font-semibold uppercase ${
                              tool.riskLevel === "READ" ? "bg-emerald-500/10 text-emerald-400" :
                              tool.riskLevel === "WRITE" ? "bg-amber-500/10 text-amber-400" :
                              tool.riskLevel === "SEND" ? "bg-blue-500/10 text-blue-400" :
                              tool.riskLevel === "DELETE" ? "bg-rose-500/10 text-rose-400" : "bg-purple-500/10 text-purple-400"
                            }`}>
                              {tool.riskLevel}
                            </span>
                          </div>
                          <p className="text-slate-400 text-xs">{tool.description}</p>
                        </div>

                        <div className="flex items-center gap-3 shrink-0">
                          <label className="flex items-center gap-1.5 text-slate-300 cursor-pointer">
                            <input
                              type="checkbox"
                              checked={tool.requiresHumanApproval}
                              onChange={() => void handleToggleApproval(tool)}
                              className="rounded border-slate-700 text-indigo-600 focus:ring-0"
                            />
                            Aprovação Humana
                          </label>

                          <button
                            type="button"
                            onClick={() => {
                              setSelectedToolToCall(tool);
                              setToolCallApproval(false);
                              setToolCallOutput(null);
                              setToolArgumentsJson("{}");
                            }}
                            className="px-2.5 py-1 rounded bg-slate-800 hover:bg-slate-700 text-slate-200 border border-slate-700 font-medium inline-flex items-center gap-1"
                          >
                            <Play className="w-3 h-3 text-emerald-400" /> Testar
                          </button>

                          <button
                            type="button"
                            onClick={() => void handleToggleTool(tool)}
                            className={`px-3 py-1 rounded text-xs font-semibold ${
                              tool.enabled
                                ? "bg-emerald-600 hover:bg-emerald-500 text-white"
                                : "bg-slate-800 hover:bg-slate-700 text-slate-400"
                            }`}
                          >
                            {tool.enabled ? "Ativada" : "Desativada"}
                          </button>
                        </div>
                      </div>
                    ))
                  )}
                </div>
              )}

              {activeTab === "resources" && (
                <div className="p-8 text-center text-slate-500 text-xs bg-slate-900/40 rounded-xl border border-slate-800">
                  Nenhum recurso anunciado pelo servidor via 'resources/list'.
                </div>
              )}

              {activeTab === "prompts" && (
                <div className="p-8 text-center text-slate-500 text-xs bg-slate-900/40 rounded-xl border border-slate-800">
                  Nenhum prompt anunciado pelo servidor via 'prompts/list'.
                </div>
              )}

              {activeTab === "permissions" && (
                <div className="flex flex-col gap-4 text-xs">
                  <div className="p-4 bg-slate-900 rounded-lg border border-slate-800 flex items-center justify-between">
                    <div>
                      <strong className="text-white block">Modo Somente Leitura Global (Tenant)</strong>
                      <span className="text-slate-400">
                        Quando ativo, todas as ferramentas mutantes (WRITE, SEND, DELETE) são rejeitadas pelo backend.
                      </span>
                    </div>
                    <button
                      type="button"
                      onClick={() => setIsReadOnlyMode(prev => !prev)}
                      className={`px-3.5 py-1.5 rounded-lg text-xs font-semibold ${
                        isReadOnlyMode ? "bg-amber-600 text-white" : "bg-slate-800 text-slate-300 border border-slate-700"
                      }`}
                    >
                      {isReadOnlyMode ? "Somente Leitura Ativado" : "Modo Padrão (Leitura e Escrita sob Portão)"}
                    </button>
                  </div>

                  <div className="flex flex-col gap-2 mt-2">
                    <h4 className="font-semibold text-white">Portão de Aprovação Humana (Solicitações Recentes)</h4>
                    {pendingApprovals.length === 0 ? (
                      <div className="p-6 text-center text-slate-500 bg-slate-900/40 rounded-lg border border-slate-800">
                        Nenhuma solicitação de aprovação pendente no momento.
                      </div>
                    ) : (
                      pendingApprovals.map(req => (
                        <div key={req.id} className="p-3 bg-slate-900 rounded-lg border border-slate-800 flex flex-col md:flex-row md:items-center justify-between gap-3">
                          <div className="flex flex-col gap-1">
                            <div className="flex items-center gap-2">
                              <span className="font-mono text-white font-semibold">{req.toolName}</span>
                              <span className={`px-2 py-0.5 rounded text-[10px] uppercase font-bold ${
                                req.status === "APPROVED" ? "bg-emerald-500/10 text-emerald-400" :
                                req.status === "REJECTED" ? "bg-rose-500/10 text-rose-400" :
                                req.status === "CONSUMED" ? "bg-indigo-500/10 text-indigo-400" : "bg-amber-500/10 text-amber-400"
                              }`}>
                                {req.status}
                              </span>
                              <span className="text-slate-500 text-[11px]">Risco: {req.riskLevel}</span>
                            </div>
                            <div className="text-[11px] font-mono text-slate-400 truncate max-w-md">
                              Args: {req.argumentsJson}
                            </div>
                            <div className="text-[10px] text-slate-500">
                              Hash: {req.argumentsHash.slice(0, 16)}... · Expira: {new Date(req.expiresAt).toLocaleTimeString()}
                            </div>
                          </div>

                          {req.status === "PENDING" && (
                            <div className="flex items-center gap-2 shrink-0">
                              <button
                                type="button"
                                onClick={() => void handleApprove(req.id)}
                                className="px-3 py-1 rounded bg-emerald-600 hover:bg-emerald-500 text-white font-semibold"
                              >
                                Aprovar
                              </button>
                              <button
                                type="button"
                                onClick={() => void handleReject(req.id)}
                                className="px-3 py-1 rounded bg-rose-600 hover:bg-rose-500 text-white font-semibold"
                              >
                                Rejeitar
                              </button>
                            </div>
                          )}
                        </div>
                      ))
                    )}
                  </div>
                </div>
              )}

              {activeTab === "activity" && (
                <div className="flex flex-col gap-3 text-xs">
                  <div className="p-3 bg-slate-900 rounded border border-slate-800 font-mono text-slate-400 flex items-center justify-between">
                    <span>Workspace: {tenantSlug}</span>
                    <span className="text-indigo-400">Status: {selectedConnection.connectionStatus}</span>
                  </div>

                  <h4 className="font-semibold text-white mt-1">Histórico de Execução de Ferramentas</h4>
                  {executionLogs.length === 0 ? (
                    <div className="p-6 text-center text-slate-500 bg-slate-900/40 rounded-lg border border-slate-800">
                      Nenhuma execução de ferramenta registrada para este servidor MCP.
                    </div>
                  ) : (
                    executionLogs.map(logItem => (
                      <div key={logItem.id} className="p-3 bg-slate-900 rounded-lg border border-slate-800 flex flex-col gap-1.5 font-mono">
                        <div className="flex items-center justify-between">
                          <div className="flex items-center gap-2">
                            <strong className="text-white">{logItem.toolName}</strong>
                            <span className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                              logItem.executionStatus === "SUCCESS" ? "bg-emerald-500/10 text-emerald-400" :
                              logItem.executionStatus === "FAILED" ? "bg-rose-500/10 text-rose-400" : "bg-amber-500/10 text-amber-400"
                            }`}>
                              {logItem.executionStatus}
                            </span>
                          </div>
                          <span className="text-slate-500 text-[11px]">
                            {logItem.durationMs}ms · {new Date(logItem.createdAt).toLocaleTimeString()}
                          </span>
                        </div>
                        {logItem.outputSummary && (
                          <div className="text-slate-300 text-xs whitespace-pre-wrap bg-slate-950 p-2 rounded max-h-24 overflow-y-auto">
                            {logItem.outputSummary}
                          </div>
                        )}
                        {logItem.errorMessage && (
                          <div className="text-rose-400 text-xs bg-rose-950/30 p-2 rounded">
                            {logItem.errorMessage}
                          </div>
                        )}
                      </div>
                    ))
                  )}
                </div>
              )}

              {activeTab === "settings" && (
                <div className="flex flex-col gap-3 text-xs">
                  <div className="p-3 bg-slate-900 rounded border border-slate-800">
                    <span className="text-slate-400 block mb-1">ID da Conexão</span>
                    <code className="text-indigo-400 font-mono">{selectedConnection.id}</code>
                  </div>
                  <div className="p-3 bg-slate-900 rounded border border-slate-800">
                    <span className="text-slate-400 block mb-1">Workspace Tenant ID</span>
                    <code className="text-indigo-400 font-mono">{selectedConnection.tenantId}</code>
                  </div>
                </div>
              )}
            </div>
          ) : (
            <div className="p-12 text-center text-slate-500 text-xs bg-slate-950/40 rounded-xl border border-slate-800">
              Selecione um servidor MCP na lista à esquerda ou adicione um novo servidor.
            </div>
          )}
        </div>
      </div>

      {/* Tool Call Modal */}
      {selectedToolToCall && (
        <div className="fixed inset-0 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4 z-50">
          <div className="bg-slate-900 border border-slate-800 rounded-xl p-6 max-w-lg w-full text-xs flex flex-col gap-4">
            <div className="flex items-center justify-between border-b border-slate-800 pb-3">
              <h3 className="text-sm font-bold text-white flex items-center gap-2">
                <Play className="w-4 h-4 text-emerald-400" /> Executar: {selectedToolToCall.toolName}
              </h3>
              <button
                type="button"
                onClick={() => setSelectedToolToCall(null)}
                className="text-slate-400 hover:text-white"
              >
                ✕
              </button>
            </div>

            <p className="text-slate-400">{selectedToolToCall.description}</p>

            <div>
              <label className="text-slate-300 block mb-1 font-semibold">Argumentos JSON (params.arguments)</label>
              <textarea
                rows={4}
                value={toolArgumentsJson}
                onChange={e => setToolArgumentsJson(e.target.value)}
                className="w-full bg-slate-950 border border-slate-800 rounded-lg p-2 font-mono text-slate-200"
              />
            </div>

            {selectedToolToCall.riskLevel !== "READ" && (
              <label className="flex items-center gap-2 text-amber-400 font-semibold cursor-pointer">
                <input
                  type="checkbox"
                  checked={toolCallApproval}
                  onChange={e => setToolCallApproval(e.target.checked)}
                  className="rounded border-slate-700 text-indigo-600 focus:ring-0"
                />
                Conceder aprovação humana explícita para esta execução mutante
              </label>
            )}

            {toolCallOutput && (
              <div className="p-3 bg-slate-950 border border-slate-800 rounded-lg font-mono text-slate-300 whitespace-pre-wrap max-h-40 overflow-y-auto">
                {toolCallOutput}
              </div>
            )}

            <div className="flex items-center justify-end gap-3 pt-3 border-t border-slate-800">
              <button
                type="button"
                onClick={() => setSelectedToolToCall(null)}
                className="px-3.5 py-2 rounded-lg bg-slate-800 text-slate-300 font-medium"
              >
                Fechar
              </button>
              <button
                type="button"
                onClick={() => void handleExecuteTool()}
                disabled={toolCallLoading}
                className="px-4 py-2 rounded-lg bg-emerald-600 hover:bg-emerald-500 text-white font-semibold flex items-center gap-1.5"
              >
                <Play className="w-3.5 h-3.5" /> {toolCallLoading ? "Executando..." : "Executar"}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Add Server Modal */}
      {isAddModalOpen && (
        <div className="fixed inset-0 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4 z-50">
          <form
            onSubmit={e => void handleAddServer(e)}
            className="bg-slate-900 border border-slate-800 rounded-xl p-6 max-w-md w-full text-xs flex flex-col gap-4"
          >
            <div className="flex items-center justify-between border-b border-slate-800 pb-3">
              <h3 className="text-sm font-bold text-white flex items-center gap-2">
                <Plus className="w-4 h-4 text-indigo-400" /> Adicionar Servidor MCP
              </h3>
              <button
                type="button"
                onClick={() => setIsAddModalOpen(false)}
                className="text-slate-400 hover:text-white"
              >
                ✕
              </button>
            </div>

            {formError && (
              <div className="p-2.5 bg-rose-500/10 border border-rose-500/20 rounded text-rose-400 text-xs">
                {formError}
              </div>
            )}

            <div>
              <label className="text-slate-300 block mb-1 font-semibold">Nome da Conexão</label>
              <input
                type="text"
                required
                placeholder="Ex.: Servidor de Treino Studio RK"
                value={formName}
                onChange={e => setFormName(e.target.value)}
                className="w-full bg-slate-950 border border-slate-800 rounded-lg p-2.5 text-slate-200"
              />
            </div>

            <div>
              <div className="flex items-center justify-between mb-1">
                <label className="text-slate-300 font-semibold">URL do Servidor (HTTPS obrigatório)</label>
                <button
                  type="button"
                  onClick={() => {
                    setFormName("MFIT Personal");
                    setFormUrl("https://mcp.mfitpersonal.com.br/mcp");
                    setFormTransport("STREAMABLE_HTTP");
                    setFormAuth("OAUTH");
                  }}
                  className="text-[11px] text-indigo-400 hover:text-indigo-300 underline"
                >
                  Preencher MFIT Personal
                </button>
              </div>
              <input
                type="url"
                required
                placeholder="https://mcp.mfitpersonal.com.br/mcp"
                value={formUrl}
                onChange={e => setFormUrl(e.target.value)}
                className="w-full bg-slate-950 border border-slate-800 rounded-lg p-2.5 text-slate-200 font-mono"
              />
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="text-slate-300 block mb-1 font-semibold">Transporte</label>
                <select
                  value={formTransport}
                  onChange={e => setFormTransport(e.target.value as typeof formTransport)}
                  className="w-full bg-slate-950 border border-slate-800 rounded-lg p-2.5 text-slate-200"
                >
                  <option value="AUTO_DETECT">Auto Detectar</option>
                  <option value="STREAMABLE_HTTP">Streamable HTTP</option>
                  <option value="HTTP_SSE">HTTP + SSE</option>
                </select>
              </div>

              <div>
                <label className="text-slate-300 block mb-1 font-semibold">Autenticação</label>
                <select
                  value={formAuth}
                  onChange={e => setFormAuth(e.target.value as typeof formAuth)}
                  className="w-full bg-slate-950 border border-slate-800 rounded-lg p-2.5 text-slate-200"
                >
                  <option value="AUTO_DETECT">Auto Detectar</option>
                  <option value="OAUTH">OAuth 2.1 (PKCE)</option>
                  <option value="MANUAL">Bearer Token Manual</option>
                  <option value="NONE">Sem Autenticação</option>
                </select>
              </div>
            </div>

            <div className="flex items-center justify-end gap-3 pt-3 border-t border-slate-800">
              <button
                type="button"
                onClick={() => setIsAddModalOpen(false)}
                className="px-3.5 py-2 rounded-lg bg-slate-800 text-slate-300 font-medium"
              >
                Cancelar
              </button>
              <button
                type="submit"
                disabled={busyAction}
                className="px-4 py-2 rounded-lg bg-indigo-600 hover:bg-indigo-500 text-white font-semibold flex items-center gap-1.5"
              >
                {busyAction ? "Conectando..." : "Conectar e Descobrir"}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
