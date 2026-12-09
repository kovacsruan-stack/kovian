import React, { useEffect, useState, useCallback, useRef } from "react";
import {
  DownloadCloud,
  CheckCircle2,
  AlertTriangle,
  RefreshCw,
  ShieldCheck,
  ShieldAlert,
  Server,
  Layers,
  Database,
  ArrowRight,
  FileCheck
} from "lucide-react";
import {
  getDesktopAutoUpdateStatus,
  switchDesktopAutoUpdateChannel,
  applyDesktopAutoUpdateDecision,
  type AutoUpdateStatusView,
  type AutoUpdateHistoryEntry,
  type ApiClientOptions
} from "../lib/api";
import { getDesktopUpdaterRuntimeStatus, isTauriDesktopRuntime } from "../lib/desktopBridge";
import {
  checkNativeUpdate,
  downloadNativeUpdate,
  installDownloadedNativeUpdate,
  checkPostRestartConfirmation,
  getLastReconciliationResult,
  formatDownloadBytes,
  type DesktopDownloadProgress,
  type DesktopUpdateMetadata,
} from "../lib/desktopUpdater";
import { useCriticalOperations } from "../lib/criticalOperationsGuard";

export interface AutoUpdateSettingsPanelProps {
  tenantSlug?: string;
  apiOptions?: unknown;
}

export const AutoUpdateSettingsPanel: React.FC<AutoUpdateSettingsPanelProps> = ({
  tenantSlug = "default",
  apiOptions
}) => {
  const [statusView, setStatusView] = useState<AutoUpdateStatusView | null>(null);
  const [loading, setLoading] = useState(true);
  const [checkingNow, setCheckingNow] = useState(false);
  const [actionBusy, setActionBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [channelDraft, setChannelDraft] = useState<"STABLE" | "BETA">("STABLE");
  const criticalStatus = useCriticalOperations();
  const [realDownloadProgress, setRealDownloadProgress] = useState<DesktopDownloadProgress | null>(null);
  const [nativeUpdateMetadata, setNativeUpdateMetadata] = useState<DesktopUpdateMetadata | null>(null);

  const isDesktop = isTauriDesktopRuntime();
  const clientOpts: ApiClientOptions = (apiOptions as ApiClientOptions) || {};
  const postRestartCheckedRef = useRef(false);
  const autoDownloadedVersionRef = useRef<string | null>(null);

  const loadStatus = useCallback(async () => {
    setError(null);
    try {
      const data = await getDesktopAutoUpdateStatus(clientOpts);
      setStatusView(data);
      setChannelDraft(data.channel);
    } catch (err) {
      // Fallback to desktop bridge runtime info if local API endpoint is not yet mounted
      try {
        const bridge = await getDesktopUpdaterRuntimeStatus();
        setStatusView({
          installedDesktopVersion: bridge.installedVersion,
          frontendVersion: "1.0.0",
          backendVersion: "1.0.0",
          apiContractVersion: "2026-11-v2",
          databaseSchemaVersion: "V32",
          channel: bridge.channel === "BETA" ? "BETA" : "STABLE",
          checkOnStartup: true,
          periodicCheckIntervalSeconds: 21600,
          signingPublicKeyConfigured: bridge.signingKeyConfigured,
          manifestEndpoint: bridge.manifestEndpoint,
          lifecycleState: "IDLE",
          availableVersion: null,
          postponedUntil: null,
          lastCheckedAt: new Date().toISOString(),
          lastError: null,
          independentCyclesPolicy: {
            desktopCycle: bridge.updaterEngine,
            frontendWebCycle: "CONTROLLED_WEB_SPA_DEPLOY",
            backendApiCycle: "INDEPENDENT_CLOUD_OR_LOCAL_API_PIPELINE",
            databaseMigrationCycle: "FLYWAY_VERSIONED_EXPAND_AND_CONTRACT",
            desktopUpdaterCanMutateDatabaseDirectly: false,
          },
          history: [],
        });
        setChannelDraft(bridge.channel === "BETA" ? "BETA" : "STABLE");
      } catch {
        setError(err instanceof Error ? err.message : "Falha ao carregar estado do mecanismo de atualização.");
      }
    } finally {
      setLoading(false);
    }
  }, [clientOpts]);

  useEffect(() => {
    void loadStatus();
  }, [loadStatus]);

  // Check post-restart confirmation (consuming cached bootstrap result or executing check)
  useEffect(() => {
    if (!postRestartCheckedRef.current) {
      postRestartCheckedRef.current = true;
      const cached = getLastReconciliationResult();
      if (cached) {
        if (cached.confirmed && cached.targetVersion) {
          setNotice(`Atualização concluída com sucesso! O KOVIAN foi atualizado para a versão v${cached.targetVersion}.`);
        } else if (cached.status === "INSTALLATION_NOT_CONFIRMED" && cached.error) {
          setError(cached.error);
        }
      } else {
        const currentVer = statusView?.installedDesktopVersion || "1.0.0";
        void checkPostRestartConfirmation(currentVer, clientOpts).then((res) => {
          if (res.confirmed && res.targetVersion) {
            setNotice(`Atualização concluída com sucesso! O KOVIAN foi atualizado para a versão v${res.targetVersion}.`);
          } else if (res.status === "INSTALLATION_NOT_CONFIRMED" && res.error) {
            setError(res.error);
          }
        });
      }
    }
  }, [statusView?.installedDesktopVersion, clientOpts]);

  const handleChannelSwitch = async (nextChannel: "STABLE" | "BETA") => {
    setChannelDraft(nextChannel);
    autoDownloadedVersionRef.current = null;
    setActionBusy(true);
    setError(null);
    setNotice(null);
    try {
      const updated = await switchDesktopAutoUpdateChannel(nextChannel, clientOpts);
      setStatusView(updated);
      setNotice(
        nextChannel === "BETA"
          ? "Canal de atualização alterado para PREVIEW/BETA. Novas compilações de teste serão detectadas."
          : "Canal de atualização alterado para STABLE (Produção Oficial)."
      );
    } catch (err) {
      setError(err instanceof Error ? err.message : "Falha ao alterar o canal de atualização.");
      // Rollback draft
      if (statusView) setChannelDraft(statusView.channel);
    } finally {
      setActionBusy(false);
    }
  };

  const handleManualCheck = async () => {
    setCheckingNow(true);
    setError(null);
    setNotice(null);
    try {
      if (isDesktop) {
        const nativeResult = await checkNativeUpdate({ headers: { "X-Kovian-Update-Channel": statusView?.channel ?? channelDraft } });
        if (nativeResult.hasUpdate && nativeResult.metadata) {
          setNativeUpdateMetadata(nativeResult.metadata);
          setRealDownloadProgress({ downloadedBytes: 0, indeterminate: true });
          const staged = await downloadNativeUpdate((progress) => setRealDownloadProgress(progress));
          setRealDownloadProgress(null);
          if (staged.success) {
            autoDownloadedVersionRef.current = staged.targetVersion ?? nativeResult.metadata.version;
            setNotice("Atualização v" + nativeResult.metadata.version + " baixada e verificada. A instalação aguarda sua aprovação.");
          } else {
            setError(staged.error || "Falha ao baixar a atualização automaticamente.");
          }
        } else if (nativeResult.status === "UP_TO_DATE") {
          setNativeUpdateMetadata(null);
          setNotice("O KOVIAN está atualizado. Nenhuma nova versão pendente no canal oficial.");
        } else if (nativeResult.error) {
          setError(nativeResult.error);
        }
      } else {
        setNotice("Modo Navegador Web: Verificação nativa Tauri inativa fora do desktop Windows. Consultando metadados no backend...");
      }

      const updated = await getDesktopAutoUpdateStatus(clientOpts);
      setStatusView(updated);
      if (!isDesktop && updated.availableVersion) {
        setNotice(`Atualização administrativa encontrada no backend: Versão v${updated.availableVersion}.`);
      } else if (!isDesktop && !updated.availableVersion) {
        setNotice("O KOVIAN está atualizado. Nenhuma nova versão pendente no canal oficial.");
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "Falha ao consultar servidor de atualizações.");
    } finally {
      setCheckingNow(false);
    }
  };

  const handleInstallDecision = async (action: "INSTALL_NOW" | "INSTALL_LATER") => {
    if (action === "INSTALL_NOW" && !criticalStatus.canProceedWithUpdate) {
      setError(
        criticalStatus.blockReason ||
        "REINÍCIO BLOQUEADO: Uma operação crítica está em andamento (ex: prescrição de treino ou fechamento de caixa). Finalize a tarefa antes de reiniciar."
      );
      return;
    }

    if (action === "INSTALL_NOW" && !isDesktop) {
      setError("Operação bloqueada: A instalação de pacotes nativos só pode ser executada no aplicativo Windows Desktop.");
      return;
    }

    setActionBusy(true);
    setError(null);
    setNotice(null);

    if (action === "INSTALL_NOW") {
      setRealDownloadProgress(null);
      try {
        const result = await installDownloadedNativeUpdate(clientOpts);

        if (!result.success) {
          setError(result.error || "Falha na instalação do pacote nativo.");
          setRealDownloadProgress(null);
        } else {
          setNotice(
            "Instalador do Windows iniciado para a versao " + (result.targetVersion || "nova") + ". O aplicativo sera reiniciado para concluir a atualizacao."
          );
        }
      } catch (err) {
        setError(err instanceof Error ? err.message : "Erro ao processar instalação nativa.");
        setRealDownloadProgress(null);
      } finally {
        setActionBusy(false);
        await loadStatus();
      }
      return;
    }

    // action === "INSTALL_LATER"
    try {
      await applyDesktopAutoUpdateDecision(
        {
          action: "INSTALL_LATER",
          criticalOperationInProgress: criticalStatus.isCriticalOperationActive,
        },
        clientOpts
      );
      setNotice("Atualização baixada e verificada. A instalação foi adiada e continuará aguardando sua aprovação.");
      await loadStatus();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Erro ao adiar atualização.");
    } finally {
      setActionBusy(false);
    }
  };

  const isUpdaterDisabled =
    !statusView?.manifestEndpoint ||
    statusView?.manifestEndpoint.trim() === "" ||
    !statusView?.signingPublicKeyConfigured ||
    Boolean(statusView?.independentCyclesPolicy?.desktopCycle?.includes("DISABLED"));

  const activeAvailableVersion = isUpdaterDisabled
    ? null
    : (nativeUpdateMetadata?.version || statusView?.availableVersion);

  // Automatic check on startup and every six hours. Downloads are staged silently;
  // installation remains blocked until the user explicitly approves it.
  useEffect(() => {
    if (!isDesktop || loading || isUpdaterDisabled || !statusView) return;
    let cancelled = false;

    const checkAndStage = async () => {
      if (autoDownloadedVersionRef.current) return;
      if (statusView.postponedUntil && Date.parse(statusView.postponedUntil) > Date.now()) return;
      if (actionBusy || checkingNow) return;

      const result = await checkNativeUpdate({
        headers: { "X-Kovian-Update-Channel": statusView.channel ?? "BETA" },
      });
      if (cancelled || !result.hasUpdate || !result.metadata) return;

      setNativeUpdateMetadata(result.metadata);
      setRealDownloadProgress({ downloadedBytes: 0, indeterminate: true });
      const staged = await downloadNativeUpdate((progress) => {
        if (!cancelled) setRealDownloadProgress(progress);
      });
      if (cancelled) return;

      setRealDownloadProgress(null);
      if (staged.success) {
        autoDownloadedVersionRef.current = staged.targetVersion ?? result.metadata.version;
        setNotice("Atualização v" + result.metadata.version + " baixada e verificada automaticamente. A instalação aguarda sua aprovação.");
      } else {
        setError(staged.error || "Não foi possível baixar a atualização automaticamente.");
      }
    };

    void checkAndStage();
    const intervalId = window.setInterval(() => void checkAndStage(), 6 * 60 * 60 * 1000);
    return () => {
      cancelled = true;
      window.clearInterval(intervalId);
    };
  }, [
    isDesktop,
    loading,
    isUpdaterDisabled,
    statusView?.channel,
    statusView?.postponedUntil,
    actionBusy,
    checkingNow,
  ]);
  return (
    <div
      className="live-panel live-panel-wide auto-update-settings-panel"
      data-module="management"
      data-testid="auto-update-settings-panel"
      style={{ marginTop: "1rem" }}
    >
      {/* Header */}
      <div className="live-panel-title" style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", flexWrap: "wrap", gap: "1rem" }}>
        <div>
          <div style={{ display: "flex", alignItems: "center", gap: "0.5rem", marginBottom: "0.25rem" }}>
            <DownloadCloud size={22} className="text-accent" />
            <h2 style={{ margin: 0, fontSize: "1.25rem", fontWeight: 700 }}>
              Atualização Automática & Governança de Versões
            </h2>
          </div>
          <p className="live-help-note" style={{ margin: 0 }}>
            Mecanismo nativo Windows Desktop (Tauri 2) com assinatura digital criptográfica (Ed25519 Minisign) e preservação estrita da base de dados.
          </p>
        </div>

        <div style={{ display: "flex", alignItems: "center", gap: "0.5rem" }}>
          {isUpdaterDisabled ? (
            <span
              className="badge"
              style={{
                display: "inline-flex",
                alignItems: "center",
                gap: "0.35rem",
                padding: "0.35rem 0.75rem",
                borderRadius: "999px",
                background: "#f1f5f9",
                color: "#334155",
                fontWeight: 600,
                fontSize: "0.85rem",
                border: "1px solid #cbd5e1"
              }}
            >
              <ShieldCheck size={15} />
              Primeira Instalação Privada (v{statusView?.installedDesktopVersion ?? "1.0.0"})
            </span>
          ) : activeAvailableVersion ? (
            <span className="badge badge-warning" style={{ display: "inline-flex", alignItems: "center", gap: "0.35rem", padding: "0.35rem 0.75rem", borderRadius: "999px", background: "#fef3c7", color: "#92400e", fontWeight: 600, fontSize: "0.85rem" }}>
              <AlertTriangle size={15} />
              v{activeAvailableVersion} Disponível
            </span>
          ) : (
            <span className="badge badge-success" style={{ display: "inline-flex", alignItems: "center", gap: "0.35rem", padding: "0.35rem 0.75rem", borderRadius: "999px", background: "#d1fae5", color: "#065f46", fontWeight: 600, fontSize: "0.85rem" }}>
              <CheckCircle2 size={15} />
              Sistema Atualizado (v{statusView?.installedDesktopVersion ?? "1.0.0"})
            </span>
          )}

          {!isUpdaterDisabled && (
            <button
              type="button"
              className="secondary-button"
              onClick={handleManualCheck}
              disabled={loading || checkingNow || actionBusy}
              style={{ display: "inline-flex", alignItems: "center", gap: "0.4rem", padding: "0.45rem 0.85rem", fontSize: "0.875rem" }}
            >
              <RefreshCw size={15} className={checkingNow ? "spin" : ""} />
              {checkingNow ? "Verificando..." : "Verificar agora"}
            </button>
          )}
        </div>
      </div>

      {/* Notifications */}
      {error && (
        <div className="auth-error" role="alert" style={{ marginTop: "1rem", display: "flex", alignItems: "center", gap: "0.5rem" }}>
          <AlertTriangle size={18} />
          <span>{error}</span>
        </div>
      )}
      {notice && (
        <div className="auth-notice" role="status" style={{ marginTop: "1rem", display: "flex", alignItems: "center", gap: "0.5rem" }}>
          <CheckCircle2 size={18} />
          <span>{notice}</span>
        </div>
      )}

      {!isDesktop && (
        <div
          style={{
            marginTop: "1rem",
            padding: "0.75rem 1rem",
            borderRadius: "6px",
            background: "#f8fafc",
            border: "1px solid #cbd5e1",
            color: "#475569",
            fontSize: "0.85rem",
            display: "flex",
            alignItems: "center",
            gap: "0.5rem",
          }}
        >
          <AlertTriangle size={18} className="text-muted" style={{ flexShrink: 0 }} />
          <span>
            <strong>Modo Navegador Web:</strong> O mecanismo nativo de atualização automática (Tauri 2) está inativo fora do desktop Windows. As rotinas nativas de download e instalação exigem o executável desktop instalado.
          </span>
        </div>
      )}

      {/* Component Versions Grid */}
      <div
        className="live-metrics"
        style={{
          display: "grid",
          gridTemplateColumns: "repeat(auto-fit, minmax(180px, 1fr))",
          gap: "1rem",
          marginTop: "1.25rem",
        }}
      >
        <article style={{ padding: "0.85rem", borderRadius: "8px", border: "1px solid var(--border-color, #e2e8f0)", background: "var(--card-bg, #fff)" }}>
          <span style={{ display: "flex", alignItems: "center", gap: "0.4rem", color: "#64748b" }}>
            <Server size={16} /> Desktop Windows
          </span>
          <strong style={{ fontSize: "1.3rem", display: "block", marginTop: "0.25rem" }}>
            v{statusView?.installedDesktopVersion ?? "1.0.0"}
          </strong>
          <small style={{ color: "#64748b" }}>Tauri v2 + Rust Host</small>
        </article>

        <article style={{ padding: "0.85rem", borderRadius: "8px", border: "1px solid var(--border-color, #e2e8f0)", background: "var(--card-bg, #fff)" }}>
          <span style={{ display: "flex", alignItems: "center", gap: "0.4rem", color: "#64748b" }}>
            <Layers size={16} /> Frontend SPA
          </span>
          <strong style={{ fontSize: "1.3rem", display: "block", marginTop: "0.25rem" }}>
            v{statusView?.frontendVersion ?? "1.0.0"}
          </strong>
          <small style={{ color: "#64748b" }}>React 18 + TypeScript</small>
        </article>

        <article style={{ padding: "0.85rem", borderRadius: "8px", border: "1px solid var(--border-color, #e2e8f0)", background: "var(--card-bg, #fff)" }}>
          <span style={{ display: "flex", alignItems: "center", gap: "0.4rem", color: "#64748b" }}>
            <Database size={16} /> Backend API & Flyway
          </span>
          <strong style={{ fontSize: "1.3rem", display: "block", marginTop: "0.25rem" }}>
            {statusView?.databaseSchemaVersion ?? "V30"}
          </strong>
          <small style={{ color: "#64748b" }}>Spring Boot v{statusView?.backendVersion ?? "1.0.0"}</small>
        </article>

        <article style={{ padding: "0.85rem", borderRadius: "8px", border: "1px solid var(--border-color, #e2e8f0)", background: "var(--card-bg, #fff)" }}>
          <span style={{ display: "flex", alignItems: "center", gap: "0.4rem", color: "#64748b" }}>
            <FileCheck size={16} /> Contrato de API
          </span>
          <strong style={{ fontSize: "1.3rem", display: "block", marginTop: "0.25rem" }}>
            {statusView?.apiContractVersion ?? "2026-11-v2"}
          </strong>
          <small style={{ color: "#64748b" }}>Retrocompatível V2</small>
        </article>
      </div>

      {/* Channel and Governance Section */}
      <div
        style={{
          display: "grid",
          gridTemplateColumns: "repeat(auto-fit, minmax(300px, 1fr))",
          gap: "1.25rem",
          marginTop: "1.25rem",
        }}
      >
        {/* Channel Selection Card */}
        <section
          className="live-panel"
          style={{
            margin: 0,
            padding: "1rem",
            borderRadius: "8px",
            border: "1px solid var(--border-color, #e2e8f0)",
          }}
        >
          <div className="live-panel-title" style={{ marginBottom: "0.75rem" }}>
            <h3 style={{ fontSize: "1rem", margin: 0, fontWeight: 600 }}>Canal de Atualização</h3>
            <span style={{ fontSize: "0.8rem", color: "#64748b" }}>STABLE vs PREVIEW</span>
          </div>

          {isUpdaterDisabled ? (
            <div
              style={{
                padding: "0.85rem",
                borderRadius: "6px",
                background: "#f8fafc",
                color: "#334155",
                fontSize: "0.85rem",
                border: "1px solid #e2e8f0",
                display: "flex",
                flexDirection: "column",
                gap: "0.4rem"
              }}
            >
              <div style={{ display: "flex", alignItems: "center", gap: "0.5rem", fontWeight: 600, color: "#0f172a" }}>
                <ShieldCheck size={18} className="text-accent" />
                <span>Atualização Automática Desabilitada</span>
              </div>
              <p style={{ margin: 0, color: "#64748b" }}>
                Nesta primeira instalação privada do Studio RK, as atualizações automáticas permanecem desabilitadas por governança.
                A infraestrutura de canais de distribuição remota será ativada futuramente com o provisionamento seguro das chaves Minisign de produção.
              </p>
            </div>
          ) : (
            <>
              <p className="live-help-note" style={{ marginBottom: "0.75rem" }}>
                Selecione a política de recebimento de versões para este computador.
              </p>

              <div style={{ display: "flex", gap: "0.5rem", marginBottom: "0.75rem" }}>
                <button
                  type="button"
                  className={channelDraft === "STABLE" ? "primary-button" : "secondary-button"}
                  onClick={() => handleChannelSwitch("STABLE")}
                  disabled={actionBusy || loading}
                  style={{ flex: 1, padding: "0.5rem" }}
                >
                  STABLE (Oficial)
                </button>
                <button
                  type="button"
                  className={channelDraft === "BETA" ? "primary-button" : "secondary-button"}
                  onClick={() => handleChannelSwitch("BETA")}
                  disabled={actionBusy || loading}
                  style={{ flex: 1, padding: "0.5rem" }}
                >
                  PREVIEW (Beta)
                </button>
              </div>

              {channelDraft === "BETA" ? (
                <div
                  style={{
                    padding: "0.75rem",
                    borderRadius: "6px",
                    background: "#fef3c7",
                    color: "#92400e",
                    fontSize: "0.85rem",
                    display: "flex",
                    gap: "0.5rem",
                    alignItems: "flex-start",
                  }}
                >
                  <AlertTriangle size={18} style={{ flexShrink: 0, marginTop: "2px" }} />
                  <div>
                    <strong>Atenção: Modo Preview Ativo.</strong> Novas versões em teste serão recebidas antes do lançamento oficial. Recomendado para validar melhorias no Studio RK.
                  </div>
                </div>
              ) : (
                <div
                  style={{
                    padding: "0.75rem",
                    borderRadius: "6px",
                    background: "#f0fdf4",
                    color: "#166534",
                    fontSize: "0.85rem",
                    display: "flex",
                    gap: "0.5rem",
                    alignItems: "center",
                  }}
                >
                  <CheckCircle2 size={18} style={{ flexShrink: 0 }} />
                  <div>
                    <strong>Canal Estável Ativo.</strong> Você recebe apenas versões totalmente homologadas e assinadas pelo Studio RK.
                  </div>
                </div>
              )}
            </>
          )}
        </section>

        {/* Cryptographic Signature & Endpoint Card */}
        <section
          className="live-panel"
          style={{
            margin: 0,
            padding: "1rem",
            borderRadius: "8px",
            border: "1px solid var(--border-color, #e2e8f0)",
          }}
        >
          <div className="live-panel-title" style={{ marginBottom: "0.75rem" }}>
            <h3 style={{ fontSize: "1rem", margin: 0, fontWeight: 600 }}>Segurança Criptográfica</h3>
            <span style={{ fontSize: "0.8rem", color: "#64748b" }}>Ed25519 Minisign</span>
          </div>

          <div style={{ display: "flex", flexDirection: "column", gap: "0.6rem", fontSize: "0.875rem" }}>
            <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between" }}>
              <span style={{ color: "#64748b" }}>Validação de Assinatura:</span>
              {statusView?.signingPublicKeyConfigured ? (
                <span style={{ color: "#166534", fontWeight: 600, display: "inline-flex", alignItems: "center", gap: "0.25rem" }}>
                  <ShieldCheck size={16} /> Ativa (Minisign)
                </span>
              ) : (
                <span style={{ color: "#b45309", fontWeight: 600, display: "inline-flex", alignItems: "center", gap: "0.25rem" }}>
                  <ShieldAlert size={16} /> Não provisionada (Local)
                </span>
              )}
            </div>

            <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between" }}>
              <span style={{ color: "#64748b" }}>Servidor Oficial:</span>
              <code style={{ fontSize: "0.8rem", padding: "0.15rem 0.35rem", background: "#f1f5f9", borderRadius: "4px" }}>
                {statusView?.manifestEndpoint && statusView.manifestEndpoint.trim() ? statusView.manifestEndpoint : "Desativado (Primeira Instalação Privada)"}
              </code>
            </div>

            <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between" }}>
              <span style={{ color: "#64748b" }}>Última Verificação:</span>
              <span style={{ color: "#334155" }}>
                {statusView?.lastCheckedAt
                  ? new Date(statusView.lastCheckedAt).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" })
                  : "Nunca verificado"}
              </span>
            </div>

            <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between" }}>
              <span style={{ color: "#64748b" }}>Mutação Direta no DB:</span>
              <span style={{ color: "#166534", fontWeight: 600 }}>Bloqueada (Fail-Safe)</span>
            </div>
          </div>
        </section>
      </div>

      {/* Staged / Available Update Action Banner */}
      {activeAvailableVersion && (
        <section
          style={{
            marginTop: "1.25rem",
            padding: "1.25rem",
            borderRadius: "8px",
            border: "2px solid #3b82f6",
            background: "#eff6ff",
          }}
        >
          <div style={{ display: "flex", alignItems: "flex-start", justifyContent: "space-between", flexWrap: "wrap", gap: "1rem" }}>
            <div>
              <span style={{ fontSize: "0.75rem", fontWeight: 700, color: "#1d4ed8", textTransform: "uppercase", letterSpacing: "0.05em" }}>
                Nova Versão Pronta para Instalar
              </span>
              <h3 style={{ margin: "0.25rem 0 0.5rem 0", fontSize: "1.2rem", fontWeight: 700, color: "#1e3a8a" }}>
                KOVIAN Desktop v{activeAvailableVersion}
              </h3>
              <p style={{ margin: 0, fontSize: "0.9rem", color: "#1e40af" }}>
                {nativeUpdateMetadata?.body ||
                  "Esta atualização inclui correções e aprimoramentos para o Treinador Ruan IA e módulos do Studio RK."}
              </p>
            </div>

            <div style={{ display: "flex", flexDirection: "column", gap: "0.5rem", minWidth: "260px" }}>
              {/* Real-time operational safety badge */}
              <div
                style={{
                  display: "flex",
                  alignItems: "center",
                  gap: "0.45rem",
                  padding: "0.4rem 0.65rem",
                  borderRadius: "6px",
                  background: criticalStatus.canProceedWithUpdate ? "#f0fdf4" : "#fef2f2",
                  border: `1px solid ${criticalStatus.canProceedWithUpdate ? "#bbf7d0" : "#fecaca"}`,
                  fontSize: "0.82rem",
                  color: criticalStatus.canProceedWithUpdate ? "#166534" : "#991b1b",
                  fontWeight: 500,
                }}
              >
                {criticalStatus.canProceedWithUpdate ? (
                  <>
                    <ShieldCheck size={16} style={{ flexShrink: 0 }} />
                    <span>Seguro para reiniciar (Sem operações críticas ativas)</span>
                  </>
                ) : (
                  <>
                    <ShieldAlert size={16} style={{ flexShrink: 0 }} />
                    <span style={{ fontSize: "0.78rem" }}>
                      {criticalStatus.blockReason || "Operação crítica ativa (Reinício bloqueado)"}
                    </span>
                  </>
                )}
              </div>

              <div style={{ display: "flex", gap: "0.5rem" }}>
                <button
                  type="button"
                  className="primary-button"
                  onClick={() => handleInstallDecision("INSTALL_NOW")}
                  disabled={actionBusy || !criticalStatus.canProceedWithUpdate}
                  title={!criticalStatus.canProceedWithUpdate ? (criticalStatus.blockReason || "Operação crítica em andamento") : undefined}
                  style={{
                    flex: 1,
                    padding: "0.5rem 0.75rem",
                    fontSize: "0.875rem",
                    opacity: !criticalStatus.canProceedWithUpdate ? 0.6 : 1,
                    cursor: !criticalStatus.canProceedWithUpdate ? "not-allowed" : "pointer",
                  }}
                >
                  Instalar agora
                </button>
                <button
                  type="button"
                  className="secondary-button"
                  onClick={() => handleInstallDecision("INSTALL_LATER")}
                  disabled={actionBusy}
                  style={{ padding: "0.5rem 0.75rem", fontSize: "0.875rem" }}
                >
                  Lembrar depois
                </button>
              </div>
            </div>
          </div>

          {/* Download / Install Progress Bar (Real Native Download Events) */}
          {realDownloadProgress !== null && (
            <div style={{ marginTop: "1rem" }}>
              <div style={{ display: "flex", justifyContent: "space-between", fontSize: "0.8rem", color: "#1e40af", marginBottom: "0.25rem" }}>
                <span>Progresso do download (eventos reais do Tauri):</span>
                <span>
                  {formatDownloadBytes(realDownloadProgress.downloadedBytes)}
                  {realDownloadProgress.totalBytes ? ` / ${formatDownloadBytes(realDownloadProgress.totalBytes)}` : ""}
                  {realDownloadProgress.percentage !== undefined ? ` (${realDownloadProgress.percentage}%)` : " (Tamanho indeterminado)"}
                </span>
              </div>
              <div style={{ width: "100%", height: "8px", background: "#bfdbfe", borderRadius: "999px", overflow: "hidden" }}>
                {realDownloadProgress.percentage !== undefined ? (
                  <div
                    style={{
                      width: `${realDownloadProgress.percentage}%`,
                      height: "100%",
                      background: "#2563eb",
                      transition: "width 0.2s ease",
                    }}
                  />
                ) : (
                  <div
                    style={{
                      width: "100%",
                      height: "100%",
                      background: "repeating-linear-gradient(45deg, #2563eb, #2563eb 10px, #3b82f6 10px, #3b82f6 20px)",
                    }}
                  />
                )}
              </div>
            </div>
          )}
        </section>
      )}

      {/* Safety Policy Callout */}
      <div
        style={{
          marginTop: "1.25rem",
          padding: "1rem",
          borderRadius: "8px",
          background: "#f8fafc",
          border: "1px dashed #cbd5e1",
          fontSize: "0.85rem",
          color: "#475569",
          display: "flex",
          gap: "0.75rem",
          alignItems: "flex-start",
        }}
      >
        <ShieldCheck size={20} className="text-accent" style={{ flexShrink: 0, marginTop: "2px" }} />
        <div>
          <strong>Política de Preservação e Não-Destrutividade do Banco de Dados:</strong>
          <p style={{ margin: "0.25rem 0 0 0" }}>
            O instalador do KOVIAN Desktop nunca realiza modificações destrutivas na base PostgreSQL. O esquema de dados é gerenciado exclusivamente via migrações versionadas Flyway (padrão <em>expand-and-contract</em>) com backup transacional prévio verificado.
          </p>
        </div>
      </div>

      {/* History Accordion / List */}
      <details style={{ marginTop: "1.25rem" }} className="live-advanced-settings">
        <summary style={{ fontWeight: 600, fontSize: "0.95rem", cursor: "pointer" }}>
          Histórico de Atualizações & Auditoria ({statusView?.history?.length ?? 0} registros)
        </summary>
        <div style={{ marginTop: "0.75rem" }}>
          {statusView?.history && statusView.history.length > 0 ? (
            <ul className="live-list" style={{ margin: 0, padding: 0, listStyle: "none" }}>
              {statusView.history.map((entry: AutoUpdateHistoryEntry) => (
                <li
                  key={entry.id}
                  style={{
                    padding: "0.75rem",
                    borderBottom: "1px solid #f1f5f9",
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    gap: "1rem",
                  }}
                >
                  <div>
                    <strong>
                      v{entry.fromVersion} <ArrowRight size={14} style={{ display: "inline", verticalAlign: "middle" }} /> v{entry.toVersion ?? "Desconhecido"}
                    </strong>
                    <div style={{ fontSize: "0.8rem", color: "#64748b", marginTop: "0.2rem" }}>
                      Canal: {entry.channel} • Data: {new Date(entry.occurredAt).toLocaleString("pt-BR")}
                    </div>
                    {entry.summary && (
                      <div style={{ fontSize: "0.78rem", color: "#475569", marginTop: "0.15rem" }}>
                        {entry.summary}
                      </div>
                    )}
                  </div>
                  <span
                    className={
                      entry.eventType === "UPDATE_APPLIED"
                        ? "badge badge-success"
                        : entry.eventType === "UPDATE_POSTPONED"
                        ? "badge"
                        : "badge badge-warning"
                    }
                    style={{
                      padding: "0.25rem 0.5rem",
                      borderRadius: "4px",
                      fontSize: "0.75rem",
                      fontWeight: 600,
                    }}
                  >
                    {entry.eventType}
                  </span>
                </li>
              ))}
            </ul>
          ) : (
            <p style={{ margin: 0, fontSize: "0.85rem", color: "#64748b", padding: "0.5rem 0" }}>
              Nenhuma atualização registrada até o momento neste dispositivo.
            </p>
          )}
        </div>
      </details>
    </div>
  );
};
