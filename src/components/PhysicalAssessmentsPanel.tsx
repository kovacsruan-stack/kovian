import React, { useCallback, useEffect, useMemo, useState } from "react";
import {
  ClipboardCheck,
  Calendar,
  Plus,
  TrendingUp,
  Scale,
  CheckCircle2,
  AlertCircle,
  ArrowRight,
  RefreshCw,
  Info,
  Brain,
} from "lucide-react";
import { KovianAiEvolutionPanel } from "./KovianAiEvolutionPanel";
import {
  listTrainerAssessments,
  createTrainerAssessment,
  type Customer,
  type TrainerPhysicalAssessment,
  type ApiClientOptions,
} from "../lib/api";

export interface PhysicalAssessmentsPanelProps {
  customers: Customer[];
  tenantSlug: string;
  apiOptions?: ApiClientOptions | null;
}

export type AssessmentProtocol = "POLLOCK_3" | "POLLOCK_7" | "BIOIMPEDANCE";

export const PhysicalAssessmentsPanel: React.FC<PhysicalAssessmentsPanelProps> = ({
  customers,
  tenantSlug,
  apiOptions,
}) => {
  const [assessments, setAssessments] = useState<TrainerPhysicalAssessment[]>([]);
  const [loading, setLoading] = useState(false);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [selectedCustomerId, setSelectedCustomerId] = useState<string>("all");
  const [showNewModal, setShowNewModal] = useState(false);
  const [showCompareModal, setShowCompareModal] = useState(false);
  const [compareStudentId, setCompareStudentId] = useState<string>(customers[0]?.id || "");
  const [notice, setNotice] = useState<string | null>(null);
  const [formError, setFormError] = useState<string | null>(null);
  const [subView, setSubView] = useState<"ai_evolution" | "assessments">("ai_evolution");

  // Form states
  const [formCustomerId, setFormCustomerId] = useState(customers[0]?.id || "");
  const [formProtocol, setFormProtocol] = useState<AssessmentProtocol>("POLLOCK_7");
  const [formSex, setFormSex] = useState<"MALE" | "FEMALE">("MALE");
  const [formAge, setFormAge] = useState("");
  const [formWeight, setFormWeight] = useState("");
  const [formHeight, setFormHeight] = useState("");
  const [formWaist, setFormWaist] = useState("");
  const [formHip, setFormHip] = useState("");
  const [formChest, setFormChest] = useState("");
  const [formDirectFat, setFormDirectFat] = useState("");
  const [formDirectMuscle, setFormDirectMuscle] = useState("");
  const [formNotes, setFormNotes] = useState("");
  const [formPostural, setFormPostural] = useState("");

  // Skinfolds (mm)
  const [foldChest, setFoldChest] = useState("");
  const [foldAxillary, setFoldAxillary] = useState("");
  const [foldTriceps, setFoldTriceps] = useState("");
  const [foldSubscapular, setFoldSubscapular] = useState("");
  const [foldAbdomen, setFoldAbdomen] = useState("");
  const [foldSuprailiac, setFoldSuprailiac] = useState("");
  const [foldThigh, setFoldThigh] = useState("");

  const loadData = useCallback(async () => {
    if (!apiOptions) return;
    setLoading(true);
    setLoadError(null);
    try {
      const data = await listTrainerAssessments(tenantSlug, apiOptions);
      setAssessments(data);
    } catch (err) {
      setLoadError(err instanceof Error ? err.message : "Não foi possível carregar as avaliações físicas.");
    } finally {
      setLoading(false);
    }
  }, [tenantSlug, apiOptions]);

  useEffect(() => {
    void loadData();
  }, [loadData]);

  // Cálculo de % de gordura por fórmula Jackson & Pollock / Siri
  const computedMetrics = useMemo(() => {
    const age = parseInt(formAge, 10) || 28;
    const weight = parseFloat(formWeight) || 0;
    const height = parseFloat(formHeight) || 0;

    let bmi: number | null = null;
    if (weight > 0 && height > 0) {
      const hM = height / 100;
      bmi = Math.round((weight / (hM * hM)) * 10) / 10;
    }

    if (formProtocol === "BIOIMPEDANCE") {
      const bf = parseFloat(formDirectFat) || 0;
      const mm = parseFloat(formDirectMuscle) || (bf > 0 && weight > 0 ? Math.round(weight * (1 - bf / 100) * 10) / 10 : null);
      return { bodyFatPct: bf > 0 ? bf : null, muscleMassKg: mm, bmi };
    }

    if (formProtocol === "POLLOCK_7") {
      const sum7 =
        (parseFloat(foldChest) || 0) +
        (parseFloat(foldAxillary) || 0) +
        (parseFloat(foldTriceps) || 0) +
        (parseFloat(foldSubscapular) || 0) +
        (parseFloat(foldAbdomen) || 0) +
        (parseFloat(foldSuprailiac) || 0) +
        (parseFloat(foldThigh) || 0);

      if (sum7 > 10) {
        let density: number;
        if (formSex === "MALE") {
          density = 1.112 - 0.00043499 * sum7 + 0.00000055 * sum7 * sum7 - 0.00028826 * age;
        } else {
          density = 1.097 - 0.00046971 * sum7 + 0.00000056 * sum7 * sum7 - 0.00012828 * age;
        }
        const bf = Math.round(((4.95 / density - 4.5) * 100) * 10) / 10;
        const validBf = Math.max(3, Math.min(65, bf));
        const mm = weight > 0 ? Math.round(weight * (1 - validBf / 100) * 10) / 10 : null;
        return { bodyFatPct: validBf, muscleMassKg: mm, bmi };
      }
    }

    if (formProtocol === "POLLOCK_3") {
      let sum3 = 0;
      if (formSex === "MALE") {
        sum3 = (parseFloat(foldChest) || 0) + (parseFloat(foldAbdomen) || 0) + (parseFloat(foldThigh) || 0);
      } else {
        sum3 = (parseFloat(foldTriceps) || 0) + (parseFloat(foldSuprailiac) || 0) + (parseFloat(foldThigh) || 0);
      }

      if (sum3 > 10) {
        let density: number;
        if (formSex === "MALE") {
          density = 1.10938 - 0.0008267 * sum3 + 0.0000016 * sum3 * sum3 - 0.0002574 * age;
        } else {
          density = 1.0994921 - 0.0009929 * sum3 + 0.0000023 * sum3 * sum3 - 0.0001392 * age;
        }
        const bf = Math.round(((4.95 / density - 4.5) * 100) * 10) / 10;
        const validBf = Math.max(3, Math.min(65, bf));
        const mm = weight > 0 ? Math.round(weight * (1 - validBf / 100) * 10) / 10 : null;
        return { bodyFatPct: validBf, muscleMassKg: mm, bmi };
      }
    }

    return { bodyFatPct: null, muscleMassKg: null, bmi };
  }, [
    formAge,
    formDirectFat,
    formDirectMuscle,
    formHeight,
    formProtocol,
    formSex,
    formWeight,
    foldAbdomen,
    foldAxillary,
    foldChest,
    foldSubscapular,
    foldSuprailiac,
    foldThigh,
    foldTriceps,
  ]);

  const handleCreateAssessment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!formCustomerId) {
      setFormError("Selecione um aluno para registrar a avaliação.");
      return;
    }
    const weightNum = parseFloat(formWeight);
    if (!weightNum || weightNum < 25 || weightNum > 350) {
      setFormError("Informe um peso corporal válido entre 25kg e 350kg.");
      return;
    }

    if (!apiOptions) {
      setFormError("Sessão não autenticada. Não é possível salvar no servidor.");
      return;
    }

    setSaving(true);
    setFormError(null);
    try {
      await createTrainerAssessment(
        tenantSlug,
        {
          customerId: formCustomerId,
          assessedAt: new Date().toISOString().slice(0, 10),
          weightKg: weightNum,
          heightCm: formHeight ? parseFloat(formHeight) : null,
          bodyFatPct: computedMetrics.bodyFatPct,
          muscleMassKg: computedMetrics.muscleMassKg,
          waistCm: formWaist ? parseFloat(formWaist) : null,
          hipCm: formHip ? parseFloat(formHip) : null,
          chestCm: formChest ? parseFloat(formChest) : null,
          bmi: computedMetrics.bmi,
          protocolMethod: formProtocol,
          posturalNotes: formPostural || undefined,
          summaryNotes: formNotes || undefined,
        },
        apiOptions
      );

      setNotice("Avaliação física persistida com sucesso no banco de dados.");
      setShowNewModal(false);
      // Reset form fields
      setFormWeight("");
      setFormHeight("");
      setFormWaist("");
      setFormHip("");
      setFormChest("");
      setFormDirectFat("");
      setFormDirectMuscle("");
      setFormNotes("");
      setFormPostural("");
      setFoldChest("");
      setFoldAxillary("");
      setFoldTriceps("");
      setFoldSubscapular("");
      setFoldAbdomen("");
      setFoldSuprailiac("");
      setFoldThigh("");

      await loadData();
    } catch (err) {
      setFormError(err instanceof Error ? err.message : "Erro ao salvar avaliação física.");
    } finally {
      setSaving(false);
    }
  };

  // Métricas reais agregadas
  const totalAssessments = assessments.length;
  const averageBodyFat = useMemo(() => {
    const withFat = assessments.filter((a) => a.bodyFatPct != null && a.bodyFatPct > 0);
    if (withFat.length === 0) return null;
    const sum = withFat.reduce((acc, curr) => acc + (curr.bodyFatPct || 0), 0);
    return Math.round((sum / withFat.length) * 10) / 10;
  }, [assessments]);

  const pendingAssessmentsCount = useMemo(() => {
    const sixtyDaysAgo = new Date();
    sixtyDaysAgo.setDate(sixtyDaysAgo.getDate() - 60);
    const sixtyDaysStr = sixtyDaysAgo.toISOString().slice(0, 10);

    return customers.filter((c) => {
      const studentEvals = assessments.filter((a) => a.customerId === c.id);
      if (studentEvals.length === 0) return true; // sem avaliação
      const latest = studentEvals.sort((a, b) => b.assessedAt.localeCompare(a.assessedAt))[0];
      return latest.assessedAt < sixtyDaysStr;
    }).length;
  }, [customers, assessments]);

  const filteredAssessments = useMemo(() => {
    if (selectedCustomerId === "all") return assessments;
    return assessments.filter((a) => a.customerId === selectedCustomerId);
  }, [assessments, selectedCustomerId]);

  // Avaliações para comparativo
  const studentAssessmentsForCompare = useMemo(() => {
    return assessments
      .filter((a) => a.customerId === compareStudentId)
      .sort((a, b) => b.assessedAt.localeCompare(a.assessedAt));
  }, [assessments, compareStudentId]);

  return (
    <div className="studio-module-panel assessments-panel" data-module="assessments">
      <div className="studio-panel-heading">
        <div>
          <span className="auth-eyebrow">COMPOSIÇÃO CORPORAL & BIOIMPEDÂNCIA</span>
          <h2>Avaliações Físicas do Studio RK</h2>
          <p className="live-help-note">
            Protocolos Pollock 3 e 7 dobras, bioimpedância tetrapolar e comparativo histórico individual.
          </p>
        </div>
        <div className="studio-heading-actions">
          <button
            type="button"
            className="secondary-button"
            onClick={() => void loadData()}
            disabled={loading}
            title="Atualizar dados do servidor"
          >
            <RefreshCw size={15} className={loading ? "is-spinning" : ""} />
            <span>Atualizar</span>
          </button>
          <button
            type="button"
            className="secondary-button"
            onClick={() => setShowCompareModal(true)}
            disabled={assessments.length === 0}
          >
            <TrendingUp size={15} />
            <span>Comparar Avaliações</span>
          </button>
          <button
            type="button"
            className="primary-button"
            onClick={() => setShowNewModal(true)}
          >
            <Plus size={15} />
            <span>Nova Avaliação</span>
          </button>
        </div>
      </div>

      {notice && (
        <div className="auth-notice" role="status">
          <CheckCircle2 size={16} /> <span>{notice}</span>
        </div>
      )}
      {loadError && (
        <div className="auth-error" role="alert">
          <AlertCircle size={16} /> <span>{loadError}</span>
        </div>
      )}

      {/* Seletor de Modo: KOVIAN IA vs Protocolos Tradicionais */}
      <div style={{ display: "flex", gap: "10px", marginBottom: "16px" }}>
        <button
          type="button"
          className={`primary-button ${subView === "ai_evolution" ? "" : "secondary-button"}`}
          onClick={() => setSubView("ai_evolution")}
          style={{ display: "flex", alignItems: "center", gap: "6px" }}
        >
          <Brain size={16} />
          <span>KOVIAN IA — Inteligência de Evolução Física</span>
        </button>
        <button
          type="button"
          className={`primary-button ${subView === "assessments" ? "" : "secondary-button"}`}
          onClick={() => setSubView("assessments")}
          style={{ display: "flex", alignItems: "center", gap: "6px" }}
        >
          <ClipboardCheck size={16} />
          <span>Avaliações Físicas & Protocolos Pollock</span>
        </button>
      </div>

      {subView === "ai_evolution" ? (
        <KovianAiEvolutionPanel customers={customers} tenantSlug={tenantSlug} apiOptions={apiOptions} />
      ) : (
        <>
      {/* 4 Cards de Resumo */}
      <div className="live-metrics studio-metrics-grid">
        <article className="studio-kpi-card purple-tint">
          <span><ClipboardCheck size={18} /></span>
          <small>Total de Avaliações</small>
          <strong>{totalAssessments}</strong>
          <p>Registros históricos persistidos</p>
        </article>

        <article className="studio-kpi-card green-tint">
          <span><TrendingUp size={18} /></span>
          <small>Gordura Média</small>
          <strong>{averageBodyFat !== null ? `${averageBodyFat}%` : "—"}</strong>
          <p>{averageBodyFat !== null ? "Média real dos alunos avaliados" : "Sem avaliações registradas"}</p>
        </article>

        <article className="studio-kpi-card amber-tint">
          <span><Calendar size={18} /></span>
          <small>Reavaliações Pendentes</small>
          <strong>{pendingAssessmentsCount}</strong>
          <p>Alunos sem avaliação há mais de 60 dias</p>
        </article>

        <article className="studio-kpi-card blue-tint">
          <span><Scale size={18} /></span>
          <small>Protocolo Principal</small>
          <strong>Pollock 7</strong>
          <p>Dobra cutânea científica e bioimpedância</p>
        </article>
      </div>

      {/* Filtro por Aluno */}
      <div className="studio-filter-row">
        <label>
          Filtrar por aluno:
          <select
            value={selectedCustomerId}
            onChange={(e) => setSelectedCustomerId(e.target.value)}
          >
            <option value="all">Todos os alunos ({assessments.length} avaliações)</option>
            {customers.map((c) => (
              <option key={c.id} value={c.id}>
                {c.fullName}
              </option>
            ))}
          </select>
        </label>
      </div>

      {/* Lista de Avaliações */}
      <section className="live-panel">
        <div className="live-panel-title">
          <h3>Histórico de Avaliações Físicas</h3>
          <span>{filteredAssessments.length} registros</span>
        </div>

        {loading ? (
          <p className="loading-note" role="status">Carregando avaliações físicas do PostgreSQL…</p>
        ) : filteredAssessments.length === 0 ? (
          <div className="live-empty-state">
            <ClipboardCheck size={28} />
            <strong>Nenhuma avaliação registrada no momento</strong>
            <p>Clique em Nova Avaliação para cadastrar as medidas antropométricas do aluno.</p>
          </div>
        ) : (
          <ul className="live-list">
            {filteredAssessments.map((a) => (
              <li key={a.id} className="live-record">
                <div className="live-record-main">
                  <strong>{a.customerName} · {a.assessedAt}</strong>
                  <small>
                    Peso: {a.weightKg} kg
                    {a.heightCm ? ` · Altura: ${a.heightCm} cm` : ""}
                    {a.bmi ? ` · IMC: ${a.bmi}` : ""}
                    {a.bodyFatPct ? ` · % Gordura: ${a.bodyFatPct}%` : ""}
                    {a.muscleMassKg ? ` · Massa Magra: ${a.muscleMassKg} kg` : ""}
                    {a.protocolMethod ? ` · Protocolo: ${a.protocolMethod}` : ""}
                  </small>
                  {a.summaryNotes && <p className="assessment-note-text">{a.summaryNotes}</p>}
                </div>
                <div className="live-row-actions">
                  {a.bodyFatPct ? (
                    <span className="badge-crn-approved">{a.bodyFatPct}% BF</span>
                  ) : (
                    <span className="badge-crn-pending">Medição simples</span>
                  )}
                </div>
              </li>
            ))}
          </ul>
        )}
      </section>

      {/* Modal Nova Avaliação */}
      {showNewModal && (
        <div className="live-modal-backdrop">
          <section className="live-modal" role="dialog" aria-modal="true" aria-labelledby="new-eval-title">
            <div className="live-panel-title">
              <h2 id="new-eval-title">Registrar Avaliação Física</h2>
            </div>

            {formError && (
              <div className="auth-error" role="alert" style={{ marginBottom: "12px" }}>
                <AlertCircle size={16} /> <span>{formError}</span>
              </div>
            )}

            <form className="live-inline-form" onSubmit={handleCreateAssessment}>
              <label>
                Aluno
                <select
                  required
                  value={formCustomerId}
                  onChange={(e) => setFormCustomerId(e.target.value)}
                >
                  <option value="">Selecione o aluno…</option>
                  {customers.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.fullName}
                    </option>
                  ))}
                </select>
              </label>

              <div className="live-form-pair">
                <label>
                  Protocolo
                  <select
                    value={formProtocol}
                    onChange={(e) => setFormProtocol(e.target.value as AssessmentProtocol)}
                  >
                    <option value="POLLOCK_7">Pollock 7 Dobras</option>
                    <option value="POLLOCK_3">Pollock 3 Dobras</option>
                    <option value="BIOIMPEDANCE">Bioimpedância</option>
                  </select>
                </label>
                <label>
                  Sexo Biológico (Fórmula Pollock)
                  <select
                    value={formSex}
                    onChange={(e) => setFormSex(e.target.value as "MALE" | "FEMALE")}
                  >
                    <option value="MALE">Masculino</option>
                    <option value="FEMALE">Feminino</option>
                  </select>
                </label>
              </div>

              <div className="live-form-pair">
                <label>
                  Idade (anos)
                  <input
                    type="number"
                    min={10}
                    max={100}
                    value={formAge}
                    onChange={(e) => setFormAge(e.target.value)}
                    placeholder="Ex.: 30"
                  />
                </label>
                <label>
                  Peso corporal (kg) *
                  <input
                    required
                    type="number"
                    step="0.1"
                    min={25}
                    max={350}
                    value={formWeight}
                    onChange={(e) => setFormWeight(e.target.value)}
                    placeholder="Ex.: 75.5"
                  />
                </label>
              </div>

              <div className="live-form-pair">
                <label>
                  Estatura (cm)
                  <input
                    type="number"
                    step="0.5"
                    min={100}
                    max={250}
                    value={formHeight}
                    onChange={(e) => setFormHeight(e.target.value)}
                    placeholder="Ex.: 175"
                  />
                </label>
                {formProtocol === "BIOIMPEDANCE" ? (
                  <label>
                    Percentual de gordura informado (% BF)
                    <input
                      type="number"
                      step="0.1"
                      min={3}
                      max={65}
                      value={formDirectFat}
                      onChange={(e) => setFormDirectFat(e.target.value)}
                      placeholder="Ex.: 16.5"
                    />
                  </label>
                ) : (
                  <label>
                    IMC Calculado
                    <input
                      type="text"
                      disabled
                      value={computedMetrics.bmi ? `${computedMetrics.bmi} kg/m²` : "Aguardando altura e peso"}
                    />
                  </label>
                )}
              </div>

              {/* Dobras cutâneas para Pollock 7 */}
              {formProtocol === "POLLOCK_7" && (
                <div style={{ marginTop: "10px", padding: "12px", background: "rgba(124, 58, 237, 0.05)", borderRadius: "8px" }}>
                  <small style={{ fontWeight: 700, color: "var(--accent-purple, #7C3AED)", display: "block", marginBottom: "8px" }}>
                    Dobras Cutâneas Pollock 7 (mm)
                  </small>
                  <div className="live-form-pair">
                    <label>Peitoral (mm)<input type="number" step="0.5" value={foldChest} onChange={(e) => setFoldChest(e.target.value)} placeholder="0" /></label>
                    <label>Axilar média (mm)<input type="number" step="0.5" value={foldAxillary} onChange={(e) => setFoldAxillary(e.target.value)} placeholder="0" /></label>
                  </div>
                  <div className="live-form-pair">
                    <label>Tríceps (mm)<input type="number" step="0.5" value={foldTriceps} onChange={(e) => setFoldTriceps(e.target.value)} placeholder="0" /></label>
                    <label>Subescapular (mm)<input type="number" step="0.5" value={foldSubscapular} onChange={(e) => setFoldSubscapular(e.target.value)} placeholder="0" /></label>
                  </div>
                  <div className="live-form-pair">
                    <label>Abdômen (mm)<input type="number" step="0.5" value={foldAbdomen} onChange={(e) => setFoldAbdomen(e.target.value)} placeholder="0" /></label>
                    <label>Suprailíaca (mm)<input type="number" step="0.5" value={foldSuprailiac} onChange={(e) => setFoldSuprailiac(e.target.value)} placeholder="0" /></label>
                  </div>
                  <label>Coxa (mm)<input type="number" step="0.5" value={foldThigh} onChange={(e) => setFoldThigh(e.target.value)} placeholder="0" /></label>
                </div>
              )}

              {/* Dobras cutâneas para Pollock 3 */}
              {formProtocol === "POLLOCK_3" && (
                <div style={{ marginTop: "10px", padding: "12px", background: "rgba(124, 58, 237, 0.05)", borderRadius: "8px" }}>
                  <small style={{ fontWeight: 700, color: "var(--accent-purple, #7C3AED)", display: "block", marginBottom: "8px" }}>
                    Dobras Cutâneas Pollock 3 ({formSex === "MALE" ? "Peitoral, Abdômen, Coxa" : "Tríceps, Suprailíaca, Coxa"})
                  </small>
                  {formSex === "MALE" ? (
                    <div className="live-form-pair">
                      <label>Peitoral (mm)<input type="number" step="0.5" value={foldChest} onChange={(e) => setFoldChest(e.target.value)} placeholder="0" /></label>
                      <label>Abdômen (mm)<input type="number" step="0.5" value={foldAbdomen} onChange={(e) => setFoldAbdomen(e.target.value)} placeholder="0" /></label>
                    </div>
                  ) : (
                    <div className="live-form-pair">
                      <label>Tríceps (mm)<input type="number" step="0.5" value={foldTriceps} onChange={(e) => setFoldTriceps(e.target.value)} placeholder="0" /></label>
                      <label>Suprailíaca (mm)<input type="number" step="0.5" value={foldSuprailiac} onChange={(e) => setFoldSuprailiac(e.target.value)} placeholder="0" /></label>
                    </div>
                  )}
                  <label>Coxa (mm)<input type="number" step="0.5" value={foldThigh} onChange={(e) => setFoldThigh(e.target.value)} placeholder="0" /></label>
                </div>
              )}

              {/* Resultado prévio calculado */}
              {computedMetrics.bodyFatPct && (
                <div style={{ padding: "10px 14px", background: "rgba(16, 185, 129, 0.1)", borderRadius: "8px", border: "1px solid rgba(16, 185, 129, 0.2)", margin: "10px 0" }}>
                  <strong style={{ color: "#10B981", display: "block" }}>
                    Resultado Estimado: {computedMetrics.bodyFatPct}% de Gordura Corporal
                  </strong>
                  <small style={{ color: "#9CA3AF" }}>
                    Massa Livre de Gordura (Massa Magra): {computedMetrics.muscleMassKg} kg · Equação oficial Siri / Jackson & Pollock
                  </small>
                </div>
              )}

              {/* Perimetria */}
              <div className="live-form-pair">
                <label>Cintura (cm)<input type="number" step="0.5" value={formWaist} onChange={(e) => setFormWaist(e.target.value)} placeholder="Ex.: 82" /></label>
                <label>Quadril (cm)<input type="number" step="0.5" value={formHip} onChange={(e) => setFormHip(e.target.value)} placeholder="Ex.: 98" /></label>
              </div>

              <label>
                Laudo Técnico e Observações
                <textarea
                  rows={3}
                  value={formNotes}
                  onChange={(e) => setFormNotes(e.target.value)}
                  placeholder="Ex.: Aluno apresentou melhora na mobilidade torácica e evolução favorável da massa magra."
                />
              </label>

              <div className="live-modal-actions">
                <button
                  type="button"
                  className="secondary-button"
                  onClick={() => setShowNewModal(false)}
                  disabled={saving}
                >
                  Cancelar
                </button>
                <button type="submit" className="primary-button" disabled={saving}>
                  {saving ? "Salvando no PostgreSQL…" : "Salvar Avaliação"}
                </button>
              </div>
            </form>
          </section>
        </div>
      )}

      {/* Modal Comparativo Real */}
      {showCompareModal && (
        <div className="live-modal-backdrop">
          <section className="live-modal" role="dialog" aria-modal="true" aria-labelledby="compare-eval-title">
            <div className="live-panel-title">
              <h2 id="compare-eval-title">Comparativo de Evolução</h2>
              <button
                type="button"
                className="secondary-button"
                onClick={() => setShowCompareModal(false)}
              >
                Fechar
              </button>
            </div>

            <div style={{ marginBottom: "16px" }}>
              <label>
                Selecione o aluno para comparar histórico:
                <select
                  value={compareStudentId}
                  onChange={(e) => setCompareStudentId(e.target.value)}
                >
                  {customers.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.fullName}
                    </option>
                  ))}
                </select>
              </label>
            </div>

            {studentAssessmentsForCompare.length < 2 ? (
              <div className="live-empty-state">
                <Info size={28} />
                <strong>Histórico insuficiente para comparação</strong>
                <p>
                  O aluno selecionado possui {studentAssessmentsForCompare.length} avaliação registrada.
                  São necessárias pelo menos duas avaliações para traçar a evolução física real.
                </p>
              </div>
            ) : (
              (() => {
                const recent = studentAssessmentsForCompare[0];
                const previous = studentAssessmentsForCompare[1];
                const deltaWeight = Math.round((recent.weightKg - previous.weightKg) * 10) / 10;
                const deltaBf =
                  recent.bodyFatPct != null && previous.bodyFatPct != null
                    ? Math.round((recent.bodyFatPct - previous.bodyFatPct) * 10) / 10
                    : null;
                const deltaMm =
                  recent.muscleMassKg != null && previous.muscleMassKg != null
                    ? Math.round((recent.muscleMassKg - previous.muscleMassKg) * 10) / 10
                    : null;

                return (
                  <div>
                    <div className="compare-grid">
                      <article className="compare-card">
                        <h4>Avaliação Anterior ({previous.assessedAt})</h4>
                        <ul>
                          <li>Peso: <strong>{previous.weightKg} kg</strong></li>
                          {previous.bodyFatPct ? <li>Gordura: <strong>{previous.bodyFatPct}%</strong></li> : null}
                          {previous.muscleMassKg ? <li>Massa Magra: <strong>{previous.muscleMassKg} kg</strong></li> : null}
                          {previous.bmi ? <li>IMC: <strong>{previous.bmi}</strong></li> : null}
                        </ul>
                      </article>

                      <div className="compare-arrow" aria-hidden="true">
                        <ArrowRight size={24} />
                      </div>

                      <article className="compare-card compare-card-highlight">
                        <h4>Avaliação Recente ({recent.assessedAt})</h4>
                        <ul>
                          <li>
                            Peso: <strong>{recent.weightKg} kg</strong>{" "}
                            <span className={deltaWeight <= 0 ? "trend-green" : "trend-red"}>
                              ({deltaWeight > 0 ? `+${deltaWeight}` : deltaWeight} kg)
                            </span>
                          </li>
                          {recent.bodyFatPct ? (
                            <li>
                              Gordura: <strong>{recent.bodyFatPct}%</strong>{" "}
                              {deltaBf !== null ? (
                                <span className={deltaBf <= 0 ? "trend-green" : "trend-red"}>
                                  ({deltaBf > 0 ? `+${deltaBf}` : deltaBf}%)
                                </span>
                              ) : null}
                            </li>
                          ) : null}
                          {recent.muscleMassKg ? (
                            <li>
                              Massa Magra: <strong>{recent.muscleMassKg} kg</strong>{" "}
                              {deltaMm !== null ? (
                                <span className={deltaMm >= 0 ? "trend-green" : "trend-red"}>
                                  ({deltaMm > 0 ? `+${deltaMm}` : deltaMm} kg)
                                </span>
                              ) : null}
                            </li>
                          ) : null}
                        </ul>
                      </article>
                    </div>

                    <p className="compare-conclusion">
                      <CheckCircle2 size={16} className="icon-green" /> Conclusão técnica:{" "}
                      {deltaBf !== null && deltaBf < 0
                        ? "Evolução favorável com redução de percentual de gordura corporal."
                        : deltaMm !== null && deltaMm > 0
                        ? "Evolução favorável com ganho de massa livre de gordura."
                        : "Acompanhamento em andamento. Manter rotina de treinos e controle nutricional."}
                    </p>
                  </div>
                );
              })()
            )}
          </section>
        </div>
      )}
      </>
      )}
    </div>
  );
};
