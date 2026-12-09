import { useEffect, useState } from "react"
import { Check, ClipboardList, Save, ShoppingCart } from "lucide-react"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "./ui/card"
import { Input } from "./ui/input"
import { generateShoppingList, getMyNutritionAdherence, getMyNutritionPreferences, saveMyNutritionPreferences, saveNutritionFeedback, toggleShoppingItem, type NutritionAdherence, type NutritionPreferences, type ShoppingList } from "../services/nutritionJourney.service"
import type { MealPlanResponse } from "../types/nutrition.types"
import toast from "../utils/toast"
import { getApiErrorMessage } from "../utils/errorHandler"

const emptyPreferences: NutritionPreferences = { clientId: "", dietaryPattern: "", restrictions: "", allergies: "", dislikedFoods: "", preferredFoods: "", cookingLevel: "", budgetLevel: "", mealsPerDay: null, notes: "" }

export const NutritionJourneyPanel = ({ mealPlan }: { mealPlan: MealPlanResponse | null }) => {
  const [preferences, setPreferences] = useState<NutritionPreferences>(emptyPreferences)
  const [adherence, setAdherence] = useState<NutritionAdherence | null>(null)
  const [shopping, setShopping] = useState<ShoppingList | null>(null)
  const [saving, setSaving] = useState(false)
  const [loadingShopping, setLoadingShopping] = useState(false)
  const [feedbackSaving, setFeedbackSaving] = useState(false)
  const [feedback, setFeedback] = useState({ appetiteScore: "", energyScore: "", difficultyScore: "", comment: "" })

  useEffect(() => { void Promise.all([getMyNutritionPreferences(), getMyNutritionAdherence(30)]).then(([prefs, result]) => { setPreferences({ ...emptyPreferences, ...prefs }); setAdherence(result) }).catch(() => undefined) }, [])

  const savePreferences = async () => {
    setSaving(true)
    try {
      const result = await saveMyNutritionPreferences({ dietaryPattern: preferences.dietaryPattern, restrictions: preferences.restrictions, allergies: preferences.allergies, dislikedFoods: preferences.dislikedFoods, preferredFoods: preferences.preferredFoods, cookingLevel: preferences.cookingLevel, budgetLevel: preferences.budgetLevel, mealsPerDay: preferences.mealsPerDay, notes: preferences.notes })
      setPreferences({ ...emptyPreferences, ...result }); toast.success("Preferências nutricionais salvas")
    } catch (error) { toast.error(getApiErrorMessage(error, "Não foi possível salvar as preferências")) } finally { setSaving(false) }
  }

  const createShopping = async () => {
    if (!mealPlan?.id) return
    setLoadingShopping(true)
    try { setShopping(await generateShoppingList(mealPlan.id)); toast.success("Lista de compras atualizada") }
    catch (error) { toast.error(getApiErrorMessage(error, "Não foi possível gerar a lista de compras")) }
    finally { setLoadingShopping(false) }
  }

  const toggleItem = async (id: string, checked: boolean) => {
    try {
      await toggleShoppingItem(id, checked)
      setShopping(current => current ? { ...current, items: current.items.map(item => item.id === id ? { ...item, checked } : item) } : current)
    } catch (error) {
      toast.error(getApiErrorMessage(error, "Não foi possível atualizar a lista"))
    }
  }

  const sendFeedback = async () => {
    if (!mealPlan?.id) return
    setFeedbackSaving(true)
    try { await saveNutritionFeedback(mealPlan.id, { appetiteScore: Number(feedback.appetiteScore) || undefined, energyScore: Number(feedback.energyScore) || undefined, difficultyScore: Number(feedback.difficultyScore) || undefined, adherencePercent: adherence?.adherencePercent, comment: feedback.comment || undefined }); setFeedback({ appetiteScore: "", energyScore: "", difficultyScore: "", comment: "" }); toast.success("Feedback registrado") }
    catch (error) { toast.error(getApiErrorMessage(error, "Não foi possível registrar o feedback")) }
    finally { setFeedbackSaving(false) }
  }

  return <section className="grid gap-4 xl:grid-cols-3">
    <Card><CardHeader><CardTitle>Preferências e restrições</CardTitle><CardDescription>Contexto usado para manter a prescrição aderente à rotina.</CardDescription></CardHeader><CardContent className="space-y-3">
      <Input placeholder="Padrão alimentar" value={preferences.dietaryPattern ?? ""} onChange={e => setPreferences(p => ({ ...p, dietaryPattern: e.target.value }))} />
      <Input placeholder="Restrições" value={preferences.restrictions ?? ""} onChange={e => setPreferences(p => ({ ...p, restrictions: e.target.value }))} />
      <Input placeholder="Alergias" value={preferences.allergies ?? ""} onChange={e => setPreferences(p => ({ ...p, allergies: e.target.value }))} />
      <Input placeholder="Alimentos que não gosta" value={preferences.dislikedFoods ?? ""} onChange={e => setPreferences(p => ({ ...p, dislikedFoods: e.target.value }))} />
      <Input placeholder="Alimentos preferidos" value={preferences.preferredFoods ?? ""} onChange={e => setPreferences(p => ({ ...p, preferredFoods: e.target.value }))} />
      <div className="grid grid-cols-2 gap-2"><Input placeholder="Refeições/dia" type="number" min={1} max={12} value={preferences.mealsPerDay ?? ""} onChange={e => setPreferences(p => ({ ...p, mealsPerDay: e.target.value ? Number(e.target.value) : null }))} /><Input placeholder="Orçamento" value={preferences.budgetLevel ?? ""} onChange={e => setPreferences(p => ({ ...p, budgetLevel: e.target.value }))} /></div>
      <button type="button" disabled={saving} onClick={() => void savePreferences()} className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-primary px-4 py-2.5 text-sm font-semibold text-primary-foreground disabled:opacity-60"><Save className="h-4 w-4" />Salvar preferências</button>
    </CardContent></Card>

    <Card><CardHeader><CardTitle>Adesão nutricional</CardTitle><CardDescription>Execução das refeições registradas nos últimos 30 dias.</CardDescription></CardHeader><CardContent className="space-y-4">
      <div className="rounded-xl bg-muted p-4"><p className="text-xs text-muted-foreground">Adesão</p><p className="mt-1 text-3xl font-bold">{Math.round(adherence?.adherencePercent ?? 0)}%</p><p className="mt-1 text-sm text-muted-foreground">{adherence?.summary.completedMeals ?? 0} de {adherence?.summary.totalMeals ?? 0} refeições concluídas</p></div>
      <div className="grid grid-cols-2 gap-2 text-sm"><div className="rounded-xl border p-3"><p className="text-xs text-muted-foreground">Planejado</p><strong>{adherence?.summary.plannedCalories ?? 0} kcal</strong></div><div className="rounded-xl border p-3"><p className="text-xs text-muted-foreground">Concluído</p><strong>{adherence?.summary.completedCalories ?? 0} kcal</strong></div></div>
      <div className="space-y-2"><Input type="number" min={1} max={5} placeholder="Apetite 1–5" value={feedback.appetiteScore} onChange={e => setFeedback(f => ({ ...f, appetiteScore: e.target.value }))} /><Input type="number" min={1} max={5} placeholder="Energia 1–5" value={feedback.energyScore} onChange={e => setFeedback(f => ({ ...f, energyScore: e.target.value }))} /><Input type="number" min={1} max={5} placeholder="Dificuldade 1–5" value={feedback.difficultyScore} onChange={e => setFeedback(f => ({ ...f, difficultyScore: e.target.value }))} /><Input placeholder="Comentário sobre o plano" value={feedback.comment} onChange={e => setFeedback(f => ({ ...f, comment: e.target.value }))} /><button type="button" disabled={!mealPlan?.id || feedbackSaving} onClick={() => void sendFeedback()} className="inline-flex w-full items-center justify-center gap-2 rounded-xl border px-4 py-2.5 text-sm font-semibold disabled:opacity-50"><ClipboardList className="h-4 w-4" />Registrar feedback</button></div>
    </CardContent></Card>

    <Card><CardHeader><CardTitle>Lista de compras</CardTitle><CardDescription>Itens consolidados a partir do plano alimentar atual.</CardDescription></CardHeader><CardContent className="space-y-3">
      <button type="button" disabled={!mealPlan?.id || loadingShopping} onClick={() => void createShopping()} className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-primary px-4 py-2.5 text-sm font-semibold text-primary-foreground disabled:opacity-50"><ShoppingCart className="h-4 w-4" />{loadingShopping ? "Gerando..." : "Gerar lista"}</button>
      {shopping?.items.length ? shopping.items.map(item => (
        <label key={item.id} className="flex cursor-pointer items-center gap-3 rounded-xl border p-3 text-sm">
          <input type="checkbox" checked={item.checked} onChange={e => void toggleItem(item.id, e.target.checked)} />
          <span className={item.checked ? "line-through text-muted-foreground" : ""}>{item.name} · {item.servings} porções</span>
          {item.checked && <Check className="ml-auto h-4 w-4 text-emerald-600" />}
        </label>
      )) : shopping ? <p className="text-sm text-muted-foreground">Nenhum alimento no plano atual.</p> : <p className="text-sm text-muted-foreground">Gere a lista para consolidar os alimentos do plano.</p>}
    </CardContent></Card>
  </section>
}
