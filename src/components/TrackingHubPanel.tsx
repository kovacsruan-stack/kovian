import React, { useState } from "react";
import {
  Dumbbell,
  ClipboardCheck,
  UtensilsCrossed,
  Brain,
  Activity,
  UserCheck,
  ArrowRight,
} from "lucide-react";
import { type ApiClientOptions, type Customer } from "../lib/api";
import { TrainerModulePanel } from "./TrainerModulePanel";
import { PhysicalAssessmentsPanel } from "./PhysicalAssessmentsPanel";
import { NutritionModulePanel } from "./NutritionModulePanel";
import { KovianAiEvolutionPanel } from "./KovianAiEvolutionPanel";
import { FortnightlyCheckinsPanel } from "./FortnightlyCheckinsPanel";

export type TrackingSubTab = "workouts" | "assessments" | "nutrition" | "ai" | "evolution";

export interface TrackingHubPanelProps {
  tenantSlug: string;
  customers: Customer[];
  apiOptions: ApiClientOptions;
  initialTab?: TrackingSubTab;
  initialCustomerId?: string;
  onNavigateToStudent360?: (customerId: string) => void;
}

export const TrackingHubPanel: React.FC<TrackingHubPanelProps> = ({
  tenantSlug,
  customers,
  apiOptions,
  initialTab = "workouts",
  initialCustomerId = "",
  onNavigateToStudent360,
}) => {
  const [activeTab, setActiveTab] = useState<TrackingSubTab>(initialTab);
  const [selectedCustomerId, setSelectedCustomerId] = useState<string>(initialCustomerId);

  const selectedCustomer = customers.find((c) => c.id === selectedCustomerId);

  const tabs: Array<{
    key: TrackingSubTab;
    label: string;
    icon: React.ReactNode;
    desc: string;
  }> = [
    {
      key: "workouts",
      label: "Treinos",
      icon: <Dumbbell size={16} />,
      desc: "Prescrição, rotinas A/B/C, séries e histórico de cargas",
    },
    {
      key: "assessments",
      label: "Avaliações Físicas",
      icon: <ClipboardCheck size={16} />,
      desc: "Anamnese inicial, protocolo Pollock, medidas e fotos",
    },
    {
      key: "nutrition",
      label: "Nutrição",
      icon: <UtensilsCrossed size={16} />,
      desc: "Rotina alimentar, restrições e planos validados com CRN",
    },
    {
      key: "ai",
      label: "KOVIAN IA & Decisões",
      icon: <Brain size={16} />,
      desc: "Triagem de risco, alertas clínicos e recomendações inteligentes",
    },
    {
      key: "evolution",
      label: "Evolução Quinzenal",
      icon: <Activity size={16} />,
      desc: "Check-ins de bem-estar, relatos de dor, sono e disposição",
    },
  ];

  return (
    <div className="tracking-hub-shell" data-module="tracking" style={{ width: "100%" }}>
      {/* 1. CABEÇALHO CONTEXTUAL INTEGRADO */}
      <div
        className="tracking-hub-header"
        style={{
          background: "#121826",
          borderRadius: "14px",
          padding: "16px 20px",
          marginBottom: "18px",
          border: "1px solid #1E293B",
          display: "flex",
          flexWrap: "wrap",
          alignItems: "center",
          justifyContent: "space-between",
          gap: "14px",
        }}
      >
        <div>
          <h2 style={{ fontSize: "1.25rem", fontWeight: 700, margin: 0, color: "#fff", display: "flex", alignItems: "center", gap: "8px" }}>
            <Dumbbell size={20} style={{ color: "#00D9A9" }} />
            Acompanhamento Integrado · Studio RK
          </h2>
          <p style={{ margin: "4px 0 0", fontSize: "0.85rem", color: "#94A3B8" }}>
            Alterne entre treinos, avaliações, nutrição e decisões clínicas sem perder o contexto do aluno.
          </p>
        </div>

        {/* Seletor de contexto do Aluno */}
        <div style={{ display: "flex", alignItems: "center", gap: "10px", flexWrap: "wrap" }}>
          <label style={{ fontSize: "0.85rem", color: "#94A3B8", display: "flex", alignItems: "center", gap: "6px" }}>
            <span>Aluno em foco:</span>
            <select
              value={selectedCustomerId}
              onChange={(e) => setSelectedCustomerId(e.target.value)}
              style={{
                background: "#0B0F19",
                color: "#fff",
                border: "1px solid #334155",
                borderRadius: "8px",
                padding: "6px 12px",
                fontSize: "0.85rem",
                outline: "none",
              }}
            >
              <option value="">Todos os alunos / Visão geral</option>
              {customers
                .filter((c) => c.status !== "ARCHIVED")
                .map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.fullName} ({c.status === "ACTIVE" ? "Ativo" : c.status})
                  </option>
                ))}
            </select>
          </label>

          {selectedCustomerId && onNavigateToStudent360 && (
            <button
              type="button"
              className="primary-button"
              style={{
                fontSize: "0.8rem",
                padding: "6px 12px",
                display: "inline-flex",
                alignItems: "center",
                gap: "6px",
                background: "linear-gradient(135deg, #00D9A9 0%, #008F78 100%)",
                color: "#0B0F19",
                fontWeight: 700,
                border: "none",
                borderRadius: "8px",
                cursor: "pointer",
              }}
              onClick={() => onNavigateToStudent360(selectedCustomerId)}
              title="Abrir prontuário completo de 360°"
            >
              <UserCheck size={14} />
              Ver Aluno 360°
              <ArrowRight size={14} />
            </button>
          )}
        </div>
      </div>

      {/* 2. SUB-ABAS DE NAVEGAÇÃO */}
      <nav
        className="tracking-subtabs-nav"
        aria-label="Sub-áreas do Acompanhamento"
        style={{
          display: "flex",
          gap: "8px",
          overflowX: "auto",
          paddingBottom: "10px",
          marginBottom: "16px",
          borderBottom: "1px solid #1E293B",
        }}
      >
        {tabs.map((tab) => {
          const isSelected = activeTab === tab.key;
          return (
            <button
              key={tab.key}
              type="button"
              className={`tracking-tab-button ${isSelected ? "is-active" : ""}`}
              aria-pressed={isSelected}
              onClick={() => setActiveTab(tab.key)}
              style={{
                display: "flex",
                alignItems: "center",
                gap: "8px",
                padding: "10px 16px",
                borderRadius: "10px",
                border: isSelected ? "1px solid #00D9A9" : "1px solid #1E293B",
                background: isSelected ? "rgba(0, 217, 169, 0.12)" : "#121826",
                color: isSelected ? "#00D9A9" : "#94A3B8",
                fontWeight: isSelected ? 700 : 500,
                fontSize: "0.9rem",
                cursor: "pointer",
                whiteSpace: "nowrap",
                transition: "all 0.15s ease",
              }}
              title={tab.desc}
            >
              <span>{tab.icon}</span>
              <span>{tab.label}</span>
            </button>
          );
        })}
      </nav>

      {/* 3. CONTEÚDO DA SUB-ÁREA SELECIONADA */}
      <div className="tracking-tab-content">
        {activeTab === "workouts" && (
          <div data-submodule="workouts">
            <TrainerModulePanel tenantSlug={tenantSlug} apiOptions={apiOptions} />
          </div>
        )}

        {activeTab === "assessments" && (
          <div data-submodule="assessments">
            <PhysicalAssessmentsPanel
              customers={selectedCustomer ? [selectedCustomer] : customers}
              tenantSlug={tenantSlug}
              apiOptions={apiOptions}
            />
          </div>
        )}

        {activeTab === "nutrition" && (
          <div data-submodule="nutrition">
            <NutritionModulePanel tenantSlug={tenantSlug} apiOptions={apiOptions} />
          </div>
        )}

        {activeTab === "ai" && (
          <div data-submodule="ai">
            <KovianAiEvolutionPanel
              customers={selectedCustomer ? [selectedCustomer] : customers}
              tenantSlug={tenantSlug}
              apiOptions={apiOptions}
            />
          </div>
        )}

        {activeTab === "evolution" && (
          <div data-submodule="evolution">
            <FortnightlyCheckinsPanel
              customers={selectedCustomer ? [selectedCustomer] : customers}
              tenantSlug={tenantSlug}
              apiOptions={apiOptions}
            />
          </div>
        )}
      </div>
    </div>
  );
};
