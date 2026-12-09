import { useEffect, useState } from "react"
import { Utensils } from "lucide-react"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "../ui/card"
import { getClientNutritionAdherence, getClientNutritionPreferences, type NutritionAdherence, type NutritionPreferences } from "../../services/nutritionJourney.service"

export const StudentNutritionJourneyPanel = ({ clientId }: { clientId: string }) => {
  const [preferences, setPreferences] = useState<NutritionPreferences | null>(null)
  const [adherence, setAdherence] = useState<NutritionAdherence | null>(null)
  useEffect(() => { void Promise.all([getClientNutritionPreferences(clientId), getClientNutritionAdherence(clientId, 30)]).then(([p, a]) => { setPreferences(p); setAdherence(a) }).catch(() => undefined) }, [clientId])
  return <Card>
    <CardHeader><CardTitle className="flex items-center gap-2"><Utensils className="h-5 w-5 text-primary" />Nutrição 2.0</CardTitle><CardDescription>Preferências, restrições e adesão alimentar do aluno.</CardDescription></CardHeader>
    <CardContent className="space-y-4">
      <div className="grid gap-3 sm:grid-cols-3"><div className="rounded-xl bg-muted p-3"><p className="text-xs text-muted-foreground">Adesão 30 dias</p><p className="mt-1 text-2xl font-bold">{Math.round(adherence?.adherencePercent ?? 0)}%</p></div><div className="rounded-xl bg-muted p-3"><p className="text-xs text-muted-foreground">Refeições</p><p className="mt-1 text-2xl font-bold">{adherence?.summary.completedMeals ?? 0}/{adherence?.summary.totalMeals ?? 0}</p></div><div className="rounded-xl bg-muted p-3"><p className="text-xs text-muted-foreground">Refeições/dia</p><p className="mt-1 text-2xl font-bold">{preferences?.mealsPerDay ?? "—"}</p></div></div>
      <div className="grid gap-3 sm:grid-cols-2"><Info label="Padrão alimentar" value={preferences?.dietaryPattern} /><Info label="Restrições" value={preferences?.restrictions} /><Info label="Alergias" value={preferences?.allergies} /><Info label="Preferências" value={preferences?.preferredFoods} /><Info label="Evita" value={preferences?.dislikedFoods} /><Info label="Orçamento" value={preferences?.budgetLevel} /></div>
    </CardContent>
  </Card>
}
const Info = ({ label, value }: { label: string; value?: string | null }) => <div className="rounded-xl border p-3"><p className="text-xs text-muted-foreground">{label}</p><p className="mt-1 text-sm font-medium">{value || "Não informado"}</p></div>
