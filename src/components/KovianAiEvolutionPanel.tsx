import React, { useCallback, useEffect, useState } from "react";
import {
  Activity,
  AlertCircle,
  AlertTriangle,
  ArrowRight,
  Brain,
  CheckCircle2,
  ChevronRight,
  ClipboardList,
  Copy,
  ExternalLink,
  FileText,
  Filter,
  Heart,
  MessageSquare,
  Printer,
  RefreshCw,
  Scale,
  Send,
  ShieldAlert,
  Sparkles,
  TrendingDown,
  TrendingUp,
  UserCheck,
  Users,
  XCircle,
} from "lucide-react";
import {
  getEvolutionOverview,
  listStudentsNeedingAttention,
  getStudentEvolutionComparison,
  listAiRecommendations,
  approveAiRecommendation,
  editAndApproveAiRecommendation,
  rejectAiRecommendation,
  generateAssessmentToken,
  triggerStudentAiRecommendation,
  generateEvolutionReport,
  type ApiClientOptions,
  type Customer,
  type EvolutionOverview,
  type StudentAttentionCard,
  type EvolutionComparisonResult,
  type AiRecommendationItem,
  type EvolutionReportView,
} from "../lib/api";

export interface KovianAiEvolutionPanelProps {
  customers: Customer[];
  tenantSlug: string;
  apiOptions?: ApiClientOptions | null;
}

export const KovianAiEvolutionPanel: React.FC<KovianAiEvolutionPanelProps> = ({
  customers,
  tenantSlug,
  apiOptions,
}) => {
  const [activeTab, setActiveTab] = useState<"attention" | "recommendations" | "comparison" | "links">("attention");
  const [loading, setLoading] = useState(false);
  const [overview, setOverview] = useState<EvolutionOverview | null>(null);
  const [attentionList, setAttentionList] = useState<StudentAttentionCard[]>([]);
  const [recommendations, setRecommendations] = useState<AiRecommendationItem[]>([]);
  const [statusFilter, setStatusFilter] = useState<string>("PENDING");
  const [selectedStudentId, setSelectedStudentId] = useState<string>(customers[0]?.id || "");
  const [comparison, setComparison] = useState<EvolutionComparisonResult | null>(null);
  const [loadingComparison, setLoadingComparison] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  // Link generation state
  const [linkFormType, setLinkFormType] = useState<string>("CHECKIN");
  const [generatedLink, setGeneratedLink] = useState<string | null>(null);
  const [generatingLink, setGeneratingLink] = useState(false);

  // Editing recommendation modal/state
  const [editingRecId, setEditingRecId] = useState<string | null>(null);
  const [editSuggestionText, setEditSuggestionText] = useState("");
  const [rejectRecId, setRejectRecId] = useState<string | null>(null);
  const [rejectReason, setRejectReason] = useState("");

  // Report modal
  const [reportModalOpen, setReportModalOpen] = useState(false);
  const [activeReport, setActiveReport] = useState<EvolutionReportView | null>(null);

  const loadDashboard = useCallback(async () => {
    if (!apiOptions) return;
    setLoading(true);
    setError(null);
    try {
      const [ov, att, recs] = await Promise.all([
        getEvolutionOverview(tenantSlug, apiOptions).catch(() => null),
        listStudentsNeedingAttention(tenantSlug, apiOptions).catch(() => []),
        listAiRecommendations(tenantSlug, statusFilter === "ALL" ? undefined : statusFilter, apiOptions).catch(() => []),
      ]);
      setOverview(ov);
      setAttentionList(att);
      setRecommendations(recs);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Erro ao carregar dados da IA.");
    } finally {
      setLoading(false);
    }
  }, [tenantSlug, apiOptions, statusFilter]);

  const loadComparison = useCallback(async (studentId: string) => {
    if (!apiOptions || !studentId) return;
    setLoadingComparison(true);
    try {
      const comp = await getStudentEvolutionComparison(tenantSlug, studentId, apiOptions);
      setComparison(comp);
    } catch {
      setComparison(null);
    } finally {
      setLoadingComparison(false);
    }
  }, [tenantSlug, apiOptions]);

  useEffect(() => {
    void loadDashboard();
  }, [loadDashboard]);

  useEffect(() => {
    if (selectedStudentId && activeTab === "comparison") {
      void loadComparison(selectedStudentId);
    }
  }, [selectedStudentId, activeTab, loadComparison]);

  const handleApprove = async (id: string) => {
    if (!apiOptions) return;
    try {
      await approveAiRecommendation(tenantSlug, id, apiOptions);
      setNotice("Recomendação aprovada com sucesso! Treinamento autorizado para aplicação.");
      void loadDashboard();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Falha ao aprovar recomendação.");
    }
  };

  const handleEditAndApprove = async () => {
    if (!apiOptions || !editingRecId || !editSuggestionText.trim()) return;
    try {
      await editAndApproveAiRecommendation(tenantSlug, editingRecId, editSuggestionText.trim(), apiOptions);
      setNotice("Recomendação editada e aprovada com sucesso.");
      setEditingRecId(null);
      setEditSuggestionText("");
      void loadDashboard();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Falha ao salvar edição.");
    }
  };

  const handleReject = async () => {
    if (!apiOptions || !rejectRecId) return;
    try {
      await rejectAiRecommendation(tenantSlug, rejectRecId, rejectReason, apiOptions);
      setNotice("Recomendação rejeitada pelo treinador.");
      setRejectRecId(null);
      setRejectReason("");
      void loadDashboard();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Falha ao rejeitar recomendação.");
    }
  };

  const handleGenerateLink = async (sendWa: boolean) => {
    if (!apiOptions || !selectedStudentId) return;
    setGeneratingLink(true);
    setGeneratedLink(null);
    try {
      const res = await generateAssessmentToken(tenantSlug, selectedStudentId, linkFormType, sendWa, apiOptions);
      setGeneratedLink(res.publicUrl);
      setNotice(sendWa && res.queuedViaWhatsApp ? "Link gerado e enfileirado para envio via WhatsApp!" : "Link seguro gerado com sucesso!");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Falha ao gerar link público.");
    } finally {
      setGeneratingLink(false);
    }
  };

  const handleTriggerAiRec = async () => {
    if (!apiOptions || !selectedStudentId) return;
    setLoading(true);
    setNotice(null);
    try {
      await triggerStudentAiRecommendation(tenantSlug, selectedStudentId, apiOptions);
      setNotice("Nova recomendação analítica gerada pela IA e aguardando sua aprovação!");
      setActiveTab("recommendations");
      setStatusFilter("PENDING");
      void loadDashboard();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Não foi possível gerar a recomendação.");
    } finally {
      setLoading(false);
    }
  };

  const handleGenerateReport = async () => {
    if (!apiOptions || !selectedStudentId) return;
    setLoading(true);
    try {
      const rep = await generateEvolutionReport(tenantSlug, selectedStudentId, apiOptions);
      setActiveReport(rep);
      setReportModalOpen(true);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Falha ao gerar relatório.");
    } finally {
      setLoading(false);
    }
  };

  const copyToClipboard = async (text: string) => {
    try {
      if (navigator.clipboard?.writeText) {
        await navigator.clipboard.writeText(text);
        setNotice("Link copiado para a área de transferência!");
      }
    } catch {
      setNotice("Copie o link manualmente.");
    }
  };

  return (
    <div className="studio-module-panel" data-module="kovian-ai-evolution">
      {/* Header */}
      <div className="studio-panel-heading">
        <div>
          <span className="auth-eyebrow">INTELIGÊNCIA DE EVOLUÇÃO FÍSICA</span>
          <h2>KOVIAN IA · Avaliação & Acompanhamento Studio RK</h2>
          <p className="live-help-note">
            Assistente técnico do treinador: análise determinística de dados, detecção de riscos e recomendações controladas sob aprovação humana obrigatória.
          </p>
        </div>
        <button type="button" className="secondary-button" onClick={() => void loadDashboard()} disabled={loading}>
          <RefreshCw size={14} className={loading ? "spin" : ""} /> Atualizar
        </button>
      </div>

      {notice && (
        <div className="auth-notice" role="status">
          <CheckCircle2 size={16} /> <span>{notice}</span>
        </div>
      )}
      {error && (
        <div className="auth-error" role="alert">
          <AlertCircle size={16} /> <span>{error}</span>
        </div>
      )}

      {/* KPI Cards */}
      <div className="kpi-cards-grid" style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(180px, 1fr))", gap: "12px", marginBottom: "20px" }}>
        <div className="kpi-card" style={{ background: "#1e293b", padding: "16px", borderRadius: "12px", border: "1px solid #334155" }}>
          <span style={{ fontSize: "12px", color: "#94a3b8", fontWeight: 600 }}>ALUNOS ACOMPANHADOS</span>
          <p style={{ fontSize: "24px", fontWeight: 700, margin: "6px 0 0 0", color: "#f8fafc" }}>
            {overview?.totalStudentsTracked ?? customers.length}
          </p>
        </div>
        <div className="kpi-card" style={{ background: "#1e293b", padding: "16px", borderRadius: "12px", border: "1px solid #334155" }}>
          <span style={{ fontSize: "12px", color: "#10b981", fontWeight: 600 }}>AVALIAÇÕES EM DIA</span>
          <p style={{ fontSize: "24px", fontWeight: 700, margin: "6px 0 0 0", color: "#10b981" }}>
            {overview?.assessmentsUpToDate ?? 0}
          </p>
        </div>
        <div className="kpi-card" style={{ background: "#1e293b", padding: "16px", borderRadius: "12px", border: "1px solid #334155" }}>
          <span style={{ fontSize: "12px", color: "#f59e0b", fontWeight: 600 }}>AVALIAÇÕES PENDENTES</span>
          <p style={{ fontSize: "24px", fontWeight: 700, margin: "6px 0 0 0", color: "#f59e0b" }}>
            {overview?.assessmentsPending ?? 0}
          </p>
        </div>
        <div className="kpi-card" style={{ background: "#1e293b", padding: "16px", borderRadius: "12px", border: "1px solid #ef4444" }}>
          <span style={{ fontSize: "12px", color: "#ef4444", fontWeight: 600 }}>PRECISAM DE ATENÇÃO</span>
          <p style={{ fontSize: "24px", fontWeight: 700, margin: "6px 0 0 0", color: "#ef4444" }}>
            {overview?.studentsNeedingAttention ?? attentionList.length}
          </p>
        </div>
        <div className="kpi-card" style={{ background: "#1e293b", padding: "16px", borderRadius: "12px", border: "1px solid #38bdf8" }}>
          <span style={{ fontSize: "12px", color: "#38bdf8", fontWeight: 600 }}>RECOMENDAÇÕES PENDENTES</span>
          <p style={{ fontSize: "24px", fontWeight: 700, margin: "6px 0 0 0", color: "#38bdf8" }}>
            {overview?.recommendationsPending ?? recommendations.filter(r => r.status === "PENDING").length}
          </p>
        </div>
      </div>

      {/* Navegação de Abas */}
      <div style={{ display: "flex", gap: "8px", borderBottom: "1px solid #334155", paddingBottom: "12px", marginBottom: "16px", flexWrap: "wrap" }}>
        <button
          type="button"
          className={`primary-button ${activeTab === "attention" ? "" : "secondary-button"}`}
          onClick={() => setActiveTab("attention")}
          style={{ display: "flex", alignItems: "center", gap: "6px" }}
        >
          <AlertTriangle size={15} /> <span>Triage & Alunos em Atenção ({attentionList.length})</span>
        </button>
        <button
          type="button"
          className={`primary-button ${activeTab === "recommendations" ? "" : "secondary-button"}`}
          onClick={() => setActiveTab("recommendations")}
          style={{ display: "flex", alignItems: "center", gap: "6px" }}
        >
          <Brain size={15} /> <span>Recomendações da IA (Aprovação)</span>
        </button>
        <button
          type="button"
          className={`primary-button ${activeTab === "comparison" ? "" : "secondary-button"}`}
          onClick={() => setActiveTab("comparison")}
          style={{ display: "flex", alignItems: "center", gap: "6px" }}
        >
          <TrendingUp size={15} /> <span>Comparativo & Relatórios</span>
        </button>
        <button
          type="button"
          className={`primary-button ${activeTab === "links" ? "" : "secondary-button"}`}
          onClick={() => setActiveTab("links")}
          style={{ display: "flex", alignItems: "center", gap: "6px" }}
        >
          <MessageSquare size={15} /> <span>Links Públicos (WhatsApp)</span>
        </button>
      </div>

      {/* ABA 1: TRIAGE E ATENÇÃO */}
      {activeTab === "attention" && (
        <section className="live-panel">
          <div className="live-panel-title">
            <div>
              <h3>Alunos que Precisam de Atenção</h3>
              <p className="live-help-note">Identificação de alunos com dores relatadas, queda na adesão ou avaliações vencidas.</p>
            </div>
          </div>

          {attentionList.length === 0 ? (
            <p style={{ color: "#94a3b8", padding: "16px 0" }}>Nenhum aluno em estado de alerta no momento. Todos os check-ins estão em dia!</p>
          ) : (
            <div style={{ display: "flex", flexDirection: "column", gap: "10px" }}>
              {attentionList.map((st) => (
                <div
                  key={st.customerId}
                  style={{
                    background: "#1e293b",
                    padding: "16px",
                    borderRadius: "10px",
                    borderLeft: `4px solid ${st.priority === "URGENT" ? "#ef4444" : st.priority === "HIGH" ? "#f59e0b" : "#38bdf8"}`,
                    borderTop: "1px solid #334155",
                    borderRight: "1px solid #334155",
                    borderBottom: "1px solid #334155",
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    flexWrap: "wrap",
                    gap: "12px",
                  }}
                >
                  <div>
                    <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
                      <strong style={{ fontSize: "15px", color: "#f8fafc" }}>{st.customerName}</strong>
                      <span
                        style={{
                          fontSize: "11px",
                          fontWeight: 700,
                          padding: "2px 8px",
                          borderRadius: "10px",
                          background: st.priority === "URGENT" ? "rgba(239, 68, 68, 0.2)" : "rgba(245, 158, 11, 0.2)",
                          color: st.priority === "URGENT" ? "#ef4444" : "#f59e0b",
                        }}
                      >
                        {st.priority === "URGENT" ? "URGENTE" : st.priority === "HIGH" ? "ALTA ATENÇÃO" : "MODERADA"}
                      </span>
                    </div>
                    <p style={{ margin: "4px 0", fontSize: "13px", color: "#94a3b8" }}>
                      Meta: <strong>{st.mainObjective}</strong> {st.phone ? `· Tel: ${st.phone}` : ""}
                    </p>
                    <ul style={{ margin: "6px 0 0 16px", padding: 0, fontSize: "12px", color: "#cbd5e1" }}>
                      {st.reasons.map((r, i) => (
                        <li key={i}>{r}</li>
                      ))}
                    </ul>
                  </div>

                  <div style={{ display: "flex", gap: "8px" }}>
                    <button
                      type="button"
                      className="secondary-button"
                      onClick={() => {
                        setSelectedStudentId(st.customerId);
                        setActiveTab("comparison");
                      }}
                    >
                      Ver Evolução
                    </button>
                    <button
                      type="button"
                      className="primary-button"
                      onClick={() => {
                        setSelectedStudentId(st.customerId);
                        setActiveTab("links");
                      }}
                    >
                      Enviar Link WhatsApp
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>
      )}

      {/* ABA 2: RECOMENDAÇÕES DA IA (APROVAÇÃO MANDATÓRIA) */}
      {activeTab === "recommendations" && (
        <section className="live-panel">
          <div className="live-panel-title">
            <div>
              <h3>Recomendações da IA para Treinamento</h3>
              <p className="live-help-note">
                <strong>REGRA ABSOLUTA:</strong> Nenhuma alteração de treino é aplicada automaticamente. Aprove, edite ou rejeite cada proposta.
              </p>
            </div>
            <div style={{ display: "flex", gap: "8px" }}>
              <select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
                style={{ padding: "6px 10px", borderRadius: "6px", background: "#0f172a", border: "1px solid #475569", color: "#f8fafc", fontSize: "13px" }}
              >
                <option value="PENDING">Pendentes de Aprovação</option>
                <option value="APPROVED">Aprovadas</option>
                <option value="EDITED_AND_APPROVED">Editadas e Aprovadas</option>
                <option value="REJECTED">Rejeitadas</option>
                <option value="ALL">Todas</option>
              </select>
            </div>
          </div>

          {recommendations.length === 0 ? (
            <p style={{ color: "#94a3b8", padding: "16px 0" }}>Nenhuma recomendação encontrada com o filtro selecionado.</p>
          ) : (
            <div style={{ display: "flex", flexDirection: "column", gap: "16px" }}>
              {recommendations.map((rec) => (
                <div
                  key={rec.id}
                  style={{
                    background: "#1e293b",
                    borderRadius: "12px",
                    border: "1px solid #334155",
                    padding: "20px",
                  }}
                >
                  <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", marginBottom: "12px", flexWrap: "wrap", gap: "8px" }}>
                    <div>
                      <strong style={{ fontSize: "16px", color: "#f8fafc" }}>{rec.customerName}</strong>
                      <span style={{ marginLeft: "10px", fontSize: "12px", padding: "2px 8px", borderRadius: "10px", background: rec.status === "PENDING" ? "rgba(56, 189, 248, 0.2)" : rec.status === "REJECTED" ? "rgba(239, 68, 68, 0.2)" : "rgba(16, 185, 129, 0.2)", color: rec.status === "PENDING" ? "#38bdf8" : rec.status === "REJECTED" ? "#ef4444" : "#10b981", fontWeight: 700 }}>
                        {rec.status}
                      </span>
                    </div>
                    <span style={{ fontSize: "12px", color: "#64748b" }}>
                      Confiança: <strong>{rec.confidenceLevel}</strong> · Gerado em: {new Date(rec.createdAt).toLocaleDateString("pt-BR")}
                    </span>
                  </div>

                  <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "12px", marginBottom: "14px", fontSize: "13px" }}>
                    <div style={{ background: "#0f172a", padding: "10px", borderRadius: "8px" }}>
                      <span style={{ color: "#f59e0b", fontWeight: 600 }}>Oportunidade / Problema:</span>
                      <p style={{ margin: "4px 0 0 0", color: "#cbd5e1" }}>{rec.problemOpportunity}</p>
                    </div>
                    <div style={{ background: "#0f172a", padding: "10px", borderRadius: "8px" }}>
                      <span style={{ color: "#38bdf8", fontWeight: 600 }}>Evidências dos Dados:</span>
                      <p style={{ margin: "4px 0 0 0", color: "#cbd5e1" }}>{rec.evidence}</p>
                    </div>
                  </div>

                  <div style={{ background: "#0f172a", padding: "12px", borderRadius: "8px", borderLeft: "4px solid #f59e0b", marginBottom: "12px" }}>
                    <span style={{ color: "#f59e0b", fontWeight: 700, fontSize: "13px" }}>Sugestão de Prescrição da IA:</span>
                    <p style={{ margin: "6px 0 0 0", color: "#f8fafc", fontSize: "14px", fontWeight: 500 }}>
                      {rec.editedSuggestion || rec.suggestion}
                    </p>
                    <p style={{ margin: "6px 0 0 0", color: "#94a3b8", fontSize: "12px" }}>
                      <strong>Justificativa técnica:</strong> {rec.rationale}
                    </p>
                    <p style={{ margin: "4px 0 0 0", color: "#94a3b8", fontSize: "12px" }}>
                      <strong>Benefício esperado:</strong> {rec.expectedBenefit} | <strong>Riscos:</strong> {rec.risksLimitations}
                    </p>
                  </div>

                  {rec.status === "PENDING" && (
                    <div style={{ display: "flex", gap: "10px", justifyContent: "flex-end", marginTop: "12px" }}>
                      <button
                        type="button"
                        className="secondary-button"
                        onClick={() => {
                          setRejectRecId(rec.id);
                          setRejectReason("");
                        }}
                        style={{ color: "#ef4444" }}
                      >
                        Rejeitar
                      </button>
                      <button
                        type="button"
                        className="secondary-button"
                        onClick={() => {
                          setEditingRecId(rec.id);
                          setEditSuggestionText(rec.suggestion);
                        }}
                      >
                        Editar & Aprovar
                      </button>
                      <button
                        type="button"
                        className="primary-button"
                        onClick={() => void handleApprove(rec.id)}
                      >
                        <CheckCircle2 size={15} style={{ marginRight: "4px" }} /> Aprovar Prescrição
                      </button>
                    </div>
                  )}
                </div>
              ))}
            </div>
          )}

          {/* Modal Edição */}
          {editingRecId && (
            <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.7)", display: "flex", alignItems: "center", justifyContent: "center", padding: "16px", zIndex: 100 }}>
              <div style={{ background: "#1e293b", padding: "24px", borderRadius: "14px", maxWidth: "540px", width: "100%", border: "1px solid #475569" }}>
                <h3 style={{ margin: "0 0 12px 0", color: "#f8fafc" }}>Editar Sugestão antes de Aprovar</h3>
                <textarea
                  rows={4}
                  value={editSuggestionText}
                  onChange={(e) => setEditSuggestionText(e.target.value)}
                  style={{ width: "100%", padding: "10px", borderRadius: "8px", background: "#0f172a", border: "1px solid #475569", color: "#fff", fontSize: "14px", marginBottom: "16px" }}
                />
                <div style={{ display: "flex", justifyContent: "flex-end", gap: "10px" }}>
                  <button type="button" className="secondary-button" onClick={() => setEditingRecId(null)}>Cancelar</button>
                  <button type="button" className="primary-button" onClick={() => void handleEditAndApprove()}>Aprovar com Alteração</button>
                </div>
              </div>
            </div>
          )}

          {/* Modal Rejeição */}
          {rejectRecId && (
            <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.7)", display: "flex", alignItems: "center", justifyContent: "center", padding: "16px", zIndex: 100 }}>
              <div style={{ background: "#1e293b", padding: "24px", borderRadius: "14px", maxWidth: "460px", width: "100%", border: "1px solid #475569" }}>
                <h3 style={{ margin: "0 0 12px 0", color: "#ef4444" }}>Rejeitar Recomendação</h3>
                <input
                  type="text"
                  placeholder="Motivo da rejeição (opcional)..."
                  value={rejectReason}
                  onChange={(e) => setRejectReason(e.target.value)}
                  style={{ width: "100%", padding: "10px", borderRadius: "8px", background: "#0f172a", border: "1px solid #475569", color: "#fff", fontSize: "14px", marginBottom: "16px" }}
                />
                <div style={{ display: "flex", justifyContent: "flex-end", gap: "10px" }}>
                  <button type="button" className="secondary-button" onClick={() => setRejectRecId(null)}>Voltar</button>
                  <button type="button" className="primary-button" style={{ background: "#ef4444" }} onClick={() => void handleReject()}>Confirmar Rejeição</button>
                </div>
              </div>
            </div>
          )}
        </section>
      )}

      {/* ABA 3: COMPARATIVO E RELATÓRIOS */}
      {activeTab === "comparison" && (
        <section className="live-panel">
          <div className="live-panel-title">
            <div>
              <h3>Comparativo Cronológico & Evolução</h3>
              <p className="live-help-note">Comparação direta entre as avaliações com deltas absolutos e percentuais.</p>
            </div>
            <div style={{ display: "flex", gap: "10px", alignItems: "center" }}>
              <select
                value={selectedStudentId}
                onChange={(e) => setSelectedStudentId(e.target.value)}
                style={{ padding: "8px 12px", borderRadius: "8px", background: "#0f172a", border: "1px solid #475569", color: "#f8fafc", fontSize: "14px" }}
              >
                {customers.map((c) => (
                  <option key={c.id} value={c.id}>{c.fullName}</option>
                ))}
              </select>
              <button type="button" className="primary-button" onClick={() => void handleTriggerAiRec()} disabled={loading}>
                <Sparkles size={14} style={{ marginRight: "4px" }} /> Gerar Análise IA
              </button>
              <button type="button" className="secondary-button" onClick={() => void handleGenerateReport()} disabled={loading}>
                <FileText size={14} style={{ marginRight: "4px" }} /> Relatório PDF
              </button>
            </div>
          </div>

          {loadingComparison ? (
            <p style={{ color: "#94a3b8", padding: "16px 0" }}>Calculando comparações...</p>
          ) : !comparison ? (
            <p style={{ color: "#94a3b8", padding: "16px 0" }}>Nenhuma avaliação encontrada para este aluno.</p>
          ) : (
            <div>
              <div style={{ display: "flex", gap: "16px", marginBottom: "16px", color: "#94a3b8", fontSize: "13px" }}>
                <span>Período: <strong>{new Date(comparison.previousPeriodDate).toLocaleDateString("pt-BR")}</strong> → <strong>{new Date(comparison.currentPeriodDate).toLocaleDateString("pt-BR")}</strong> ({comparison.daysBetween} dias)</span>
                <span>Adesão ao Treino: <strong>{comparison.averageTrainingAdherence}%</strong></span>
                <span>Alimentação: <strong>{comparison.averageNutritionAdherence}%</strong></span>
              </div>

              {/* Tabela de Deltas */}
              <div style={{ overflowX: "auto" }}>
                <table style={{ width: "100%", borderCollapse: "collapse", fontSize: "13px", textAlign: "left" }}>
                  <thead>
                    <tr style={{ borderBottom: "1px solid #475569", color: "#94a3b8" }}>
                      <th style={{ padding: "10px" }}>Medida</th>
                      <th style={{ padding: "10px" }}>Anterior</th>
                      <th style={{ padding: "10px" }}>Atual</th>
                      <th style={{ padding: "10px" }}>Variação Absoluta</th>
                      <th style={{ padding: "10px" }}>Variação %</th>
                      <th style={{ padding: "10px" }}>Interpretação</th>
                    </tr>
                  </thead>
                  <tbody>
                    {comparison.metrics.map((m, idx) => {
                      const isPositive = m.absoluteDelta > 0;
                      return (
                        <tr key={idx} style={{ borderBottom: "1px solid #334155" }}>
                          <td style={{ padding: "10px", fontWeight: 600, color: "#f8fafc" }}>{m.metricName}</td>
                          <td style={{ padding: "10px", color: "#cbd5e1" }}>{m.previousValue} {m.unit}</td>
                          <td style={{ padding: "10px", color: "#cbd5e1" }}>{m.currentValue} {m.unit}</td>
                          <td style={{ padding: "10px", color: isPositive ? "#38bdf8" : "#f59e0b", fontWeight: 700 }}>
                            {isPositive ? `+${m.absoluteDelta}` : m.absoluteDelta} {m.unit}
                          </td>
                          <td style={{ padding: "10px", color: "#94a3b8" }}>{m.percentageDelta}%</td>
                          <td style={{ padding: "10px", color: "#cbd5e1" }}>{m.interpretation}</td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* Modal Relatório Imprimível Studio RK */}
          {reportModalOpen && activeReport && (
            <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.85)", display: "flex", alignItems: "center", justifyContent: "center", padding: "16px", zIndex: 100 }}>
              <div style={{ background: "#ffffff", color: "#0f172a", padding: "32px", borderRadius: "12px", maxWidth: "680px", width: "100%", maxHeight: "90vh", overflowY: "auto" }}>
                <div style={{ display: "flex", justifyContent: "space-between", borderBottom: "2px solid #f59e0b", paddingBottom: "12px", marginBottom: "16px" }}>
                  <div>
                    <h2 style={{ margin: 0, fontSize: "20px", color: "#0f172a" }}>STUDIO RK FITNESS</h2>
                    <p style={{ margin: "4px 0 0 0", fontSize: "12px", color: "#64748b" }}>Relatório de Evolução Física Individual</p>
                  </div>
                  <div style={{ textAlign: "right", fontSize: "12px", color: "#64748b" }}>
                    <p style={{ margin: 0 }}>Data: {new Date(activeReport.createdAt).toLocaleDateString("pt-BR")}</p>
                    <p style={{ margin: "2px 0 0 0" }}>Treinador: Ruan RK</p>
                  </div>
                </div>

                <div style={{ marginBottom: "16px" }}>
                  <h4 style={{ margin: "0 0 6px 0", fontSize: "14px", color: "#0f172a" }}>Síntese Técnica da IA:</h4>
                  <p style={{ margin: 0, fontSize: "13px", color: "#334155", lineHeight: "1.5", background: "#f8fafc", padding: "12px", borderRadius: "8px", border: "1px solid #e2e8f0" }}>
                    {activeReport.aiInterpretationText}
                  </p>
                </div>

                <div style={{ marginBottom: "16px" }}>
                  <h4 style={{ margin: "0 0 6px 0", fontSize: "14px", color: "#0f172a" }}>Observações do Treinador:</h4>
                  <p style={{ margin: 0, fontSize: "13px", color: "#334155" }}>{activeReport.trainerObservations}</p>
                </div>

                <p style={{ fontSize: "11px", color: "#94a3b8", fontStyle: "italic", borderTop: "1px solid #e2e8f0", paddingTop: "10px" }}>
                  * As análises analíticas da IA são exclusivamente assistivas e passam pela validação do treinador responsável.
                </p>

                <div style={{ display: "flex", justifyContent: "flex-end", gap: "10px", marginTop: "20px" }}>
                  <button type="button" className="secondary-button" onClick={() => setReportModalOpen(false)}>Fechar</button>
                  <button type="button" className="primary-button" onClick={() => window.print()}>
                    <Printer size={14} style={{ marginRight: "4px" }} /> Imprimir / Salvar PDF
                  </button>
                </div>
              </div>
            </div>
          )}
        </section>
      )}

      {/* ABA 4: LINKS PÚBLICOS WHATSAPP */}
      {activeTab === "links" && (
        <section className="live-panel">
          <div className="live-panel-title">
            <div>
              <h3>Gerador de Links Seguros (WhatsApp)</h3>
              <p className="live-help-note">
                O aluno recebe um link de uso único e preenche pelo navegador sem senha. O token é descartável e protegido por hash SHA-256.
              </p>
            </div>
          </div>

          <div style={{ maxWidth: "500px" }}>
            <div style={{ marginBottom: "16px" }}>
              <label style={{ display: "block", fontSize: "13px", fontWeight: 600, marginBottom: "6px", color: "#cbd5e1" }}>
                Aluno Selecionado
              </label>
              <select
                value={selectedStudentId}
                onChange={(e) => setSelectedStudentId(e.target.value)}
                style={{ width: "100%", padding: "10px", borderRadius: "8px", background: "#0f172a", border: "1px solid #475569", color: "#fff", fontSize: "14px" }}
              >
                {customers.map((c) => (
                  <option key={c.id} value={c.id}>{c.fullName} ({c.phone || "Sem telefone"})</option>
                ))}
              </select>
            </div>

            <div style={{ marginBottom: "20px" }}>
              <label style={{ display: "block", fontSize: "13px", fontWeight: 600, marginBottom: "6px", color: "#cbd5e1" }}>
                Tipo de Formulário
              </label>
              <select
                value={linkFormType}
                onChange={(e) => setLinkFormType(e.target.value)}
                style={{ width: "100%", padding: "10px", borderRadius: "8px", background: "#0f172a", border: "1px solid #475569", color: "#fff", fontSize: "14px" }}
              >
                <option value="CHECKIN">Acompanhamento Quinzenal (15 dias)</option>
                <option value="ANAMNESIS">Anamnese Inicial (1º Acesso)</option>
              </select>
            </div>

            <div style={{ display: "flex", gap: "10px", marginBottom: "20px" }}>
              <button
                type="button"
                className="secondary-button"
                disabled={generatingLink || !selectedStudentId}
                onClick={() => void handleGenerateLink(false)}
              >
                Gerar Link (Copiar)
              </button>
              <button
                type="button"
                className="primary-button"
                disabled={generatingLink || !selectedStudentId}
                onClick={() => void handleGenerateLink(true)}
              >
                <Send size={14} style={{ marginRight: "4px" }} /> Gerar e Enviar via WhatsApp
              </button>
            </div>

            {generatedLink && (
              <div style={{ background: "#0f172a", padding: "16px", borderRadius: "10px", border: "1px solid #10b981" }}>
                <p style={{ margin: "0 0 8px 0", fontSize: "13px", fontWeight: 600, color: "#10b981" }}>
                  Link Gerado com Sucesso:
                </p>
                <div style={{ display: "flex", gap: "8px" }}>
                  <input
                    type="text"
                    readOnly
                    value={generatedLink}
                    style={{ flex: 1, padding: "8px 10px", borderRadius: "6px", background: "#1e293b", border: "1px solid #475569", color: "#fff", fontSize: "13px" }}
                  />
                  <button
                    type="button"
                    className="secondary-button"
                    onClick={() => void copyToClipboard(generatedLink)}
                    title="Copiar"
                  >
                    <Copy size={14} />
                  </button>
                  <a
                    href={generatedLink}
                    target="_blank"
                    rel="noreferrer"
                    className="secondary-button"
                    title="Abrir formulário"
                  >
                    <ExternalLink size={14} />
                  </a>
                </div>
              </div>
            )}
          </div>
        </section>
      )}
    </div>
  );
};
