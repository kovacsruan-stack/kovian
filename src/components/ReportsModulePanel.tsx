import React, { useEffect, useMemo, useState } from "react";
import {
  BarChart3,
  Download,
  Users,
  Calendar,
  Wallet,
  TrendingUp,
  Activity,
  CheckCircle2,
  PieChart,
  AlertCircle,
  FileSpreadsheet,
} from "lucide-react";
import {
  listFinanceDocuments,
  type Customer,
  type Booking,
  type Service,
  type FinanceDocument,
  type ApiClientOptions,
} from "../lib/api";

export interface ReportsModulePanelProps {
  customers: Customer[];
  bookings: Booking[];
  services: Service[];
  tenantSlug: string;
  apiOptions?: ApiClientOptions;
}

export const ReportsModulePanel: React.FC<ReportsModulePanelProps> = ({
  customers,
  bookings,
  services,
  tenantSlug,
  apiOptions,
}) => {
  const [period, setPeriod] = useState<"month" | "quarter" | "year" | "custom">("month");
  const [customStart, setCustomStart] = useState("");
  const [customEnd, setCustomEnd] = useState("");
  const [activeTab, setActiveTab] = useState<"students" | "training" | "finance" | "business">("students");
  const [financeDocs, setFinanceDocs] = useState<FinanceDocument[]>([]);
  const [loadingFinance, setLoadingFinance] = useState(false);

  // Carregar documentos financeiros se apiOptions estiver disponível
  useEffect(() => {
    if (!apiOptions) return;
    let isCancelled = false;
    setLoadingFinance(true);
    listFinanceDocuments(tenantSlug, apiOptions, 200)
      .then((docs) => {
        if (!isCancelled) setFinanceDocs(docs);
      })
      .catch(() => {
        if (!isCancelled) setFinanceDocs([]);
      })
      .finally(() => {
        if (!isCancelled) setLoadingFinance(false);
      });
    return () => {
      isCancelled = true;
    };
  }, [tenantSlug, apiOptions]);

  // Intervalo de datas para filtragem temporal
  const { startDate, endDate } = useMemo(() => {
    const now = new Date();
    let start: Date;
    let end = new Date(now.getFullYear(), now.getMonth(), now.getDate(), 23, 59, 59, 999);

    if (period === "month") {
      start = new Date(now.getFullYear(), now.getMonth(), 1, 0, 0, 0, 0);
    } else if (period === "quarter") {
      start = new Date();
      start.setDate(start.getDate() - 90);
      start.setHours(0, 0, 0, 0);
    } else if (period === "year") {
      start = new Date(now.getFullYear(), 0, 1, 0, 0, 0, 0);
    } else if (customStart && customEnd) {
      start = new Date(customStart + "T00:00:00");
      end = new Date(customEnd + "T23:59:59");
    } else {
      start = new Date(now.getFullYear(), now.getMonth(), 1, 0, 0, 0, 0);
    }
    return { startDate: start, endDate: end };
  }, [period, customStart, customEnd]);

  // Filtrar bookings pelo período selecionado
  const filteredBookings = useMemo(() => {
    return bookings.filter((b) => {
      const d = new Date(b.startsAt);
      return Number.isFinite(d.getTime()) && d >= startDate && d <= endDate;
    });
  }, [bookings, startDate, endDate]);

  // Filtrar documentos financeiros pelo período selecionado
  const filteredFinanceDocs = useMemo(() => {
    return financeDocs.filter((doc) => {
      const d = new Date(doc.occurredAt || doc.createdAt);
      return Number.isFinite(d.getTime()) && d >= startDate && d <= endDate;
    });
  }, [financeDocs, startDate, endDate]);

  // Alunos Metrics
  const totalCustomers = customers.length;
  const activeCustomers = customers.filter((c) => c.status === "ACTIVE").length;
  const inactiveCustomers = customers.filter((c) => c.status === "INACTIVE" || c.status === "ARCHIVED").length;
  const retentionRate = totalCustomers > 0 ? Math.round((activeCustomers / totalCustomers) * 100) : 0;

  // Treinamentos Metrics (Calculado a partir dos bookings filtrados pelo período real)
  const totalBookings = filteredBookings.length;
  const completedBookings = filteredBookings.filter((b) => b.status === "COMPLETED").length;
  const confirmedBookings = filteredBookings.filter((b) => b.status === "CONFIRMED").length;
  const noShowBookings = filteredBookings.filter((b) => b.status === "NO_SHOW").length;
  const cancelledBookings = filteredBookings.filter((b) => b.status === "CANCELLED").length;
  const totalRecorded = completedBookings + noShowBookings;
  const attendanceRate = totalRecorded > 0
    ? Math.round((completedBookings / totalRecorded) * 100)
    : 0;

  // Modalidades & Negócio Metrics
  const modalityStats = useMemo(() => {
    const stats: Record<string, number> = {};
    for (const b of filteredBookings) {
      const s = services.find((item) => item.id === b.serviceId);
      const name = s ? s.name : "Atendimento Geral";
      stats[name] = (stats[name] || 0) + 1;
    }
    return Object.entries(stats).map(([name, count]) => ({
      name,
      count,
      percent: totalBookings > 0 ? Math.round((count / totalBookings) * 100) : 0,
    }));
  }, [filteredBookings, services, totalBookings]);

  // Métricas Financeiras Reais
  const financeMetrics = useMemo(() => {
    const receivables = filteredFinanceDocs.filter((d) => d.kind === "RECEIVABLE");
    const payables = filteredFinanceDocs.filter((d) => d.kind === "PAYABLE");
    const now = new Date();

    const totalInvoiced = receivables.reduce((sum, d) => sum + parseFloat(d.totalAmount || "0"), 0);
    const totalReceived = receivables.reduce((sum, d) => sum + parseFloat(d.settledAmount || "0"), 0);
    const totalOutstanding = receivables.reduce((sum, d) => sum + parseFloat(d.outstandingAmount || "0"), 0);
    const totalOverdue = receivables
      .filter((d) => (d.status === "OPEN" || d.status === "PARTIALLY_SETTLED") && new Date(d.dueDate) < now)
      .reduce((sum, d) => sum + parseFloat(d.outstandingAmount || "0"), 0);
    const totalExpenses = payables.reduce((sum, d) => sum + parseFloat(d.settledAmount || d.totalAmount || "0"), 0);

    return {
      totalInvoiced,
      totalReceived,
      totalOutstanding,
      totalOverdue,
      totalExpenses,
      netResult: totalReceived - totalExpenses,
    };
  }, [filteredFinanceDocs]);

  const handleExportCsv = (reportName: string) => {
    let rows: string[][] = [];
    if (activeTab === "students") {
      rows = [
        ["ID", "Nome Completo", "E-mail", "Telefone", "Status"],
        ...customers.map((c) => [c.id, c.fullName, c.email || "", c.phone || "", c.status]),
      ];
    } else if (activeTab === "training") {
      rows = [
        ["ID", "Data/Hora", "Status", "Aluno", "Serviço"],
        ...filteredBookings.map((b) => {
          const cust = customers.find((c) => c.id === b.customerId);
          const srv = services.find((s) => s.id === b.serviceId);
          return [
            b.id,
            b.startsAt,
            b.status,
            cust ? cust.fullName : b.customerId,
            srv ? srv.name : b.serviceId,
          ];
        }),
      ];
    } else if (activeTab === "finance") {
      rows = [
        ["ID", "Tipo", "Descricao", "Valor Total", "Valor Liquidado", "Em Aberto", "Vencimento", "Status"],
        ...filteredFinanceDocs.map((d) => [
          d.id,
          d.kind === "RECEIVABLE" ? "Receita" : "Despesa",
          d.description || "",
          d.totalAmount,
          d.settledAmount,
          d.outstandingAmount,
          d.dueDate,
          d.status,
        ]),
      ];
    } else {
      rows = [
        ["Modalidade / Servico", "Total de Atendimentos", "Percentual"],
        ...modalityStats.map((m) => [m.name, String(m.count), `${m.percent}%`]),
      ];
    }

    const sanitizeCsvCell = (value: string | number | null | undefined): string => {
      let text = String(value ?? "");
      if (/^[\u0000-\u0020]*[=+\-@]/.test(text)) text = "'" + text;
      return "\"" + text.replace(/"/g, '""') + "\"";
    };

    const csvContent =
      "\uFEFF" + rows.map((r) => r.map(sanitizeCsvCell).join(";")).join("\r\n");
    const blob = new Blob([csvContent], { type: "text/csv;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `kovian-relatorio-${reportName}-${tenantSlug}-${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  };

  const formatBRL = (val: number) =>
    val.toLocaleString("pt-BR", { style: "currency", currency: "BRL" });

  return (
    <div className="studio-module-panel reports-panel" data-module="reports">
      <div className="studio-panel-heading">
        <div>
          <span className="auth-eyebrow">INTELIGÊNCIA & ANÁLISE DE DADOS</span>
          <h2>Relatórios do Studio RK</h2>
          <p className="live-help-note">
            Métricas de desempenho, retenção de alunos, frequência, faturamento e ocupação com exportação completa.
          </p>
        </div>
        <div className="studio-heading-actions" style={{ display: "flex", gap: "0.5rem", alignItems: "center" }}>
          <select
            className="secondary-select"
            value={period}
            onChange={(e) => setPeriod(e.target.value as any)}
            aria-label="Selecionar período"
          >
            <option value="month">Este Mês</option>
            <option value="quarter">Último Trimestre (90 dias)</option>
            <option value="year">Ano Atual</option>
            <option value="custom">Personalizado…</option>
          </select>

          {period === "custom" && (
            <div style={{ display: "flex", gap: "0.25rem", alignItems: "center" }}>
              <input
                type="date"
                value={customStart}
                onChange={(e) => setCustomStart(e.target.value)}
                className="secondary-input"
                style={{ fontSize: "0.85rem", padding: "0.3rem" }}
              />
              <span>até</span>
              <input
                type="date"
                value={customEnd}
                onChange={(e) => setCustomEnd(e.target.value)}
                className="secondary-input"
                style={{ fontSize: "0.85rem", padding: "0.3rem" }}
              />
            </div>
          )}

          <button
            type="button"
            className="primary-button"
            onClick={() => handleExportCsv(activeTab)}
          >
            <Download size={15} />
            <span>Exportar CSV</span>
          </button>
        </div>
      </div>

      {/* Tabs dos Relatórios */}
      <div className="studio-subnav-tabs" role="tablist">
        <button
          type="button"
          className={`studio-subtab ${activeTab === "students" ? "is-active" : ""}`}
          onClick={() => setActiveTab("students")}
        >
          <Users size={16} /> Alunos & Retenção
        </button>
        <button
          type="button"
          className={`studio-subtab ${activeTab === "training" ? "is-active" : ""}`}
          onClick={() => setActiveTab("training")}
        >
          <Activity size={16} /> Treinamentos & Frequência
        </button>
        <button
          type="button"
          className={`studio-subtab ${activeTab === "finance" ? "is-active" : ""}`}
          onClick={() => setActiveTab("finance")}
        >
          <Wallet size={16} /> Financeiro & Faturamento
        </button>
        <button
          type="button"
          className={`studio-subtab ${activeTab === "business" ? "is-active" : ""}`}
          onClick={() => setActiveTab("business")}
        >
          <PieChart size={16} /> Negócio & Modalidades
        </button>
      </div>

      {/* Conteúdo por Aba */}
      {activeTab === "students" && (
        <div className="reports-tab-content">
          <div className="live-metrics studio-metrics-grid">
            <article className="studio-kpi-card purple-tint">
              <span><Users size={18} /></span>
              <small>Total de Alunos</small>
              <strong>{totalCustomers}</strong>
              <p>Cadastrados no workspace</p>
            </article>
            <article className="studio-kpi-card green-tint">
              <span><CheckCircle2 size={18} /></span>
              <small>Alunos Ativos</small>
              <strong>{activeCustomers}</strong>
              <p>Frequência regular de treinos</p>
            </article>
            <article className="studio-kpi-card blue-tint">
              <span><TrendingUp size={18} /></span>
              <small>Taxa de Retenção</small>
              <strong>{retentionRate}%</strong>
              <p>Proporção de alunos ativos</p>
            </article>
            <article className="studio-kpi-card amber-tint">
              <span><Activity size={18} /></span>
              <small>Inativos / Arquivados</small>
              <strong>{inactiveCustomers}</strong>
              <p>Oportunidades de reativação</p>
            </article>
          </div>
        </div>
      )}

      {activeTab === "training" && (
        <div className="reports-tab-content">
          <div className="live-metrics studio-metrics-grid">
            <article className="studio-kpi-card green-tint">
              <span><Calendar size={18} /></span>
              <small>Total no Período</small>
              <strong>{totalBookings}</strong>
              <p>Agendamentos filtrados</p>
            </article>
            <article className="studio-kpi-card purple-tint">
              <span><CheckCircle2 size={18} /></span>
              <small>Presenças Concluídas</small>
              <strong>{completedBookings}</strong>
              <p>{confirmedBookings} ainda aguardando horário</p>
            </article>
            <article className="studio-kpi-card blue-tint">
              <span><TrendingUp size={18} /></span>
              <small>Frequência Média</small>
              <strong>{attendanceRate}%</strong>
              <p>{totalRecorded > 0 ? "Presenças / total realizado" : "Sem registros no período"}</p>
            </article>
            <article className="studio-kpi-card amber-tint">
              <span><Activity size={18} /></span>
              <small>Faltas Registradas</small>
              <strong>{noShowBookings}</strong>
              <p>{cancelledBookings} cancelamentos no período</p>
            </article>
          </div>
        </div>
      )}

      {activeTab === "finance" && (
        <div className="reports-tab-content">
          {loadingFinance ? (
            <p className="loading-note">Carregando indicadores financeiros reais…</p>
          ) : (
            <>
              <div className="live-metrics studio-metrics-grid">
                <article className="studio-kpi-card green-tint">
                  <span><Wallet size={18} /></span>
                  <small>Recebido / Baixado</small>
                  <strong>{formatBRL(financeMetrics.totalReceived)}</strong>
                  <p>De {formatBRL(financeMetrics.totalInvoiced)} faturados</p>
                </article>
                <article className="studio-kpi-card amber-tint">
                  <span><AlertCircle size={18} /></span>
                  <small>A Receber / Em Aberto</small>
                  <strong>{formatBRL(financeMetrics.totalOutstanding)}</strong>
                  <p>Vencidos: {formatBRL(financeMetrics.totalOverdue)}</p>
                </article>
                <article className="studio-kpi-card purple-tint">
                  <span><Activity size={18} /></span>
                  <small>Despesas Operacionais</small>
                  <strong>{formatBRL(financeMetrics.totalExpenses)}</strong>
                  <p>Pagas no período</p>
                </article>
                <article className="studio-kpi-card blue-tint">
                  <span><TrendingUp size={18} /></span>
                  <small>Resultado Líquido</small>
                  <strong>{formatBRL(financeMetrics.netResult)}</strong>
                  <p>Recebido menos despesas</p>
                </article>
              </div>

              <section className="live-panel" style={{ marginTop: "1rem" }}>
                <div className="live-panel-title">
                  <h3>Lançamentos do Período ({filteredFinanceDocs.length})</h3>
                  <span>{filteredFinanceDocs.length === 0 ? "Nenhum documento" : "Filtrado pelo período"}</span>
                </div>
                {filteredFinanceDocs.length === 0 ? (
                  <p className="live-empty-state">Nenhum lançamento financeiro registrado no período selecionado.</p>
                ) : (
                  <ul className="live-list">
                    {filteredFinanceDocs.slice(0, 15).map((doc) => (
                      <li key={doc.id} className="live-record">
                        <div>
                          <strong>{doc.description || "Lançamento Financeiro"}</strong>
                          <small>
                            {doc.kind === "RECEIVABLE" ? "Receita" : "Despesa"} • Vencimento: {doc.dueDate} • Status: {doc.status}
                          </small>
                        </div>
                        <div style={{ textAlign: "right" }}>
                          <strong>{doc.currency} {parseFloat(doc.totalAmount).toLocaleString("pt-BR", { minimumFractionDigits: 2 })}</strong>
                          <small style={{ display: "block", color: "var(--text-muted)" }}>
                            Liquidado: {parseFloat(doc.settledAmount).toLocaleString("pt-BR", { minimumFractionDigits: 2 })}
                          </small>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
              </section>
            </>
          )}
        </div>
      )}

      {activeTab === "business" && (
        <div className="reports-tab-content">
          <section className="live-panel">
            <div className="live-panel-title">
              <h3>Distribuição por Modalidade no Studio RK</h3>
              <span>{modalityStats.length} serviços com atendimentos</span>
            </div>
            {modalityStats.length === 0 ? (
              <p>Nenhum atendimento registrado no período para cálculo de ocupação.</p>
            ) : (
              <ul className="live-list">
                {modalityStats.map((item) => (
                  <li key={item.name} className="live-record">
                    <div>
                      <strong>{item.name}</strong>
                      <small>{item.count} sessões realizadas no período</small>
                    </div>
                    <span>{item.percent}% da ocupação</span>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>
      )}
    </div>
  );
};
