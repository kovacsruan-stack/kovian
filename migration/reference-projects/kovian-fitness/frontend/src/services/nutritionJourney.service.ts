import api from "./api"

export interface NutritionPreferences { id?: string; clientId: string; dietaryPattern?: string | null; restrictions?: string | null; allergies?: string | null; dislikedFoods?: string | null; preferredFoods?: string | null; cookingLevel?: string | null; budgetLevel?: string | null; mealsPerDay?: number | null; notes?: string | null }
export interface NutritionAdherence { days: number; adherencePercent: number; summary: { totalMeals: number; completedMeals: number; completedCalories: number; plannedCalories: number }; daily: Array<{ date: string; meals: number; completed: number; plannedCalories: number; completedCalories: number }> }
export interface ShoppingList { list: { id: string; mealPlanId: string; generatedDate: string; completed: boolean }; items: Array<{ id: string; foodId: string; name: string; brand: string | null; servings: number; servingSize: number | null; servingUnit: string | null; checked: boolean }> }
export const getMyNutritionPreferences = async (): Promise<NutritionPreferences> => (await api.get<NutritionPreferences>("/nutrition/journey/preferences/me")).data
export const saveMyNutritionPreferences = async (payload: Omit<NutritionPreferences, "id" | "clientId">): Promise<NutritionPreferences> => (await api.put<NutritionPreferences>("/nutrition/journey/preferences/me", payload)).data
export const getMyNutritionAdherence = async (days = 30): Promise<NutritionAdherence> => (await api.get<NutritionAdherence>("/nutrition/journey/adherence/me", { params: { days } })).data
export const saveNutritionFeedback = async (mealPlanId: string, payload: { adherencePercent?: number; appetiteScore?: number; energyScore?: number; difficultyScore?: number; comment?: string }) => (await api.post("/nutrition/journey/feedback/me/" + mealPlanId, payload)).data
export const generateShoppingList = async (mealPlanId: string): Promise<ShoppingList> => (await api.post<ShoppingList>("/nutrition/journey/shopping-lists/me/meal-plan/" + mealPlanId)).data
export const toggleShoppingItem = async (itemId: string, checked: boolean) => (await api.patch("/nutrition/journey/shopping-lists/me/items/" + itemId, undefined, { params: { checked } })).data

export const getClientNutritionPreferences = async (clientId: string): Promise<NutritionPreferences> => (await api.get<NutritionPreferences>("/nutrition/journey/preferences/client/" + clientId)).data
export const getClientNutritionAdherence = async (clientId: string, days = 30): Promise<NutritionAdherence> => (await api.get<NutritionAdherence>("/nutrition/journey/adherence/client/" + clientId, { params: { days } })).data
