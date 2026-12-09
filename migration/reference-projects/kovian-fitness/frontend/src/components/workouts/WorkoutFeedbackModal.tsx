import { useState, type FormEvent } from 'react'
import { Star, X } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Button } from '../ui/button'
import { createWorkoutFeedback } from '../../services/mfit-features.service'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'

type Props = {
  isOpen: boolean
  clientId: string
  workoutPlanId?: string
  trainingSessionId?: string
  executionSessionId?: string
  onClose: () => void
  onSaved?: () => void | Promise<void>
}

export default function WorkoutFeedbackModal({ isOpen, clientId, workoutPlanId, trainingSessionId, executionSessionId, onClose, onSaved }: Props) {
  const [rating, setRating] = useState(5)
  const [difficulty, setDifficulty] = useState(3)
  const [energy, setEnergy] = useState(3)
  const [comment, setComment] = useState('')
  const [saving, setSaving] = useState(false)
  const { t } = useTranslation('workouts')

  if (!isOpen) return null

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setSaving(true)
    try {
      await createWorkoutFeedback({ clientId, workoutPlanId, trainingSessionId, executionSessionId, rating, difficulty, energy, comment: comment.trim() || undefined })
      toast.success(t('feedback.saved'))
      await onSaved?.()
      onClose()
    } catch (error) {
      toast.error(getApiErrorMessage(error, t('feedback.saveError')))
    } finally {
      setSaving(false)
    }
  }

  return <div className="fixed inset-0 z-[60] flex items-center justify-center bg-background/70 px-4 py-6 backdrop-blur-sm">
    <form onSubmit={submit} className="w-full max-w-lg rounded-2xl border border-border bg-card p-6 shadow-soft-lg">
      <div className="flex items-start justify-between gap-4">
        <div><p className="text-xs font-semibold uppercase tracking-wider text-emerald-600">{t('feedback.badge')}</p><h2 className="mt-1 text-xl font-bold">{t('feedback.title')}</h2><p className="mt-1 text-sm text-muted-foreground">{t('feedback.description')}</p></div>
        <button type="button" aria-label={t('feedback.close')} onClick={onClose} disabled={saving} className="rounded-xl p-2 text-muted-foreground hover:bg-muted"><X className="h-4 w-4"/></button>
      </div>
      <div className="mt-6 space-y-5">
        <Rating label={t('feedback.overall')} value={rating} onChange={setRating} />
        <Scale label={t('feedback.difficulty')} value={difficulty} onChange={setDifficulty} />
        <Scale label={t('feedback.energy')} value={energy} onChange={setEnergy} />
        <label className="block space-y-1.5"><span className="text-xs font-medium">{t('feedback.comment')}</span><textarea maxLength={1000} value={comment} onChange={e=>setComment(e.target.value)} placeholder={t('feedback.placeholder')} className="min-h-24 w-full rounded-xl border border-border bg-background px-3 py-2 text-sm outline-none focus:border-emerald-500"/></label>
      </div>
      <div className="mt-6 flex justify-end gap-2"><Button type="button" variant="ghost" onClick={onClose} disabled={saving}>{t('feedback.later')}</Button><Button type="submit" disabled={saving}>{saving ? t('feedback.saving') : t('feedback.submit')}</Button></div>
    </form>
  </div>
}

function Rating({ label, value, onChange }: { label: string; value: number; onChange: (value: number) => void }) {
  return <div><p className="mb-2 text-xs font-medium">{label}</p><div className="flex gap-1">{[1,2,3,4,5].map(item=><button key={item} type="button" aria-label={String(item)} onClick={()=>onChange(item)} className="rounded-lg p-1"><Star className={`h-7 w-7 ${item <= value ? 'fill-current text-amber-500' : 'text-muted-foreground'}`}/></button>)}</div></div>
}

function Scale({ label, value, onChange }: { label: string; value: number; onChange: (value: number) => void }) {
  return <div><p className="mb-2 text-xs font-medium">{label}</p><div className="grid grid-cols-5 gap-2">{[1,2,3,4,5].map(item=><button key={item} type="button" onClick={()=>onChange(item)} className={`rounded-xl border px-3 py-2 text-sm font-semibold ${item === value ? 'border-emerald-500 bg-emerald-50 text-emerald-700' : 'border-border bg-background text-muted-foreground'}`}>{item}</button>)}</div></div>
}
