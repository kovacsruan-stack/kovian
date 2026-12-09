import React, { useCallback, useEffect, useState } from "react";
import {
  UtensilsCrossed,
  Apple,
  Calculator,
  CheckCircle2,
  AlertTriangle,
  FileText,
  ShieldCheck,
  Users,
  Clock,
  Plus,
  RefreshCw,
} from "lucide-react";
import {
  listCustomers,
  listTrainerNutritionPlans,
  createTrainerNutritionPlan,
  approveTrainerNutritionPlan,
  calculateTrainerNutritionTargets,
  type Customer,
  type TrainerNutritionPlan,
  type TrainerNutritionalTargetsCalculation,
  type ApiClientOptions,
} from "../lib/api";

export interface NutritionModulePanelProps {
  tenantSlug: string;
  apiOptions: ApiClientOptions;
}

export const NutritionModulePanel: React.FC<NutritionModulePanelProps> = ({
  tenantSlug,
  apiOptions,
}) => {
  const [plans, setPlans] = useState<TrainerNutritionPlan[]>([]);
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  // Form para novo plano nutricional
  const [showNewPlanModal, setShowNewPlanModal] = useState(false);
  const [selectedCustomerId, setSelectedCustomerId] = useState("");
  const [planTitle, setPlanTitle] = useState("");
  const [targetWeightKg, setTargetWeightKg] = useState("");
  const [dailyCaloriesKcal, setDailyCaloriesKcal] = useState("");
  const [proteinGrams, setProteinGrams] = useState("");
  const [carbsGrams, setCarbsGrams] = useState("");
  const [fatsGrams, setFatsGrams] = useState("");
  const [waterMl, setWaterMl] = useState("2500");
  const [savingPlan, setSavingPlan] = useState(false);

  // Form para aprovação CRN
  const [approvingPlanId, setApprovingPlanId] = useState<string | null>(null);
  const [nutritionistName, setNutritionistName] = useState("");
  const [nutritionistCrn, setNutritionistCrn] = useState("");
  const [submittingApproval, setSubmittingApproval] = useState(false);

  // Calculadora rápida de metas nutricionais
  const [calcWeight, setCalcWeight] = useState("75");
  const [calcHeight, setCalcHeight] = useState("175");
  const [calcAge, setCalcAge] = useState("30");
  const [calcGender, setCalcGender] = useState<"MALE" | "FEMALE">("MALE");
  const [calcActivity, setCalcActivity] = useState<"SEDENTARY" | "MODERATE" | "HIGH">("MODERATE");
  const [calcGoal, setCalcGoal] = useState<"MAINTAIN" | "FAT_LOSS" | "HYPERTROPHY">("HYPERTROPHY");
  const [calcResult, setCalcResult] = useState<TrainerNutritionalTargetsCalculation | null>(null);
  const [calculating, setCalculating] = useState(false);

  const loadData = useCallback(async (isInitial = false) => {
    if (isInitial) setLoading(true);
    else setRefreshing(true);
    setError(null);
    try {
      const [fetchedPlans, fetchedCustomers] = await Promise.all([
        listTrainerNutritionPlans(tenantSlug, apiOptions),
        listCustomers(tenantSlug, apiOptions),
      ]);
      setPlans(fetchedPlans);
      setCustomers(fetchedCustomers);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : "Não foi possível carregar os dados nutricionais do servidor."
      );
      setPlans([]);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [tenantSlug, apiOptions]);

  useEffect(() => {
    void loadData(true);
  }, [loadData]);

  const handleCalculateTargets = async (e: React.FormEvent) => {
    e.preventDefault();
    setCalculating(true);
    try {
      const result = await calculateTrainerNutritionTargets(tenantSlug, {
        weightKg: parseFloat(calcWeight) || 75,
        heightCm: parseFloat(calcHeight) || 175,
        ageYears: parseInt(calcAge, 10) || 30,
        biologicalSex: calcGender,
        activityFactor: calcActivity === "SEDENTARY" ? 1.2 : calcActivity === "HIGH" ? 1.7 : 1.55,
        objective: calcGoal,
      }, apiOptions);
      setCalcResult(result);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Erro ao calcular metas energéticas.");
    } finally {
      setCalculating(false);
    }
  };

  const handleCreatePlan = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedCustomerId || !planTitle) return;
    setSavingPlan(true);
    setError(null);
    try {
      const weight = targetWeightKg ? parseFloat(targetWeightKg) : 70;
      // Cálculo fisiológico individualizado por Mifflin-St Jeor:
      const bmrKcal = calcResult?.bmrKcal || Math.round(10 * weight + 6.25 * 170 - 5 * 28 + 5);
      const tdeeKcal = calcResult?.tdeeKcal || Math.round(bmrKcal * 1.55);
      const targetKcal = dailyCaloriesKcal ? parseInt(dailyCaloriesKcal, 10) : tdeeKcal;
      // Macronutrientes por peso corporal:
      const proteinG = proteinGrams ? parseInt(proteinGrams, 10) : Math.round(weight * 2.0);
      const fatG = fatsGrams ? parseInt(fatsGrams, 10) : Math.round(weight * 0.9);
      const caloriesFromProteinAndFat = (proteinG * 4) + (fatG * 9);
      const remainingCalories = Math.max(0, targetKcal - caloriesFromProteinAndFat);
      const carbsG = carbsGrams ? parseInt(carbsGrams, 10) : Math.round(remainingCalories / 4);
      const hydration = waterMl ? parseInt(waterMl, 10) : Math.round(weight * 35);

      await createTrainerNutritionPlan(tenantSlug, {
        customerId: selectedCustomerId,
        title: planTitle,
        objective: "Hipertrofia e Desempenho",
        bmrKcal,
        tdeeKcal,
        targetKcal,
        proteinG,
        carbsG,
        fatG,
        hydrationMl: hydration,
        dietaryRestrictions: undefined,
        estimatedWeeklyCostBrl: undefined,
      }, apiOptions);
      setNotice("Plano nutricional cadastrado em rascunho com sucesso.");
      setShowNewPlanModal(false);
      setPlanTitle("");
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Não foi possível salvar o plano.");
    } finally {
      setSavingPlan(false);
    }
  };

  const handleApprovePlan = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!approvingPlanId || !nutritionistName || !nutritionistCrn) return;

    const trimmedCrn = nutritionistCrn.trim().toUpperCase();
    if (!trimmedCrn.match(/^CRN-[0-9]{1,2}[ /A-Z0-9-]{2,20}$/)) {
      setError("Formato de CRN inválido. Utilize o formato oficial do conselho regional, ex.: CRN-3 12345.");
      return;
    }
    if (nutritionistName.trim().length < 3) {
      setError("Informe o nome completo do nutricionista responsável.");
      return;
    }

    setSubmittingApproval(true);
    setError(null);
    try {
      await approveTrainerNutritionPlan(
        tenantSlug,
        approvingPlanId,
        { nutritionistName: nutritionistName.trim(), nutritionistCrn: trimmedCrn },
        apiOptions
      );
      setNotice("Plano nutricional validado com sucesso pelo profissional responsável.");
      setApprovingPlanId(null);
      setNutritionistName("");
      setNutritionistCrn("");
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Erro ao validar plano com CRN.");
    } finally {
      setSubmittingApproval(false);
    }
  };

  const approvedCount = plans.filter((p) => p.nutritionistApproved).length;
  const pendingCount = plans.filter((p) => !p.nutritionistApproved).length;

  return (
    <div className="studio-module-panel nutrition-panel" data-module="nutrition">
      <div className="studio-panel-heading">
        <div>
          <span className="auth-eyebrow">ACOMPANHAMENTO NUTRICIONAL & METAS</span>
          <h2>Nutrição & Hábitos no Studio RK</h2>
          <p className="live-help-note">
            Organização alimentar, metas energéticas e integração com treinos sob governança ética (CRN).
          </p>
        </div>
        <div className="studio-heading-actions">
          <button
            type="button"
            className="secondary-button"
            onClick={() => void loadData()}
            disabled={refreshing}
          >
            <RefreshCw size={15} className={refreshing ? "is-spinning" : ""} />
            <span>{refreshing ? "Atualizando…" : "Atualizar"}</span>
          </button>
          <button
            type="button"
            className="primary-button"
            onClick={() => setShowNewPlanModal(true)}
          >
            <Plus size={15} />
            <span>Novo Plano Nutricional</span>
          </button>
        </div>
      </div>

      {notice && (
        <p className="auth-notice" role="status">
          <CheckCircle2 size={16} /> {notice}
        </p>
      )}
      {error && (
        <div className="auth-error" role="alert">
          <AlertTriangle size={16} />
          <span>{error}</span>
        </div>
      )}

      {/* 4 Cards de Resumo Nutricional */}
      <div className="live-metrics studio-metrics-grid">
        <article className="studio-kpi-card purple-tint">
          <span><Users size={18} /></span>
          <small>Alunos com plano</small>
          <strong>{plans.length}</strong>
          <p>{customers.length} alunos cadastrados no total</p>
        </article>

        <article className="studio-kpi-card green-tint">
          <span><CheckCircle2 size={18} /></span>
          <small>Planos validados (CRN)</small>
          <strong>{approvedCount}</strong>
          <p>Supervisionados por profissional habilitado</p>
        </article>

        <article className="studio-kpi-card amber-tint">
          <span><Clock size={18} /></span>
          <small>Aguardando validação</small>
          <strong>{pendingCount}</strong>
          <p>Rascunhos ou pendentes de conferência</p>
        </article>

        <article className="studio-kpi-card blue-tint">
          <span><Calculator size={18} /></span>
          <small>Metas calculadas</small>
          <strong>{plans.length > 0 ? "Ativas" : "Pendente"}</strong>
          <p>Distribuição de macros e hidratação</p>
        </article>
      </div>

      {/* Grid Principal: Planos e Calculadora Energética */}
      <div className="live-data-grid">
        {/* Lista de Planos Nutricionais */}
        <section className="live-panel">
          <div className="live-panel-title">
            <div>
              <h3>Planos Nutricionais dos Alunos</h3>
              <p className="live-help-note">Visualização das metas e status de validação profissional.</p>
            </div>
            <span>{plans.length}</span>
          </div>

          {loading ? (
            <p role="status">Carregando planos nutricionais…</p>
          ) : plans.length === 0 ? (
            <div className="live-empty-state">
              <UtensilsCrossed size={28} />
              <strong>Nenhum plano nutricional cadastrado</strong>
              <p>Cadastre o primeiro planejamento de hábitos e metas alimentares para seus alunos.</p>
              <button
                type="button"
                className="primary-button"
                onClick={() => setShowNewPlanModal(true)}
              >
                Cadastrar plano
              </button>
            </div>
          ) : (
            <ul className="live-list">
              {plans.map((plan) => {
                const customer = customers.find((c) => c.id === plan.customerId);
                return (
                  <li key={plan.id} className="live-record">
                    <div className="live-record-main">
                      <strong>{customer ? customer.fullName : "Aluno"} · {plan.title}</strong>
                      <small>
                        {plan.targetKcal ? `${plan.targetKcal} kcal/dia` : "Calorias livres"} ·{" "}
                        {plan.proteinG ? `P: ${plan.proteinG}g` : ""} ·{" "}
                        {plan.carbsG ? `C: ${plan.carbsG}g` : ""} ·{" "}
                        {plan.fatG ? `G: ${plan.fatG}g` : ""} ·{" "}
                        {plan.hydrationMl ? `${(plan.hydrationMl / 1000).toFixed(1)}L água` : "2.5L água"}
                      </small>
                      <div className="nutrition-crn-badge">
                        {plan.nutritionistApproved ? (
                          <span className="badge-crn-approved">
                            <ShieldCheck size={13} /> Validado por {plan.nutritionistName} (CRN: {plan.nutritionistCrn})
                          </span>
                        ) : (
                          <span className="badge-crn-pending">
                            <Clock size={13} /> Rascunho / Pendente de validação profissional (CRN)
                          </span>
                        )}
                      </div>
                    </div>

                    {!plan.nutritionistApproved && (
                      <button
                        type="button"
                        className="secondary-button"
                        onClick={() => {
                          setApprovingPlanId(plan.id);
                          setNutritionistName("");
                          setNutritionistCrn("");
                        }}
                      >
                        Validar CRN
                      </button>
                    )}
                  </li>
                );
              })}
            </ul>
          )}
        </section>

        {/* Calculadora Energética Esportiva */}
        <section className="live-panel">
          <div className="live-panel-title">
            <div>
              <h3>Calculadora de Metas Energéticas</h3>
              <p className="live-help-note">Estimativa científica de TMB, GET e macronutrientes para apoio ao treino.</p>
            </div>
            <Calculator size={18} />
          </div>

          <form className="live-inline-form" onSubmit={handleCalculateTargets}>
            <div className="live-form-pair">
              <label>
                Peso atual (kg)
                <input
                  type="number"
                  min="35"
                  max="250"
                  step="0.1"
                  value={calcWeight}
                  onChange={(e) => setCalcWeight(e.target.value)}
                  required
                />
              </label>
              <label>
                Altura (cm)
                <input
                  type="number"
                  min="120"
                  max="230"
                  value={calcHeight}
                  onChange={(e) => setCalcHeight(e.target.value)}
                  required
                />
              </label>
            </div>

            <div className="live-form-pair">
              <label>
                Idade (anos)
                <input
                  type="number"
                  min="10"
                  max="100"
                  value={calcAge}
                  onChange={(e) => setCalcAge(e.target.value)}
                  required
                />
              </label>
              <label>
                Sexo biológico
                <select
                  value={calcGender}
                  onChange={(e) => setCalcGender(e.target.value as "MALE" | "FEMALE")}
                >
                  <option value="MALE">Masculino</option>
                  <option value="FEMALE">Feminino</option>
                </select>
              </label>
            </div>

            <div className="live-form-pair">
              <label>
                Nível de Atividade
                <select
                  value={calcActivity}
                  onChange={(e) => setCalcActivity(e.target.value as any)}
                >
                  <option value="SEDENTARY">Sedentário / Leve</option>
                  <option value="MODERATE">Moderado (Studio RK 3-4x/sem)</option>
                  <option value="HIGH">Intenso (Treino diário)</option>
                </select>
              </label>
              <label>
                Objetivo
                <select
                  value={calcGoal}
                  onChange={(e) => setCalcGoal(e.target.value as any)}
                >
                  <option value="HYPERTROPHY">Hipertrofia / Ganho muscular</option>
                  <option value="FAT_LOSS">Emagrecimento / Redução de gordura</option>
                  <option value="MAINTAIN">Manutenção / Condicionamento</option>
                </select>
              </label>
            </div>

            <button type="submit" className="primary-button" disabled={calculating}>
              {calculating ? "Calculando…" : "Calcular estimativas"}
            </button>
          </form>

          {calcResult && (
            <div className="calc-result-box" role="region" aria-label="Resultado das metas">
              <h4>Estimativas de Energia & Hidratação:</h4>
              <div className="calc-metrics-row">
                <article>
                  <small>Taxa Metabólica Basal</small>
                  <strong>{calcResult.bmrKcal} kcal</strong>
                </article>
                <article>
                  <small>Gasto Total Diário (GET)</small>
                  <strong>{calcResult.tdeeKcal} kcal</strong>
                </article>
                <article>
                  <small>Meta de Hidratação</small>
                  <strong>{(calcResult.hydrationMl / 1000).toFixed(1)} L/dia</strong>
                </article>
              </div>
              <p className="calc-disclaimer">
                <ShieldCheck size={14} /> {calcResult.clinicalDisclaimer}
              </p>
            </div>
          )}
        </section>
      </div>

      {/* Modal Novo Plano Nutricional */}
      {showNewPlanModal && (
        <div className="live-modal-backdrop">
          <section className="live-modal" role="dialog" aria-modal="true" aria-labelledby="new-nutrition-plan-title">
            <div className="live-panel-title">
              <h2 id="new-nutrition-plan-title">Novo Plano de Organização Nutricional</h2>
            </div>
            <form className="live-inline-form" onSubmit={handleCreatePlan}>
              <label>
                Aluno
                <select
                  required
                  value={selectedCustomerId}
                  onChange={(e) => setSelectedCustomerId(e.target.value)}
                >
                  <option value="">Selecione um aluno…</option>
                  {customers
                    .filter((c) => c.status === "ACTIVE")
                    .map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.fullName}
                      </option>
                    ))}
                </select>
              </label>

              <label>
                Título do Plano
                <input
                  required
                  maxLength={160}
                  placeholder="Ex.: Organização Pré e Pós Treino - Hipertrofia"
                  value={planTitle}
                  onChange={(e) => setPlanTitle(e.target.value)}
                />
              </label>

              <div className="live-form-pair">
                <label>
                  Peso alvo (kg)
                  <input
                    type="number"
                    step="0.1"
                    placeholder="Ex.: 78.0"
                    value={targetWeightKg}
                    onChange={(e) => setTargetWeightKg(e.target.value)}
                  />
                </label>
                <label>
                  Calorias diárias (kcal)
                  <input
                    type="number"
                    placeholder="Ex.: 2400"
                    value={dailyCaloriesKcal}
                    onChange={(e) => setDailyCaloriesKcal(e.target.value)}
                  />
                </label>
              </div>

              <div className="live-form-pair">
                <label>
                  Proteínas (g)
                  <input
                    type="number"
                    placeholder="Ex.: 160"
                    value={proteinGrams}
                    onChange={(e) => setProteinGrams(e.target.value)}
                  />
                </label>
                <label>
                  Carboidratos (g)
                  <input
                    type="number"
                    placeholder="Ex.: 260"
                    value={carbsGrams}
                    onChange={(e) => setCarbsGrams(e.target.value)}
                  />
                </label>
              </div>

              <div className="live-form-pair">
                <label>
                  Gorduras (g)
                  <input
                    type="number"
                    placeholder="Ex.: 70"
                    value={fatsGrams}
                    onChange={(e) => setFatsGrams(e.target.value)}
                  />
                </label>
                <label>
                  Hidratação (ml/dia)
                  <input
                    type="number"
                    placeholder="Ex.: 3000"
                    value={waterMl}
                    onChange={(e) => setWaterMl(e.target.value)}
                  />
                </label>
              </div>

              <p className="live-help-note">
                Planos nutricionais são registrados inicialmente como rascunhos educativos até a validação por nutricionista habilitado com registro no CRN.
              </p>

              <div className="live-modal-actions">
                <button
                  type="button"
                  className="secondary-button"
                  onClick={() => setShowNewPlanModal(false)}
                  disabled={savingPlan}
                >
                  Cancelar
                </button>
                <button type="submit" className="primary-button" disabled={savingPlan}>
                  {savingPlan ? "Salvando…" : "Salvar Plano"}
                </button>
              </div>
            </form>
          </section>
        </div>
      )}

      {/* Modal Validação CRN */}
      {approvingPlanId && (
        <div className="live-modal-backdrop">
          <section className="live-modal" role="dialog" aria-modal="true" aria-labelledby="approve-crn-title">
            <div className="live-panel-title">
              <h2 id="approve-crn-title">Validação Profissional de Nutrição (CRN)</h2>
            </div>
            <form className="live-inline-form" onSubmit={handleApprovePlan}>
              <label>
                Nome do Nutricionista Responsável
                <input
                  required
                  maxLength={160}
                  placeholder="Ex.: Dra. Camila Alencar"
                  value={nutritionistName}
                  onChange={(e) => setNutritionistName(e.target.value)}
                />
              </label>

              <label>
                Número de Registro no CRN
                <input
                  required
                  maxLength={40}
                  placeholder="Ex.: CRN-3 48192"
                  value={nutritionistCrn}
                  onChange={(e) => setNutritionistCrn(e.target.value)}
                />
              </label>

              <p className="live-help-note">
                Ao validar este plano, o registro do profissional será anexado ao histórico do aluno e à trilha de auditoria imutável do KOVIAN.
              </p>

              <div className="live-modal-actions">
                <button
                  type="button"
                  className="secondary-button"
                  onClick={() => setApprovingPlanId(null)}
                  disabled={submittingApproval}
                >
                  Cancelar
                </button>
                <button type="submit" className="primary-button" disabled={submittingApproval}>
                  {submittingApproval ? "Validando…" : "Confirmar e Validar"}
                </button>
              </div>
            </form>
          </section>
        </div>
      )}
    </div>
  );
};
