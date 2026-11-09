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
  combinationKey: string;
  dropSet: boolean;
  dropSetRepetitions: string;
};

type SessionDraft = {
  key: string;
  name: string;
  day: string;
  circuit: boolean;
  exercises: ExerciseDraft[];
};

const newExercise = (): ExerciseDraft => ({
  key: crypto.randomUUID(),
  exerciseName: "",
  setCount: 3,
  repetitions: "8-12",
  restSeconds: 60,
  notes: "",
  combinationKey: "",
  dropSet: false,
  dropSetRepetitions: "6-8",
});

const newSession = (): SessionDraft => ({
  key: crypto.randomUUID(),
  name: "Treino A",
  day: "Monday",
  circuit: false,
  exercises: [newExercise()],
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
  const [sessions, setSessions] = useState<SessionDraft[]>([newSession()]);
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
    durationWeeks,
    sessions: sessions.map(session => ({
      name: session.name.trim(),
      day: session.day,
      circuit: session.circuit,
      exercises: session.exercises.map(item => ({
        exercise_name: item.exerciseName.trim(),
        combination_key: item.combinationKey.trim(),
        prescriptions: [
          {
            set_count: item.setCount,
            repetitions: item.repetitions.trim(),
            rest_seconds: item.restSeconds,
            notes: item.notes.trim(),
          },
          ...(item.dropSet ? [{
            set_count: 1,
            repetitions: item.dropSetRepetitions.trim(),
            rest_seconds: 0,
            notes: "Drop-set: reduzir a carga após a última série principal e continuar até próximo da falha técnica.",
          }] : []),
        ],
      })),
    })),
  }), [clientName, planName, durationWeeks, sessions]);

  function invalidateDraft() {
    setDraft(null);
    setValidation(null);
    setNotice("");
  }

  function updateSession(sessionKey: string, patch: Partial<SessionDraft>) {
    setSessions(current => current.map(session => session.key === sessionKey ? { ...session, ...patch } : session));
    invalidateDraft();
  }

  function updateExercise(sessionKey: string, exerciseKey: string, patch: Partial<ExerciseDraft>) {
    setSessions(current => current.map(session => session.key !== sessionKey ? session : {
      ...session,
      exercises: session.exercises.map(item => item.key === exerciseKey ? { ...item, ...patch } : item),
    }));
    invalidateDraft();
  }

  function buildPlan() {
    return {
      name: planName.trim(),
      goal,
      difficulty,
      schedule_type: scheduleType,
      start_date: startDate,
      duration_weeks: durationWeeks,
      sessions: sessions.map(session => ({
        name: session.name.trim(),
        day: session.day,
        circuit: session.circuit,
        exercises: session.exercises.map(item => ({
          exercise_name: item.exerciseName.trim(),
          ...(item.combinationKey.trim() ? { combination_key: item.combinationKey.trim() } : {}),
          prescriptions: [
            {
              set_count: item.setCount,
              repetitions: item.repetitions.trim(),
              rest_seconds: item.restSeconds,
              ...(item.notes.trim() ? { notes: item.notes.trim() } : {}),
            },
            ...(item.dropSet ? [{
              set_count: 1,
              repetitions: item.dropSetRepetitions.trim(),
              rest_seconds: 0,
              notes: "Drop-set: reduzir a carga após a última série principal e continuar até próximo da falha técnica.",
            }] : []),
          ],
        })),
      })),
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
      <div className="live-panel-title">
        <h3>Sessões da ficha</h3>
        <button type="button" className="secondary-button" disabled={sessions.length >= 14} onClick={() => { setSessions(items => [...items, { ...newSession(), name: `Treino ${String.fromCharCode(65 + items.length)}` }]); invalidateDraft(); }}>
          <Plus size={15} /> Adicionar sessão
        </button>
      </div>
      {sessions.map((session, sessionIndex) => (
        <article className="live-panel" key={session.key}>
          <div className="live-panel-title">
            <h3>Sessão {sessionIndex + 1}</h3>
            <button type="button" className="icon-button" aria-label={`Remover sessão ${sessionIndex + 1}`} disabled={sessions.length === 1} onClick={() => { setSessions(items => items.filter(item => item.key !== session.key)); invalidateDraft(); }}>
              <Trash2 size={16} />
            </button>
          </div>
          <div className="live-data-grid">
            <label>Nome da sessão
              <input value={session.name} onChange={event => updateSession(session.key, { name: event.target.value })} maxLength={120} />
            </label>
            <label>Dia
              <select value={session.day} onChange={event => updateSession(session.key, { day: event.target.value })}>
                <option value="Monday">Segunda-feira</option><option value="Tuesday">Terça-feira</option>
                <option value="Wednesday">Quarta-feira</option><option value="Thursday">Quinta-feira</option>
                <option value="Friday">Sexta-feira</option><option value="Saturday">Sábado</option><option value="Sunday">Domingo</option>
              </select>
            </label>
            <label className="live-checkbox">
              <input type="checkbox" checked={session.circuit} onChange={event => updateSession(session.key, { circuit: event.target.checked })} />
              Sessão em circuito
            </label>
          </div>
          <div className="live-panel-title">
            <h4>Exercícios e prescrições</h4>
            <button type="button" className="secondary-button" disabled={session.exercises.length >= 100} onClick={() => { setSessions(items => items.map(item => item.key === session.key ? { ...item, exercises: [...item.exercises, newExercise()] } : item)); invalidateDraft(); }}>
              <Plus size={15} /> Adicionar exercício
            </button>
          </div>
          {session.exercises.map((exercise, exerciseIndex) => (
            <article className="live-panel" key={exercise.key}>
              <div className="live-panel-title">
                <h4>Exercício {exerciseIndex + 1}</h4>
                <button type="button" className="icon-button" aria-label={`Remover exercício ${exerciseIndex + 1}`} disabled={session.exercises.length === 1} onClick={() => { setSessions(items => items.map(item => item.key === session.key ? { ...item, exercises: item.exercises.filter(row => row.key !== exercise.key) } : item)); invalidateDraft(); }}>
                  <Trash2 size={16} />
                </button>
              </div>
              <div className="live-data-grid">
                <label>Nome do exercício
                  <input value={exercise.exerciseName} onChange={event => updateExercise(session.key, exercise.key, { exerciseName: event.target.value })} maxLength={180} placeholder="Ex.: Supino reto com barra" />
                </label>
                <label>Séries principais
                  <input type="number" min={1} max={20} value={exercise.setCount} onChange={event => updateExercise(session.key, exercise.key, { setCount: Number(event.target.value) })} />
                </label>
                <label>Repetições
                  <input value={exercise.repetitions} onChange={event => updateExercise(session.key, exercise.key, { repetitions: event.target.value })} maxLength={40} placeholder="8-12" />
                </label>
                <label>Descanso (segundos)
                  <input type="number" min={0} max={3600} value={exercise.restSeconds} onChange={event => updateExercise(session.key, exercise.key, { restSeconds: Number(event.target.value) })} />
                </label>
                <label>Grupo bi-set / super-set
                  <input value={exercise.combinationKey} onChange={event => updateExercise(session.key, exercise.key, { combinationKey: event.target.value })} maxLength={40} placeholder="Ex.: A1 (use o mesmo grupo nos exercícios combinados)" />
                </label>
                <label>Observações / intensificador
                  <input value={exercise.notes} onChange={event => updateExercise(session.key, exercise.key, { notes: event.target.value })} maxLength={500} placeholder="Ex.: pausa de 2 segundos na contração..." />
                </label>
                <label className="live-checkbox">
                  <input type="checkbox" checked={exercise.dropSet} onChange={event => updateExercise(session.key, exercise.key, { dropSet: event.target.checked })} />
                  Drop-set na última série
                </label>
                {exercise.dropSet && (
                  <label>Repetições após reduzir a carga
                    <input value={exercise.dropSetRepetitions} onChange={event => updateExercise(session.key, exercise.key, { dropSetRepetitions: event.target.value })} maxLength={40} />
                  </label>
                )}
              </div>
            </article>
          ))}
        </article>
      ))}

      <div className="live-panel-title"><h3>Prévia local</h3><span>{sessions.length} sessões · {sessions.reduce((total, session) => total + session.exercises.length, 0)} exercícios</span></div>
      <div className="live-panel" aria-live="polite">
        <strong>{localPreview.planName || "Ficha sem nome"} · {localPreview.clientName || "Aluno não informado"}</strong>
        <p>{localPreview.durationWeeks} semanas</p>
        {localPreview.sessions.map((session, sessionIndex) => (
          <div key={sessionIndex}>
            <strong>{session.name || "Sessão sem nome"} · {session.day}</strong>
            <ul className="live-list">
              {session.exercises.map((item, index) => (
                <li key={index}><div><strong>{item.exercise_name || "Exercício sem nome"}</strong><small>{item.prescriptions[0].set_count} × {item.prescriptions[0].repetitions} · descanso {item.prescriptions[0].rest_seconds}s</small>
                  {item.combination_key && <small>Grupo combinado: {item.combination_key}</small>}
                  {item.prescriptions[1] && <small>Drop-set: 1 × {item.prescriptions[1].repetitions} · redução de carga · sem pausa</small>}
                  <small>{item.prescriptions[0].notes || "Sem observações"}</small></div></li>
              ))}
            </ul>
          </div>
        ))}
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
