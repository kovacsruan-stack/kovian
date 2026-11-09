import { useEffect, useMemo, useState } from "react";
import { AlertCircle, BrainCircuit, CheckCircle2, ClipboardCheck, LockKeyhole, Plus, ShieldCheck, Trash2 } from "lucide-react";
import {
  createMfitWorkoutDraft,
  getTrainerModuleOverview,
  validateMfitWorkoutDraft,
  type ApiClientOptions,
  type MfitWorkoutDraft,
  type MfitWorkoutValidation,
  type TrainerModuleOverview,
} from "../lib/api";

type TrainerModulePanelProps = {
  tenantSlug: string;
  apiOptions: ApiClientOptions;
};

type ExerciseDraft = {
  key: string;
  exerciseName: string;
  setCount: number;
  repetitions: string;
  restSeconds: number;
  notes: string;
};

const newExercise = (): ExerciseDraft => ({
  key: crypto.randomUUID(),
  exerciseName: "",
  setCount: 3,
  repetitions: "8-12",
  restSeconds: 60,
  notes: "",
});

export function TrainerModulePanel({ tenantSlug, apiOptions }: TrainerModulePanelProps) {
  const [overview, setOverview] = useState<TrainerModuleOverview | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [clientName, setClientName] = useState("");
  const [planName, setPlanName] = useState("Ficha de musculação");
  const [goal, setGoal] = useState("hypertrophy");
  const [difficulty, setDifficulty] = useState("intermediate");
  const [scheduleType, setScheduleType] = useState("weekday");
  const [startDate, setStartDate] = useState(new Date().toISOString().slice(0, 10));
  const [durationWeeks, setDurationWeeks] = useState(8);
  const [sessionName, setSessionName] = useState("Treino A");
  const [sessionDay, setSessionDay] = useState("Monday");
  const [circuit, setCircuit] = useState(false);
  const [exercises, setExercises] = useState<ExerciseDraft[]>([newExercise()]);
  const [saving, setSaving] = useState(false);
  const [draft, setDraft] = useState<MfitWorkoutDraft | null>(null);
  const [validation, setValidation] = useState<MfitWorkoutValidation | null>(null);
  const [workflowError, setWorkflowError] = useState("");
  const [notice, setNotice] = useState("");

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

  const localPreview = useMemo(() => ({
    clientName: clientName.trim(),
    planName: planName.trim(),
    goal,
    difficulty,
    scheduleType,
    startDate,
    durationWeeks,
    session: {
      name: sessionName.trim(),
      day: sessionDay,
      circuit,
      exercises: exercises.map(item => ({
        exercise_name: item.exerciseName.trim(),
        prescriptions: [{
          set_count: item.setCount,
          repetitions: item.repetitions.trim(),
          rest_seconds: item.restSeconds,
          notes: item.notes.trim(),
        }],
      })),
    },
  }), [clientName, planName, goal, difficulty, scheduleType, startDate, durationWeeks, sessionName, sessionDay, circuit, exercises]);

  function updateExercise(key: string, patch: Partial<ExerciseDraft>) {
    setExercises(current => current.map(item => item.key === key ? { ...item, ...patch } : item));
    setDraft(null);
    setValidation(null);
    setNotice("");
  }

  function buildPlan() {
    return {
      name: planName.trim(),
      goal,
      difficulty,
      schedule_type: scheduleType,
      start_date: startDate,
      duration_weeks: durationWeeks,
      sessions: [{
        name: sessionName.trim(),
        day: sessionDay,
        circuit,
        exercises: exercises.map(item => ({
          exercise_name: item.exerciseName.trim(),
          prescriptions: [{
            set_count: item.setCount,
            repetitions: item.repetitions.trim(),
            rest_seconds: item.restSeconds,
            ...(item.notes.trim() ? { notes: item.notes.trim() } : {}),
          }],
        })),
      }],
    };
  }

  async function saveDraft() {
    setSaving(true);
    setWorkflowError("");
    setNotice("");
    setValidation(null);
    try {
      const created = await createMfitWorkoutDraft(
        tenantSlug,
        { clientName: clientName.trim(), plan: buildPlan() },
        apiOptions,
      );
      setDraft(created);
      setNotice("Rascunho salvo no KOVIAN. Nenhuma alteração foi enviada ao MFIT.");
    } catch (cause) {
      setWorkflowError(cause instanceof Error ? cause.message : "Não foi possível salvar o rascunho.");
    } finally {
      setSaving(false);
    }
  }

  async function validateDraft() {
    if (!draft) return;
    setSaving(true);
    setWorkflowError("");
    setNotice("");
    try {
      const result = await validateMfitWorkoutDraft(tenantSlug, draft.id, apiOptions);
      setValidation(result);
      setNotice(result.valid
        ? "Validação estrutural concluída. A prévia do provedor ainda depende da conexão oficial MFIT."
        : "A ficha precisa de correções antes de solicitar uma prévia.");
    } catch (cause) {
      setWorkflowError(cause instanceof Error ? cause.message : "Não foi possível validar a ficha.");
    } finally {
      setSaving(false);
    }
  }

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
        Módulo nativo do KOVIAN para reunir alunos, treinamento, avaliações e operação do Studio na mesma plataforma. A integração MFIT permanece em homologação e não simula gravações externas.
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

      <div className="live-panel-title"><h3>Montagem de ficha MFIT</h3><span>Rascunho local</span></div>
      <p className="live-help-note">
        Monte uma sessão e suas prescrições. O KOVIAN salva o rascunho no workspace, valida a estrutura e prepara o conteúdo para a futura prévia MFIT. Ainda não existe envio ao provedor.
      </p>
      <div className="live-data-grid">
        <label>Aluno
          <input value={clientName} onChange={event => { setClientName(event.target.value); setDraft(null); setValidation(null); }} maxLength={180} placeholder="Nome do aluno" />
        </label>
        <label>Nome da ficha
          <input value={planName} onChange={event => { setPlanName(event.target.value); setDraft(null); setValidation(null); }} maxLength={180} />
        </label>
        <label>Objetivo
          <select value={goal} onChange={event => { setGoal(event.target.value); setDraft(null); setValidation(null); }}>
            <option value="hypertrophy">Hipertrofia</option>
            <option value="fat_reduction">Redução de gordura</option>
            <option value="fat_reduction_and_hypertrophy">Redução de gordura e hipertrofia</option>
            <option value="definition">Definição</option>
            <option value="conditioning">Condicionamento</option>
            <option value="quality_of_life">Qualidade de vida</option>
          </select>
        </label>
        <label>Nível
          <select value={difficulty} onChange={event => { setDifficulty(event.target.value); setDraft(null); setValidation(null); }}>
            <option value="beginner">Iniciante</option>
            <option value="intermediate">Intermediário</option>
            <option value="advanced">Avançado</option>
            <option value="adaptation">Adaptação</option>
          </select>
        </label>
        <label>Tipo de agenda
          <select value={scheduleType} onChange={event => { setScheduleType(event.target.value); setDraft(null); setValidation(null); }}>
            <option value="weekday">Dias da semana</option>
            <option value="numeric">Numérica</option>
          </select>
        </label>
        <label>Início
          <input type="date" value={startDate} onChange={event => { setStartDate(event.target.value); setDraft(null); setValidation(null); }} />
        </label>
        <label>Duração (semanas)
          <input type="number" min={1} max={104} value={durationWeeks} onChange={event => { setDurationWeeks(Number(event.target.value)); setDraft(null); setValidation(null); }} />
        </label>
        <label>Sessão
          <input value={sessionName} onChange={event => { setSessionName(event.target.value); setDraft(null); setValidation(null); }} maxLength={120} />
        </label>
        <label>Dia
          <select value={sessionDay} onChange={event => { setSessionDay(event.target.value); setDraft(null); setValidation(null); }}>
            <option value="Monday">Segunda-feira</option><option value="Tuesday">Terça-feira</option>
            <option value="Wednesday">Quarta-feira</option><option value="Thursday">Quinta-feira</option>
            <option value="Friday">Sexta-feira</option><option value="Saturday">Sábado</option><option value="Sunday">Domingo</option>
          </select>
        </label>
      </div>
      <label className="live-checkbox">
        <input type="checkbox" checked={circuit} onChange={event => { setCircuit(event.target.checked); setDraft(null); setValidation(null); }} />
        Sessão em circuito
      </label>

      <div className="live-panel-title"><h3>Exercícios e prescrições</h3><button type="button" className="secondary-button" onClick={() => { setExercises(items => [...items, newExercise()]); setDraft(null); setValidation(null); }}><Plus size={15} /> Adicionar exercício</button></div>
      {exercises.map((exercise, index) => (
        <article className="live-panel" key={exercise.key}>
          <div className="live-panel-title">
            <h4>Exercício {index + 1}</h4>
            <button type="button" className="icon-button" aria-label={`Remover exercício ${index + 1}`} disabled={exercises.length === 1} onClick={() => { setExercises(items => items.filter(item => item.key !== exercise.key)); setDraft(null); setValidation(null); }}><Trash2 size={16} /></button>
          </div>
          <div className="live-data-grid">
            <label>Nome do exercício
              <input value={exercise.exerciseName} onChange={event => updateExercise(exercise.key, { exerciseName: event.target.value })} maxLength={180} placeholder="Ex.: Supino reto com barra" />
            </label>
            <label>Séries
              <input type="number" min={1} max={20} value={exercise.setCount} onChange={event => updateExercise(exercise.key, { setCount: Number(event.target.value) })} />
            </label>
            <label>Repetições
              <input value={exercise.repetitions} onChange={event => updateExercise(exercise.key, { repetitions: event.target.value })} maxLength={40} placeholder="8-12" />
            </label>
            <label>Descanso (segundos)
              <input type="number" min={0} max={3600} value={exercise.restSeconds} onChange={event => updateExercise(exercise.key, { restSeconds: Number(event.target.value) })} />
            </label>
            <label>Observações / intensificador
              <input value={exercise.notes} onChange={event => updateExercise(exercise.key, { notes: event.target.value })} maxLength={500} placeholder="Ex.: drop-set na última série..." />
            </label>
          </div>
        </article>
      ))}

      <div className="live-panel-title"><h3>Prévia local</h3><span>{exercises.length} exercícios</span></div>
      <div className="live-panel" aria-live="polite">
        <strong>{localPreview.planName || "Ficha sem nome"} · {localPreview.clientName || "Aluno não informado"}</strong>
        <p>{localPreview.session.name} · {localPreview.session.day} · {localPreview.durationWeeks} semanas</p>
        <ul className="live-list">
          {localPreview.session.exercises.map((item, index) => (
            <li key={index}><div><strong>{item.exercise_name || "Exercício sem nome"}</strong><small>{item.prescriptions[0].set_count} × {item.prescriptions[0].repetitions} · descanso {item.prescriptions[0].rest_seconds}s</small><small>{item.prescriptions[0].notes || "Sem observações"}</small></div></li>
          ))}
        </ul>
      </div>
      <div className="live-panel-title">
        <button type="button" className="primary-button" disabled={saving || !clientName.trim() || !planName.trim()} onClick={() => void saveDraft()}>
          {saving ? "Salvando…" : "Salvar rascunho"}
        </button>
        <button type="button" className="secondary-button" disabled={saving || !draft} onClick={() => void validateDraft()}>
          <ClipboardCheck size={16} /> Validar ficha
        </button>
      </div>
      {notice && <p className="live-success-note" role="status">{notice}</p>}
      {workflowError && <p className="auth-error" role="alert">{workflowError}</p>}
      {validation && (
        <div className="live-panel" role="status">
          <strong>{validation.valid ? "Ficha validada estruturalmente" : "Ajustes necessários"}</strong>
          {validation.errors.length > 0 && <ul>{validation.errors.map((item, index) => <li key={index}>{item}</li>)}</ul>}
          <small>Estado: {validation.state} · Hash da ficha: {validation.planSha256.slice(0, 12)}…</small>
        </div>
      )}
      {draft && (
        <p className="live-help-note">Rascunho salvo · {draft.id} · estado {draft.state}. A prévia MFIT, autorização e confirmação externa permanecem bloqueadas até a homologação da conexão oficial.</p>
      )}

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
        O catálogo não representa uma conexão ativa. A sessão MCP do ChatGPT não compartilha credenciais com o backend KOVIAN. Nenhuma consulta ou alteração externa é executada por esta tela.
      </p>
    </section>
  );
}
