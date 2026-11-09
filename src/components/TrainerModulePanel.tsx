import { useEffect, useState, type FormEvent } from "react";
import { AlertCircle, BrainCircuit, CheckCircle2, ClipboardList, LockKeyhole, Plus, ShieldCheck } from "lucide-react";
import {
  createMfitWorkoutDraft,
  getTrainerModuleOverview,
  listCustomers,
  listMfitWorkoutDrafts,
  validateMfitWorkoutDraft,
  type ApiClientOptions,
  type Customer,
  type MfitWorkoutDraft,
  type MfitWorkoutPlanDraft,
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

      <WorkoutDraftWorkspace tenantSlug={tenantSlug} apiOptions={apiOptions} />

      <p className="live-help-note">
        <ShieldCheck size={15} style={{ verticalAlign: "middle", marginRight: 6 }} />
        O catálogo não representa uma conexão ativa. O MCP conectado ao ChatGPT não compartilha automaticamente credenciais com o servidor KOVIAN. Nenhuma consulta ou alteração externa é executada por esta tela.
      </p>
    </section>
  );
}


type WorkoutDraftWorkspaceProps = {
  tenantSlug: string;
  apiOptions: ApiClientOptions;
};

function WorkoutDraftWorkspace({ tenantSlug, apiOptions }: WorkoutDraftWorkspaceProps) {
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [drafts, setDrafts] = useState<MfitWorkoutDraft[]>([]);
  const [customerId, setCustomerId] = useState("");
  const [planName, setPlanName] = useState("Nova ficha de musculação");
  const [goal, setGoal] = useState<MfitWorkoutPlanDraft["goal"]>("hypertrophy");
  const [difficulty, setDifficulty] = useState<MfitWorkoutPlanDraft["difficulty"]>("intermediate");
  const [startDate, setStartDate] = useState(() => {
    const today = new Date();
    const localDate = new Date(today.getTime() - today.getTimezoneOffset() * 60_000);
    return localDate.toISOString().slice(0, 10);
  });
  const [sessionName, setSessionName] = useState("Treino A");
  const [sessionDay, setSessionDay] = useState("Segunda-feira");
  const [exerciseName, setExerciseName] = useState("");
  const [setCount, setSetCount] = useState(3);
  const [repetitions, setRepetitions] = useState("8-12");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [validatingId, setValidatingId] = useState("");
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  async function reload(signal?: AbortSignal) {
    const requestOptions = { ...apiOptions, signal };
    const [customerResult, draftResult] = await Promise.all([
      listCustomers(tenantSlug, requestOptions, { status: "ACTIVE", limit: 100, offset: 0 }),
      listMfitWorkoutDrafts(tenantSlug, requestOptions, 50, 0),
    ]);
    if (signal?.aborted) return;
    setCustomers(customerResult);
    setDrafts(draftResult);
    setCustomerId(current => current || customerResult[0]?.id || "");
  }

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError("");
    void reload(controller.signal)
      .catch(cause => {
        if (!controller.signal.aborted) setError(cause instanceof Error ? cause.message : "Falha ao carregar alunos e rascunhos.");
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [tenantSlug, apiOptions.accessToken, apiOptions.baseUrl]);

  async function handleCreate(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setMessage("");
    if (!customerId) {
      setError("Selecione um aluno ativo antes de criar a ficha.");
      return;
    }
    setSaving(true);
    const plan: MfitWorkoutPlanDraft = {
      name: planName.trim(),
      goal,
      difficulty,
      schedule_type: "numeric",
      start_date: startDate,
      duration_weeks: 8,
      sessions: [{
        name: sessionName.trim(),
        day: sessionDay,
        circuit: false,
        exercises: [{
          exercise_name: exerciseName.trim(),
          prescriptions: [{ set_count: setCount, repetitions }],
        }],
      }],
    };
    try {
      const created = await createMfitWorkoutDraft(tenantSlug, {
        customerId,
        name: planName.trim(),
        workoutPlan: plan,
      }, apiOptions);
      setDrafts(current => [created, ...current.filter(item => item.id !== created.id)]);
      setMessage("Rascunho salvo no KOVIAN. Nenhuma alteração foi enviada ao MFIT.");
      setExerciseName("");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível salvar o rascunho.");
    } finally {
      setSaving(false);
    }
  }

  async function handleValidate(draft: MfitWorkoutDraft) {
    setError("");
    setMessage("");
    setValidatingId(draft.id);
    try {
      const updated = await validateMfitWorkoutDraft(tenantSlug, draft.id, draft.revision, apiOptions);
      setDrafts(current => current.map(item => item.id === updated.id ? updated : item));
      setMessage("Validação local concluída. A prévia externa ainda depende da conexão oficial MFIT.");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível validar o rascunho.");
    } finally {
      setValidatingId("");
    }
  }

  return (
    <section className="mfit-draft-workspace" aria-labelledby="mfit-drafts-title">
      <div className="live-panel-title">
        <div>
          <h3 id="mfit-drafts-title"><ClipboardList size={17} style={{ verticalAlign: "middle", marginRight: 7 }} />Montagem de fichas MFIT</h3>
          <p className="live-help-note">Crie e valide rascunhos dentro do KOVIAN. A gravação no MFIT permanece bloqueada até a homologação do adaptador.</p>
        </div>
        <span>Rascunho local</span>
      </div>

      <ol className="mfit-workflow-stages" aria-label="Etapas da integração MFIT">
        <li className="is-available"><strong>1</strong><span>Montagem local</span></li>
        <li className="is-available"><strong>2</strong><span>Validação</span></li>
        <li className="is-blocked"><strong>3</strong><span>Prévia MFIT</span><small>Conexão pendente</small></li>
        <li className="is-blocked"><strong>4</strong><span>Autorização</span><small>Bloqueada</small></li>
        <li className="is-blocked"><strong>5</strong><span>Confirmação</span><small>Bloqueada</small></li>
      </ol>

      {loading ? <p role="status">Carregando alunos e fichas…</p> : (
        <form className="mfit-draft-form" onSubmit={handleCreate}>
          <label>
            Aluno
            <select value={customerId} onChange={event => setCustomerId(event.target.value)} required disabled={saving || customers.length === 0}>
              <option value="">Selecione um aluno</option>
              {customers.map(customer => <option key={customer.id} value={customer.id}>{customer.fullName}</option>)}
            </select>
          </label>
          <label>
            Nome da ficha
            <input value={planName} onChange={event => setPlanName(event.target.value)} maxLength={180} required />
          </label>
          <div className="mfit-draft-form-grid">
            <label>
              Objetivo
              <select value={goal} onChange={event => setGoal(event.target.value as MfitWorkoutPlanDraft["goal"])}>
                <option value="hypertrophy">Hipertrofia</option>
                <option value="fat_reduction">Redução de gordura</option>
                <option value="fat_reduction_and_hypertrophy">Redução de gordura e hipertrofia</option>
                <option value="definition">Definição</option>
                <option value="conditioning">Condicionamento</option>
                <option value="quality_of_life">Qualidade de vida</option>
              </select>
            </label>
            <label>
              Nível
              <select value={difficulty} onChange={event => setDifficulty(event.target.value as MfitWorkoutPlanDraft["difficulty"])}>
                <option value="beginner">Iniciante</option>
                <option value="intermediate">Intermediário</option>
                <option value="advanced">Avançado</option>
                <option value="adaptation">Adaptação</option>
              </select>
            </label>
            <label>
              Início
              <input type="date" value={startDate} onChange={event => setStartDate(event.target.value)} required />
            </label>
          </div>
          <div className="mfit-draft-form-grid">
            <label>
              Sessão
              <input value={sessionName} onChange={event => setSessionName(event.target.value)} maxLength={80} required />
            </label>
            <label>
              Dia
              <select value={sessionDay} onChange={event => setSessionDay(event.target.value)}>
                {[["1","Segunda-feira"],["2","Terça-feira"],["3","Quarta-feira"],["4","Quinta-feira"],["5","Sexta-feira"],["6","Sábado"],["7","Domingo"]].map(([value, label]) => <option key={value} value={value}>{label}</option>)}
              </select>
            </label>
          </div>
          <div className="mfit-draft-form-grid">
            <label>
              Exercício
              <input value={exerciseName} onChange={event => setExerciseName(event.target.value)} placeholder="Ex.: Agachamento livre" maxLength={180} required />
            </label>
            <label>
              Séries
              <input type="number" min={1} max={20} value={setCount} onChange={event => setSetCount(Number(event.target.value))} required />
            </label>
            <label>
              Repetições
              <input value={repetitions} onChange={event => setRepetitions(event.target.value)} placeholder="8-12" maxLength={40} required />
            </label>
          </div>
          <div className="mfit-draft-form-actions">
            <button className="primary-button" type="submit" disabled={saving || !customerId || !exerciseName.trim()}>
              <Plus size={15} /> {saving ? "Salvando…" : "Salvar rascunho"}
            </button>
            <span>1 sessão e 1 exercício por rascunho nesta primeira versão.</span>
          </div>
        </form>
      )}

      {error && <p className="auth-error" role="alert">{error}</p>}
      {message && <p className="mfit-draft-success" role="status">{message}</p>}
      {customers.length === 0 && !loading && <p className="live-help-note">Nenhum aluno ativo encontrado neste workspace. Cadastre ou ative um aluno para começar.</p>}

      <div className="mfit-draft-list">
        <div className="live-panel-title"><h4>Rascunhos salvos</h4><span>{drafts.length} carregados</span></div>
        {drafts.length === 0 && !loading ? <p className="live-help-note">Ainda não há fichas em rascunho.</p> : drafts.map(draft => (
          <article className="mfit-draft-item" key={draft.id}>
            <div>
              <strong>{draft.name}</strong>
              <small>{customers.find(customer => customer.id === draft.customerId)?.fullName ?? "Aluno selecionado"} · revisão {draft.revision}</small>
              <small>Estado: {draft.workflowState} · {draft.workoutPlan.sessions.length} sessão(ões)</small>
            </div>
            <button className="text-button" type="button" disabled={validatingId === draft.id || draft.workflowState === "SUCCEEDED"} onClick={() => void handleValidate(draft)}>
              {validatingId === draft.id ? "Validando…" : "Validar"}
            </button>
          </article>
        ))}
      </div>
    </section>
  );
}
