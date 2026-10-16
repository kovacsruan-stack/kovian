import { useState, type FormEvent } from "react";
import { ArrowLeft, Building2, CheckCircle2, ChevronRight, Command, KeyRound, Lock, ShieldCheck, Sparkles, UserCheck, Users } from "lucide-react";

type CompanyLoginPageProps = {
  onNavigate: (path: string) => void;
  oidcConfigured?: boolean;
  onOidcLogin?: () => void;
};

export function CompanyLoginPage({ onNavigate, oidcConfigured = false, onOidcLogin }: CompanyLoginPageProps) {
  const [role, setRole] = useState<"OWNER" | "ADMIN" | "STAFF">("OWNER");
  const [email, setEmail] = useState("admin@empresa.com.br");
  const [password, setPassword] = useState("••••••••");
  const [workspaceSlug, setWorkspaceSlug] = useState("minha-empresa");
  const [loginMode, setLoginMode] = useState<"direct" | "sso">("direct");
  const [statusMessage, setStatusMessage] = useState("");

  const handleDirectLogin = (e: FormEvent) => {
    e.preventDefault();
    try {
      const userProfile = {
        name: role === "OWNER" ? "Diretor / Proprietário" : role === "ADMIN" ? "Administrador de Unidade" : "Colaborador / Especialista",
        email: email.trim(),
        role,
        workspace: workspaceSlug.trim() || "minha-empresa",
        authenticatedAt: new Date().toISOString(),
      };
      sessionStorage.setItem("kovian_active_role", role);
      sessionStorage.setItem("kovian_user_profile", JSON.stringify(userProfile));
    } catch {
      /* Session storage fallback */
    }

    setStatusMessage(`Sessão iniciada como ${role === "OWNER" ? "Proprietário" : role === "ADMIN" ? "Administrador" : "Colaborador"}. Redirecionando para o painel...`);
    window.setTimeout(() => {
      onNavigate("/demo");
    }, 400);
  };

  return (
    <main className="auth-shell">
      <section className="auth-card" style={{ maxWidth: "580px" }}>
        <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: "16px" }}>
          <button
            type="button"
            className="secondary-button"
            style={{ fontSize: "11px", padding: "6px 10px", display: "inline-flex", alignItems: "center", gap: "6px" }}
            onClick={() => onNavigate("/")}
          >
            <ArrowLeft size={14} /> Voltar ao Início
          </button>
          <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
            <span className="auth-mark" style={{ width: "32px", height: "32px", borderRadius: "8px" }}>
              <Command size={18} />
            </span>
            <strong style={{ fontSize: "14px", letterSpacing: "1px" }}>KOVIAN</strong>
          </div>
        </div>

        <p className="auth-eyebrow">PORTAL DA EMPRESA</p>
        <h1 style={{ fontSize: "26px", marginBottom: "8px" }}>Acesso de Gestão & Equipe</h1>
        <p style={{ fontSize: "13px", color: "#667085", lineHeight: "1.5", margin: "0 0 20px" }}>
          Área exclusiva para proprietários, administradores e profissionais das empresas cadastradas gerenciarem agenda, clientes, financeiro e serviços.
        </p>

        {/* Mode Selector */}
        <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "8px", background: "#f3f4f8", padding: "4px", borderRadius: "10px", marginBottom: "20px" }}>
          <button
            type="button"
            onClick={() => setLoginMode("direct")}
            style={{
              border: 0,
              padding: "9px 12px",
              borderRadius: "8px",
              fontSize: "12px",
              fontWeight: 700,
              cursor: "pointer",
              background: loginMode === "direct" ? "#ffffff" : "transparent",
              color: loginMode === "direct" ? "#6b5ce7" : "#656c7d",
              boxShadow: loginMode === "direct" ? "0 2px 6px rgba(0,0,0,0.06)" : "none",
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              gap: "6px",
            }}
          >
            <Building2 size={15} /> Acesso da Empresa
          </button>
          <button
            type="button"
            onClick={() => setLoginMode("sso")}
            style={{
              border: 0,
              padding: "9px 12px",
              borderRadius: "8px",
              fontSize: "12px",
              fontWeight: 700,
              cursor: "pointer",
              background: loginMode === "sso" ? "#ffffff" : "transparent",
              color: loginMode === "sso" ? "#6b5ce7" : "#656c7d",
              boxShadow: loginMode === "sso" ? "0 2px 6px rgba(0,0,0,0.06)" : "none",
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              gap: "6px",
            }}
          >
            <KeyRound size={15} /> SSO / OIDC Corporativo
          </button>
        </div>

        {statusMessage && (
          <div className="notice" style={{ marginBottom: "16px", background: "#f0fbf5", color: "#2d7a54" }}>
            <CheckCircle2 size={16} />
            <span>{statusMessage}</span>
          </div>
        )}

        {loginMode === "direct" ? (
          <form onSubmit={handleDirectLogin} style={{ display: "grid", gap: "14px" }}>
            {/* Role picker */}
            <div>
              <label style={{ display: "block", fontSize: "11px", fontWeight: 700, color: "#475467", marginBottom: "6px" }}>
                Perfil de Acesso na Empresa
              </label>
              <div style={{ display: "grid", gridTemplateColumns: "repeat(3, 1fr)", gap: "8px" }}>
                {[
                  { id: "OWNER", label: "Proprietário", desc: "Acesso total" },
                  { id: "ADMIN", label: "Administrador", desc: "Gestão operacional" },
                  { id: "STAFF", label: "Colaborador", desc: "Agenda & clientes" },
                ].map((item) => (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => setRole(item.id as "OWNER" | "ADMIN" | "STAFF")}
                    style={{
                      border: role === item.id ? "2px solid #6b5ce7" : "1px solid #e3e6ef",
                      background: role === item.id ? "#f5f3ff" : "#ffffff",
                      borderRadius: "10px",
                      padding: "10px 8px",
                      textAlign: "center",
                      cursor: "pointer",
                    }}
                  >
                    <strong style={{ display: "block", fontSize: "12px", color: role === item.id ? "#6b5ce7" : "#344054" }}>
                      {item.label}
                    </strong>
                    <span style={{ fontSize: "10px", color: "#667085" }}>{item.desc}</span>
                  </button>
                ))}
              </div>
            </div>

            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "12px" }}>
              <div>
                <label style={{ display: "block", fontSize: "11px", fontWeight: 700, color: "#475467", marginBottom: "5px" }}>
                  E-mail corporativo
                </label>
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="gestor@suaempresa.com.br"
                  style={{
                    width: "100%",
                    padding: "10px 12px",
                    border: "1px solid #d0d5dd",
                    borderRadius: "8px",
                    fontSize: "13px",
                    background: "#fff",
                  }}
                />
              </div>
              <div>
                <label style={{ display: "block", fontSize: "11px", fontWeight: 700, color: "#475467", marginBottom: "5px" }}>
                  Workspace / Empresa
                </label>
                <input
                  type="text"
                  required
                  value={workspaceSlug}
                  onChange={(e) => setWorkspaceSlug(e.target.value)}
                  placeholder="slug-da-empresa"
                  style={{
                    width: "100%",
                    padding: "10px 12px",
                    border: "1px solid #d0d5dd",
                    borderRadius: "8px",
                    fontSize: "13px",
                    background: "#fff",
                  }}
                />
              </div>
            </div>

            <div>
              <label style={{ display: "block", fontSize: "11px", fontWeight: 700, color: "#475467", marginBottom: "5px" }}>
                Senha de acesso
              </label>
              <input
                type="password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Sua senha corporativa"
                style={{
                  width: "100%",
                  padding: "10px 12px",
                  border: "1px solid #d0d5dd",
                  borderRadius: "8px",
                  fontSize: "13px",
                  background: "#fff",
                }}
              />
            </div>

            <button
              type="submit"
              className="primary-button"
              style={{
                width: "100%",
                justifyContent: "center",
                minHeight: "44px",
                fontSize: "13px",
                marginTop: "6px",
              }}
            >
              Entrar no Painel da Empresa <ChevronRight size={16} />
            </button>
          </form>
        ) : (
          <div style={{ display: "grid", gap: "14px" }}>
            <div style={{ background: "#f8f9fc", border: "1px solid #e2e5ec", borderRadius: "12px", padding: "16px" }}>
              <div style={{ display: "flex", alignItems: "center", gap: "10px", marginBottom: "8px" }}>
                <ShieldCheck size={20} color={oidcConfigured ? "#279669" : "#6b5ce7"} />
                <strong style={{ fontSize: "13px" }}>Provedor de Identidade Corporativo (OIDC / Keycloak)</strong>
              </div>
              <p style={{ fontSize: "12px", color: "#475467", lineHeight: "1.6", margin: "0 0 12px" }}>
                Permite autenticação unificada via Keycloak, Google Workspace ou Microsoft Entra ID com credenciais protegidas e tokens assinados.
              </p>
              <div style={{ display: "flex", alignItems: "center", gap: "8px", fontSize: "11px", color: "#667085" }}>
                <span
                  style={{
                    width: "8px",
                    height: "8px",
                    borderRadius: "50%",
                    background: oidcConfigured ? "#12b76a" : "#f79009",
                  }}
                />
                Status da Conexão:{" "}
                <strong>{oidcConfigured ? "Provedor configurado" : "Aguardando variáveis VITE_KOVIAN_OIDC_AUTHORITY"}</strong>
              </div>
            </div>

            {oidcConfigured && onOidcLogin ? (
              <button
                type="button"
                className="primary-button"
                onClick={onOidcLogin}
                style={{ width: "100%", justifyContent: "center", minHeight: "44px", fontSize: "13px" }}
              >
                Conectar via SSO Corporativo <ChevronRight size={16} />
              </button>
            ) : (
              <div style={{ display: "grid", gap: "10px" }}>
                <button
                  type="button"
                  className="primary-button"
                  onClick={() => onNavigate("/demo")}
                  style={{ width: "100%", justifyContent: "center", minHeight: "44px", fontSize: "13px" }}
                >
                  Abrir Painel no Modo Demonstração Local <ChevronRight size={16} />
                </button>
                <p style={{ fontSize: "11px", color: "#667085", textAlign: "center", margin: 0 }}>
                  No ambiente de desenvolvimento, você pode utilizar o painel completo localmente com todos os módulos operacionais.
                </p>
              </div>
            )}
          </div>
        )}

        {/* Client Access Notice */}
        <div
          style={{
            marginTop: "24px",
            padding: "14px 16px",
            borderRadius: "12px",
            background: "#eff6ff",
            border: "1px solid #dbeafe",
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            gap: "12px",
          }}
        >
          <div>
            <strong style={{ display: "block", fontSize: "12px", color: "#1e40af" }}>
              É um cliente ou aluno de uma empresa?
            </strong>
            <span style={{ fontSize: "11px", color: "#3b82f6" }}>
              Consulte seus horários agendados e planos contratados.
            </span>
          </div>
          <button
            type="button"
            className="secondary-button"
            onClick={() => onNavigate("/cliente")}
            style={{
              background: "#2563eb",
              color: "#ffffff",
              border: 0,
              fontSize: "11px",
              padding: "7px 12px",
              whiteSpace: "nowrap",
            }}
          >
            Acessar Área do Cliente
          </button>
        </div>
      </section>
    </main>
  );
}
