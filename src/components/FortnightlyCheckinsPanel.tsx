import React, { useCallback, useEffect, useState } from "react";
import { Activity, AlertCircle, CheckCircle2, Clock, Plus, RefreshCw } from "lucide-react";
import { createTrainerWellnessCheckin, listTrainerWellnessCheckins, type ApiClientOptions, type Customer, type TrainerWellnessCheckin } from "../lib/api";

type Props = { customers: Customer[]; tenantSlug: string; apiOptions: ApiClientOptions };

export const FortnightlyCheckinsPanel: React.FC<Props> = ({ customers, tenantSlug, apiOptions }) => {
  const [items, setItems] = useState<TrainerWellnessCheckin[]>([]);
  const [customerId, setCustomerId] = useState(customers.find((item) => item.status === "ACTIVE")?.id ?? "");
  const [energy, setEnergy] = useState(3);
  const [sleep, setSleep] = useState(3);
  const [training, setTraining] = useState(80);
  const [nutrition, setNutrition] = useState(80);
  const [soreness, setSoreness] = useState(2);
  const [pain, setPain] = useState(false);
  const [painNotes, setPainNotes] = useState("");
  const [notes, setNotes] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const refresh = useCallback(async () => {
    setLoading(true); setError(null);
    try { setItems(await listTrainerWellnessCheckins(tenantSlug, apiOptions)); }
    catch (err) { setError(err instanceof Error ? err.message : "Falha ao carregar avaliações."); }
    finally { setLoading(false); }
  }, [tenantSlug, apiOptions]);

  useEffect(() => { void refresh(); }, [refresh]);

  const selectedHistory = items
    .filter((item) => item.customerId === customerId)
    .sort((a, b) => b.checkedAt.localeCompare(a.checkedAt));
  const latestCheckin = selectedHistory[0];
  const previousCheckin = selectedHistory[1];
  const metricDelta = (current: number, previous: number, suffix = "") => {
    const delta = current - previous;
    if (delta === 0) return "Estável";
    return (delta > 0 ? "+" : "") + delta + suffix;
  };

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!customerId) { setError("Selecione um aluno."); return; }
    setSaving(true); setError(null); setNotice(null);
    try {
      await createTrainerWellnessCheckin(tenantSlug, {
        customerId, energyLevel: energy, sleepQuality: sleep,
        trainingAdherencePct: training, nutritionAdherencePct: nutrition,
        sorenessLevel: soreness, painReported: pain,
        painNotes: pain ? painNotes : undefined, generalNotes: notes || undefined,
      }, apiOptions);
      setNotice("Avaliação quinzenal registrada no histórico do aluno.");
      setNotes(""); setPainNotes(""); setPain(false);
      await refresh();
    } catch (err) { setError(err instanceof Error ? err.message : "Não foi possível salvar a avaliação."); }
    finally { setSaving(false); }
  };

  return <section className="live-panel" data-module="fortnightly-checkins">
    <div className="live-panel-title">
      <div><h3><Activity size={17} /> Check-in quinzenal</h3><p className="live-help-note">Registro interno do acompanhamento. O formulário público do aluno e os disparos automáticos ainda não estão ativados.</p></div>
      <button type="button" className="secondary-button" onClick={() => void refresh()} disabled={loading}><RefreshCw size={14} /> Atualizar</button>
    </div>
    {notice && <p className="auth-notice" role="status"><CheckCircle2 size={15} /> {notice}</p>}
    {error && <p className="auth-error" role="alert"><AlertCircle size={15} /> {error}</p>}
    <form className="live-inline-form" onSubmit={submit}>
      <label>Aluno<select required value={customerId} onChange={(event) => setCustomerId(event.target.value)}><option value="">Selecione...</option>{customers.filter((c) => c.status === "ACTIVE").map((c) => <option key={c.id} value={c.id}>{c.fullName}</option>)}</select></label>
      <div className="live-form-pair">
        <label>Energia (1 a 5)<input type="number" min="1" max="5" value={energy} onChange={(e) => setEnergy(Number(e.target.value))} /></label>
        <label>Qualidade do sono (1 a 5)<input type="number" min="1" max="5" value={sleep} onChange={(e) => setSleep(Number(e.target.value))} /></label>
      </div>
      <div className="live-form-pair">
        <label>Adesão ao treino (%)<input type="number" min="0" max="100" value={training} onChange={(e) => setTraining(Number(e.target.value))} /></label>
        <label>Adesão alimentar (%)<input type="number" min="0" max="100" value={nutrition} onChange={(e) => setNutrition(Number(e.target.value))} /></label>
      </div>
      <label>Fadiga/dor muscular (1 a 5)<input type="number" min="1" max="5" value={soreness} onChange={(e) => setSoreness(Number(e.target.value))} /></label>
      <label className="live-checkbox"><input type="checkbox" checked={pain} onChange={(e) => setPain(e.target.checked)} /> Relatou dor ou desconforto</label>
      {pain && <label>Descreva o desconforto<input maxLength={1200} value={painNotes} onChange={(e) => setPainNotes(e.target.value)} /></label>}
      <label>Observações<textarea maxLength={2000} rows={3} value={notes} onChange={(e) => setNotes(e.target.value)} /></label>
      <button type="submit" className="primary-button" disabled={saving || !customerId}><Plus size={15} /> {saving ? "Salvando..." : "Registrar check-in"}</button>
    </form>
    {latestCheckin && previousCheckin && (
      <section className="live-panel" aria-label="Comparação das duas últimas avaliações">
        <div className="live-panel-title"><h4>Comparação de evolução</h4><span>{new Date(previousCheckin.checkedAt + "T12:00:00").toLocaleDateString("pt-BR")} → {new Date(latestCheckin.checkedAt + "T12:00:00").toLocaleDateString("pt-BR")}</span></div>
        <div className="live-form-pair">
          <p>Energia: <strong>{metricDelta(latestCheckin.energyLevel, previousCheckin.energyLevel, " pts")}</strong></p>
          <p>Sono: <strong>{metricDelta(latestCheckin.sleepQuality, previousCheckin.sleepQuality, " pts")}</strong></p>
          <p>Adesão ao treino: <strong>{metricDelta(latestCheckin.trainingAdherencePct, previousCheckin.trainingAdherencePct, " p.p.")}</strong></p>
          <p>Adesão alimentar: <strong>{metricDelta(latestCheckin.nutritionAdherencePct, previousCheckin.nutritionAdherencePct, " p.p.")}</strong></p>
          <p>Fadiga: <strong>{metricDelta(latestCheckin.sorenessLevel, previousCheckin.sorenessLevel, " pts")}</strong></p>
        </div>
        <p className="live-help-note">Aumento em fadiga não representa melhora; interprete os indicadores em conjunto com o relato do aluno.</p>
      </section>
    )}
    <div className="live-panel-title"><h4>Histórico recente</h4><span>{items.length}</span></div>
    {loading ? <p>Carregando...</p> : items.length === 0 ? <p className="live-help-note">Nenhum check-in registrado.</p> :
      <ul className="live-list">{items.slice(0, 12).map((item) => <li className="live-record" key={item.id}>
        <div className="live-record-main"><strong>{item.customerName} · {new Date(item.checkedAt + "T12:00:00").toLocaleDateString("pt-BR")}</strong>
          <small>Energia {item.energyLevel}/5 · Sono {item.sleepQuality}/5 · Treino {item.trainingAdherencePct}% · Alimentação {item.nutritionAdherencePct}% · Fadiga {item.sorenessLevel}/5</small>
          {item.painReported && <small className="auth-error">Dor relatada: {item.painNotes || "Sem detalhes"}</small>}
          {item.generalNotes && <small>{item.generalNotes}</small>}
        </div><Clock size={15} />
      </li>)}</ul>}
  </section>;
};
