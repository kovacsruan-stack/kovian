import React, { useState } from "react";
import {
  MessageSquare,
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
} from "lucide-react";
import { askKoviAssistant, type ApiClientOptions, type Customer } from "../lib/api";

export interface MessagesModulePanelProps {
  customers: Customer[];
  tenantSlug: string;
  apiOptions?: ApiClientOptions | null;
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
}) => {
  const [selectedCategory, setSelectedCategory] = useState<string>("all");
  const [selectedCustomer, setSelectedCustomer] = useState<string>(customers[0]?.fullName || "Aluno");
  const [copiedId, setCopiedId] = useState<string | null>(null);
  const [customText, setCustomText] = useState<string>("");
  const [activeTemplateId, setActiveTemplateId] = useState<string>("1");
  const [aiPrompt, setAiPrompt] = useState("");
  const [aiGenerating, setAiGenerating] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);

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
            Modelos de comunicação profissional para WhatsApp com suporte a IA e cópia imediata.
          </p>
        </div>
      </div>

      {notice && (
        <div className="auth-notice" role="status">
          <AlertCircle size={16} />
          <span>{notice}</span>
        </div>
      )}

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
    </div>
  );
};
