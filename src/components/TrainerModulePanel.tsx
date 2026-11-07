import { useEffect, useState } from "react";
import { AlertCircle, BrainCircuit, CheckCircle2, LockKeyhole, ShieldCheck } from "lucide-react";
import {
  getTrainerModuleOverview,
  type ApiClientOptions,
  type TrainerModuleOverview,
} from "../lib/api";

type TrainerModulePanelProps = {
  tenantSlug: string;
  apiOptions: ApiClientOptions;
};

export function TrainerModulePanel({ tenantSlug, apiOptions }: TrainerModulePanelProps) {
  const [overview, setOverview] = useState<TrainerModuleOverview | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError("");
    setOverview(null);

    void getTrainerModuleOverview(tenantSlug, {
      ...apiOptions,
      signal: controller.signal,
    })
      .then(result => {
        if (!controller.signal.aborted) setOverview(result);
      })
      .catch(cause => {
        if (controller.signal.aborted) return;
        setError(cause instanceof Error ? cause.message : "Não foi possível carregar o módulo Treinador Ruan IA.");
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });

    return () => controller.abort();
  }, [tenantSlug, apiOptions.accessToken, apiOptions.baseUrl]);

  if (loading) {
    return (
      <section className="live-panel live-panel-wide" data-module="trainer" aria-busy="true">
        <div className="live-panel-title"><h2>Treinador Ruan IA</h2><span>Carregando</span></div>
        <p role="status">Consultando a configuração do módulo neste workspace…</p>
      </section>
    );
  }

  if (error || !overview) {
    return (
      <section className="live-panel live-panel-wide" data-module="trainer">
        <div className="live-panel-title"><h2>Treinador Ruan IA</h2><AlertCircle size={18} /></div>
        <p className="auth-error" role="alert">{error || "O módulo não retornou uma configuração válida."}</p>
      </section>
    );
  }

  const readCapabilities = overview.capabilities.filter(capability => capability.readOnly);
  const approvalCapabilities = overview.capabilities.filter(capability => capability.requiresHumanApproval);

  return (
    <section className="live-panel live-panel-wide" data-module="trainer" aria-labelledby="trainer-module-title">
      <div className="live-panel-title">
        <div>
          <p className="auth-eyebrow">MÓDULO NATIVO KOVIAN</p>
          <h2 id="trainer-module-title"><BrainCircuit size={20} style={{ verticalAlign: "middle", marginRight: 8 }} />Treinador Ruan IA</h2>
        </div>
        <span>Fundação disponível</span>
      </div>
      <p>
        Módulo nativo do KOVIAN para reunir alunos, treinamento, avaliações e operação do Studio na mesma plataforma. As integrações com o provedor MFIT e o runtime KOVI AI continuam em homologação e são identificadas abaixo sem simular dados ou operações.
      </p>

      <div className="live-data-grid">
        <article className="live-panel">
          <div className="live-panel-title"><h3>Treinamento e alunos</h3><ShieldCheck size={17} /></div>
          <strong>{overview.fitnessFederation.status === "DOCUMENTED_IMPLEMENTED_RUNTIME_UNVERIFIED" ? "Student 360 · runtime a homologar" : "Student 360 · indisponível"}</strong>
          <p className="live-help-note">{overview.fitnessFederation.message}</p>
          <small>{overview.fitnessFederation.tool} · exige UUID explícito do aluno</small>
        </article>
        <article className="live-panel">
          <div className="live-panel-title"><h3>KOVI AI</h3><BrainCircuit size={17} /></div>
          <strong>{overview.koviAi.agentCount} especialistas em revisão</strong>
          <p className="live-help-note">{overview.koviAi.message}</p>
          <small>Catálogo: {overview.koviAi.agentCatalogStatus} · integração: {overview.koviAi.connectionStatus}</small>
          <a href={overview.koviAi.reviewUrl} target="_blank" rel="noopener noreferrer">Revisar PR dos especialistas</a>
        </article>
        <article className="live-panel">
          <div className="live-panel-title"><h3>MFIT Personal</h3><LockKeyhole size={17} /></div>
          <strong>{overview.mfit.connectionStatus === "CONNECTED" ? "Conectado ao backend" : "Não conectado ao backend"}</strong>
          <p className="live-help-note">{overview.mfit.message}</p>
          <small>MCP · transporte a validar · {overview.mfit.endpointHost}</small>
        </article>
        <article className="live-panel">
          <div className="live-panel-title"><h3>Capacidades auditadas</h3><CheckCircle2 size={17} /></div>
          <strong>{overview.capabilities.length} operações catalogadas</strong>
          <p className="live-help-note">{readCapabilities.length} operações de leitura · {approvalCapabilities.length} operações com preview e aprovação humana.</p>
        </article>
      </div>

      <div className="live-panel-title"><h3>Mapa de capacidades MFIT</h3><span>Catálogo informativo</span></div>
      <ul className="live-list">
        {overview.capabilities.map(capability => (
          <li key={capability.key}>
            <div>
              <strong>{capability.area} · {capability.description}</strong>
              <small>{capability.key} · {capability.readOnly ? "Somente leitura" : "Operação com efeito externo"}</small>
              <small>{capability.requiresPreview ? "Preview obrigatório" : "Somente leitura"} · {capability.requiresHumanApproval ? "Aprovação humana obrigatória" : "Sem aprovação de escrita"}</small>
              <small>{capability.requiresAudit ? "Auditoria obrigatória" : "Sem auditoria"} · {capability.requiresIdempotency ? "Chave idempotente obrigatória" : "Sem chave de escrita"} · {capability.requiresReconciliation ? "Reconciliação antes de repetir" : "Leitura com retry limitado"}</small>
            </div>
            <span>{capability.availabilityStatus === "AVAILABLE" ? "Disponível" : "Não conectado"}</span>
          </li>
        ))}
      </ul>

      <p className="live-help-note">
        <ShieldCheck size={15} style={{ verticalAlign: "middle", marginRight: 6 }} />
        O catálogo não representa uma conexão ativa. O MCP conectado ao ChatGPT não compartilha automaticamente credenciais com o servidor KOVIAN. Nenhuma consulta ou alteração externa é executada por esta tela.
      </p>
    </section>
  );
}
