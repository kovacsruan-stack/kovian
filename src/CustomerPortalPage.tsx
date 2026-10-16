import { useEffect, useState, type FormEvent } from "react";
import { ArrowLeft, CalendarDays, CheckCircle2, Clock3, CreditCard, LogOut, Phone, Plus, Search, ShieldCheck, User, XCircle } from "lucide-react";
import { KovianLogo } from "./components/KovianLogo";

type Booking = {
  id: number;
  customer: string;
  service: string;
  date: string;
  time: string;
  status: "Confirmado" | "Aguardando" | "Concluído" | "Cancelado";
};

type Membership = {
  id: number;
  customer: string;
  plan: string;
  interval: "Semanal" | "Mensal" | "Trimestral" | "Anual";
  price: number;
  startDate: string;
  endDate: string;
  status: "Ativo" | "Congelado" | "Cancelado";
};

type Customer = {
  id: number;
  name: string;
  email: string;
  phone: string;
  status: "Ativo" | "Lead" | "Arquivado";
};

type CustomerPortalPageProps = {
  onNavigate: (path: string) => void;
};

export function CustomerPortalPage({ onNavigate }: CustomerPortalPageProps) {
  const [searchInput, setSearchInput] = useState("");
  const [activeCustomer, setActiveCustomer] = useState<Customer | null>(() => {
    try {
      const stored = sessionStorage.getItem("kovian_portal_customer");
      return stored ? JSON.parse(stored) : null;
    } catch {
      return null;
    }
  });
  const [bookings, setBookings] = useState<Booking[]>(() => {
    try {
      const stored = localStorage.getItem("kovian-demo-bookings");
      return stored ? JSON.parse(stored) : [];
    } catch {
      return [];
    }
  });
  const [memberships, setMemberships] = useState<Membership[]>(() => {
    try {
      const stored = localStorage.getItem("kovian-demo-memberships");
      return stored ? JSON.parse(stored) : [];
    } catch {
      return [];
    }
  });
  const [customers, setCustomers] = useState<Customer[]>(() => {
    try {
      const stored = localStorage.getItem("kovian-demo-customers");
      return stored ? JSON.parse(stored) : [];
    } catch {
      return [];
    }
  });
  const [feedbackNotice, setFeedbackNotice] = useState("");
  const [activeTab, setActiveTab] = useState<"bookings" | "memberships">("bookings");

  const normalizePhone = (num: string) => num.replace(/\D/g, "");

  const handleLookup = (e?: FormEvent) => {
    if (e) e.preventDefault();
    const query = searchInput.trim().toLowerCase();
    const queryDigits = normalizePhone(query);

    if (!query) {
      setFeedbackNotice("Digite seu telefone, e-mail ou código de agendamento.");
      return;
    }

    // Check if query matches a customer directly
    const foundCustomer = customers.find((c) => {
      const matchesName = c.name.toLowerCase().includes(query);
      const matchesEmail = c.email.toLowerCase() === query;
      const matchesPhone = queryDigits.length >= 8 && normalizePhone(c.phone).includes(queryDigits);
      return matchesName || matchesEmail || matchesPhone;
    });

    if (foundCustomer) {
      setActiveCustomer(foundCustomer);
      try {
        sessionStorage.setItem("kovian_portal_customer", JSON.stringify(foundCustomer));
      } catch {
        /* storage fallback */
      }
      setFeedbackNotice(`Bem-vindo(a), ${foundCustomer.name}! Seus dados foram carregados.`);
      return;
    }

    // Check if query matches a booking directly
    const foundBooking = bookings.find((b) =>
      b.customer.toLowerCase().includes(query) ||
      `kov-${b.id}`.toLowerCase() === query ||
      String(b.id) === query
    );

    if (foundBooking) {
      const syntheticCustomer: Customer = {
        id: foundBooking.id,
        name: foundBooking.customer,
        email: "",
        phone: "",
        status: "Ativo",
      };
      setActiveCustomer(syntheticCustomer);
      try {
        sessionStorage.setItem("kovian_portal_customer", JSON.stringify(syntheticCustomer));
      } catch {
        /* storage fallback */
      }
      setFeedbackNotice(`Agendamento localizado para ${foundBooking.customer}.`);
      return;
    }

    setFeedbackNotice("Não encontramos nenhum cliente ou agendamento com essas informações. Verifique o número digitado.");
  };

  const handleSelectQuick = (customer: Customer) => {
    setActiveCustomer(customer);
    try {
      sessionStorage.setItem("kovian_portal_customer", JSON.stringify(customer));
    } catch {
      /* storage fallback */
    }
    setFeedbackNotice(`Conectado como ${customer.name}.`);
  };

  const handleLogout = () => {
    setActiveCustomer(null);
    try {
      sessionStorage.removeItem("kovian_portal_customer");
    } catch {
      /* storage fallback */
    }
    setFeedbackNotice("Você saiu da Área do Cliente.");
  };

  const handleCancelBooking = (bookingId: number) => {
    const target = bookings.find((b) => b.id === bookingId);
    if (!target) return;

    if (target.status === "Concluído" || target.status === "Cancelado") {
      setFeedbackNotice("Esse agendamento já foi finalizado ou cancelado.");
      return;
    }

    const updated = bookings.map((b) =>
      b.id === bookingId ? { ...b, status: "Cancelado" as const } : b
    );
    setBookings(updated);
    try {
      localStorage.setItem("kovian-demo-bookings", JSON.stringify(updated));
    } catch {
      /* storage fallback */
    }
    setFeedbackNotice(`Agendamento de ${target.service} cancelado. O horário foi liberado.`);
  };

  const myBookings = activeCustomer
    ? bookings.filter((b) => b.customer.toLowerCase() === activeCustomer.name.toLowerCase())
    : [];

  const myMemberships = activeCustomer
    ? memberships.filter((m) => m.customer.toLowerCase() === activeCustomer.name.toLowerCase())
    : [];

  return (
    <main className="auth-shell">
      <section className="auth-card" style={{ maxWidth: "680px", width: "100%" }}>
        {/* Header bar */}
        <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: "16px" }}>
          <button
            type="button"
            className="secondary-button"
            style={{ fontSize: "11px", padding: "6px 10px", display: "inline-flex", alignItems: "center", gap: "6px" }}
            onClick={() => onNavigate("/")}
          >
            <ArrowLeft size={14} /> Início
          </button>
          <div style={{ display: "flex", alignItems: "center", gap: "10px" }}>
            <button
              type="button"
              className="secondary-button"
              style={{ fontSize: "11px", padding: "6px 10px" }}
              onClick={() => onNavigate("/login")}
            >
              Acesso da Empresa
            </button>
            <button
              type="button"
              className="primary-button"
              style={{ fontSize: "11px", padding: "6px 12px" }}
              onClick={() => onNavigate("/book/minha-empresa")}
            >
              <Plus size={14} /> Novo Agendamento
            </button>
          </div>
        </div>

        <p className="auth-eyebrow">PORTAL DO CLIENTE</p>
        <div style={{ display: "flex", alignItems: "center", gap: "10px", marginBottom: "8px" }}>
          <KovianLogo size={28} />
          <h1 style={{ fontSize: "26px", margin: 0 }}>Área do Cliente</h1>
        </div>
        <p style={{ fontSize: "13px", color: "#667085", lineHeight: "1.5", margin: "0 0 20px" }}>
          Acompanhe seus horários agendados, confira os serviços contratados e gerencie suas presenças com facilidade.
        </p>

        {feedbackNotice && (
          <div
            className="notice"
            style={{
              marginBottom: "16px",
              background: feedbackNotice.includes("cancelado") || feedbackNotice.includes("Não encontramos") ? "#fff5f5" : "#f0fbf5",
              color: feedbackNotice.includes("cancelado") || feedbackNotice.includes("Não encontramos") ? "#b42318" : "#2d7a54",
              border: `1px solid ${feedbackNotice.includes("cancelado") || feedbackNotice.includes("Não encontramos") ? "#fedf89" : "#d1fadf"}`,
            }}
          >
            <CheckCircle2 size={16} />
            <span>{feedbackNotice}</span>
          </div>
        )}

        {!activeCustomer ? (
          <div>
            {/* Search form for customer login */}
            <form onSubmit={handleLookup} style={{ display: "grid", gap: "12px", background: "#f8f9fc", padding: "18px", borderRadius: "14px", border: "1px solid #e3e6ef", marginBottom: "20px" }}>
              <label style={{ fontSize: "12px", fontWeight: 700, color: "#344054" }}>
                Identifique-se para ver seus agendamentos:
              </label>
              <div style={{ display: "flex", gap: "8px", flexWrap: "wrap" }}>
                <input
                  type="text"
                  value={searchInput}
                  onChange={(e) => setSearchInput(e.target.value)}
                  placeholder="Seu celular (WhatsApp), e-mail ou código"
                  style={{
                    flex: 1,
                    minWidth: "220px",
                    padding: "10px 14px",
                    borderRadius: "8px",
                    border: "1px solid #d0d5dd",
                    fontSize: "13px",
                    background: "#fff",
                  }}
                />
                <button
                  type="submit"
                  className="primary-button"
                  style={{ minHeight: "42px", padding: "0 18px", fontSize: "12px" }}
                >
                  <Search size={15} /> Acessar meus horários
                </button>
              </div>
              <small style={{ fontSize: "11px", color: "#667085" }}>
                Você pode usar o mesmo número de celular ou e-mail informado no momento do agendamento.
              </small>
            </form>

            {/* Quick-test helper chips */}
            {customers.length > 0 && (
              <div style={{ marginTop: "12px", padding: "14px", borderRadius: "12px", background: "#fff", border: "1px solid #eaecf0" }}>
                <span style={{ display: "block", fontSize: "11px", fontWeight: 700, color: "#667085", marginBottom: "8px" }}>
                  Acesso rápido para demonstração (clientes cadastrados no sistema):
                </span>
                <div style={{ display: "flex", gap: "8px", flexWrap: "wrap" }}>
                  {customers.slice(0, 4).map((c) => (
                    <button
                      key={c.id}
                      type="button"
                      className="secondary-button"
                      onClick={() => handleSelectQuick(c)}
                      style={{ fontSize: "11px", padding: "6px 12px", display: "inline-flex", alignItems: "center", gap: "6px" }}
                    >
                      <User size={13} /> {c.name} ({c.phone || c.email})
                    </button>
                  ))}
                </div>
              </div>
            )}
          </div>
        ) : (
          <div>
            {/* Active customer identity card */}
            <div
              style={{
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between",
                padding: "16px 20px",
                background: "#f0edff",
                border: "1px solid #d8d0fd",
                borderRadius: "14px",
                marginBottom: "20px",
              }}
            >
              <div>
                <strong style={{ fontSize: "16px", color: "#4c38d4", display: "block" }}>
                  {activeCustomer.name}
                </strong>
                <span style={{ fontSize: "12px", color: "#6556d8" }}>
                  {activeCustomer.phone ? `📱 ${activeCustomer.phone}` : ""} {activeCustomer.email ? ` · ✉️ ${activeCustomer.email}` : ""}
                </span>
              </div>
              <button
                type="button"
                className="secondary-button"
                onClick={handleLogout}
                style={{ fontSize: "11px", padding: "6px 10px", display: "inline-flex", alignItems: "center", gap: "5px" }}
              >
                <LogOut size={13} /> Sair
              </button>
            </div>

            {/* Navigation Tabs */}
            <div style={{ display: "flex", gap: "8px", borderBottom: "1px solid #e4e7ec", marginBottom: "16px" }}>
              <button
                type="button"
                onClick={() => setActiveTab("bookings")}
                style={{
                  border: 0,
                  borderBottom: activeTab === "bookings" ? "2px solid #6b5ce7" : "2px solid transparent",
                  padding: "10px 14px",
                  background: "transparent",
                  color: activeTab === "bookings" ? "#6b5ce7" : "#667085",
                  fontWeight: activeTab === "bookings" ? 700 : 500,
                  fontSize: "13px",
                  cursor: "pointer",
                  display: "flex",
                  alignItems: "center",
                  gap: "6px",
                }}
              >
                <CalendarDays size={16} /> Meus Agendamentos ({myBookings.length})
              </button>
              <button
                type="button"
                onClick={() => setActiveTab("memberships")}
                style={{
                  border: 0,
                  borderBottom: activeTab === "memberships" ? "2px solid #6b5ce7" : "2px solid transparent",
                  padding: "10px 14px",
                  background: "transparent",
                  color: activeTab === "memberships" ? "#6b5ce7" : "#667085",
                  fontWeight: activeTab === "memberships" ? 700 : 500,
                  fontSize: "13px",
                  cursor: "pointer",
                  display: "flex",
                  alignItems: "center",
                  gap: "6px",
                }}
              >
                <CreditCard size={16} /> Planos e Contratos ({myMemberships.length})
              </button>
            </div>

            {/* Tab: Bookings */}
            {activeTab === "bookings" && (
              <div>
                {myBookings.length === 0 ? (
                  <div className="empty-state" style={{ background: "#f9fafb", borderRadius: "12px", padding: "30px 20px" }}>
                    <CalendarDays size={32} color="#98a2b3" style={{ margin: "0 auto 10px" }} />
                    <strong style={{ display: "block", color: "#344054", fontSize: "14px" }}>
                      Nenhum agendamento encontrado
                    </strong>
                    <p style={{ margin: "6px 0 16px", color: "#667085", fontSize: "12px" }}>
                      Você ainda não possui horários marcados com esta empresa.
                    </p>
                    <button
                      type="button"
                      className="primary-button"
                      style={{ margin: "0 auto", fontSize: "12px" }}
                      onClick={() => onNavigate("/book/minha-empresa")}
                    >
                      Agendar agora
                    </button>
                  </div>
                ) : (
                  <div style={{ display: "grid", gap: "10px" }}>
                    {myBookings.map((b) => (
                      <div
                        key={b.id}
                        style={{
                          padding: "16px",
                          borderRadius: "12px",
                          border: "1px solid #eaecf0",
                          background: b.status === "Cancelado" ? "#fbfbfe" : "#ffffff",
                          display: "flex",
                          alignItems: "center",
                          justifyContent: "space-between",
                          gap: "14px",
                          opacity: b.status === "Cancelado" ? 0.7 : 1,
                        }}
                      >
                        <div>
                          <div style={{ display: "flex", alignItems: "center", gap: "8px", marginBottom: "4px" }}>
                            <strong style={{ fontSize: "14px", color: "#1d2939" }}>{b.service}</strong>
                            <span
                              className={`booking-status ${
                                b.status === "Confirmado"
                                  ? "confirmed"
                                  : b.status === "Concluído"
                                  ? "in-progress"
                                  : b.status === "Cancelado"
                                  ? "cancelled"
                                  : "waiting"
                              }`}
                            >
                              {b.status}
                            </span>
                          </div>
                          <div style={{ display: "flex", alignItems: "center", gap: "12px", fontSize: "12px", color: "#667085" }}>
                            <span style={{ display: "inline-flex", alignItems: "center", gap: "4px" }}>
                              <CalendarDays size={13} /> {b.date}
                            </span>
                            <span style={{ display: "inline-flex", alignItems: "center", gap: "4px" }}>
                              <Clock3 size={13} /> {b.time}
                            </span>
                            <span style={{ fontSize: "10px", color: "#98a2b3" }}>Cód: #{b.id}</span>
                          </div>
                        </div>

                        {b.status !== "Cancelado" && b.status !== "Concluído" && (
                          <button
                            type="button"
                            className="secondary-button"
                            onClick={() => handleCancelBooking(b.id)}
                            style={{
                              fontSize: "11px",
                              color: "#b42318",
                              borderColor: "#fecdca",
                              background: "#fff",
                              padding: "6px 10px",
                            }}
                          >
                            <XCircle size={14} /> Cancelar horário
                          </button>
                        )}
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}

            {/* Tab: Memberships */}
            {activeTab === "memberships" && (
              <div>
                {myMemberships.length === 0 ? (
                  <div className="empty-state" style={{ background: "#f9fafb", borderRadius: "12px", padding: "30px 20px" }}>
                    <CreditCard size={32} color="#98a2b3" style={{ margin: "0 auto 10px" }} />
                    <strong style={{ display: "block", color: "#344054", fontSize: "14px" }}>
                      Nenhum plano ativo
                    </strong>
                    <p style={{ margin: "6px 0 0", color: "#667085", fontSize: "12px" }}>
                      Você não possui contratos recorrentes ou planos cadastrados no momento.
                    </p>
                  </div>
                ) : (
                  <div style={{ display: "grid", gap: "10px" }}>
                    {myMemberships.map((m) => (
                      <div
                        key={m.id}
                        style={{
                          padding: "16px",
                          borderRadius: "12px",
                          border: "1px solid #eaecf0",
                          background: "#ffffff",
                          display: "flex",
                          alignItems: "center",
                          justifyContent: "space-between",
                          gap: "14px",
                        }}
                      >
                        <div>
                          <strong style={{ fontSize: "14px", color: "#1d2939", display: "block", marginBottom: "4px" }}>
                            {m.plan}
                          </strong>
                          <span style={{ fontSize: "12px", color: "#667085" }}>
                            Recorrência: {m.interval} · Início: {m.startDate} {m.endDate ? `· Término: ${m.endDate}` : ""}
                          </span>
                        </div>
                        <div style={{ textAlign: "right" }}>
                          <strong style={{ fontSize: "15px", color: "#1d2939", display: "block" }}>
                            R$ {m.price.toFixed(2).replace(".", ",")}
                          </strong>
                          <span
                            style={{
                              display: "inline-block",
                              padding: "3px 8px",
                              borderRadius: "6px",
                              fontSize: "10px",
                              fontWeight: 700,
                              background: m.status === "Ativo" ? "#ecfdf3" : "#fef3f2",
                              color: m.status === "Ativo" ? "#027a48" : "#b42318",
                            }}
                          >
                            {m.status}
                          </span>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>
        )}

        <footer style={{ marginTop: "24px", paddingTop: "16px", borderTop: "1px solid #f2f4f7", fontSize: "11px", color: "#98a2b3", textAlign: "center" }}>
          KOVIAN Portal do Cliente · Seus dados ficam protegidos no workspace do estabelecimento.
        </footer>
      </section>
    </main>
  );
}
