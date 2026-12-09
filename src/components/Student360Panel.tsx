import React, { useEffect, useState, useMemo, useRef } from "react";
import {
  User,
  Calendar,
  Dumbbell,
  Activity,
  Apple,
  Wallet,
  MessageSquare,
  Sparkles,
  Clock,
  AlertTriangle,
  CheckCircle2,
  Phone,
  Mail,
  ChevronRight,
  ExternalLink,
  ShieldCheck,
  RefreshCw,
  Search,
  ArrowLeft,
  FileText,
  Heart,
  TrendingDown,
  TrendingUp,
} from "lucide-react";
import {
  type ApiClientOptions,
  type Student360View,
  type Customer,
  getStudent360View,
  listCustomers,
  generateAssessmentToken,
  approveAiRecommendation,
  rejectAiRecommendation,
} from "../lib/api";

interface Student360PanelProps {
  tenantSlug: string;
  initialCustomerId?: string | null;
  apiOptions: ApiClientOptions;
  onBackToCustomers?: () => void;
  onNavigateToTrainer?: (customerId: string) => void;
}

function formatStudentCurrency(amount: number, currency: string): string {
  const currencyCode = /^[A-Z]{3}$/.test(currency) ? currency : "BRL";
  try {
    return new Intl.NumberFormat("pt-BR", {
      style: "currency",
      currency: currencyCode,
    }).format(amount);
  } catch {
    return new Intl.NumberFormat("pt-BR", {
      style: "decimal",
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    }).format(amount) + " " + currencyCode;
  }
}

function formatBillingInterval(interval: string): string {
  const labels: Record<string, string> = {
    ONE_TIME: "Pagamento único",
    WEEKLY: "Semanal",
    MONTHLY: "Mensal",
    QUARTERLY: "Trimestral",
    YEARLY: "Anual",
  };
  return labels[interval] ?? "Ciclo não informado";
}

function formatContractStatus(status: string): string {
  const labels: Record<string, string> = {
    ACTIVE: "Ativo",
    FROZEN: "Congelado",
    CANCELLED: "Cancelado",
    EXPIRED: "Expirado",
    NONE: "Sem contrato",
    UNAVAILABLE: "Indisponível",
  };
  return labels[status] ?? "Status não informado";
}

type TabKey =
  | "overview"
  | "scheduling"
  | "training"
  | "assessments"
  | "nutrition"
  | "finance"
  | "communication"
  | "ai"
  | "timeline";

export const Student360Panel: React.FC<Student360PanelProps> = ({
  tenantSlug,
  initialCustomerId,
  apiOptions,
  onBackToCustomers,
  onNavigateToTrainer,
}) => {
  const [selectedCustomerId, setSelectedCustomerId] = useState<string | null>(initialCustomerId ?? null);
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [searchQuery, setSearchQuery] = useState("");
  const [data, setData] = useState<Student360View | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [activeTab, setActiveTab] = useState<TabKey>("overview");
  const [generatingLink, setGeneratingLink] = useState(false);
  const [generatedLink, setGeneratedLink] = useState<string | null>(null);
  const requestSequence = useRef(0);

  useEffect(() => {
    setSelectedCustomerId(initialCustomerId ?? null);
    setData(null);
    setActiveTab("overview");
    setGeneratedLink(null);
    setError(null);
  }, [initialCustomerId, tenantSlug]);

  // Load customer list for quick switcher
  useEffect(() => {
    let isMounted = true;
    listCustomers(tenantSlug, apiOptions, { limit: 100 })
      .then((res) => {
        if (!isMounted) return;
        setCustomers(res);
        if (!selectedCustomerId && res.length > 0) {
          setSelectedCustomerId(res[0].id);
        }
      })
      .catch((err) => {
        logWarn("Falha ao listar alunos para o seletor 360", err);
      });
    return () => {
      isMounted = false;
    };
  }, [tenantSlug]);

  function logWarn(msg: string, err: unknown) {
    if (import.meta.env.DEV) {
      console.warn(msg, err);
    }
  }

  // Ignore responses from previous selections to prevent cross-student data leaks in the UI.
  const load360Data = () => {
    if (!selectedCustomerId) {
      setData(null);
      setLoading(false);
      return;
    }

    const requestId = ++requestSequence.current;
    const customerId = selectedCustomerId;
    setData(null);
    setLoading(true);
    setError(null);
    getStudent360View(tenantSlug, customerId, apiOptions)
      .then((res) => {
        if (requestId === requestSequence.current && res.customerId === customerId) setData(res);
      })
      .catch((err) => {
        if (requestId === requestSequence.current) {
          setData(null);
          setError(err instanceof Error ? err.message : "Não foi possível carregar a ficha do aluno.");
        }
      })
      .finally(() => {
        if (requestId === requestSequence.current) setLoading(false);
      });
  };

  useEffect(() => {
    load360Data();
    return () => {
      requestSequence.current += 1;
    };
  }, [tenantSlug, selectedCustomerId, apiOptions]);

  const handleGenerateLink = async (formType: "ANAMNESIS" | "CHECKIN") => {
    if (!selectedCustomerId) return;
    setGeneratingLink(true);
    setGeneratedLink(null);
    try {
      const res = await generateAssessmentToken(tenantSlug, selectedCustomerId, formType, false, apiOptions);
      setGeneratedLink(res.publicUrl);
      setNotice(`Link de ${formType === "ANAMNESIS" ? "Anamnese" : "Check-in"} gerado com sucesso!`);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Falha ao gerar link público.");
    } finally {
      setGeneratingLink(false);
    }
  };

  const handleApproveRecommendation = async (recId: string) => {
    try {
      await approveAiRecommendation(tenantSlug, recId, apiOptions);
      setNotice("Recomendação aprovada com sucesso! Ficha de treino atualizada.");
      load360Data();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Falha ao aprovar recomendação.");
    }
  };

  const handleRejectRecommendation = async (recId: string) => {
    const reason = window.prompt("Informe o motivo da rejeição da recomendação:");
    if (!reason) return;
    try {
      await rejectAiRecommendation(tenantSlug, recId, reason, apiOptions);
      setNotice("Recomendação rejeitada e arquivada.");
      load360Data();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Falha ao rejeitar recomendação.");
    }
  };

  const filteredCustomers = useMemo(() => {
    if (!searchQuery.trim()) return customers;
    const q = searchQuery.toLowerCase();
    return customers.filter(
      (c) =>
        c.fullName.toLowerCase().includes(q) ||
        (c.phone && c.phone.includes(q)) ||
        (c.email && c.email.toLowerCase().includes(q))
    );
  }, [customers, searchQuery]);

  const p = data?.profile;
  const s = data?.scheduling;
  const t = data?.training;
  const a = data?.assessments;
  const n = data?.nutrition;
  const f = data?.finance;
  const c = data?.communication;
  const ai = data?.ai;

  return (
    <div className="student-360-container" style={{ padding: "20px 24px", maxWidth: "1280px", margin: "0 auto" }}>
      {/* Top Bar / Back Navigation & Quick Switcher */}
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "16px", flexWrap: "wrap", gap: "12px" }}>
        <div style={{ display: "flex", alignItems: "center", gap: "12px" }}>
          {onBackToCustomers && (
            <button
              type="button"
              className="secondary-button"
              onClick={onBackToCustomers}
              style={{ display: "inline-flex", alignItems: "center", gap: "6px" }}
            >
              <ArrowLeft size={16} /> Voltar para Alunos
            </button>
          )}
          <span style={{ fontSize: "12px", textTransform: "uppercase", letterSpacing: "1px", fontWeight: 700, color: "#00A884" }}>
            KOVIAN 2.0 · STUDIO RK
          </span>
          <span style={{ fontSize: "18px", fontWeight: 700, color: "#111827" }}>Ficha do Aluno 360°</span>
        </div>

        {/* Searchable customer switcher */}
        <div style={{ display: "flex", alignItems: "center", gap: "8px", flexWrap: "wrap" }}>
          <label style={{ display: "flex", alignItems: "center", gap: "8px" }}>
            <Search size={15} aria-hidden="true" />
            <input
              type="search"
              aria-label="Buscar aluno por nome, telefone ou e-mail"
              placeholder="Buscar aluno..."
              value={searchQuery}
              onChange={(event) => setSearchQuery(event.target.value)}
              style={{ padding: "8px 10px", borderRadius: "8px", border: "1px solid var(--kovian-border)", fontSize: "14px", minWidth: "190px", background: "var(--kovian-surface)", color: "var(--kovian-text)" }}
            />
          </label>
          <select
            aria-label="Selecionar aluno"
            value={selectedCustomerId ?? ""}
            onChange={(e) => setSelectedCustomerId(e.target.value || null)}
            style={{ padding: "8px 12px", borderRadius: "8px", border: "1px solid var(--kovian-border)", fontSize: "14px", minWidth: "220px", background: "var(--kovian-surface)", color: "var(--kovian-text)" }}
          >
            {selectedCustomerId && !filteredCustomers.some((cust) => cust.id === selectedCustomerId) && data?.profile && (
              <option value={selectedCustomerId}>{data.profile.fullName}</option>
            )}
            {filteredCustomers.map((cust) => (
              <option key={cust.id} value={cust.id}>
                {cust.fullName} ({cust.status})
              </option>
            ))}
          </select>
          <button
            type="button"
            className="secondary-button"
            onClick={load360Data}
            title="Atualizar dados"
            disabled={loading}
            style={{ padding: "8px 10px" }}
          >
            <RefreshCw size={15} className={loading ? "animate-spin" : ""} />
          </button>
        </div>
      </div>

      {/* Notifications */}
      {notice && (
        <div style={{ padding: "10px 14px", background: "#ecfdf5", border: "1px solid #a7f3d0", color: "#065f46", borderRadius: "8px", marginBottom: "16px", display: "flex", justifyContent: "space-between", alignItems: "center" }}>
          <span>{notice}</span>
          <button type="button" onClick={() => setNotice(null)} style={{ background: "transparent", border: "none", cursor: "pointer", fontWeight: 700 }}>×</button>
        </div>
      )}
      {error && (
        <div style={{ padding: "10px 14px", background: "#fef2f2", border: "1px solid #fecaca", color: "#991b1b", borderRadius: "8px", marginBottom: "16px", display: "flex", justifyContent: "space-between", alignItems: "center" }}>
          <span>{error}</span>
          <button type="button" onClick={() => setError(null)} style={{ background: "transparent", border: "none", cursor: "pointer", fontWeight: 700 }}>×</button>
        </div>
      )}

      {loading && !data && (
        <div style={{ textAlign: "center", padding: "60px 0" }}>
          <div style={{ width: "36px", height: "36px", borderRadius: "10px", background: "linear-gradient(135deg, #00D9A9 0%, #008F78 100%)", color: "#fff", display: "grid", placeItems: "center", fontWeight: 800, margin: "0 auto 12px" }}>
            K
          </div>
          <p style={{ color: "#6b7280", fontSize: "14px" }}>Carregando visão 360° do aluno...</p>
        </div>
      )}

      {data && (
        <>
          {/* Main Student Header Card */}
          <div
            style={{
              background: "#fff",
              borderRadius: "14px",
              padding: "20px 24px",
              border: "1px solid #e5e7eb",
              boxShadow: "0 1px 3px rgba(0,0,0,0.05)",
              marginBottom: "20px",
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
              flexWrap: "wrap",
              gap: "16px",
            }}
          >
            <div style={{ display: "flex", alignItems: "center", gap: "16px" }}>
              <div
                style={{
                  width: "56px",
                  height: "56px",
                  borderRadius: "16px",
                  background: "linear-gradient(135deg, #00D9A9 0%, #008F78 100%)",
                  color: "#fff",
                  display: "grid",
                  placeItems: "center",
                  fontSize: "22px",
                  fontWeight: 800,
                  boxShadow: "0 4px 12px rgba(0, 217, 169, 0.25)",
                }}
              >
                {p?.fullName ? p.fullName.charAt(0).toUpperCase() : "A"}
              </div>
              <div>
                <div style={{ display: "flex", alignItems: "center", gap: "10px", flexWrap: "wrap" }}>
                  <h1 style={{ fontSize: "22px", fontWeight: 800, color: "#111827", margin: 0 }}>
                    {p?.fullName || "Aluno"}
                  </h1>
                  <span
                    style={{
                      fontSize: "11px",
                      fontWeight: 700,
                      padding: "3px 8px",
                      borderRadius: "6px",
                      background: p?.statusLabel === "ACTIVE" ? "#ecfdf5" : "#f3f4f6",
                      color: p?.statusLabel === "ACTIVE" ? "#065f46" : "#6b7280",
                    }}
                  >
                    {p?.statusLabel === "ACTIVE" ? "ALUNO ATIVO" : p?.statusLabel}
                  </span>
                  {ai && (
                    <span
                      style={{
                        fontSize: "11px",
                        fontWeight: 700,
                        padding: "3px 8px",
                        borderRadius: "6px",
                        background:
                          ai.triagePriority === "URGENT"
                            ? "#fef2f2"
                            : ai.triagePriority === "HIGH"
                            ? "#fffbeb"
                            : "#f0fdf4",
                        color:
                          ai.triagePriority === "URGENT"
                            ? "#991b1b"
                            : ai.triagePriority === "HIGH"
                            ? "#92400e"
                            : "#166534",
                        display: "inline-flex",
                        alignItems: "center",
                        gap: "4px",
                      }}
                    >
                      <Sparkles size={12} /> {ai.triagePriority}
                    </span>
                  )}
                </div>
                <div style={{ display: "flex", alignItems: "center", gap: "16px", marginTop: "6px", fontSize: "13px", color: "#6b7280", flexWrap: "wrap" }}>
                  {p?.phone && (
                    <a
                      href={`https://wa.me/55${p.phone.replace(/\D/g, "")}`}
                      target="_blank"
                      rel="noopener noreferrer"
                      style={{ display: "inline-flex", alignItems: "center", gap: "4px", color: "#059669", textDecoration: "none", fontWeight: 600 }}
                    >
                      <Phone size={13} /> {p.phone}
                    </a>
                  )}
                  {p?.email && (
                    <span style={{ display: "inline-flex", alignItems: "center", gap: "4px" }}>
                      <Mail size={13} /> {p.email}
                    </span>
                  )}
                  {p?.trainingGoal && (
                    <span style={{ display: "inline-flex", alignItems: "center", gap: "4px", color: "#374151" }}>
                      <Dumbbell size={13} /> Meta: <strong>{p.trainingGoal}</strong>
                    </span>
                  )}
                </div>
              </div>
            </div>

            {/* Action Bar */}
            <div style={{ display: "flex", gap: "8px", flexWrap: "wrap" }}>
              <button
                type="button"
                className="secondary-button"
                disabled={generatingLink}
                onClick={() => handleGenerateLink("CHECKIN")}
                style={{ display: "inline-flex", alignItems: "center", gap: "6px", fontSize: "13px" }}
              >
                <Activity size={14} /> Link Check-in 15d
              </button>
              <button
                type="button"
                className="secondary-button"
                disabled={generatingLink}
                onClick={() => handleGenerateLink("ANAMNESIS")}
                style={{ display: "inline-flex", alignItems: "center", gap: "6px", fontSize: "13px" }}
              >
                <FileText size={14} /> Link Anamnese
              </button>
              {p?.phone && (
                <a
                  href={`https://wa.me/55${p.phone.replace(/\D/g, "")}`}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="primary-button"
                  style={{ display: "inline-flex", alignItems: "center", gap: "6px", fontSize: "13px", textDecoration: "none" }}
                >
                  <MessageSquare size={14} /> Conversar WhatsApp
                </a>
              )}
            </div>
          </div>

          {/* Generated Link Alert Banner */}
          {generatedLink && (
            <div
              style={{
                background: "#f0fdf4",
                border: "1px solid #86efac",
                borderRadius: "10px",
                padding: "12px 16px",
                marginBottom: "20px",
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                flexWrap: "wrap",
                gap: "10px",
              }}
            >
              <div>
                <strong style={{ color: "#166534", fontSize: "13px" }}>Link de Uso Único Gerado:</strong>
                <p style={{ margin: "2px 0 0", fontSize: "12px", color: "#15803d", fontFamily: "monospace" }}>{generatedLink}</p>
              </div>
              <button
                type="button"
                className="secondary-button"
                onClick={() => {
                  navigator.clipboard.writeText(generatedLink);
                  setNotice("Link copiado para a área de transferência!");
                }}
                style={{ fontSize: "12px" }}
              >
                Copiar Link
              </button>
            </div>
          )}

          {/* Tab Navigation */}
          <div
            style={{
              display: "flex",
              borderBottom: "1px solid #e5e7eb",
              marginBottom: "20px",
              gap: "4px",
              overflowX: "auto",
              paddingBottom: "2px",
            }}
          >
            {[
              { key: "overview", label: "Visão Geral & Perfil", icon: User },
              { key: "scheduling", label: "Agenda & Turmas", icon: Calendar },
              { key: "training", label: "Treinamento", icon: Dumbbell },
              { key: "assessments", label: "Avaliações Físicas", icon: Activity },
              { key: "nutrition", label: "Nutrição", icon: Apple },
              { key: "finance", label: "Financeiro", icon: Wallet },
              { key: "communication", label: "Comunicação", icon: MessageSquare },
              { key: "ai", label: "KOVIAN IA", icon: Sparkles },
              { key: "timeline", label: "Linha do Tempo", icon: Clock },
            ].map((tab) => {
              const Icon = tab.icon;
              const isActive = activeTab === tab.key;
              return (
                <button
                  key={tab.key}
                  type="button"
                  onClick={() => setActiveTab(tab.key as TabKey)}
                  style={{
                    display: "inline-flex",
                    alignItems: "center",
                    gap: "8px",
                    padding: "10px 16px",
                    border: "none",
                    borderBottom: isActive ? "3px solid #00D9A9" : "3px solid transparent",
                    background: "transparent",
                    color: isActive ? "#008F78" : "#6b7280",
                    fontWeight: isActive ? 700 : 500,
                    fontSize: "14px",
                    cursor: "pointer",
                    whiteSpace: "nowrap",
                    transition: "all 0.15s ease",
                  }}
                >
                  <Icon size={16} />
                  {tab.label}
                </button>
              );
            })}
          </div>

          {/* TAB 1: VISÃO GERAL */}
          {activeTab === "overview" && (
            <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(280px, 1fr))", gap: "16px" }}>
              {/* Card 1: Frequência */}
              <div style={{ background: "#fff", padding: "18px", borderRadius: "12px", border: "1px solid #e5e7eb" }}>
                <div style={{ display: "flex", justifyContent: "space-between", color: "#6b7280", fontSize: "13px" }}>
                  <span>Frequência no Mês</span>
                  <Calendar size={16} />
                </div>
                <div style={{ fontSize: "24px", fontWeight: 800, color: "#111827", margin: "8px 0" }}>
                  {s?.status === "AVAILABLE" ? s.attendedThisMonth : "—"} <span style={{ fontSize: "14px", fontWeight: 500, color: "#6b7280" }}>/ {s?.status === "AVAILABLE" && s.monthlyClassTarget > 0 ? `${s.monthlyClassTarget} aulas` : "meta não disponível"}</span>
                </div>
                <div style={{ fontSize: "12px", color: s?.missedThisMonth ? "#dc2626" : "#059669" }}>
                  {s?.status === "AVAILABLE" ? `${s.missedThisMonth} faltas registradas · Créditos de reposição: ${s.makeupCreditsAvailable}` : "Dados de frequência e créditos indisponíveis para este aluno"}
                </div>
              </div>

              {/* Card 2: Peso Atual & Delta */}
              <div style={{ background: "#fff", padding: "18px", borderRadius: "12px", border: "1px solid #e5e7eb" }}>
                <div style={{ display: "flex", justifyContent: "space-between", color: "#6b7280", fontSize: "13px" }}>
                  <span>Último Peso Registrado</span>
                  <Activity size={16} />
                </div>
                <div style={{ fontSize: "24px", fontWeight: 800, color: "#111827", margin: "8px 0" }}>
                  {a?.currentWeightKg ? `${a.currentWeightKg} kg` : "Não registrado"}
                </div>
                <div style={{ fontSize: "12px", color: "#6b7280" }}>
                  {a?.weightDeltaKg !== null && a?.weightDeltaKg !== undefined ? (
                    <span style={{ color: a.weightDeltaKg <= 0 ? "#059669" : "#d97706", display: "inline-flex", alignItems: "center", gap: "3px" }}>
                      {a.weightDeltaKg <= 0 ? <TrendingDown size={14} /> : <TrendingUp size={14} />}
                      {a.weightDeltaKg > 0 ? `+${a.weightDeltaKg}` : a.weightDeltaKg} kg desde avaliação anterior
                    </span>
                  ) : (
                    "Primeira avaliação (sem histórico)"
                  )}
                </div>
              </div>

              {/* Card 3: Financeiro */}
              <div style={{ background: "#fff", padding: "18px", borderRadius: "12px", border: "1px solid #e5e7eb" }}>
                <div style={{ display: "flex", justifyContent: "space-between", color: "#6b7280", fontSize: "13px" }}>
                  <span>Situação Financeira</span>
                  <Wallet size={16} />
                </div>
                <div style={{ fontSize: "20px", fontWeight: 800, margin: "8px 0", color: f?.financialStanding === "UP_TO_DATE" ? "#059669" : f?.financialStanding === "OVERDUE" ? "#dc2626" : "#d97706" }}>
                  {f?.financialStanding === "UP_TO_DATE"
                    ? "EM DIA"
                    : f?.financialStanding === "OVERDUE"
                    ? "EM ATRASO"
                    : f?.financialStanding === "PENDING"
                    ? "VENCIMENTO PENDENTE"
                    : "SEM CONTRATO ATIVO"}
                </div>
                <div style={{ fontSize: "12px", color: "#6b7280" }}>
                  {f?.nextDueDate ? `Próximo vencimento: ${f.nextDueDate}` : "Nenhum documento em aberto"}
                </div>
              </div>

              {/* Card 4: Ficha e Treino Ativo */}
              <div style={{ background: "#fff", padding: "18px", borderRadius: "12px", border: "1px solid #e5e7eb" }}>
                <div style={{ display: "flex", justifyContent: "space-between", color: "#6b7280", fontSize: "13px" }}>
                  <span>Ficha de Treino Ativa</span>
                  <Dumbbell size={16} />
                </div>
                <div style={{ fontSize: "18px", fontWeight: 800, color: "#111827", margin: "8px 0" }}>
                  {t?.planTitle || "Nenhum treino ativo"}
                </div>
                <div style={{ fontSize: "12px", color: "#6b7280" }}>
                  {t?.splitCode ? `Divisão: ${t.splitCode} · Fase: ${t.mesocyclePhase}` : "Clique em Treinamento para prescrever"}
                </div>
              </div>

              {/* Perfil & Anamnese Resumo (Full Width Card) */}
              <div style={{ gridColumn: "1 / -1", background: "#fff", padding: "20px", borderRadius: "12px", border: "1px solid #e5e7eb" }}>
                <h3 style={{ fontSize: "16px", fontWeight: 700, margin: "0 0 14px", color: "#111827" }}>Dados Cadastrais e Observações</h3>
                <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(220px, 1fr))", gap: "12px", fontSize: "14px" }}>
                  <div>
                    <span style={{ color: "#6b7280", fontSize: "12px" }}>E-mail:</span>
                    <div>{p?.email || "Não informado"}</div>
                  </div>
                  <div>
                    <span style={{ color: "#6b7280", fontSize: "12px" }}>Telefone:</span>
                    <div>{p?.phone || "Não informado"}</div>
                  </div>
                  <div>
                    <span style={{ color: "#6b7280", fontSize: "12px" }}>Nível de Experiência:</span>
                    <div>{p?.experienceLevel || "Não informado"}</div>
                  </div>
                  <div>
                    <span style={{ color: "#6b7280", fontSize: "12px" }}>Matrícula:</span>
                    <div>{p?.enrolledAt ? new Date(p.enrolledAt).toLocaleDateString("pt-BR") : "Recente"}</div>
                  </div>
                  <div style={{ gridColumn: "1 / -1" }}>
                    <span style={{ color: "#6b7280", fontSize: "12px" }}>Observações da Equipe:</span>
                    <p style={{ margin: "4px 0 0", color: "#374151" }}>{p?.notes || "Nenhuma observação interna cadastrada."}</p>
                  </div>
                </div>
              </div>
            </div>
          )}

          {/* TAB 2: AGENDA */}
          {activeTab === "scheduling" && (
            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "20px" }}>
              <div style={{ background: "#fff", padding: "20px", borderRadius: "12px", border: "1px solid #e5e7eb" }}>
                <h3 style={{ fontSize: "16px", fontWeight: 700, margin: "0 0 14px", color: "#111827" }}>Próximas Turmas / Aulas</h3>
                {s?.upcomingSessions && s.upcomingSessions.length > 0 ? (
                  <ul style={{ listStyle: "none", padding: 0, margin: 0 }}>
                    {s.upcomingSessions.map((item) => (
                      <li key={item.sessionId} style={{ padding: "10px 0", borderBottom: "1px solid #f3f4f6", display: "flex", justifyContent: "space-between" }}>
                        <div>
                          <strong>{item.title}</strong>
                          <div style={{ fontSize: "12px", color: "#6b7280" }}>
                            {new Date(item.startsAt).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" })}
                          </div>
                        </div>
                        <span style={{ fontSize: "12px", padding: "3px 8px", background: "#f0fdf4", color: "#166534", borderRadius: "6px", alignSelf: "center" }}>
                          {item.status}
                        </span>
                      </li>
                    ))}
                  </ul>
                ) : (
                  <p style={{ color: "#6b7280", fontSize: "14px" }}>Nenhuma aula futura agendada.</p>
                )}
              </div>

              <div style={{ background: "#fff", padding: "20px", borderRadius: "12px", border: "1px solid #e5e7eb" }}>
                <h3 style={{ fontSize: "16px", fontWeight: 700, margin: "0 0 14px", color: "#111827" }}>Histórico Recente de Presenças</h3>
                {s?.recentAttendance && s.recentAttendance.length > 0 ? (
                  <ul style={{ listStyle: "none", padding: 0, margin: 0 }}>
                    {s.recentAttendance.map((item) => (
                      <li key={item.enrollmentId} style={{ padding: "10px 0", borderBottom: "1px solid #f3f4f6", display: "flex", justifyContent: "space-between" }}>
                        <div>
                          <strong>{item.sessionTitle}</strong>
                          <div style={{ fontSize: "12px", color: "#6b7280" }}>
                            {new Date(item.startsAt).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" })}
                          </div>
                        </div>
                        <span style={{ fontSize: "12px", padding: "3px 8px", background: item.status === "ATTENDED" ? "#ecfdf5" : "#fef2f2", color: item.status === "ATTENDED" ? "#065f46" : "#991b1b", borderRadius: "6px", alignSelf: "center" }}>
                          {item.status === "ATTENDED" ? "PRESENÇA" : item.status}
                        </span>
                      </li>
                    ))}
                  </ul>
                ) : (
                  <p style={{ color: "#6b7280", fontSize: "14px" }}>Nenhum registro de presença recente.</p>
                )}
              </div>
            </div>
          )}

          {/* TAB 3: TREINAMENTO */}
          {activeTab === "training" && (
            <div style={{ background: "#fff", padding: "20px", borderRadius: "12px", border: "1px solid #e5e7eb" }}>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "16px" }}>
                <h3 style={{ fontSize: "18px", fontWeight: 700, margin: 0, color: "#111827" }}>Plano de Treinamento e Execução</h3>
                {onNavigateToTrainer && selectedCustomerId && (
                  <button
                    type="button"
                    className="secondary-button"
                    onClick={() => onNavigateToTrainer(selectedCustomerId)}
                    style={{ fontSize: "13px" }}
                  >
                    Abrir no Módulo Treinador Ruan
                  </button>
                )}
              </div>

              {t?.activePlanId ? (
                <div>
                  <div style={{ background: "#f9fafb", padding: "16px", borderRadius: "10px", marginBottom: "16px" }}>
                    <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                      <div>
                        <h4 style={{ margin: "0 0 4px", fontSize: "16px", color: "#111827" }}>{t.planTitle}</h4>
                        <span style={{ fontSize: "13px", color: "#6b7280" }}>
                          Divisão: <strong>{t.splitCode}</strong> · Fase do Mesociclo: <strong>{t.mesocyclePhase}</strong>
                        </span>
                      </div>
                      <span style={{ fontSize: "12px", padding: "4px 8px", background: t.humanConfirmed ? "#ecfdf5" : "#fffbeb", color: t.humanConfirmed ? "#065f46" : "#92400e", borderRadius: "6px", fontWeight: 600 }}>
                        {t.humanConfirmed ? "CONFIRMADO POR INSTRUTOR" : "RASCUNHO PENDENTE"}
                      </span>
                    </div>
                    {t.coachInstructions && (
                      <p style={{ margin: "12px 0 0", fontSize: "13px", color: "#374151", borderTop: "1px solid #e5e7eb", paddingTop: "8px" }}>
                        <strong>Orientações do Treinador:</strong> {t.coachInstructions}
                      </p>
                    )}
                  </div>

                  <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(200px, 1fr))", gap: "12px" }}>
                    <div style={{ border: "1px solid #e5e7eb", padding: "12px", borderRadius: "8px" }}>
                      <span style={{ fontSize: "12px", color: "#6b7280" }}>Sessões Concluídas</span>
                      <div style={{ fontSize: "20px", fontWeight: 700, color: "#111827" }}>{t.totalSessionsCompleted}</div>
                    </div>
                    <div style={{ border: "1px solid #e5e7eb", padding: "12px", borderRadius: "8px" }}>
                      <span style={{ fontSize: "12px", color: "#6b7280" }}>RPE Médio (Esforço 1-10)</span>
                      <div style={{ fontSize: "20px", fontWeight: 700, color: "#111827" }}>{t.averageRpe || "N/A"}</div>
                    </div>
                    <div style={{ border: "1px solid #e5e7eb", padding: "12px", borderRadius: "8px" }}>
                      <span style={{ fontSize: "12px", color: "#6b7280" }}>Volume Total Levantado</span>
                      <div style={{ fontSize: "20px", fontWeight: 700, color: "#111827" }}>{t.totalVolumeAccumulatedKg ? `${t.totalVolumeAccumulatedKg} kg` : "0 kg"}</div>
                    </div>
                  </div>
                </div>
              ) : (
                <div style={{ textAlign: "center", padding: "40px 0" }}>
                  <Dumbbell size={36} style={{ color: "#d1d5db", margin: "0 auto 10px" }} />
                  <p style={{ color: "#6b7280", margin: 0 }}>Nenhuma ficha de treino ativa no momento.</p>
                </div>
              )}
            </div>
          )}

          {/* TAB 4: AVALIAÇÕES */}
          {activeTab === "assessments" && (
            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "20px" }}>
              {/* Anamnese */}
              <div style={{ background: "#fff", padding: "20px", borderRadius: "12px", border: "1px solid #e5e7eb" }}>
                <h3 style={{ fontSize: "16px", fontWeight: 700, margin: "0 0 14px", color: "#111827" }}>Anamnese Inicial (1º Acesso)</h3>
                {a?.hasAnamnesis ? (
                  <div style={{ fontSize: "13px", display: "flex", flexDirection: "column", gap: "10px" }}>
                    <div>
                      <span style={{ color: "#6b7280" }}>Objetivo Principal:</span>
                      <div style={{ fontWeight: 600 }}>{a.primaryObjective || "Não informado"}</div>
                    </div>
                    <div>
                      <span style={{ color: "#6b7280" }}>Histórico de Lesões / Dores:</span>
                      <div style={{ fontWeight: 600 }}>{a.injuryHistory || "Sem relatos prévios"}</div>
                    </div>
                    <div>
                      <span style={{ color: "#6b7280" }}>Condições de Saúde / Patologias:</span>
                      <div style={{ fontWeight: 600 }}>{a.healthConditions || "Nenhuma contraindicação"}</div>
                    </div>
                  </div>
                ) : (
                  <p style={{ color: "#6b7280", fontSize: "14px" }}>Anamnese inicial ainda não preenchida pelo aluno.</p>
                )}
              </div>

              {/* Medidas Antropométricas */}
              <div style={{ background: "#fff", padding: "20px", borderRadius: "12px", border: "1px solid #e5e7eb" }}>
                <h3 style={{ fontSize: "16px", fontWeight: 700, margin: "0 0 14px", color: "#111827" }}>Última Avaliação Física & Medidas</h3>
                {a?.lastAssessmentDate ? (
                  <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "10px", fontSize: "13px" }}>
                    <div>Peso: <strong>{a.currentWeightKg} kg</strong></div>
                    <div>Altura: <strong>{a.heightCm} cm</strong></div>
                    <div>IMC: <strong>{a.bmi}</strong></div>
                    <div>Cintura: <strong>{a.waistCm} cm</strong></div>
                    <div>Abdômen: <strong>{a.abdomenCm} cm</strong></div>
                    <div>Quadril: <strong>{a.hipCm} cm</strong></div>
                  </div>
                ) : (
                  <p style={{ color: "#6b7280", fontSize: "14px" }}>Nenhuma avaliação física completa registrada.</p>
                )}
              </div>
            </div>
          )}

          {/* TAB 5: NUTRIÇÃO */}
          {activeTab === "nutrition" && (
            <div style={{ background: "#fff", padding: "20px", borderRadius: "12px", border: "1px solid #e5e7eb" }}>
              <h3 style={{ fontSize: "18px", fontWeight: 700, margin: "0 0 14px", color: "#111827" }}>Perfil Nutricional e Dieta Supervisionada</h3>
              {n?.hasProfile ? (
                <div>
                  <div style={{ marginBottom: "16px", fontSize: "14px" }}>
                    <strong>Objetivo Nutricional:</strong> {n.nutritionalObjective || "Não especificado"}
                  </div>
                  <div style={{ display: "flex", gap: "24px", flexWrap: "wrap", fontSize: "13px" }}>
                    <div>
                      <span style={{ color: "#6b7280", display: "block", marginBottom: "4px" }}>Preferências Alimentares:</span>
                      {n.foodPreferences.length ? n.foodPreferences.join(", ") : "Nenhuma"}
                    </div>
                    <div>
                      <span style={{ color: "#6b7280", display: "block", marginBottom: "4px" }}>Alimentos Evitados:</span>
                      {n.avoidedFoods.length ? n.avoidedFoods.join(", ") : "Nenhum"}
                    </div>
                    <div>
                      <span style={{ color: "#6b7280", display: "block", marginBottom: "4px" }}>Restrições / Alergias:</span>
                      {n.restrictions.length ? n.restrictions.join(", ") : "Nenhuma restrição registrada"}
                    </div>
                  </div>

                  <div style={{ marginTop: "20px", padding: "16px", background: "#f9fafb", borderRadius: "10px", border: "1px solid #e5e7eb" }}>
                    <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                      <div>
                        <strong>Plano Alimentar: {n.activePlanTitle || "Plano Geral"}</strong>
                        <div style={{ fontSize: "12px", color: "#6b7280" }}>
                          Validação Nutricional: {n.nutritionistValidated ? `Nutricionista: ${n.nutritionistName} (CRN: ${n.nutritionistCrn})` : "Pendente de validação externa por nutricionista parceira."}
                        </div>
                      </div>
                      <span style={{ fontSize: "12px", padding: "3px 8px", background: n.nutritionistValidated ? "#ecfdf5" : "#fffbeb", color: n.nutritionistValidated ? "#065f46" : "#92400e", borderRadius: "6px", fontWeight: 600 }}>
                        {n.nutritionistValidated ? "APROVADO POR NUTRICIONISTA" : "MINUTA / EM REVISÃO"}
                      </span>
                    </div>
                  </div>
                </div>
              ) : (
                <p style={{ color: "#6b7280", fontSize: "14px" }}>Nenhum perfil nutricional registrado para este aluno.</p>
              )}
            </div>
          )}

          {/* TAB 6: FINANCEIRO */}
          {activeTab === "finance" && (
            <div style={{ background: "#fff", padding: "20px", borderRadius: "12px", border: "1px solid #e5e7eb" }}>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: "10px", marginBottom: "14px" }}>
                <h3 style={{ fontSize: "18px", fontWeight: 700, margin: 0, color: "#111827" }}>Pacote, contratos e pagamentos</h3>
                {f && <span role="status" aria-live="polite" style={{ fontSize: "12px", fontWeight: 700, padding: "6px 10px", borderRadius: "999px", background: f.status === "UNAVAILABLE" ? "#fef2f2" : f.financialStanding === "UP_TO_DATE" ? "#ecfdf5" : f.financialStanding === "OVERDUE" ? "#fef2f2" : "#fffbeb", color: f.status === "UNAVAILABLE" ? "#991b1b" : f.financialStanding === "UP_TO_DATE" ? "#065f46" : f.financialStanding === "OVERDUE" ? "#991b1b" : "#92400e" }}>
                  {f.status === "UNAVAILABLE" ? "Dados indisponíveis" : f.financialStanding === "UP_TO_DATE" ? "Pagamento em dia" : f.financialStanding === "OVERDUE" ? "Pagamento em atraso" : f.financialStanding === "PENDING" ? "Aguardando pagamento" : "Sem contrato ativo"}
                </span>}
              </div>
              {f?.status === "UNAVAILABLE" ? (
                <div role="alert" style={{ padding: "14px", borderRadius: "10px", background: "#fef2f2", color: "#991b1b" }}>
                  Não foi possível consultar os dados financeiros deste aluno. Tente atualizar a ficha antes de tomar qualquer decisão.
                </div>
              ) : (
                <>
                  <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(220px, 1fr))", gap: "16px" }}>
                    <div style={{ border: "1px solid #e5e7eb", padding: "16px", borderRadius: "10px" }}>
                      <span style={{ fontSize: "12px", color: "#6b7280" }}>Valor contratado</span>
                      <div style={{ fontSize: "22px", fontWeight: 800, color: "#111827" }}>
                        {f ? formatStudentCurrency(f.priceAmount, f.currency) : "—"}
                      </div>
                      <div style={{ fontSize: "12px", color: "#6b7280" }}>Ciclo: {f ? formatBillingInterval(f.billingInterval) : "—"}</div>
                      <div style={{ fontSize: "12px", color: "#6b7280", marginTop: "5px" }}>Contrato: {f ? formatContractStatus(f.contractStatus) : "—"}</div>
                    </div>
                    <div style={{ border: "1px solid #e5e7eb", padding: "16px", borderRadius: "10px" }}>
                      <span style={{ fontSize: "12px", color: "#6b7280" }}>Cobranças em aberto</span>
                      <div style={{ fontSize: "22px", fontWeight: 800, color: f?.openDocumentsCount ? "#dc2626" : "#059669" }}>
                        {f?.openDocumentsCount ?? "—"}
                      </div>
                      <div style={{ fontSize: "12px", color: "#6b7280" }}>Saldo: {f ? formatStudentCurrency(f.totalOutstandingAmount, f.currency) : "—"}</div>
                    </div>
                    <div style={{ border: "1px solid #e5e7eb", padding: "16px", borderRadius: "10px" }}>
                      <span style={{ fontSize: "12px", color: "#6b7280" }}>Próximo vencimento</span>
                      <div style={{ fontSize: "20px", fontWeight: 700, color: "#111827" }}>
                        {f?.nextDueDate ? new Date(f.nextDueDate + "T12:00:00").toLocaleDateString("pt-BR") : "Nenhum"}
                      </div>
                      <div style={{ fontSize: "12px", color: "#6b7280", marginTop: "5px" }}>
                        {f?.contractStartsAt ? "Início: " + new Date(f.contractStartsAt + "T12:00:00").toLocaleDateString("pt-BR") : "Início do contrato não informado"}
                        {f?.contractEndsAt ? " · Fim: " + new Date(f.contractEndsAt + "T12:00:00").toLocaleDateString("pt-BR") : ""}
                      </div>
                    </div>
                  </div>
                  <p style={{ margin: "14px 0 0", fontSize: "12px", color: "#6b7280" }}>
                    O saldo acima considera somente cobranças registradas no financeiro. Pacotes com quantidade fixa de aulas ainda não possuem saldo individual calculado nesta ficha.
                  </p>
                </>
              )}
            </div>
          )}

          {/* TAB 7: COMUNICAÇÃO */}
          {activeTab === "communication" && (
            <div style={{ background: "#fff", padding: "20px", borderRadius: "12px", border: "1px solid #e5e7eb" }}>
              <h3 style={{ fontSize: "18px", fontWeight: 700, margin: "0 0 14px", color: "#111827" }}>Comunicação WhatsApp (Evolution API)</h3>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", background: "#f9fafb", padding: "14px 18px", borderRadius: "10px", marginBottom: "16px" }}>
                <div>
                  <div style={{ fontSize: "14px", fontWeight: 600 }}>Status da Conexão: {c?.whatsappConfigured ? "Instância Studio RK Conectada" : "Instância Não Pareada"}</div>
                  <div style={{ fontSize: "12px", color: "#6b7280" }}>Mensagens pendentes no outbox: {c?.pendingOutboxCount ?? 0}</div>
                </div>
                {p?.phone && (
                  <a
                    href={`https://wa.me/55${p.phone.replace(/\D/g, "")}`}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="primary-button"
                    style={{ fontSize: "13px", textDecoration: "none" }}
                  >
                    Abrir Chat WhatsApp
                  </a>
                )}
              </div>
              {c?.lastMessageText && (
                <div style={{ border: "1px solid #e5e7eb", padding: "14px", borderRadius: "8px" }}>
                  <span style={{ fontSize: "12px", color: "#6b7280" }}>Última Mensagem Registrada:</span>
                  <p style={{ margin: "4px 0", fontSize: "14px", color: "#111827" }}>"{c.lastMessageText}"</p>
                  <small style={{ color: "#9ca3af" }}>
                    {c.lastMessageAt ? new Date(c.lastMessageAt).toLocaleString("pt-BR") : ""}
                  </small>
                </div>
              )}
            </div>
          )}

          {/* TAB 8: KOVIAN IA */}
          {activeTab === "ai" && (
            <div style={{ background: "#fff", padding: "20px", borderRadius: "12px", border: "1px solid #e5e7eb" }}>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "16px" }}>
                <h3 style={{ fontSize: "18px", fontWeight: 700, margin: 0, color: "#111827" }}>Inteligência de Evolução e Recomendações</h3>
                <span style={{ fontSize: "12px", color: "#6b7280" }}>Governança Humana Obrigatória</span>
              </div>

              {/* Triage Banner */}
              <div
                style={{
                  padding: "14px 18px",
                  borderRadius: "10px",
                  background: ai?.triagePriority === "URGENT" ? "#fef2f2" : "#f0fdf4",
                  border: `1px solid ${ai?.triagePriority === "URGENT" ? "#fecaca" : "#bbf7d0"}`,
                  marginBottom: "20px",
                }}
              >
                <div style={{ display: "flex", alignItems: "center", gap: "8px", fontWeight: 700, color: ai?.triagePriority === "URGENT" ? "#991b1b" : "#166534" }}>
                  <Sparkles size={16} /> Triagem Automatizada: Prioridade {ai?.triagePriority}
                </div>
                <div style={{ marginTop: "6px", display: "flex", gap: "6px", flexWrap: "wrap" }}>
                  {ai?.triageTags?.map((tag) => (
                    <span key={tag} style={{ fontSize: "11px", padding: "2px 8px", background: "#fff", borderRadius: "4px", border: "1px solid #d1d5db" }}>
                      {tag}
                    </span>
                  ))}
                </div>
              </div>

              {/* Latest Recommendation */}
              {ai?.latestRecommendationId ? (
                <div style={{ border: "1px solid #e5e7eb", borderRadius: "10px", padding: "18px" }}>
                  <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "12px" }}>
                    <h4 style={{ margin: 0, fontSize: "15px", color: "#111827" }}>Proposta de Ajuste de Treino</h4>
                    <span style={{ fontSize: "11px", fontWeight: 700, padding: "3px 8px", background: "#fffbeb", color: "#92400e", borderRadius: "6px" }}>
                      AGUARDANDO APROVAÇÃO HUMANA
                    </span>
                  </div>
                  <p style={{ margin: "0 0 8px", fontSize: "13px", color: "#374151" }}>
                    <strong>Problema / Oportunidade:</strong> {ai.problemOpportunity}
                  </p>
                  <p style={{ margin: "0 0 8px", fontSize: "13px", color: "#374151" }}>
                    <strong>Sugestão Técnica:</strong> {ai.suggestion}
                  </p>
                  <p style={{ margin: "0 0 16px", fontSize: "13px", color: "#374151" }}>
                    <strong>Benefício Esperado:</strong> {ai.expectedBenefit}
                  </p>
                  <div style={{ display: "flex", gap: "10px" }}>
                    <button
                      type="button"
                      className="primary-button"
                      onClick={() => handleApproveRecommendation(ai.latestRecommendationId!)}
                      style={{ fontSize: "13px", background: "#059669" }}
                    >
                      Aprovar Ajuste
                    </button>
                    <button
                      type="button"
                      className="secondary-button"
                      onClick={() => handleRejectRecommendation(ai.latestRecommendationId!)}
                      style={{ fontSize: "13px", color: "#dc2626" }}
                    >
                      Rejeitar Proposta
                    </button>
                  </div>
                </div>
              ) : (
                <p style={{ color: "#6b7280", fontSize: "14px" }}>Nenhuma recomendação de IA pendente de aprovação.</p>
              )}
            </div>
          )}

          {/* TAB 9: LINHA DO TEMPO (TIMELINE) */}
          {activeTab === "timeline" && (
            <div style={{ background: "#fff", padding: "20px", borderRadius: "12px", border: "1px solid #e5e7eb" }}>
              <h3 style={{ fontSize: "18px", fontWeight: 700, margin: "0 0 16px", color: "#111827" }}>Linha do Tempo Cronológica do Aluno</h3>
              {data.timeline && data.timeline.length > 0 ? (
                <div style={{ display: "flex", flexDirection: "column", gap: "16px", position: "relative", paddingLeft: "24px" }}>
                  <div style={{ position: "absolute", left: "7px", top: "8px", bottom: "8px", width: "2px", background: "#e5e7eb" }} />
                  {data.timeline.map((item) => (
                    <div key={item.id} style={{ position: "relative", display: "flex", flexDirection: "column", gap: "2px" }}>
                      <div
                        style={{
                          position: "absolute",
                          left: "-21px",
                          top: "4px",
                          width: "10px",
                          height: "10px",
                          borderRadius: "50%",
                          background:
                            item.category === "TREINO"
                              ? "#00D9A9"
                              : item.category === "AVALIACAO"
                              ? "#3b82f6"
                              : item.category === "CHECKIN"
                              ? "#10b981"
                              : item.category === "IA"
                              ? "#8b5cf6"
                              : "#f59e0b",
                        }}
                      />
                      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                        <span style={{ fontSize: "14px", fontWeight: 700, color: "#111827" }}>{item.title}</span>
                        <small style={{ color: "#9ca3af", fontSize: "12px" }}>
                          {item.occurredAt ? new Date(item.occurredAt).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" }) : ""}
                        </small>
                      </div>
                      <p style={{ margin: 0, fontSize: "13px", color: "#4b5563" }}>{item.description}</p>
                    </div>
                  ))}
                </div>
              ) : (
                <p style={{ color: "#6b7280", fontSize: "14px" }}>Nenhum evento registrado na linha do tempo deste aluno.</p>
              )}
            </div>
          )}
        </>
      )}
    </div>
  );
};
