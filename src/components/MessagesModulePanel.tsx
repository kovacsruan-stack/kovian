import React, { useState, useEffect, useCallback } from "react";
import {
  MessageSquare,
  ShieldCheck,
  ExternalLink,
  Copy,
  Check,
  Send,
  Sparkles,
  Users,
  Baby,
  Dumbbell,
  Wallet,
  HeartHandshake,
  AlertCircle,
  QrCode,
  RefreshCw,
  Power,
  CheckCheck,
  Clock,
  Wifi,
  WifiOff,
} from "lucide-react";
import {
  askKoviAssistant,
  getWhatsAppStatus,
  connectWhatsApp,
  disconnectWhatsApp,
  listWhatsAppConversations,
  listWhatsAppMessages,
  sendWhatsAppMessage,
  type ApiClientOptions,
  type Customer,
  type WhatsAppStatus,
  type WhatsAppConversationSummary,
  type WhatsAppMessageItem,
} from "../lib/api";

export interface MessagesModulePanelProps {
  customers: Customer[];
  tenantSlug: string;
  apiOptions?: ApiClientOptions | null;
  onOpenStudent360?: (customerId: string) => void;
}

interface MessageTemplate {
  id: string;
  category: "treino" | "kids" | "ausente" | "cobranca" | "motivacional" | "consultoria";
  title: string;
  audience: string;
  icon: React.ReactNode;
  defaultText: (studentName: string) => string;
}

export const MessagesModulePanel: React.FC<MessagesModulePanelProps> = ({
  customers,
  tenantSlug,
  apiOptions,
  onOpenStudent360,
}) => {
  const [activeMainTab, setActiveMainTab] = useState<"templates" | "evolution">("templates");
  const [selectedCategory, setSelectedCategory] = useState<string>("all");
  const [selectedCustomer, setSelectedCustomer] = useState<string>(customers[0]?.fullName || "Aluno");
  const [copiedId, setCopiedId] = useState<string | null>(null);
  const [customText, setCustomText] = useState<string>("");
  const [activeTemplateId, setActiveTemplateId] = useState<string>("1");
  const [aiPrompt, setAiPrompt] = useState("");
  const [aiGenerating, setAiGenerating] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);

  // Evolution API Native State
  const [waStatus, setWaStatus] = useState<WhatsAppStatus | null>(null);
  const [loadingStatus, setLoadingStatus] = useState(false);
  const [conversations, setConversations] = useState<WhatsAppConversationSummary[]>([]);
  const [selectedConvId, setSelectedConvId] = useState<string | null>(null);
  const [messages, setMessages] = useState<WhatsAppMessageItem[]>([]);
  const [sendingMessage, setSendingMessage] = useState(false);
  const [recipientPhone, setRecipientPhone] = useState(customers[0]?.phone || "");
  const [deliveryStatusFilter, setDeliveryStatusFilter] = useState<string>("ALL");

  const templates: MessageTemplate[] = [
    {
      id: "1",
      category: "treino",
      title: "Lembrete de Treino Presencial",
      audience: "Alunos individuais",
      icon: <Dumbbell size={16} />,
      defaultText: (name) =>
        `Olá, ${name}! Passando para lembrar do seu treino hoje no Studio RK. Estamos com tudo preparado para sua sessão. Qualquer imprevisto, nos avise por aqui! 💪`,
    },
    {
      id: "2",
      category: "kids",
      title: "Aviso de Turma Funcional Kids",
      audience: "Pais e responsáveis",
      icon: <Baby size={16} />,
      defaultText: () =>
        `Olá, família! Hoje temos aula especial de Treinamento Funcional Kids no Studio RK! Lembrem-se de enviar uma garrafinha de água e calçado confortável para as atividades. Até logo! 🌟`,
    },
    {
      id: "3",
      category: "ausente",
      title: "Acompanhamento de Aluno Ausente",
      audience: "Relacionamento e Retenção",
      icon: <HeartHandshake size={16} />,
      defaultText: (name) =>
        `Olá, ${name}! Sentimos sua falta nos treinos desta semana no Studio RK. Está tudo bem com você? Vamos organizar seus horários para você não perder o ritmo e continuar evoluindo!`,
    },
    {
      id: "4",
      category: "cobranca",
      title: "Lembrete Cordial de Mensalidade",
      audience: "Financeiro",
      icon: <Wallet size={16} />,
      defaultText: (name) =>
        `Olá, ${name}! Tudo bem? Constatamos que sua mensalidade do Studio RK está aberta para renovação. Quando puder, nos envie o comprovante ou nos solicite a chave PIX para regularização. Obrigado pela parceria!`,
    },
    {
      id: "5",
      category: "motivacional",
      title: "Mensagem Motivacional de Fim de Semana",
      audience: "Comunidade Studio RK",
      icon: <Sparkles size={16} />,
      defaultText: (name) =>
        `Parabéns pelo esforço nos treinos desta semana, ${name}! Cada gota de suor aproxima você dos seus objetivos. Descanse, alimente-se bem e volte com força total na próxima semana! 🏆`,
    },
    {
      id: "6",
      category: "consultoria",
      title: "Check-in de Consultoria Online",
      audience: "Alunos da consultoria",
      icon: <Users size={16} />,
      defaultText: (name) =>
        `Olá, ${name}! Como foi a execução da planilha de treinos desta semana na consultoria online? Lembre-se de registrar suas cargas e me enviar o feedback para fazermos as progressões necessárias!`,
    },
  ];

  const filteredTemplates = selectedCategory === "all"
    ? templates
    : templates.filter((t) => t.category === selectedCategory);

  const currentTemplate = templates.find((t) => t.id === activeTemplateId) || templates[0];
  const renderedText = customText || currentTemplate.defaultText(selectedCustomer);

  const fetchStatus = useCallback(async () => {
    if (!apiOptions) return;
    setLoadingStatus(true);
    try {
      const status = await getWhatsAppStatus(tenantSlug, apiOptions);
      setWaStatus(status);
    } catch {
      // Endpoint may not be active or unconfigured
    } finally {
      setLoadingStatus(false);
    }
  }, [apiOptions, tenantSlug]);

  const fetchConversations = useCallback(async () => {
    if (!apiOptions) return;
    try {
      const convs = await listWhatsAppConversations(tenantSlug, apiOptions, 30, 0);
      setConversations(convs);
      if (convs.length > 0 && !selectedConvId) {
        setSelectedConvId(convs[0].id);
      }
    } catch {
      // Ignored
    }
  }, [apiOptions, tenantSlug, selectedConvId]);

  const fetchMessages = useCallback(async (convId: string) => {
    if (!apiOptions || !convId) return;
    try {
      const msgs = await listWhatsAppMessages(tenantSlug, convId, apiOptions, 50, 0);
      setMessages(msgs);
    } catch {
      // Ignored
    }
  }, [apiOptions, tenantSlug]);

  useEffect(() => {
    if (activeMainTab === "evolution") {
      void fetchStatus();
      void fetchConversations();
    }
  }, [activeMainTab, fetchStatus, fetchConversations]);

  useEffect(() => {
    if (selectedConvId && activeMainTab === "evolution") {
      void fetchMessages(selectedConvId);
    }
  }, [selectedConvId, activeMainTab, fetchMessages]);

  const handleConnect = async () => {
    if (!apiOptions) return;
    setLoadingStatus(true);
    setNotice(null);
    try {
      const status = await connectWhatsApp(tenantSlug, apiOptions);
      setWaStatus(status);
      setNotice("Solicitação de conexão enviada ao WhatsApp. Se necessário, aponte a câmera para o QR Code.");
    } catch (err: unknown) {
      setNotice(err instanceof Error ? err.message : "Falha ao conectar instância.");
    } finally {
      setLoadingStatus(false);
    }
  };

  const handleDisconnect = async () => {
    if (!apiOptions) return;
    setLoadingStatus(true);
    setNotice(null);
    try {
      const status = await disconnectWhatsApp(tenantSlug, apiOptions);
      setWaStatus(status);
      setNotice("Instância do WhatsApp desconectada.");
    } catch (err: unknown) {
      setNotice(err instanceof Error ? err.message : "Falha ao desconectar.");
    } finally {
      setLoadingStatus(false);
    }
  };

  const handleSendViaEvolution = async () => {
    if (!apiOptions || !renderedText.trim() || !recipientPhone.trim() || sendingMessage) return;
    setSendingMessage(true);
    setNotice(null);
    try {
      await sendWhatsAppMessage(tenantSlug, {
        recipientPhone: recipientPhone.trim(),
        message: renderedText.trim(),
        category: "MANUAL",
        idempotencyKey: (globalThis.crypto?.randomUUID ? globalThis.crypto.randomUUID() : `manual-${Date.now()}-${Math.random().toString(36).slice(2, 9)}`),
      }, apiOptions);
      setNotice("Mensagem enviada com sucesso para a fila de transmissão!");
      void fetchConversations();
      if (selectedConvId) void fetchMessages(selectedConvId);
    } catch (err: unknown) {
      setNotice(err instanceof Error ? err.message : "Erro ao enviar mensagem pelo WhatsApp.");
    } finally {
      setSendingMessage(false);
    }
  };

  const handleCopy = async (id: string, textToCopy: string) => {
    try {
      if (navigator.clipboard?.writeText) {
        await navigator.clipboard.writeText(textToCopy);
      }
      setCopiedId(id);
      setNotice("Mensagem copiada para a área de transferência! Cole no WhatsApp ou aplicativo de mensagens.");
      setTimeout(() => setCopiedId(null), 3000);
    } catch {
      setNotice("Selecione o texto e copie manualmente.");
    }
  };

  const handleGenerateAiMessage = async () => {
    if (!apiOptions || !aiPrompt.trim() || aiGenerating) return;
    setAiGenerating(true);
    setNotice(null);
    try {
      const prompt = `Gere uma mensagem operacional e motivadora do Studio RK para o aluno ${selectedCustomer}. Objetivo: ${aiPrompt.trim()}. Responda apenas com o texto final pronto para enviar no WhatsApp.`;
      const response = await askKoviAssistant(tenantSlug, prompt, apiOptions);
      if (response && response.reply) {
        setCustomText(response.reply);
        setNotice("Texto gerado pelo assistente com sucesso. Revise antes de enviar.");
      }
    } catch {
      setNotice("Não foi possível gerar via IA no momento. Você pode editar o texto diretamente.");
    } finally {
      setAiGenerating(false);
    }
  };

  return (
    <div className="studio-module-panel messages-panel" data-module="messages">
      <div className="studio-panel-heading">
        <div>
          <span className="auth-eyebrow">RELACIONAMENTO & COMUNICAÇÃO</span>
          <h2>Central de Mensagens do Studio RK</h2>
          <p className="live-help-note">
            Comunicação profissional via WhatsApp: modelos assistidos por IA e transmissão nativa com Evolution API.
          </p>
        </div>
      </div>

      {notice && (
        <div className="auth-notice" role="status">
          <AlertCircle size={16} />
          <span>{notice}</span>
        </div>
      )}

      {/* Seletor Principal: Modelos vs Integração Nativa */}
      <div style={{ display: "flex", gap: "10px", marginBottom: "16px" }}>
        <button
          type="button"
          className={`primary-button ${activeMainTab === "templates" ? "" : "secondary-button"}`}
          onClick={() => setActiveMainTab("templates")}
          style={{ display: "flex", alignItems: "center", gap: "6px" }}
        >
          <MessageSquare size={16} />
          <span>Modelos Rápidos (Cópia & IA)</span>
        </button>
        <button
          type="button"
          className={`primary-button ${activeMainTab === "evolution" ? "" : "secondary-button"}`}
          onClick={() => setActiveMainTab("evolution")}
          style={{ display: "flex", alignItems: "center", gap: "6px" }}
        >
          <Send size={16} />
          <span>WhatsApp Conectado (Evolution API)</span>
          {waStatus?.connectionStatus === "CONNECTED" && (
            <span style={{ width: "8px", height: "8px", borderRadius: "50%", background: "#10b981" }} />
          )}
        </button>
      </div>

      {activeMainTab === "evolution" ? (
        <div className="live-data-grid">
          {/* Painel de Estado da Conexão e QR Code */}
          <section className="live-panel">
            <div className="live-panel-title">
              <div>
                <h3>Estado da Conexão</h3>
                <p className="live-help-note">Instância: {waStatus?.instanceName || "studio-rk"}</p>
                <div style={{ display: "inline-flex", alignItems: "center", gap: "6px", background: "#fef3c7", color: "#92400e", padding: "3px 8px", borderRadius: "10px", fontSize: "11px", fontWeight: 600, marginTop: "4px" }}>
                  <ShieldCheck size={13} />
                  <span>Sandbox Seguro: Disparos reais bloqueados em homologação</span>
                </div>
              </div>
              <button
                type="button"
                className="secondary-button"
                onClick={() => void fetchStatus()}
                disabled={loadingStatus}
                title="Atualizar estado"
              >
                <RefreshCw size={14} className={loadingStatus ? "spin" : ""} />
              </button>
            </div>

            <div style={{ padding: "16px", borderRadius: "10px", background: "#f8fafc", border: "1px solid #e2e8f0", marginBottom: "16px" }}>
              <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: "12px" }}>
                <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
                  {waStatus?.connectionStatus === "CONNECTED" ? (
                    <span style={{ display: "flex", alignItems: "center", gap: "6px", color: "#10b981", fontWeight: 600 }}>
                      <Wifi size={18} /> Conectado ao WhatsApp
                    </span>
                  ) : waStatus?.connectionStatus === "CONNECTING" ? (
                    <span style={{ display: "flex", alignItems: "center", gap: "6px", color: "#f59e0b", fontWeight: 600 }}>
                      <RefreshCw size={18} className="spin" /> Aguardando Leitura do QR Code
                    </span>
                  ) : (
                    <span style={{ display: "flex", alignItems: "center", gap: "6px", color: "#64748b", fontWeight: 600 }}>
                      <WifiOff size={18} /> Desconectado
                    </span>
                  )}
                </div>
                {waStatus?.connectionStatus === "CONNECTED" ? (
                  <button
                    type="button"
                    className="secondary-button"
                    onClick={() => void handleDisconnect()}
                    disabled={loadingStatus}
                    style={{ color: "#ef4444" }}
                  >
                    <Power size={14} /> Desconectar
                  </button>
                ) : (
                  <button
                    type="button"
                    className="primary-button"
                    onClick={() => void handleConnect()}
                    disabled={loadingStatus}
                  >
                    <QrCode size={14} /> Conectar WhatsApp
                  </button>
                )}
              </div>

              {waStatus?.connectionStatus === "CONNECTING" && waStatus?.qrCode && (
                <div style={{ textAlign: "center", padding: "16px", background: "#fff", borderRadius: "8px", border: "1px solid #cbd5e1", marginTop: "12px" }}>
                  <p style={{ fontWeight: 600, marginBottom: "10px", fontSize: "14px" }}>
                    Escaneie o QR Code abaixo com seu WhatsApp:
                  </p>
                  <img
                    src={waStatus.qrCode.startsWith("data:") ? waStatus.qrCode : `data:image/png;base64,${waStatus.qrCode}`}
                    alt="WhatsApp QR Code"
                    style={{ width: "220px", height: "220px", margin: "0 auto", display: "block", borderRadius: "6px" }}
                  />
                  <p style={{ fontSize: "12px", color: "#64748b", marginTop: "10px" }}>
                    WhatsApp &gt; Aparelhos Conectados &gt; Conectar um Aparelho
                  </p>
                </div>
              )}
            </div>

            {/* Transmissão Direta com Outbox */}
            <div className="live-panel-title">
              <h3>Transmissão Imediata</h3>
            </div>

            <div className="live-form-pair" style={{ marginBottom: "12px" }}>
              <label>
                Destinatário
                <select
                  value={recipientPhone}
                  onChange={(e) => {
                    setRecipientPhone(e.target.value);
                    const found = customers.find(c => c.phone === e.target.value);
                    if (found) setSelectedCustomer(found.fullName);
                  }}
                >
                  {customers.map((c) => (
                    <option key={c.id} value={c.phone || ""}>
                      {c.fullName} ({c.phone || "Sem telefone"})
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Telefone (E.164 ou com DDD)
                <input
                  type="text"
                  value={recipientPhone}
                  onChange={(e) => setRecipientPhone(e.target.value)}
                  placeholder="(38) 99999-8888"
                />
              </label>
            </div>

            <div className="studio-message-box">
              <textarea
                rows={4}
                className="studio-message-textarea"
                value={renderedText}
                onChange={(e) => setCustomText(e.target.value)}
                placeholder="Digite a mensagem a ser transmitida via Evolution API..."
                aria-label="Texto para envio via WhatsApp"
              />
            </div>

            <div className="live-row-actions" style={{ marginTop: "12px" }}>
              <button
                type="button"
                className="primary-button"
                disabled={sendingMessage || !recipientPhone.trim()}
                onClick={() => void handleSendViaEvolution()}
                style={{ display: "flex", alignItems: "center", gap: "6px" }}
              >
                <Send size={16} />
                <span>{sendingMessage ? "Transmitindo..." : "Enviar pelo WhatsApp (Nativo)"}</span>
              </button>
            </div>
          </section>

          {/* Histórico de Conversas e Mensagens */}
          <section className="live-panel">
            <div className="live-panel-title">
              <div>
                <h3>Histórico de Conversas</h3>
                <p className="live-help-note">{conversations.length} conversas registradas</p>
              </div>
              <button
                type="button"
                className="secondary-button"
                onClick={() => void fetchConversations()}
              >
                <RefreshCw size={14} />
              </button>
            </div>

            {conversations.length === 0 ? (
              <p style={{ color: "#64748b", fontSize: "13px", padding: "16px 0" }}>
                Nenhuma conversa registrada ainda. Conecte sua instância e envie a primeira mensagem para sincronizar.
              </p>
            ) : (
              <div style={{ display: "grid", gridTemplateColumns: "1fr 2fr", gap: "12px", minHeight: "340px" }}>
                <ul className="live-list" style={{ borderRight: "1px solid #e2e8f0", paddingRight: "8px" }}>
                  {conversations.map((c) => (
                    <li
                      key={c.id}
                      className={`live-record ${selectedConvId === c.id ? "is-selected-card" : ""}`}
                      onClick={() => setSelectedConvId(c.id)}
                      style={{ cursor: "pointer", padding: "10px" }}
                    >
                      <div className="live-record-main">
                        <strong>{c.customerName || c.contactName || c.contactPhone}</strong>
                        <small>{c.lastMessageText || "Sem mensagens"}</small>
                      </div>
                      {c.unreadCount > 0 && (
                        <span style={{ background: "#10b981", color: "#fff", padding: "2px 6px", borderRadius: "10px", fontSize: "11px", fontWeight: 700 }}>
                          {c.unreadCount}
                        </span>
                      )}
                    </li>
                  ))}
                </ul>

                <div style={{ display: "flex", flexDirection: "column", justifyContent: "space-between", paddingLeft: "8px" }}>
                  {(() => {
                    const activeConv = conversations.find(c => c.id === selectedConvId);
                    const matchedCustomer = activeConv ? customers.find(cust => {
                      if (!cust.phone || !activeConv.contactPhone) return false;
                      const normCust = cust.phone.replace(/\D/g, "");
                      const normConv = activeConv.contactPhone.replace(/\D/g, "");
                      if (normCust.length >= 10 && normConv.length >= 10) {
                        return normCust.slice(-10) === normConv.slice(-10);
                      }
                      return normCust.length >= 8 && normConv.length >= 8 && normCust === normConv;
                    }) : null;
                    return activeConv ? (
                      <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: "8px", paddingBottom: "6px", borderBottom: "1px solid #e2e8f0" }}>
                        <div>
                          <strong style={{ fontSize: "14px" }}>{activeConv.customerName || activeConv.contactName || activeConv.contactPhone}</strong>
                          {activeConv.contactPhone && <small style={{ marginLeft: "8px", color: "#64748b" }}>{activeConv.contactPhone}</small>}
                        </div>
                        {matchedCustomer && onOpenStudent360 && (
                          <button
                            type="button"
                            className="secondary-button"
                            onClick={() => onOpenStudent360(matchedCustomer.id)}
                            style={{ display: "flex", alignItems: "center", gap: "4px", fontSize: "11px", padding: "2px 8px" }}
                            title="Abrir prontuário completo do aluno"
                          >
                            <ExternalLink size={12} />
                            <span>Ver Aluno 360°</span>
                          </button>
                        )}
                      </div>
                    ) : null;
                  })()}
                  <div style={{ display: "flex", gap: "4px", marginBottom: "8px", flexWrap: "wrap" }}>
                    {[
                      { key: "ALL", label: "Todas" },
                      { key: "QUEUED", label: "Na fila" },
                      { key: "SENT", label: "Enviadas" },
                      { key: "DELIVERED", label: "Entregues" },
                      { key: "READ", label: "Lidas" },
                      { key: "FAILED", label: "Falhas" },
                    ].map(f => (
                      <button
                        key={f.key}
                        type="button"
                        className="secondary-button"
                        onClick={() => setDeliveryStatusFilter(f.key)}
                        style={{
                          fontSize: "11px",
                          padding: "2px 8px",
                          borderRadius: "10px",
                          background: deliveryStatusFilter === f.key ? "#00D9A9" : undefined,
                          color: deliveryStatusFilter === f.key ? "#052e16" : undefined,
                          fontWeight: deliveryStatusFilter === f.key ? 700 : 500,
                        }}
                      >
                        {f.label}
                      </button>
                    ))}
                  </div>
                  <div style={{ overflowY: "auto", maxHeight: "260px", display: "flex", flexDirection: "column", gap: "8px" }}>
                    {messages.filter(m => {
                      if (deliveryStatusFilter === "ALL") return true;
                      if (deliveryStatusFilter === "QUEUED") return m.deliveryStatus === "SENDING";
                      if (deliveryStatusFilter === "SENT") return m.deliveryStatus === "SENT";
                      if (deliveryStatusFilter === "DELIVERED") return m.deliveryStatus === "DELIVERED";
                      if (deliveryStatusFilter === "READ") return m.deliveryStatus === "READ";
                      if (deliveryStatusFilter === "FAILED") return m.deliveryStatus === "FAILED";
                      return true;
                    }).map((m) => {
                      const isOut = m.direction === "OUTBOUND";
                      return (
                        <div
                          key={m.id}
                          style={{
                            alignSelf: isOut ? "flex-end" : "flex-start",
                            background: isOut ? "#e0f2fe" : "#f1f5f9",
                            color: "#0f172a",
                            padding: "8px 12px",
                            borderRadius: "12px",
                            maxWidth: "85%",
                            fontSize: "13px",
                          }}
                        >
                          <p style={{ margin: 0 }}>{m.messageText}</p>
                          <div style={{ display: "flex", alignItems: "center", justifyContent: "flex-end", gap: "4px", fontSize: "10px", color: "#64748b", marginTop: "4px" }}>
                            <span>{new Date(m.createdAt).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })}</span>
                            {isOut && (
                              m.deliveryStatus === "READ" ? <CheckCheck size={12} color="#0284c7" /> :
                              m.deliveryStatus === "DELIVERED" ? <CheckCheck size={12} /> :
                              m.deliveryStatus === "SENT" ? <Check size={12} /> :
                              <Clock size={12} />
                            )}
                          </div>
                        </div>
                      );
                    })}
                    {messages.length === 0 && (
                      <p style={{ color: "#94a3b8", fontSize: "12px", textAlign: "center", marginTop: "40px" }}>
                        Nenhuma mensagem encontrada nesta conversa.
                      </p>
                    )}
                  </div>
                </div>
              </div>
            )}
          </section>
        </div>
      ) : (
        <>
          {/* Filtros de Categoria */}
          <div className="studio-subnav-tabs" role="tablist">
            {[
              { key: "all", label: "Todos os Modelos" },
              { key: "treino", label: "Lembretes de Treino" },
              { key: "kids", label: "Funcional Kids" },
              { key: "ausente", label: "Alunos Ausentes" },
              { key: "cobranca", label: "Cobranças Cordiais" },
              { key: "motivacional", label: "Motivacionais" },
              { key: "consultoria", label: "Consultoria Online" },
            ].map((tab) => (
              <button
                key={tab.key}
                type="button"
                className={`studio-subtab ${selectedCategory === tab.key ? "is-active" : ""}`}
                onClick={() => setSelectedCategory(tab.key)}
              >
                {tab.label}
              </button>
            ))}
          </div>

          <div className="live-data-grid">
            {/* Lista de Modelos Disponíveis */}
            <section className="live-panel">
              <div className="live-panel-title">
                <h3>Modelos Rápidos</h3>
                <span>{filteredTemplates.length} disponíveis</span>
              </div>

              <ul className="live-list">
                {filteredTemplates.map((t) => (
                  <li
                    key={t.id}
                    className={`live-record studio-message-card ${activeTemplateId === t.id ? "is-selected-card" : ""}`}
                    onClick={() => {
                      setActiveTemplateId(t.id);
                      setCustomText("");
                    }}
                    style={{ cursor: "pointer" }}
                  >
                    <div className="live-record-main">
                      <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
                        <span className="studio-msg-icon">{t.icon}</span>
                        <strong>{t.title}</strong>
                      </div>
                      <small>{t.audience}</small>
                    </div>
                    <button
                      type="button"
                      className="secondary-button"
                      onClick={(e) => {
                        e.stopPropagation();
                        setActiveTemplateId(t.id);
                        void handleCopy(t.id, t.defaultText(selectedCustomer));
                      }}
                      title="Copiar mensagem imediatamente"
                    >
                      {copiedId === t.id ? <Check size={14} /> : <Copy size={14} />}
                      <span>{copiedId === t.id ? "Copiado!" : "Copiar"}</span>
                    </button>
                  </li>
                ))}
              </ul>
            </section>

            {/* Visualizador & Editor de Mensagem */}
            <section className="live-panel">
              <div className="live-panel-title">
                <div>
                  <h3>Prévia & Personalização</h3>
                  <p className="live-help-note">Edite o texto antes de copiar para o WhatsApp.</p>
                </div>
                <MessageSquare size={18} />
              </div>

              <div className="live-form-pair" style={{ marginBottom: "14px" }}>
                <label>
                  Destinatário (Aluno)
                  <select
                    value={selectedCustomer}
                    onChange={(e) => {
                      setSelectedCustomer(e.target.value);
                      const found = customers.find(c => c.fullName === e.target.value);
                      if (found?.phone) setRecipientPhone(found.phone);
                      setCustomText("");
                    }}
                  >
                    {customers.map((c) => (
                      <option key={c.id} value={c.fullName}>
                        {c.fullName} ({c.phone || "Sem telefone"})
                      </option>
                    ))}
                    {customers.length === 0 && <option value="Aluno">Aluno Exemplo</option>}
                  </select>
                </label>
              </div>

              <div className="studio-message-box">
                <textarea
                  rows={5}
                  className="studio-message-textarea"
                  value={renderedText}
                  onChange={(e) => setCustomText(e.target.value)}
                  placeholder="Digite ou personalize a mensagem aqui…"
                  aria-label="Texto da mensagem para envio"
                />
              </div>

              <div className="live-row-actions" style={{ marginTop: "12px" }}>
                <button
                  type="button"
                  className="primary-button"
                  onClick={() => void handleCopy(activeTemplateId, renderedText)}
                >
                  {copiedId === activeTemplateId ? <Check size={16} /> : <Copy size={16} />}
                  <span>{copiedId === activeTemplateId ? "Copiado com sucesso!" : "Copiar Texto"}</span>
                </button>
                <button
                  type="button"
                  className="secondary-button"
                  onClick={() => setCustomText("")}
                >
                  Restaurar Modelo
                </button>
              </div>

              {/* Geração Assistida por IA */}
              <div className="studio-ai-message-gen">
                <div className="studio-ai-title">
                  <Sparkles size={15} />
                  <strong>Treinador Ruan IA · Ajustar Mensagem</strong>
                </div>
                <div className="studio-ai-row">
                  <input
                    type="text"
                    placeholder="Ex.: Peça para ele trazer os exames da avaliação física…"
                    value={aiPrompt}
                    onChange={(e) => setAiPrompt(e.target.value)}
                    onKeyDown={(e) => e.key === "Enter" && void handleGenerateAiMessage()}
                  />
                  <button
                    type="button"
                    className="primary-button"
                    disabled={aiGenerating || !aiPrompt.trim()}
                    onClick={() => void handleGenerateAiMessage()}
                  >
                    {aiGenerating ? "Criando…" : "Gerar"}
                  </button>
                </div>
              </div>
            </section>
          </div>
        </>
      )}
    </div>
  );
};
