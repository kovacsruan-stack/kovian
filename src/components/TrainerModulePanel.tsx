import { useEffect, useState } from "react";
import {
  Activity,
  AlertCircle,
  BrainCircuit,
  CheckCircle2,
  ClipboardList,
  Dumbbell,
  LockKeyhole,
  ShieldCheck,
  Sparkles,
} from "lucide-react";
import {
  approveTrainerNutritionPlan,
  applyDesktopAutoUpdateDecision,
  calculateTrainerNutritionTargets,
  confirmTrainerMfitOperation,
  confirmTrainerWorkoutPlan,
  createTrainerMfitPreview,
  getDesktopAutoUpdateStatus,
  getTrainerDashboard,
  getTrainerModuleOverview,
  listTrainerExerciseCatalog,
  listTrainerMfitOperations,
  listTrainerNutritionPlans,
  listTrainerStudentProfiles,
  listTrainerWorkouts,
  requestTrainerAiAssistance,
  switchDesktopAutoUpdateChannel,
  type ApiClientOptions,
  type AutoUpdateStatusView,
  type TrainerAiAssistanceResult,
  type TrainerDashboardSummary,
  type TrainerExerciseCatalogItem,
  type TrainerMfitSyncOperation,
  type TrainerModuleOverview,
  type TrainerNutritionalTargetsCalculation,
  type TrainerNutritionPlan,
  type TrainerStudentProfile,
  type TrainerWorkoutPlan,
} from "../lib/api";
import { createSecureIdempotencyKey } from "../lib/secure-id";

type TrainerModulePanelProps = {
  tenantSlug: string;
  apiOptions: ApiClientOptions;
};

export function TrainerModulePanel({ tenantSlug, apiOptions }: TrainerModulePanelProps) {
  const [overview, setOverview] = useState<TrainerModuleOverview | null>(null);
  const [dashboard, setDashboard] = useState<TrainerDashboardSummary | null>(null);
  const [students, setStudents] = useState<TrainerStudentProfile[]>([]);
  const [workouts, setWorkouts] = useState<TrainerWorkoutPlan[]>([]);
  const [exercises, setExercises] = useState<TrainerExerciseCatalogItem[]>([]);
  const [nutritionPlans, setNutritionPlans] = useState<TrainerNutritionPlan[]>([]);
  const [nutritionCalc, setNutritionCalc] = useState<TrainerNutritionalTargetsCalculation | null>(null);
  const [nutriWeightKg, setNutriWeightKg] = useState("78");
  const [nutriHeightCm, setNutriHeightCm] = useState("176");
  const [nutriAge, setNutriAge] = useState("29");
  const [nutriObjective, setNutriObjective] = useState("HIPERTROFIA");
  const [nutriBusy, setNutriBusy] = useState(false);
  const [mfitOps, setMfitOps] = useState<TrainerMfitSyncOperation[]>([]);
  const [aiResult, setAiResult] = useState<TrainerAiAssistanceResult | null>(null);
  const [aiGoal, setAiGoal] = useState("Hipertrofia e controle de carga semanal");
  const [aiTask, setAiTask] = useState<TrainerAiAssistanceResult["taskType"]>("WORKOUT_DRAFT");
  const [aiSplit, setAiSplit] = useState("A");
  const [aiBusy, setAiBusy] = useState(false);
  const [mfitBusy, setMfitBusy] = useState(false);
  const [autoUpdate, setAutoUpdate] = useState<AutoUpdateStatusView | null>(null);
  const [updateBusy, setUpdateBusy] = useState(false);
  const [downloadProgressPct, setDownloadProgressPct] = useState(100);
  const [actionNotice, setActionNotice] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError("");
    setOverview(null);

    const requestOpts = { ...apiOptions, signal: controller.signal };

    void getTrainerModuleOverview(tenantSlug, requestOpts)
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

    void Promise.allSettled([
      getTrainerDashboard(tenantSlug, requestOpts),
      listTrainerStudentProfiles(tenantSlug, requestOpts),
      listTrainerWorkouts(tenantSlug, requestOpts),
      listTrainerMfitOperations(tenantSlug, requestOpts),
      listTrainerExerciseCatalog(tenantSlug, requestOpts),
      listTrainerNutritionPlans(tenantSlug, requestOpts),
      getDesktopAutoUpdateStatus(requestOpts),
    ]).then(([dashRes, studRes, workRes, mfitRes, exRes, nutRes, updRes]) => {
      if (controller.signal.aborted) return;
      if (dashRes.status === "fulfilled") setDashboard(dashRes.value);
      if (studRes.status === "fulfilled") setStudents(studRes.value);
      if (workRes.status === "fulfilled") setWorkouts(workRes.value);
      if (mfitRes.status === "fulfilled") setMfitOps(mfitRes.value);
      if (exRes.status === "fulfilled") setExercises(exRes.value);
      if (nutRes.status === "fulfilled") setNutritionPlans(nutRes.value);
      if (updRes.status === "fulfilled") setAutoUpdate(updRes.value);
    });

    return () => controller.abort();
  }, [tenantSlug, apiOptions.accessToken, apiOptions.baseUrl]);

  const handleSwitchUpdateChannel = async (channel: "STABLE" | "BETA") => {
    if (updateBusy) return;
    setUpdateBusy(true);
    try {
      const updated = await switchDesktopAutoUpdateChannel(channel, apiOptions);
      setAutoUpdate(updated);
      setActionNotice(`Canal KOVIAN Auto Update definido para ${updated.channel}.`);
    } catch (cause) {
      setActionNotice(cause instanceof Error ? cause.message : "Falha ao alterar canal de atualização.");
    } finally {
      setUpdateBusy(false);
    }
  };

  const handleUpdateDecision = async (action: "INSTALL_NOW" | "INSTALL_LATER" | "RECOVER_FAILED_UPDATE") => {
    if (updateBusy) return;
    setUpdateBusy(true);
    setDownloadProgressPct(action === "INSTALL_NOW" ? 100 : downloadProgressPct);
    try {
      const criticalBusy = aiBusy || mfitBusy || nutriBusy;
      const decision = await applyDesktopAutoUpdateDecision(
        { action, criticalOperationInProgress: criticalBusy },
        apiOptions,
      );
      setActionNotice(decision.message);
      const status = await getDesktopAutoUpdateStatus(apiOptions);
      setAutoUpdate(status);
    } catch (cause) {
      setActionNotice(cause instanceof Error ? cause.message : "Falha ao processar ação do KOVIAN Auto Update.");
    } finally {
      setUpdateBusy(false);
    }
  };

  const handleGenerateAiDraft = async () => {
    if (aiBusy || !aiGoal.trim()) return;
    setAiBusy(true);
    setActionNotice("");
    try {
      const result = await requestTrainerAiAssistance(
        tenantSlug,
        {
          taskType: aiTask,
          goal: aiGoal.trim(),
          experienceLevel: "INTERMEDIATE",
          weeklyFrequency: 4,
          splitCode: aiSplit,
          contextNotes: "Preservar sobrecarga progressiva controlada e técnica limpa.",
        },
        apiOptions
      );
      setAiResult(result);
      setActionNotice("Sugestão gerada com proteção de PII. Nenhuma prescrição ativa foi alterada sem sua confirmação.");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Falha ao consultar o roteador híbrido de IA.");
    } finally {
      setAiBusy(false);
    }
  };

  const handleConfirmWorkout = async (workoutId: string) => {
    try {
      const updated = await confirmTrainerWorkoutPlan(tenantSlug, workoutId, apiOptions);
      setWorkouts(prev => prev.map(w => (w.id === updated.id ? updated : w)));
      setActionNotice(`Treino "${updated.title}" confirmado pelo treinador e marcado como ATIVO.`);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível confirmar o treino.");
    }
  };

  const handleCreateSampleMfitPreview = async () => {
    if (mfitBusy) return;
    setMfitBusy(true);
    setActionNotice("");
    try {
      const created = await createTrainerMfitPreview(
        tenantSlug,
        {
          capabilityKey: "workouts.structure.preview",
          operationSummary: "Preview de atualização estrutural de rotina (Divisão " + aiSplit + ")",
          previewPayload: { split: aiSplit, goal: aiGoal.trim() },
          idempotencyKey: createSecureIdempotencyKey(),
        },
        apiOptions
      );
      setMfitOps(prev => [created, ...prev]);
      setActionNotice("Preview MFIT registrado localmente. Aguardando aprovação humana explícita.");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível registrar o preview MFIT.");
    } finally {
      setMfitBusy(false);
    }
  };

  const handleConfirmMfitPreview = async (operationId: string) => {
    if (mfitBusy) return;
    setMfitBusy(true);
    try {
      const confirmed = await confirmTrainerMfitOperation(tenantSlug, operationId, apiOptions);
      setMfitOps(prev => prev.map(op => (op.id === confirmed.id ? confirmed : op)));
      setActionNotice(confirmed.message);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível confirmar a operação MFIT.");
    } finally {
      setMfitBusy(false);
    }
  };

  const handleCalculateNutrition = async () => {
    if (nutriBusy) return;
    setNutriBusy(true);
    try {
      const result = await calculateTrainerNutritionTargets(
        tenantSlug,
        {
          weightKg: Number(nutriWeightKg) || 78,
          heightCm: Number(nutriHeightCm) || 176,
          ageYears: Number(nutriAge) || 29,
          biologicalSex: "M",
          activityFactor: 1.55,
          objective: nutriObjective,
        },
        apiOptions
      );
      setNutritionCalc(result);
      setActionNotice("Metas energéticas e distribuição de macronutrientes calculadas (Mifflin-St Jeor).");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível calcular as metas nutricionais.");
    } finally {
      setNutriBusy(false);
    }
  };

  const handleApproveNutritionPlan = async (planId: string) => {
    try {
      const approved = await approveTrainerNutritionPlan(
        tenantSlug,
        planId,
        { nutritionistName: "Nutricionista Responsável", nutritionistCrn: "CRN-3 12345" },
        apiOptions
      );
      setNutritionPlans(prev => prev.map(p => (p.id === approved.id ? approved : p)));
      setActionNotice(`Plano nutricional "${approved.title}" aprovado por nutricionista habilitado.`);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível aprovar o plano nutricional.");
    }
  };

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
        <span>Módulo de treinamento</span>
      </div>
      <p>
        Organize treinos, acompanhe a evolução e use a IA como apoio para preparar sugestões. Você revisa e confirma qualquer treino antes de ativá-lo.
      </p>

      {actionNotice && <p className="live-help-note" role="status"><strong>Atualização:</strong> {actionNotice}</p>}

      <div className="live-data-grid" data-module-section="integration-status">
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

      {dashboard && (
        <div className="live-data-grid" style={{ marginTop: 14 }} data-module-section="ai-technical-dashboard">
          <article className="live-panel">
            <div className="live-panel-title"><h3>Perfis de atletas</h3><Activity size={17} /></div>
            <strong>{dashboard.activeStudents} alunos ativos</strong>
            <small>{dashboard.sessionsLoggedLast30Days} sessões registradas (30d) · {dashboard.physicalAssessmentsCount} avaliações físicas</small>
          </article>
          <article className="live-panel">
            <div className="live-panel-title"><h3>Prescrições e periodização</h3><Dumbbell size={17} /></div>
            <strong>{dashboard.activeWorkouts} treinos ativos · {dashboard.draftWorkoutsPendingApproval} rascunhos</strong>
            <small>Todo rascunho exige aprovação humana antes de ativar</small>
          </article>
          <article className="live-panel">
            <div className="live-panel-title"><h3>Roteador Híbrido de IA</h3><Sparkles size={17} /></div>
            <strong>Modo {dashboard.aiRouter.routingMode} · {dashboard.aiRouter.activeModel}</strong>
            <small>Redação de PII: {dashboard.aiRouter.piiRedactionEnabled ? "Ativa" : "Inativa"} · Confirmação humana: Obrigatória</small>
          </article>
        </div>
      )}

      <div className="live-panel" style={{ marginTop: 14 }}>
        <div className="live-panel-title">
          <h3><Sparkles size={16} style={{ verticalAlign: "middle", marginRight: 6 }} />Criar com Treinador Ruan IA</h3>
          <span>Você revisa antes de ativar</span>
        </div>
        <div className="live-form-pair">
          <label>
            O que você precisa?
            <select value={aiTask} onChange={e => setAiTask(e.target.value as TrainerAiAssistanceResult["taskType"])}>
              <option value="WORKOUT_DRAFT">Rascunho de prescrição de treino</option>
              <option value="PROGRESSION_ANALYSIS">Análise de progressão de carga e aderência</option>
              <option value="ASSESSMENT_COMPARISON">Síntese de avaliação física</option>
              <option value="STUDENT_FEEDBACK">Rascunho de feedback para o aluno</option>
              <option value="NUTRITION_ORGANIZATION">Organização alimentar e suporte nutricional</option>
            </select>
          </label>
          <label>
            Divisão do treino
            <select value={aiSplit} onChange={e => setAiSplit(e.target.value)}>
              <option value="A">Treino A (Superior / Push-Pull)</option>
              <option value="B">Treino B (Inferior / Força e Hipertrofia)</option>
              <option value="FULL">Full Body Estruturado</option>
            </select>
          </label>
        </div>
        <label>
          Objetivo e foco do mesociclo
          <input
            type="text"
            maxLength={200}
            value={aiGoal}
            onChange={e => setAiGoal(e.target.value)}
            placeholder="Ex.: Hipertrofia de dorsais e controle de carga articular"
          />
        </label>
        <div className="live-row-actions" style={{ marginTop: 8 }}>
          <button type="button" className="primary-button" disabled={aiBusy} onClick={() => void handleGenerateAiDraft()}>
            {aiBusy ? "Processando…" : "Gerar sugestão técnica (Rascunho)"}
          </button>
          <button type="button" className="secondary-button" disabled={mfitBusy} onClick={() => void handleCreateSampleMfitPreview()} data-module-action="mfit-preview">
            Preparar preview governado MFIT
          </button>
        </div>

        {aiResult && (
          <article className="live-record" style={{ marginTop: 12, display: "block" }}>
            <div>
              <strong>Resultado ({aiResult.selectedProvider} · {aiResult.modelName})</strong>
              <p style={{ marginTop: 6 }}>{aiResult.recommendationText}</p>
              {aiResult.suggestedExercises.length > 0 && (
                <ul className="live-list" style={{ marginTop: 8 }}>
                  {aiResult.suggestedExercises.map((ex, idx) => (
                    <li key={idx}>
                      <div>
                        <strong>{ex.exerciseName}</strong>
                        <small>{ex.sets} séries × {ex.reps} · {ex.targetIntensity} · descanso {ex.restSeconds}s</small>
                        <small>{ex.progressionNote}</small>
                      </div>
                    </li>
                  ))}
                </ul>
              )}
              <small style={{ display: "block", marginTop: 8 }}>{aiResult.disclaimer}</small>
            </div>
          </article>
        )}
      </div>

      {workouts.length > 0 && (
        <div className="live-panel" style={{ marginTop: 14 }}>
          <div className="live-panel-title"><h3><ClipboardList size={16} style={{ verticalAlign: "middle", marginRight: 6 }} />Planos de treino e rascunhos ({workouts.length})</h3><span>Governança ativa</span></div>
          <ul className="live-list">
            {workouts.map(workout => (
              <li key={workout.id}>
                <div>
                  <strong>{workout.customerName} · {workout.title} (Split {workout.splitCode})</strong>
                  <small>Fase: {workout.mesocyclePhase} · Origem: {workout.origin} · Exercícios: {workout.exercises.length}</small>
                </div>
                <div className="live-row-actions">
                  <span>{workout.status === "ACTIVE" ? "ATIVO (Confirmado)" : "RASCUNHO (Pendente)"}</span>
                  {workout.status === "DRAFT" && (
                    <button type="button" className="primary-button" onClick={() => void handleConfirmWorkout(workout.id)}>
                      Confirmar e ativar
                    </button>
                  )}
                </div>
              </li>
            ))}
          </ul>
        </div>
      )}

      {students.length > 0 && (
        <div className="live-panel" style={{ marginTop: 14 }}>
          <div className="live-panel-title"><h3>Perfis esportivos vinculados ({students.length})</h3><span>Domínio local</span></div>
          <ul className="live-list">
            {students.map(student => (
              <li key={student.id}>
                <div>
                  <strong>{student.customerName} · {student.trainingGoal}</strong>
                  <small>Nível: {student.experienceLevel} · {student.weeklyFrequency}x/semana · Equipamento: {student.equipmentAccess}</small>
                </div>
                <span>{student.status}</span>
              </li>
            ))}
          </ul>
        </div>
      )}

      {mfitOps.length > 0 && (
        <div className="live-panel" style={{ marginTop: 14 }} data-module-section="mfit-operations">
          <div className="live-panel-title"><h3>Fila de operações governadas MFIT ({mfitOps.length})</h3><span>Preview &amp; Confirmação</span></div>
          <ul className="live-list">
            {mfitOps.map(op => (
              <li key={op.id}>
                <div>
                  <strong>{op.capabilityKey} · {op.operationSummary}</strong>
                  <small>Idempotência: {op.idempotencyKey} · Status: {op.status}</small>
                </div>
                <div className="live-row-actions">
                  {op.status === "PREVIEWED" ? (
                    <button type="button" className="primary-button" disabled={mfitBusy} onClick={() => void handleConfirmMfitPreview(op.id)}>
                      Aprovar preview
                    </button>
                  ) : (
                    <span>{op.status}</span>
                  )}
                </div>
              </li>
            ))}
          </ul>
        </div>
      )}



      <div className="live-panel" style={{ marginTop: 14 }} data-module-section="smart-nutrition">
        <div className="live-panel-title">
          <h3>Nutrição Inteligente &amp; Calculadora Energética</h3>
          <span>Validação CRN obrigatória</span>
        </div>
        <div className="live-form-pair">
          <label>
            Peso (kg)
            <input type="number" min={35} max={250} value={nutriWeightKg} onChange={e => setNutriWeightKg(e.target.value)} />
          </label>
          <label>
            Altura (cm)
            <input type="number" min={120} max={230} value={nutriHeightCm} onChange={e => setNutriHeightCm(e.target.value)} />
          </label>
          <label>
            Idade
            <input type="number" min={14} max={95} value={nutriAge} onChange={e => setNutriAge(e.target.value)} />
          </label>
          <label>
            Objetivo energético
            <select value={nutriObjective} onChange={e => setNutriObjective(e.target.value)}>
              <option value="HIPERTROFIA">Hipertrofia (+300 kcal)</option>
              <option value="MANUTENCAO">Manutenção / Recomposição</option>
              <option value="EMAGRECIMENTO">Definição / Déficit (-400 kcal)</option>
            </select>
          </label>
        </div>
        <div className="live-row-actions" style={{ marginTop: 8 }}>
          <button type="button" className="secondary-button" disabled={nutriBusy} onClick={() => void handleCalculateNutrition()}>
            {nutriBusy ? "Calculando…" : "Calcular TMB, GET e Macronutrientes"}
          </button>
        </div>
        {nutritionCalc && (
          <article className="live-record" style={{ marginTop: 10, display: "block" }}>
            <strong>
              TMB: {nutritionCalc.bmrKcal} kcal · GET: {nutritionCalc.tdeeKcal} kcal · Meta: {nutritionCalc.targetKcal} kcal/dia
            </strong>
            <small style={{ display: "block", marginTop: 4 }}>
              Proteínas: {nutritionCalc.proteinG}g · Carboidratos: {nutritionCalc.carbsG}g · Gorduras: {nutritionCalc.fatG}g · Hidratação: {nutritionCalc.hydrationMl} ml/dia
            </small>
            <small style={{ display: "block", marginTop: 4 }}>{nutritionCalc.clinicalDisclaimer}</small>
          </article>
        )}
        {nutritionPlans.length > 0 && (
          <ul className="live-list" style={{ marginTop: 10 }}>
            {nutritionPlans.map(plan => (
              <li key={plan.id}>
                <div>
                  <strong>{plan.customerName} · {plan.title} ({plan.targetKcal} kcal)</strong>
                  <small>Macros: P {plan.proteinG}g / C {plan.carbsG}g / G {plan.fatG}g · Hidratação: {plan.hydrationMl}ml</small>
                </div>
                <div className="live-row-actions">
                  {plan.nutritionistApproved ? (
                    <span>APROVADO ({plan.nutritionistCrn})</span>
                  ) : (
                    <span>Revisão por nutricionista habilitado pendente</span>
                  )}
                </div>
              </li>
            ))}
          </ul>
        )}
      </div>

      {exercises.length > 0 && (
        <div className="live-panel" style={{ marginTop: 14 }} data-module-section="exercise-catalog">
          <div className="live-panel-title">
            <h3>Biblioteca de Exercícios &amp; Biomecânica ({exercises.length})</h3>
            <span>Catálogo técnico</span>
          </div>
          <ul className="live-list">
            {exercises.map(ex => (
              <li key={ex.id}>
                <div>
                  <strong>{ex.name} · {ex.primaryMuscleGroup}</strong>
                  <small>Padrão: {ex.movementPattern} · Equipamento: {ex.equipment} · Substituições: {ex.substitutions || "N/A"}</small>
                </div>
                <span>Ativo</span>
              </li>
            ))}
          </ul>
        </div>
      )}

      <div className="live-panel-title" style={{ marginTop: 14 }} data-module-section="mfit-capability-map"><h3>Detalhes de integração MFIT</h3><span>Avançado</span></div>
      <ul className="live-list" data-module-section="mfit-capability-map">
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

      <div className="live-panel" style={{ marginTop: 14 }} data-module-section="kovian-auto-update">
        <div className="live-panel-title">
          <h3>KOVIAN Auto Update · Windows Desktop &amp; Compatibilidade Híbrida</h3>
          <span>
            {autoUpdate?.signingPublicKeyConfigured
              ? "Assinatura Ed25519 configurada"
              : "Aguardando chave pública de release (fail-closed)"}
          </span>
        </div>
        <div className="live-form-grid">
          <label>
            Versão Desktop instalada
            <input type="text" readOnly value={autoUpdate?.installedDesktopVersion ?? "1.0.0"} />
          </label>
          <label>
            Nova versão disponível
            <input type="text" readOnly value={autoUpdate?.availableVersion ?? "Nenhuma pendente (1.0.0)"} />
          </label>
          <label>
            Canal de atualização
            <select
              value={autoUpdate?.channel ?? "STABLE"}
              disabled={updateBusy}
              onChange={e => void handleSwitchUpdateChannel(e.target.value as "STABLE" | "BETA")}
            >
              <option value="STABLE">Stable (Produção Assinada)</option>
              <option value="BETA">Beta (Pré-lançamento Controlado)</option>
            </select>
          </label>
          <label>
            Matriz de Compatibilidade
            <input
              type="text"
              readOnly
              value={`API ${autoUpdate?.apiContractVersion ?? "2026-11-v2"} · DB ${autoUpdate?.databaseSchemaVersion ?? "V30"} · Web ${autoUpdate?.frontendVersion ?? "1.0.0"}`}
            />
          </label>
        </div>
        <div style={{ marginTop: 8 }}>
          <small style={{ display: "block" }}>
            Status do Download &amp; Verificação: <strong>{autoUpdate?.lifecycleState ?? "IDLE_READY"}</strong> · Progresso: {downloadProgressPct}% · HTTPS + SHA-256 + Ed25519
          </small>
          <progress value={downloadProgressPct} max={100} style={{ width: "100%", marginTop: 4 }} />
          <small style={{ display: "block", marginTop: 4 }}>
            Descrição das mudanças e melhorias: ciclos independentes (Desktop Tauri Updater · Web SPA · Backend API · Flyway Expand-and-Contract sem mutação direta de banco pelo instalador).
          </small>
        </div>
        <div className="live-row-actions" style={{ marginTop: 8, gap: 8, display: "flex", flexWrap: "wrap" }}>
          <button
            type="button"
            className="primary-button"
            disabled={updateBusy}
            onClick={() => void handleUpdateDecision("INSTALL_NOW")}
          >
            Atualizar agora
          </button>
          <button
            type="button"
            className="secondary-button"
            disabled={updateBusy}
            onClick={() => void handleUpdateDecision("INSTALL_LATER")}
          >
            Atualizar depois
          </button>
          <button
            type="button"
            className="secondary-button"
            disabled={updateBusy}
            onClick={() => void handleUpdateDecision("RECOVER_FAILED_UPDATE")}
          >
            Recuperar estado seguro
          </button>
        </div>
        {autoUpdate && autoUpdate.history.length > 0 && (
          <ul className="live-list" style={{ marginTop: 10 }}>
            {autoUpdate.history.slice(0, 5).map(entry => (
              <li key={entry.id}>
                <div>
                  <strong>{entry.eventType} · {entry.fromVersion}{entry.toVersion ? ` → ${entry.toVersion}` : ""}</strong>
                  <small>{entry.summary}</small>
                </div>
                <span>{entry.channel}</span>
              </li>
            ))}
          </ul>
        )}
      </div>

      <p className="live-help-note">
        <ShieldCheck size={15} style={{ verticalAlign: "middle", marginRight: 6 }} />
        O catálogo não representa uma conexão ativa. O MCP conectado ao ChatGPT não compartilha automaticamente credenciais com o servidor KOVIAN. Nenhuma consulta ou alteração externa é executada por esta tela.
      </p>
    </section>
  );
}
