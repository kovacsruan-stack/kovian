import React, { useState } from "react";
import { Building2, ShieldCheck, Phone, Clock, ArrowRight, AlertTriangle, Loader2, Globe } from "lucide-react";
import { KovianLogo } from "./KovianLogo";
import { provisionWorkspace, type ApiClientOptions, type CreateWorkspaceRequest, type ProvisionedWorkspace } from "../lib/api";
import { createSecureIdempotencyKey } from "../lib/secure-id";

interface FirstAccessWizardProps {
  apiOptions: ApiClientOptions;
  onSuccess: (workspace: ProvisionedWorkspace) => void;
}

export function FirstAccessWizard({ apiOptions, onSuccess }: FirstAccessWizardProps) {
  const [businessName, setBusinessName] = useState("Studio RK");
  const [businessType, setBusinessType] = useState<CreateWorkspaceRequest["businessType"]>("FITNESS");
  const [timezone, setTimezone] = useState("America/Sao_Paulo");
  const [phone, setPhone] = useState("");
  const [website, setWebsite] = useState("");

  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [idempotencyKey] = useState(() => createSecureIdempotencyKey());

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!businessName.trim()) {
      setError("O nome do negócio é obrigatório.");
      return;
    }

    setSaving(true);
    setError(null);

    try {
      const payload: CreateWorkspaceRequest = {
        businessName: businessName.trim(),
        businessType,
        timezone: timezone.trim() || "America/Sao_Paulo",
        phone: phone.trim() || undefined,
        website: website.trim() || undefined,
        idempotencyKey,
      };

      const result = await provisionWorkspace(apiOptions, payload);
      onSuccess(result);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : "Não foi possível concluir o primeiro acesso. Verifique a conexão com o banco local e tente novamente."
      );
    } finally {
      setSaving(false);
    }
  };

  return (
    <div
      style={{
        minHeight: "100vh",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        backgroundColor: "#0f172a",
        padding: "2rem 1rem",
        fontFamily: "Inter, system-ui, -apple-system, sans-serif",
      }}
    >
      <div
        style={{
          width: "100%",
          maxWidth: "580px",
          background: "#ffffff",
          borderRadius: "16px",
          boxShadow: "0 25px 50px -12px rgba(0, 0, 0, 0.4)",
          overflow: "hidden",
        }}
      >
        {/* Header Bar */}
        <div
          style={{
            background: "linear-gradient(135deg, #008F78 0%, #004D40 100%)",
            padding: "2rem",
            color: "#ffffff",
            textAlign: "center",
          }}
        >
          <div style={{ display: "inline-flex", alignItems: "center", justifyContent: "center", marginBottom: "0.75rem" }}>
            <KovianLogo size={38} />
          </div>
          <h1 style={{ fontSize: "1.5rem", fontWeight: 700, margin: "0 0 0.5rem 0", letterSpacing: "-0.02em" }}>
            Primeiro Acesso — Studio RK
          </h1>
          <p style={{ margin: 0, fontSize: "0.9rem", color: "#e0f2f1", lineHeight: 1.4 }}>
            Instalação Privada Windows Desktop. Configure seu espaço de trabalho para ativar a gestão completa de alunos, treinos e financeiro.
          </p>
        </div>

        {/* Form Body */}
        <form onSubmit={handleSubmit} aria-busy={saving} style={{ padding: "2rem" }}>
          {error && (
            <div role="alert" aria-live="assertive"
              style={{
                marginBottom: "1.5rem",
                padding: "0.85rem 1rem",
                borderRadius: "8px",
                background: "#fef2f2",
                border: "1px solid #fecaca",
                color: "#991b1b",
                fontSize: "0.875rem",
                display: "flex",
                alignItems: "center",
                gap: "0.6rem",
              }}
            >
              <AlertTriangle size={18} style={{ flexShrink: 0 }} />
              <span>{error}</span>
            </div>
          )}

          <div style={{ display: "grid", gap: "1.25rem" }}>
            {/* Verified Identity Badge */}
            <div
              style={{
                padding: "1rem",
                borderRadius: "10px",
                backgroundColor: "#f0fdf4",
                border: "1px solid #bbf7d0",
                display: "flex",
                alignItems: "center",
                gap: "0.75rem",
              }}
            >
              <ShieldCheck size={24} color="#16a34a" style={{ flexShrink: 0 }} />
              <div>
                <div style={{ fontSize: "0.825rem", fontWeight: 700, color: "#166534" }}>
                  Proprietário autenticado localmente
                </div>
                <div style={{ fontSize: "0.8rem", color: "#15803d" }}>
                  Ruan Kovacs (kovacsruan@gmail.com) • Instalação Privada Studio RK
                </div>
              </div>
            </div>

            {/* Section: Dados do Negócio */}
            <div>
              <label style={{ fontSize: "0.75rem", fontWeight: 700, color: "#64748b", textTransform: "uppercase", letterSpacing: "0.05em", display: "block", marginBottom: "0.5rem" }}>
                Dados do Espaço Operacional
              </label>

              <div style={{ display: "grid", gap: "0.75rem" }}>
                <div>
                  <label style={{ fontSize: "0.825rem", color: "#334155", display: "block", marginBottom: "0.25rem" }}>Nome do Negócio</label>
                  <div style={{ position: "relative" }}>
                    <Building2 size={16} style={{ position: "absolute", left: "10px", top: "11px", color: "#94a3b8" }} />
                    <input
                      type="text"
                      value={businessName}
                      onChange={(e) => setBusinessName(e.target.value)}
                      required
                      placeholder="Studio RK"
                      style={{
                        width: "100%",
                        padding: "0.55rem 0.75rem 0.55rem 2.2rem",
                        borderRadius: "8px",
                        border: "1px solid #cbd5e1",
                        fontSize: "0.875rem",
                        boxSizing: "border-box",
                      }}
                    />
                  </div>
                </div>

                <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "0.75rem" }}>
                  <div>
                    <label style={{ fontSize: "0.825rem", color: "#334155", display: "block", marginBottom: "0.25rem" }}>Segmento / Tipo</label>
                    <select
                      value={businessType}
                      onChange={(e) => setBusinessType(e.target.value as CreateWorkspaceRequest["businessType"])}
                      style={{
                        width: "100%",
                        padding: "0.55rem 0.75rem",
                        borderRadius: "8px",
                        border: "1px solid #cbd5e1",
                        fontSize: "0.875rem",
                        backgroundColor: "#ffffff",
                        boxSizing: "border-box",
                      }}
                    >
                      <option value="FITNESS">Fitness & Treinamento</option>
                      <option value="HEALTH">Saúde & Bem-Estar</option>
                      <option value="GENERAL">Geral / Studio</option>
                    </select>
                  </div>

                  <div>
                    <label style={{ fontSize: "0.825rem", color: "#334155", display: "block", marginBottom: "0.25rem" }}>Fuso Horário</label>
                    <div style={{ position: "relative" }}>
                      <Clock size={16} style={{ position: "absolute", left: "10px", top: "11px", color: "#94a3b8" }} />
                      <input
                        type="text"
                        value={timezone}
                        onChange={(e) => setTimezone(e.target.value)}
                        required
                        style={{
                          width: "100%",
                          padding: "0.55rem 0.75rem 0.55rem 2.2rem",
                          borderRadius: "8px",
                          border: "1px solid #cbd5e1",
                          fontSize: "0.875rem",
                          boxSizing: "border-box",
                        }}
                      />
                    </div>
                  </div>
                </div>

                <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "0.75rem" }}>
                  <div>
                    <label style={{ fontSize: "0.825rem", color: "#334155", display: "block", marginBottom: "0.25rem" }}>WhatsApp / Telefone</label>
                    <div style={{ position: "relative" }}>
                      <Phone size={16} style={{ position: "absolute", left: "10px", top: "11px", color: "#94a3b8" }} />
                      <input
                        type="text"
                        value={phone}
                        onChange={(e) => setPhone(e.target.value)}
                        placeholder="Ex: (38) 99999-0000"
                        style={{
                          width: "100%",
                          padding: "0.55rem 0.75rem 0.55rem 2.2rem",
                          borderRadius: "8px",
                          border: "1px solid #cbd5e1",
                          fontSize: "0.875rem",
                          boxSizing: "border-box",
                        }}
                      />
                    </div>
                  </div>

                  <div>
                    <label style={{ fontSize: "0.825rem", color: "#334155", display: "block", marginBottom: "0.25rem" }}>Website (opcional)</label>
                    <div style={{ position: "relative" }}>
                      <Globe size={16} style={{ position: "absolute", left: "10px", top: "11px", color: "#94a3b8" }} />
                      <input
                        type="text"
                        value={website}
                        onChange={(e) => setWebsite(e.target.value)}
                        placeholder="https://exemplo.com.br"
                        style={{
                          width: "100%",
                          padding: "0.55rem 0.75rem 0.55rem 2.2rem",
                          borderRadius: "8px",
                          border: "1px solid #cbd5e1",
                          fontSize: "0.875rem",
                          boxSizing: "border-box",
                        }}
                      />
                    </div>
                  </div>
                </div>
              </div>
            </div>

            {/* Actions */}
            <div style={{ marginTop: "1rem" }}>
              <button
                type="submit"
                aria-label={saving ? "Criando espaço operacional" : "Criar espaço operacional e iniciar"}
                disabled={saving}
                style={{
                  width: "100%",
                  padding: "0.85rem",
                  borderRadius: "8px",
                  background: "linear-gradient(135deg, #008F78 0%, #004D40 100%)",
                  color: "#ffffff",
                  border: "none",
                  fontSize: "0.95rem",
                  fontWeight: 600,
                  cursor: saving ? "not-allowed" : "pointer",
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  gap: "0.5rem",
                  boxShadow: "0 4px 6px -1px rgba(0, 0, 0, 0.1)",
                }}
              >
                {saving ? (
                  <>
                    <Loader2 size={18} className="animate-spin" />
                    <span>Criando Espaço Operacional...</span>
                  </>
                ) : (
                  <>
                    <span>Criar Espaço Operacional e Iniciar</span>
                    <ArrowRight size={18} />
                  </>
                )}
              </button>
            </div>
          </div>
        </form>
      </div>
    </div>
  );
}
