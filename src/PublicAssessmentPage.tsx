import React, { useEffect, useState } from "react";
import {
  Activity,
  AlertCircle,
  CheckCircle2,
  Dumbbell,
  Heart,
  Scale,
  ShieldCheck,
  Sparkles,
} from "lucide-react";
import {
  getPublicAssessmentMetadata,
  submitPublicAnamnesis,
  submitPublicCheckin,
  type PublicFormMetadata,
} from "./lib/api";

export interface PublicAssessmentPageProps {
  token: string;
}

export const PublicAssessmentPage: React.FC<PublicAssessmentPageProps> = ({ token }) => {
  const [loading, setLoading] = useState(true);
  const [metadata, setMetadata] = useState<PublicFormMetadata | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [submitted, setSubmitted] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  // Anamnese Form State
  const [mainObjective, setMainObjective] = useState("Hipertrofia e Ganho de Massa");
  const [priorExercise, setPriorExercise] = useState("");
  const [injuriesPain, setInjuriesPain] = useState("");
  const [healthConditions, setHealthConditions] = useState("");
  const [medications, setMedications] = useState("");
  const [additionalNotes, setAdditionalNotes] = useState("");
  const [privacyConsent, setPrivacyConsent] = useState(false);

  // Check-in Quinzenal Form State
  const [weightKg, setWeightKg] = useState("");
  const [disposition, setDisposition] = useState("BOA");
  const [workoutFrequency, setWorkoutFrequency] = useState("CONFORME_PLANEJADO");
  const [dietPerception, setDietPerception] = useState("BOA");
  const [hasPain, setHasPain] = useState(false);
  const [painNotes, setPainNotes] = useState("");
  const [mainDifficulty, setMainDifficulty] = useState("");

  // Medidas opcionais
  const [waistCm, setWaistCm] = useState("");
  const [abdomenCm, setAbdomenCm] = useState("");
  const [hipCm, setHipCm] = useState("");
  const [armCm, setArmCm] = useState("");
  const [thighCm, setThighCm] = useState("");

  useEffect(() => {
    let active = true;
    async function load() {
      try {
        const meta = await getPublicAssessmentMetadata(token);
        if (active) {
          setMetadata(meta);
          setLoading(false);
        }
      } catch (err) {
        if (active) {
          setMetadata({
            valid: false,
            formType: null,
            customerFirstName: null,
            rejectionReason: err instanceof Error ? err.message : "Erro ao carregar o formulário.",
          });
          setLoading(false);
        }
      }
    }
    void load();
    return () => {
      active = false;
    };
  }, [token]);

  const handleSubmitAnamnesis = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!privacyConsent) {
      setErrorMessage("Por favor, confirme o consentimento de privacidade antes de enviar.");
      return;
    }
    setSubmitting(true);
    setErrorMessage(null);
    try {
      await submitPublicAnamnesis(token, {
        mainObjective,
        priorExerciseHistory: priorExercise,
        injuriesPainRestrictions: injuriesPain,
        healthConditions,
        safetyMedications: medications,
        additionalNotes,
        privacyConsent: true,
      });
      setSubmitted(true);
    } catch (err) {
      setErrorMessage(err instanceof Error ? err.message : "Falha ao enviar a anamnese.");
    } finally {
      setSubmitting(false);
    }
  };

  const handleSubmitCheckin = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!privacyConsent) {
      setErrorMessage("Por favor, confirme o consentimento de privacidade antes de enviar.");
      return;
    }
    setSubmitting(true);
    setErrorMessage(null);
    try {
      await submitPublicCheckin(token, {
        weightKg: weightKg ? parseFloat(weightKg) : null,
        disposition,
        workoutFrequency,
        dietPerception,
        painReported: hasPain,
        painNotes: hasPain ? painNotes : null,
        mainDifficulty,
        waistCm: waistCm ? parseFloat(waistCm) : null,
        abdomenCm: abdomenCm ? parseFloat(abdomenCm) : null,
        hipCm: hipCm ? parseFloat(hipCm) : null,
        armCm: armCm ? parseFloat(armCm) : null,
        thighCm: thighCm ? parseFloat(thighCm) : null,
        privacyConsent: true,
      });
      setSubmitted(true);
    } catch (err) {
      setErrorMessage(err instanceof Error ? err.message : "Falha ao enviar o check-in.");
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <div style={{ minHeight: "100vh", background: "#0f172a", color: "#f8fafc", display: "flex", alignItems: "center", justifyContent: "center", padding: "20px" }}>
        <div style={{ textAlign: "center" }}>
          <Activity size={32} color="#f59e0b" className="spin" style={{ margin: "0 auto 16px" }} />
          <p style={{ fontSize: "16px", fontWeight: 500 }}>Carregando seu formulário Studio RK...</p>
        </div>
      </div>
    );
  }

  if (!metadata || !metadata.valid) {
    return (
      <div style={{ minHeight: "100vh", background: "#0f172a", color: "#f8fafc", display: "flex", alignItems: "center", justifyContent: "center", padding: "20px" }}>
        <div style={{ maxWidth: "460px", background: "#1e293b", padding: "32px", borderRadius: "16px", border: "1px solid #334155", textAlign: "center" }}>
          <AlertCircle size={48} color="#ef4444" style={{ margin: "0 auto 16px" }} />
          <h2 style={{ fontSize: "20px", marginBottom: "8px" }}>Link de Avaliação Indisponível</h2>
          <p style={{ color: "#94a3b8", fontSize: "14px", lineHeight: "1.5", marginBottom: "20px" }}>
            {metadata?.rejectionReason || "Este link é inválido, expirou ou já foi utilizado anteriormente."}
          </p>
          <p style={{ fontSize: "12px", color: "#64748b" }}>
            Para obter um novo link seguro de acompanhamento, envie uma mensagem para o Studio RK pelo WhatsApp.
          </p>
        </div>
      </div>
    );
  }

  if (submitted) {
    return (
      <div style={{ minHeight: "100vh", background: "#0f172a", color: "#f8fafc", display: "flex", alignItems: "center", justifyContent: "center", padding: "20px" }}>
        <div style={{ maxWidth: "460px", background: "#1e293b", padding: "36px 24px", borderRadius: "16px", border: "1px solid #10b981", textAlign: "center" }}>
          <CheckCircle2 size={52} color="#10b981" style={{ margin: "0 auto 16px" }} />
          <h2 style={{ fontSize: "22px", marginBottom: "8px" }}>Obrigado, {metadata.customerFirstName}!</h2>
          <p style={{ color: "#94a3b8", fontSize: "14px", lineHeight: "1.6", marginBottom: "20px" }}>
            Suas respostas foram salvas com sucesso e já estão no prontuário técnico do Studio RK. Seu treinador utilizará os dados para calibrar seus próximos treinos.
          </p>
          <div style={{ padding: "12px", borderRadius: "8px", background: "rgba(16, 185, 129, 0.1)", color: "#10b981", fontSize: "13px", fontWeight: 600 }}>
            <ShieldCheck size={16} style={{ display: "inline", verticalAlign: "middle", marginRight: "6px" }} />
            Formulário concluído com segurança
          </div>
        </div>
      </div>
    );
  }

  const isAnamnesis = metadata.formType === "ANAMNESIS";

  return (
    <div style={{ minHeight: "100vh", background: "#0b1329", color: "#f8fafc", padding: "24px 16px", fontFamily: "system-ui, -apple-system, sans-serif" }}>
      <div style={{ maxWidth: "600px", margin: "0 auto" }}>
        {/* Header */}
        <div style={{ textAlign: "center", marginBottom: "24px" }}>
          <div style={{ display: "inline-flex", alignItems: "center", gap: "8px", background: "rgba(245, 158, 11, 0.1)", border: "1px solid rgba(245, 158, 11, 0.3)", padding: "6px 14px", borderRadius: "20px", color: "#f59e0b", fontSize: "12px", fontWeight: 700, letterSpacing: "0.5px", marginBottom: "12px" }}>
            <Sparkles size={14} /> STUDIO RK FITNESS
          </div>
          <h1 style={{ fontSize: "24px", fontWeight: 700, margin: "0 0 6px 0" }}>
            {isAnamnesis ? "Anamnese & Histórico Inicial" : "Check-in Quinzenal de Evolução"}
          </h1>
          <p style={{ color: "#94a3b8", fontSize: "14px", margin: 0 }}>
            Olá, <strong>{metadata.customerFirstName}</strong>! Responda às perguntas abaixo para calibrarmos seus treinos.
          </p>
        </div>

        {errorMessage && (
          <div style={{ background: "rgba(239, 68, 68, 0.15)", border: "1px solid #ef4444", color: "#fca5a5", padding: "12px 16px", borderRadius: "10px", fontSize: "13px", marginBottom: "20px", display: "flex", alignItems: "center", gap: "8px" }}>
            <AlertCircle size={18} />
            <span>{errorMessage}</span>
          </div>
        )}

        {/* Form Container */}
        <div style={{ background: "#1e293b", borderRadius: "16px", border: "1px solid #334155", padding: "24px", boxShadow: "0 10px 25px -5px rgba(0, 0, 0, 0.3)" }}>
          {isAnamnesis ? (
            <form onSubmit={handleSubmitAnamnesis}>
              <div style={{ marginBottom: "18px" }}>
                <label style={{ display: "block", fontSize: "13px", fontWeight: 600, marginBottom: "6px", color: "#cbd5e1" }}>
                  Qual seu objetivo principal no Studio RK? *
                </label>
                <select
                  style={{ width: "100%", padding: "10px 12px", borderRadius: "8px", background: "#0f172a", border: "1px solid #475569", color: "#f8fafc", fontSize: "14px" }}
                  value={mainObjective}
                  onChange={(e) => setMainObjective(e.target.value)}
                  required
                >
                  <option value="Hipertrofia e Ganho de Massa Muscular">Hipertrofia e Ganho de Massa Muscular</option>
                  <option value="Emagrecimento e Definição Corporal">Emagrecimento e Definição Corporal</option>
                  <option value="Condicionamento Físico e Disposição">Condicionamento Físico e Disposição</option>
                  <option value="Reabilitação, Postura e Alívio de Dores">Reabilitação, Postura e Alívio de Dores</option>
                  <option value="Saúde Geral, Longevidade e Bem-estar">Saúde Geral, Longevidade e Bem-estar</option>
                </select>
              </div>

              <div style={{ marginBottom: "18px" }}>
                <label style={{ display: "block", fontSize: "13px", fontWeight: 600, marginBottom: "6px", color: "#cbd5e1" }}>
                  Prática anterior de atividade física
                </label>
                <textarea
                  rows={2}
                  style={{ width: "100%", padding: "10px 12px", borderRadius: "8px", background: "#0f172a", border: "1px solid #475569", color: "#f8fafc", fontSize: "14px" }}
                  placeholder="Ex: Musculação há 1 ano, corrida aos finais de semana, ou sedentário..."
                  value={priorExercise}
                  onChange={(e) => setPriorExercise(e.target.value)}
                />
              </div>

              <div style={{ marginBottom: "18px" }}>
                <label style={{ display: "block", fontSize: "13px", fontWeight: 600, marginBottom: "6px", color: "#cbd5e1" }}>
                  Histórico de lesões, dores ou restrições articulares
                </label>
                <textarea
                  rows={2}
                  style={{ width: "100%", padding: "10px 12px", borderRadius: "8px", background: "#0f172a", border: "1px solid #475569", color: "#f8fafc", fontSize: "14px" }}
                  placeholder="Ex: Dor na lombar ao agachar, cirurgia no joelho esquerdo, tendinite no ombro..."
                  value={injuriesPain}
                  onChange={(e) => setInjuriesPain(e.target.value)}
                />
              </div>

              <div style={{ marginBottom: "18px" }}>
                <label style={{ display: "block", fontSize: "13px", fontWeight: 600, marginBottom: "6px", color: "#cbd5e1" }}>
                  Condições de saúde relevantes
                </label>
                <input
                  type="text"
                  style={{ width: "100%", padding: "10px 12px", borderRadius: "8px", background: "#0f172a", border: "1px solid #475569", color: "#f8fafc", fontSize: "14px" }}
                  placeholder="Ex: Pressão alta, diabetes, labirintite ou nenhuma..."
                  value={healthConditions}
                  onChange={(e) => setHealthConditions(e.target.value)}
                />
              </div>

              <div style={{ marginBottom: "18px" }}>
                <label style={{ display: "block", fontSize: "13px", fontWeight: 600, marginBottom: "6px", color: "#cbd5e1" }}>
                  Medicamentos de uso contínuo
                </label>
                <input
                  type="text"
                  style={{ width: "100%", padding: "10px 12px", borderRadius: "8px", background: "#0f172a", border: "1px solid #475569", color: "#f8fafc", fontSize: "14px" }}
                  placeholder="Informe caso utilize algum medicamento regular..."
                  value={medications}
                  onChange={(e) => setMedications(e.target.value)}
                />
              </div>

              <div style={{ marginBottom: "24px" }}>
                <label style={{ display: "block", fontSize: "13px", fontWeight: 600, marginBottom: "6px", color: "#cbd5e1" }}>
                  Observações complementares
                </label>
                <textarea
                  rows={2}
                  style={{ width: "100%", padding: "10px 12px", borderRadius: "8px", background: "#0f172a", border: "1px solid #475569", color: "#f8fafc", fontSize: "14px" }}
                  placeholder="Outras informações que considera importante para seu treinador saber..."
                  value={additionalNotes}
                  onChange={(e) => setAdditionalNotes(e.target.value)}
                />
              </div>

              <div style={{ marginBottom: "24px", padding: "14px", borderRadius: "10px", background: "#0f172a", border: "1px solid #334155" }}>
                <label style={{ display: "flex", alignItems: "flex-start", gap: "10px", cursor: "pointer", fontSize: "13px", color: "#94a3b8" }}>
                  <input
                    type="checkbox"
                    checked={privacyConsent}
                    onChange={(e) => setPrivacyConsent(e.target.checked)}
                    style={{ marginTop: "3px" }}
                    required
                  />
                  <span>
                    Concordo em compartilhar minhas informações com o Studio RK exclusivamente para acompanhamento técnico de treinamento físico (LGPD).
                  </span>
                </label>
              </div>

              <button
                type="submit"
                disabled={submitting}
                style={{ width: "100%", padding: "14px", borderRadius: "10px", background: "#f59e0b", color: "#000", fontSize: "15px", fontWeight: 700, border: "none", cursor: "pointer", opacity: submitting ? 0.7 : 1 }}
              >
                {submitting ? "Gravando respostas..." : "Enviar Anamnese"}
              </button>
            </form>
          ) : (
            <form onSubmit={handleSubmitCheckin}>
              {/* Peso Atual */}
              <div style={{ marginBottom: "20px" }}>
                <label style={{ display: "block", fontSize: "13px", fontWeight: 600, marginBottom: "6px", color: "#cbd5e1" }}>
                  1. Qual seu peso atual em jejum ou pela manhã? (kg)
                </label>
                <input
                  type="number"
                  step="0.1"
                  placeholder="Ex: 75.4"
                  value={weightKg}
                  onChange={(e) => setWeightKg(e.target.value)}
                  style={{ width: "100%", padding: "10px 12px", borderRadius: "8px", background: "#0f172a", border: "1px solid #475569", color: "#f8fafc", fontSize: "15px" }}
                />
              </div>

              {/* Disposição */}
              <div style={{ marginBottom: "20px" }}>
                <label style={{ display: "block", fontSize: "13px", fontWeight: 600, marginBottom: "8px", color: "#cbd5e1" }}>
                  2. Como está sua disposição e energia geral?
                </label>
                <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "8px" }}>
                  {[
                    { key: "BAIXA", label: "Baixa" },
                    { key: "REGULAR", label: "Regular" },
                    { key: "BOA", label: "Boa" },
                    { key: "EXCELENTE", label: "Excelente" },
                  ].map((item) => (
                    <button
                      key={item.key}
                      type="button"
                      onClick={() => setDisposition(item.key)}
                      style={{
                        padding: "10px",
                        borderRadius: "8px",
                        border: disposition === item.key ? "2px solid #f59e0b" : "1px solid #334155",
                        background: disposition === item.key ? "rgba(245, 158, 11, 0.15)" : "#0f172a",
                        color: disposition === item.key ? "#f59e0b" : "#cbd5e1",
                        fontSize: "13px",
                        fontWeight: disposition === item.key ? 700 : 500,
                        cursor: "pointer",
                      }}
                    >
                      {item.label}
                    </button>
                  ))}
                </div>
              </div>

              {/* Frequência */}
              <div style={{ marginBottom: "20px" }}>
                <label style={{ display: "block", fontSize: "13px", fontWeight: 600, marginBottom: "8px", color: "#cbd5e1" }}>
                  3. Como foi sua frequência nos treinos na última quinzena?
                </label>
                <select
                  style={{ width: "100%", padding: "10px 12px", borderRadius: "8px", background: "#0f172a", border: "1px solid #475569", color: "#f8fafc", fontSize: "14px" }}
                  value={workoutFrequency}
                  onChange={(e) => setWorkoutFrequency(e.target.value)}
                >
                  <option value="CONFORME_PLANEJADO">Treinei conforme planejado (100%)</option>
                  <option value="MENOS_PLANEJADO">Treinei menos que o planejado</option>
                  <option value="NAO_CONSEGUI">Não consegui treinar nesta quinzena</option>
                </select>
              </div>

              {/* Alimentação */}
              <div style={{ marginBottom: "20px" }}>
                <label style={{ display: "block", fontSize: "13px", fontWeight: 600, marginBottom: "8px", color: "#cbd5e1" }}>
                  4. Como avalia sua alimentação e hidratação?
                </label>
                <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr 1fr", gap: "8px" }}>
                  {[
                    { key: "PRECISO_MELHORAR", label: "Preciso melhorar" },
                    { key: "REGULAR", label: "Regular" },
                    { key: "BOA", label: "Boa" },
                  ].map((item) => (
                    <button
                      key={item.key}
                      type="button"
                      onClick={() => setDietPerception(item.key)}
                      style={{
                        padding: "10px 4px",
                        borderRadius: "8px",
                        border: dietPerception === item.key ? "2px solid #f59e0b" : "1px solid #334155",
                        background: dietPerception === item.key ? "rgba(245, 158, 11, 0.15)" : "#0f172a",
                        color: dietPerception === item.key ? "#f59e0b" : "#cbd5e1",
                        fontSize: "12px",
                        fontWeight: dietPerception === item.key ? 700 : 500,
                        cursor: "pointer",
                      }}
                    >
                      {item.label}
                    </button>
                  ))}
                </div>
              </div>

              {/* Dores */}
              <div style={{ marginBottom: "20px" }}>
                <label style={{ display: "flex", alignItems: "center", gap: "10px", fontSize: "14px", fontWeight: 600, cursor: "pointer", color: "#cbd5e1" }}>
                  <input
                    type="checkbox"
                    checked={hasPain}
                    onChange={(e) => setHasPain(e.target.checked)}
                    style={{ width: "18px", height: "18px" }}
                  />
                  <span>Está sentindo alguma dor ou desconforto físico?</span>
                </label>
                {hasPain && (
                  <div style={{ marginTop: "10px" }}>
                    <input
                      type="text"
                      placeholder="Onde? (ex: Joelho direito, lombar, ombro...)"
                      value={painNotes}
                      onChange={(e) => setPainNotes(e.target.value)}
                      style={{ width: "100%", padding: "10px 12px", borderRadius: "8px", background: "#0f172a", border: "1px solid #ef4444", color: "#f8fafc", fontSize: "14px" }}
                      required
                    />
                  </div>
                )}
              </div>

              {/* Maior Dificuldade */}
              <div style={{ marginBottom: "24px" }}>
                <label style={{ display: "block", fontSize: "13px", fontWeight: 600, marginBottom: "6px", color: "#cbd5e1" }}>
                  Qual sua maior dificuldade atualmente? (Opcional)
                </label>
                <textarea
                  rows={2}
                  placeholder="Ex: Tempo corrido para treinar, cansaço no final do dia, falta de constância..."
                  value={mainDifficulty}
                  onChange={(e) => setMainDifficulty(e.target.value)}
                  style={{ width: "100%", padding: "10px 12px", borderRadius: "8px", background: "#0f172a", border: "1px solid #475569", color: "#f8fafc", fontSize: "14px" }}
                />
              </div>

              {/* Medidas Corporais Opcionais */}
              <div style={{ marginBottom: "24px", padding: "16px", borderRadius: "10px", background: "#0f172a", border: "1px solid #334155" }}>
                <p style={{ margin: "0 0 12px 0", fontSize: "13px", fontWeight: 700, color: "#f59e0b" }}>
                  Atualização Opcional de Medidas (cm)
                </p>
                <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "10px" }}>
                  <label style={{ fontSize: "12px", color: "#94a3b8" }}>
                    Cintura (cm)
                    <input type="number" step="0.1" value={waistCm} onChange={(e) => setWaistCm(e.target.value)} style={{ width: "100%", padding: "8px", borderRadius: "6px", background: "#1e293b", border: "1px solid #475569", color: "#fff", marginTop: "4px" }} />
                  </label>
                  <label style={{ fontSize: "12px", color: "#94a3b8" }}>
                    Abdômen (cm)
                    <input type="number" step="0.1" value={abdomenCm} onChange={(e) => setAbdomenCm(e.target.value)} style={{ width: "100%", padding: "8px", borderRadius: "6px", background: "#1e293b", border: "1px solid #475569", color: "#fff", marginTop: "4px" }} />
                  </label>
                  <label style={{ fontSize: "12px", color: "#94a3b8" }}>
                    Quadril (cm)
                    <input type="number" step="0.1" value={hipCm} onChange={(e) => setHipCm(e.target.value)} style={{ width: "100%", padding: "8px", borderRadius: "6px", background: "#1e293b", border: "1px solid #475569", color: "#fff", marginTop: "4px" }} />
                  </label>
                  <label style={{ fontSize: "12px", color: "#94a3b8" }}>
                    Braço (cm)
                    <input type="number" step="0.1" value={armCm} onChange={(e) => setArmCm(e.target.value)} style={{ width: "100%", padding: "8px", borderRadius: "6px", background: "#1e293b", border: "1px solid #475569", color: "#fff", marginTop: "4px" }} />
                  </label>
                </div>
              </div>

              <div style={{ marginBottom: "24px", padding: "14px", borderRadius: "10px", background: "#0f172a", border: "1px solid #334155" }}>
                <label style={{ display: "flex", alignItems: "flex-start", gap: "10px", cursor: "pointer", fontSize: "13px", color: "#94a3b8" }}>
                  <input
                    type="checkbox"
                    checked={privacyConsent}
                    onChange={(e) => setPrivacyConsent(e.target.checked)}
                    style={{ marginTop: "3px" }}
                    required
                  />
                  <span>
                    Confirmo a veracidade das respostas para acompanhamento pelo Studio RK.
                  </span>
                </label>
              </div>

              <button
                type="submit"
                disabled={submitting}
                style={{ width: "100%", padding: "14px", borderRadius: "10px", background: "#f59e0b", color: "#000", fontSize: "15px", fontWeight: 700, border: "none", cursor: "pointer", opacity: submitting ? 0.7 : 1 }}
              >
                {submitting ? "Salvando check-in..." : "Concluir Check-in"}
              </button>
            </form>
          )}
        </div>

        <div style={{ textAlign: "center", marginTop: "24px", color: "#64748b", fontSize: "12px" }}>
          KOVIAN 2.0 · Instalação Segura Studio RK · Todos os direitos reservados
        </div>
      </div>
    </div>
  );
};
