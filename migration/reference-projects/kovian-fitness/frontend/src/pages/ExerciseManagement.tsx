import { useCallback, useEffect, useMemo, useState, type FormEvent, type ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { motion } from 'framer-motion'
import { Dumbbell, Eye, Link2, Plus, Search, Trash2, X } from 'lucide-react'
import { Input } from '../components/ui/input'
import { Button } from '../components/ui/button'
import { Label } from '../components/ui/label'
import { EmptyState } from '../components/ui/empty-state'
import { Pagination } from '../components/ui/pagination'
import {
  getExercises,
  createExercise,
  updateExercise,
  importPublicExerciseCatalog,
  localizePublicExerciseCatalogPtBr,
  getExerciseMediaAudit,
  activateExercise,
  deactivateExercise,
  getExerciseRelationships,
  createExerciseRelationship,
  deleteExerciseRelationship,
  type ExerciseResponse,
  type CreateExerciseRequest,
  type ExerciseCategory,
  type MuscleGroup,
  type ExerciseLibraryFilters,
  type ExerciseRelationshipResponse,
  type ExerciseRelationshipType,
} from '../services/workout.service'
import { getApiErrorMessage } from '../utils/errorHandler'
import toast from '../utils/toast'

const exerciseCategories: ExerciseCategory[] = [
  'STRENGTH', 'CARDIO', 'FLEXIBILITY', 'BALANCE', 'PLYOMETRIC',
  'OLYMPIC_LIFTING', 'POWERLIFTING', 'CALISTHENICS', 'STRETCHING', 'YOGA', 'PILATES',
]
const muscleGroups: MuscleGroup[] = [
  'CHEST', 'BACK', 'SHOULDERS', 'BICEPS', 'TRICEPS', 'FOREARMS', 'CORE', 'ABS',
  'OBLIQUES', 'LOWER_BACK', 'QUADS', 'HAMSTRINGS', 'GLUTES', 'CALVES', 'FULL_BODY',
]
const relationshipTypes: ExerciseRelationshipType[] = ['SUBSTITUTE', 'VARIATION', 'PROGRESSION', 'REGRESSION', 'ALTERNATIVE']

const ExerciseManagement = () => {
  const { t } = useTranslation(['admin', 'common'])
  const [exercises, setExercises] = useState<ExerciseResponse[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [filterCategory, setFilterCategory] = useState<ExerciseCategory | ''>('')
  const [filterMuscleGroup, setFilterMuscleGroup] = useState<MuscleGroup | ''>('')
  const [filterEquipment, setFilterEquipment] = useState('')
  const [filterDifficulty, setFilterDifficulty] = useState('')
  const [filterSource, setFilterSource] = useState('')
  const [filterVideo, setFilterVideo] = useState('')
  const [filterImage, setFilterImage] = useState('')
  const [currentPage, setCurrentPage] = useState(0)
  const [totalPages, setTotalPages] = useState(1)
  const [isCreateModalOpen, setIsCreateModalOpen] = useState(false)
  const [editingExercise, setEditingExercise] = useState<ExerciseResponse | null>(null)
  const [previewExercise, setPreviewExercise] = useState<ExerciseResponse | null>(null)
  const [relationshipExercise, setRelationshipExercise] = useState<ExerciseResponse | null>(null)
  const [relationships, setRelationships] = useState<ExerciseRelationshipResponse[]>([])
  const [isRelationshipLoading, setIsRelationshipLoading] = useState(false)
  const [isImporting, setIsImporting] = useState(false)
  const [isLocalizing, setIsLocalizing] = useState(false)
  const [mediaAudit, setMediaAudit] = useState<Awaited<ReturnType<typeof getExerciseMediaAudit>> | null>(null)

  const activeFilters = useMemo<ExerciseLibraryFilters>(() => ({
    search: search.trim() || undefined,
    category: filterCategory || undefined,
    muscle: filterMuscleGroup || undefined,
    equipment: filterEquipment.trim() || undefined,
    difficulty: filterDifficulty || undefined,
    source: filterSource || undefined,
    hasVideo: filterVideo === '' ? undefined : filterVideo === 'true',
    hasImage: filterImage === '' ? undefined : filterImage === 'true',
  }), [search, filterCategory, filterMuscleGroup, filterEquipment, filterDifficulty, filterSource, filterVideo, filterImage])

  const loadExercises = useCallback(async (page = 0, filters: ExerciseLibraryFilters = activeFilters) => {
    setIsLoading(true)
    try {
      const result = await getExercises(page, 12, filters)
      setExercises(result.content)
      setTotalPages(result.totalPages)
      setCurrentPage(page)
    } catch (err) {
      toast.error(getApiErrorMessage(err, t('common:errors.loadFailed')))
    } finally {
      setIsLoading(false)
    }
  }, [activeFilters, t])

  useEffect(() => {
    void loadExercises(0)
    void getExerciseMediaAudit().then(setMediaAudit).catch(() => setMediaAudit(null))
  }, [loadExercises])

  const refresh = async () => {
    await Promise.all([
      loadExercises(currentPage),
      getExerciseMediaAudit().then(setMediaAudit).catch(() => undefined),
    ])
  }

  const handleSearch = () => void loadExercises(0)
  const clearFilters = () => {
    setSearch(''); setFilterCategory(''); setFilterMuscleGroup(''); setFilterEquipment('')
    setFilterDifficulty(''); setFilterSource(''); setFilterVideo(''); setFilterImage('')
  }

  const openRelationships = async (exercise: ExerciseResponse) => {
    setRelationshipExercise(exercise)
    setIsRelationshipLoading(true)
    try {
      setRelationships(await getExerciseRelationships(exercise.id))
    } catch (err) {
      toast.error(getApiErrorMessage(err, 'Não foi possível carregar os relacionamentos.'))
      setRelationships([])
    } finally {
      setIsRelationshipLoading(false)
    }
  }

  const handleToggleActive = async (exercise: ExerciseResponse) => {
    try {
      if (exercise.active) await deactivateExercise(exercise.id)
      else await activateExercise(exercise.id)
      toast.success(t('common:messages.updated'))
      await refresh()
    } catch (err) {
      toast.error(getApiErrorMessage(err))
    }
  }

  const handleLocalizeCatalog = async () => {
    setIsLocalizing(true)
    try {
      const result = await localizePublicExerciseCatalogPtBr()
      toast.success(result.updated + ' exercícios normalizados para nomenclatura profissional pt-BR.')
      await refresh()
    } catch (err) {
      toast.error(getApiErrorMessage(err, 'Não foi possível normalizar a nomenclatura.'))
    } finally { setIsLocalizing(false) }
  }

  const handleImportCatalog = async () => {
    setIsImporting(true)
    try {
      const result = await importPublicExerciseCatalog()
      toast.success('Catálogo processado: ' + result.imported + ' novos, ' + result.updated + ' atualizados.')
      await refresh()
    } catch (err) {
      toast.error(getApiErrorMessage(err, 'Não foi possível importar o catálogo.'))
    } finally { setIsImporting(false) }
  }

  return (
    <div className="space-y-6">
      <div className="rounded-2xl bg-gradient-to-r from-emerald-500 to-emerald-600 p-6 text-white md:p-8">
        <div className="flex flex-col justify-between gap-4 md:flex-row md:items-center">
          <div>
            <h1 className="text-2xl font-bold md:text-3xl">{t('exercises.title')}</h1>
            <p className="mt-1 text-emerald-100">{t('exercises.subtitle')}</p>
          </div>
          <div className="flex flex-wrap gap-2">
            <Button type="button" onClick={() => void handleLocalizeCatalog()} disabled={isLocalizing || isImporting} className="bg-white/15 text-white hover:bg-white/25">
              {isLocalizing ? 'Normalizando...' : 'Normalizar pt-BR'}
            </Button>
            <Button type="button" onClick={() => void handleImportCatalog()} disabled={isImporting || isLocalizing} className="bg-white/15 text-white hover:bg-white/25">
              {isImporting ? 'Importando...' : 'Importar catálogo público'}
            </Button>
            <Button type="button" onClick={() => setIsCreateModalOpen(true)} className="bg-white/20 text-white hover:bg-white/30">
              <Plus className="mr-2 h-4 w-4" />{t('exercises.create')}
            </Button>
          </div>
        </div>
      </div>

      {mediaAudit && (
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
          {[
            ['Exercícios', mediaAudit.total],
            ['Com vídeo', mediaAudit.withVideo],
            ['Com imagem', mediaAudit.withImage],
            ['Sem mídia', mediaAudit.withoutMedia],
          ].map(([label, value]) => (
            <div key={label} className="rounded-xl border border-border bg-card px-4 py-3">
              <p className="text-xs text-muted-foreground">{label}</p>
              <p className="mt-1 text-xl font-semibold text-foreground">{value}</p>
            </div>
          ))}
        </div>
      )}

      <div className="rounded-2xl border border-border bg-card p-4">
        <div className="grid gap-3 md:grid-cols-2 lg:grid-cols-4">
          <div className="relative lg:col-span-2">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted-foreground" />
            <Input className="pl-9" placeholder={t('common:labels.search')} value={search} onChange={e => setSearch(e.target.value)} onKeyDown={e => e.key === 'Enter' && handleSearch()} />
          </div>
          <select value={filterCategory} onChange={e => setFilterCategory(e.target.value as ExerciseCategory | '')} className="h-10 rounded-xl border border-border bg-background px-3 text-sm">
            <option value="">Todas as categorias</option>
            {exerciseCategories.map(c => <option key={c} value={c}>{t(`common:enums.exerciseCategory.${c}`)}</option>)}
          </select>
          <select value={filterMuscleGroup} onChange={e => setFilterMuscleGroup(e.target.value as MuscleGroup | '')} className="h-10 rounded-xl border border-border bg-background px-3 text-sm">
            <option value="">Todos os músculos</option>
            {muscleGroups.map(m => <option key={m} value={m}>{t(`common:enums.muscleGroup.${m}`)}</option>)}
          </select>
          <Input placeholder="Equipamento" value={filterEquipment} onChange={e => setFilterEquipment(e.target.value)} />
          <select value={filterDifficulty} onChange={e => setFilterDifficulty(e.target.value)} className="h-10 rounded-xl border border-border bg-background px-3 text-sm">
            <option value="">Dificuldade</option><option value="BEGINNER">Iniciante</option><option value="INTERMEDIATE">Intermediário</option><option value="ADVANCED">Avançado</option><option value="EXPERT">Expert</option>
          </select>
          <select value={filterSource} onChange={e => setFilterSource(e.target.value)} className="h-10 rounded-xl border border-border bg-background px-3 text-sm">
            <option value="">Origem</option>{(mediaAudit?.bySource ?? []).map(s => <option key={s.source} value={s.source}>{s.source}</option>)}
          </select>
          <select value={filterVideo} onChange={e => setFilterVideo(e.target.value)} className="h-10 rounded-xl border border-border bg-background px-3 text-sm">
            <option value="">Vídeo: todos</option><option value="true">Com vídeo</option><option value="false">Sem vídeo</option>
          </select>
          <select value={filterImage} onChange={e => setFilterImage(e.target.value)} className="h-10 rounded-xl border border-border bg-background px-3 text-sm">
            <option value="">Imagem: todas</option><option value="true">Com imagem</option><option value="false">Sem imagem</option>
          </select>
        </div>
        <div className="mt-3 flex justify-end gap-2">
          <Button variant="outline" onClick={clearFilters}>Limpar</Button>
          <Button onClick={handleSearch}><Search className="mr-2 h-4 w-4" />Aplicar filtros</Button>
        </div>
      </div>

      {isLoading ? (
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">{Array.from({ length: 6 }).map((_, i) => <div key={i} className="h-64 animate-pulse rounded-2xl bg-muted" />)}</div>
      ) : exercises.length ? (
        <>
          <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
            {exercises.map(exercise => (
              <motion.div key={exercise.id} initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }} className="flex h-full flex-col rounded-2xl border border-border bg-card p-4 shadow-soft">
                <div className="flex items-start justify-between gap-3">
                  <div className="flex min-w-0 items-center gap-3">
                    <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-primary/10"><Dumbbell className="h-5 w-5 text-primary" /></div>
                    <div className="min-w-0">
                      <h3 className="truncate font-medium">{exercise.name}</h3>
                      <p className="text-xs text-muted-foreground">{t(`common:enums.exerciseCategory.${exercise.category}`)}</p>
                    </div>
                  </div>
                  <span className={`rounded-full px-2 py-1 text-xs font-medium ${exercise.active ? 'bg-green-100 text-green-700' : 'bg-red-100 text-red-700'}`}>
                    {exercise.active ? t('common:status.active') : t('common:status.inactive')}
                  </span>
                </div>
                {exercise.imageUrl ? (
                  <button type="button" onClick={() => setPreviewExercise(exercise)} className="mt-3 overflow-hidden rounded-xl border border-border bg-muted">
                    <img src={exercise.imageUrl} alt={exercise.name} loading="lazy" className="h-40 w-full object-contain transition hover:scale-[1.02]" />
                  </button>
                ) : (
                  <button type="button" onClick={() => setPreviewExercise(exercise)} className="mt-3 flex h-40 items-center justify-center rounded-xl border border-dashed border-border bg-muted text-sm text-muted-foreground">
                    <Eye className="mr-2 h-4 w-4" />Ver detalhes
                  </button>
                )}
                <div className="mt-3 flex flex-wrap gap-1.5 text-[11px] text-muted-foreground">
                  {exercise.equipment && <span className="rounded-full bg-muted px-2 py-1">{exercise.equipment}</span>}
                  {exercise.difficulty && <span className="rounded-full bg-muted px-2 py-1">{exercise.difficulty}</span>}
                  {exercise.videoUrl && <span className="rounded-full bg-emerald-100 px-2 py-1 text-emerald-700">Vídeo</span>}
                  {exercise.externalSource && <span className="rounded-full bg-slate-100 px-2 py-1">{exercise.externalSource}</span>}
                </div>
                <p className="mt-2 text-sm text-muted-foreground">{t(`common:enums.muscleGroup.${exercise.primaryMuscleGroup}`)}</p>
                <div className="mt-auto flex flex-wrap gap-2 pt-4">
                  <Button variant="outline" size="sm" onClick={() => setPreviewExercise(exercise)}><Eye className="mr-1.5 h-4 w-4" />Visualizar</Button>
                  <Button variant="outline" size="sm" onClick={() => void openRelationships(exercise)}><Link2 className="mr-1.5 h-4 w-4" />Relações</Button>
                  <Button variant="outline" size="sm" onClick={() => setEditingExercise(exercise)}>{t('common:buttons.edit')}</Button>
                  <Button variant={exercise.active ? 'outline' : 'default'} size="sm" className={exercise.active ? 'text-destructive hover:bg-destructive/10' : ''} onClick={() => void handleToggleActive(exercise)}>
                    {exercise.active ? t('exercises.deactivate') : t('exercises.activate')}
                  </Button>
                </div>
              </motion.div>
            ))}
          </div>
          <Pagination currentPage={currentPage} totalPages={totalPages} onPageChange={page => void loadExercises(page)} />
        </>
      ) : <EmptyState icon={Dumbbell} title={t('common:messages.noData')} description={t('exercises.subtitle')} />}

      {isCreateModalOpen && <ExerciseFormModal onClose={() => setIsCreateModalOpen(false)} onSuccess={() => { setIsCreateModalOpen(false); void refresh() }} />}
      {editingExercise && <ExerciseFormModal exercise={editingExercise} onClose={() => setEditingExercise(null)} onSuccess={() => { setEditingExercise(null); void refresh() }} />}
      {previewExercise && <ExercisePreviewModal exercise={previewExercise} onClose={() => setPreviewExercise(null)} />}
      {relationshipExercise && <RelationshipModal exercise={relationshipExercise} relationships={relationships} loading={isRelationshipLoading} onClose={() => setRelationshipExercise(null)} onRefresh={() => void openRelationships(relationshipExercise)} />}
    </div>
  )
}

const ExercisePreviewModal = ({ exercise, onClose }: { exercise: ExerciseResponse; onClose: () => void }) => (
  <ModalShell title={exercise.name} onClose={onClose}>
    <div className="grid gap-5 md:grid-cols-2">
      <div className="space-y-3">
        {exercise.videoUrl ? <video src={exercise.videoUrl} controls playsInline preload="metadata" className="max-h-80 w-full rounded-xl bg-black object-contain" /> : exercise.imageUrl ? <img src={exercise.imageUrl} alt={exercise.name} className="max-h-80 w-full rounded-xl bg-muted object-contain" /> : <div className="flex h-64 items-center justify-center rounded-xl bg-muted text-sm text-muted-foreground">Sem mídia disponível</div>}
        {exercise.videoUrl && exercise.externalSource && <p className="text-xs text-muted-foreground">Fonte: {exercise.externalSource}{exercise.sourceLicense ? ` · ${exercise.sourceLicense}` : ''}</p>}
      </div>
      <div className="space-y-3 text-sm">
        <Info label="Categoria" value={exercise.category} />
        <Info label="Grupo muscular" value={exercise.primaryMuscleGroup} />
        <Info label="Equipamento" value={exercise.equipment} />
        <Info label="Dificuldade" value={exercise.difficulty} />
        <Info label="Padrão de movimento" value={exercise.movementPattern} />
        <Info label="Tipo" value={exercise.exerciseType} />
        <Info label="Unilateral" value={exercise.unilateral == null ? null : exercise.unilateral ? 'Sim' : 'Não'} />
        <Info label="Descrição" value={exercise.description} />
        <Info label="Instruções" value={exercise.instructions} />
        <Info label="Dicas" value={exercise.coachingCues} />
        <Info label="Contraindicações" value={exercise.contraindications} />
      </div>
    </div>
  </ModalShell>
)

const Info = ({ label, value }: { label: string; value?: string | null }) => value ? <div><p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">{label}</p><p className="mt-1 whitespace-pre-wrap">{value}</p></div> : null

const RelationshipModal = ({ exercise, relationships, loading, onClose, onRefresh }: { exercise: ExerciseResponse; relationships: ExerciseRelationshipResponse[]; loading: boolean; onClose: () => void; onRefresh: () => void }) => {
  const [targetSearch, setTargetSearch] = useState('')
  const [targets, setTargets] = useState<ExerciseResponse[]>([])
  const [targetId, setTargetId] = useState('')
  const [type, setType] = useState<ExerciseRelationshipType>('SUBSTITUTE')
  const [score, setScore] = useState('')
  const [reason, setReason] = useState('')
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    let cancelled = false
    const run = async () => {
      if (targetSearch.trim().length < 2) { setTargets([]); return }
      try {
        const result = await getExercises(0, 8, { search: targetSearch.trim() })
        if (!cancelled) setTargets(result.content.filter(item => item.id !== exercise.id))
      } catch { if (!cancelled) setTargets([]) }
    }
    const timer = window.setTimeout(() => void run(), 250)
    return () => { cancelled = true; window.clearTimeout(timer) }
  }, [targetSearch, exercise.id])

  const save = async (e: FormEvent) => {
    e.preventDefault()
    if (!targetId) return
    setSaving(true)
    try {
      await createExerciseRelationship(exercise.id, { targetExerciseId: targetId, relationshipType: type, compatibilityScore: score ? Number(score) : undefined, reason: reason.trim() || undefined })
      toast.success('Relacionamento criado.')
      setTargetSearch(''); setTargetId(''); setScore(''); setReason('')
      onRefresh()
    } catch (err) { toast.error(getApiErrorMessage(err, 'Não foi possível criar o relacionamento.')) }
    finally { setSaving(false) }
  }

  const remove = async (relationshipId: string) => {
    try {
      await deleteExerciseRelationship(exercise.id, relationshipId)
      toast.success('Relacionamento removido.')
      onRefresh()
    } catch (err) { toast.error(getApiErrorMessage(err, 'Não foi possível remover o relacionamento.')) }
  }

  return <ModalShell title={`Relações · ${exercise.name}`} onClose={onClose}>
    <form onSubmit={save} className="rounded-xl border border-border p-4">
      <p className="text-sm font-semibold">Adicionar relação</p>
      <div className="mt-3 grid gap-3 md:grid-cols-2">
        <div className="md:col-span-2">
          <Label>Exercício destino</Label>
          <Input className="mt-1" value={targetSearch} onChange={e => { setTargetSearch(e.target.value); setTargetId('') }} placeholder="Digite pelo menos 2 letras..." />
          {targets.length > 0 && <div className="mt-1 max-h-40 overflow-auto rounded-xl border border-border bg-card">{targets.map(target => <button type="button" key={target.id} onClick={() => { setTargetId(target.id); setTargetSearch(target.name); setTargets([]) }} className={`block w-full px-3 py-2 text-left text-sm hover:bg-muted ${targetId === target.id ? 'bg-muted' : ''}`}>{target.name}</button>)}</div>}
        </div>
        <div><Label>Tipo</Label><select value={type} onChange={e => setType(e.target.value as ExerciseRelationshipType)} className="mt-1 h-10 w-full rounded-xl border border-border bg-background px-3 text-sm">{relationshipTypes.map(item => <option key={item} value={item}>{item}</option>)}</select></div>
        <div><Label>Compatibilidade</Label><Input className="mt-1" type="number" min="0" max="100" step="0.01" value={score} onChange={e => setScore(e.target.value)} placeholder="0 a 100" /></div>
        <div className="md:col-span-2"><Label>Motivo</Label><Input className="mt-1" value={reason} onChange={e => setReason(e.target.value)} placeholder="Ex.: mesmo padrão de movimento e equipamento compatível" /></div>
      </div>
      <div className="mt-3 flex justify-end"><Button type="submit" disabled={saving || !targetId}>{saving ? 'Salvando...' : 'Adicionar relação'}</Button></div>
    </form>
    <div className="mt-4">
      <p className="text-sm font-semibold">Relacionamentos cadastrados</p>
      {loading ? <div className="mt-3 h-20 animate-pulse rounded-xl bg-muted" /> : relationships.length ? <div className="mt-3 space-y-2">{relationships.map(item => <div key={item.id} className="flex items-center justify-between gap-3 rounded-xl border border-border p-3"><div className="min-w-0"><p className="font-medium">{item.targetExerciseName}</p><p className="text-xs text-muted-foreground">{item.relationshipType}{item.compatibilityScore != null ? ` · Compatibilidade ${item.compatibilityScore}` : ''}{item.reason ? ` · ${item.reason}` : ''}</p></div><Button variant="ghost" size="sm" onClick={() => void remove(item.id)} aria-label="Remover relação"><Trash2 className="h-4 w-4 text-destructive" /></Button></div>)}</div> : <p className="mt-3 text-sm text-muted-foreground">Nenhuma relação cadastrada.</p>}
    </div>
  </ModalShell>
}

const ModalShell = ({ title, onClose, children }: { title: string; onClose: () => void; children: ReactNode }) => (
  <div className="fixed inset-0 z-50 flex items-center justify-center bg-background/70 px-4 py-6 backdrop-blur-sm">
    <motion.div initial={{ opacity: 0, y: 16, scale: 0.98 }} animate={{ opacity: 1, y: 0, scale: 1 }} className="max-h-[calc(100vh-3rem)] w-full max-w-4xl overflow-y-auto rounded-2xl border border-border bg-card p-6 shadow-soft-lg">
      <div className="mb-5 flex items-center justify-between gap-3"><h2 className="text-lg font-semibold">{title}</h2><button type="button" onClick={onClose} className="flex h-8 w-8 items-center justify-center rounded-full border border-border hover:bg-accent" aria-label="Fechar"><X className="h-4 w-4" /></button></div>
      {children}
    </motion.div>
  </div>
)

const ExerciseFormModal = ({ exercise, onClose, onSuccess }: { exercise?: ExerciseResponse; onClose: () => void; onSuccess: () => void }) => {
  const { t } = useTranslation(['admin', 'common'])
  const [form, setForm] = useState<CreateExerciseRequest>({
    name: exercise?.name ?? '', description: exercise?.description ?? '', category: exercise?.category ?? 'STRENGTH',
    primaryMuscleGroup: exercise?.primaryMuscleGroup ?? 'CHEST', secondaryMuscleGroups: exercise?.secondaryMuscleGroups ?? [],
    videoUrl: exercise?.videoUrl ?? '', imageUrl: exercise?.imageUrl ?? '', instructions: exercise?.instructions ?? '',
    movementPattern: exercise?.movementPattern ?? '', exerciseType: exercise?.exerciseType ?? '', unilateral: exercise?.unilateral ?? false,
    contraindications: exercise?.contraindications ?? '', coachingCues: exercise?.coachingCues ?? '',
  })
  const [isSubmitting, setIsSubmitting] = useState(false)
  const update = <K extends keyof CreateExerciseRequest>(key: K, value: CreateExerciseRequest[K]) => setForm(prev => ({ ...prev, [key]: value }))

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault(); setIsSubmitting(true)
    try {
      if (exercise) await updateExercise(exercise.id, form)
      else await createExercise(form)
      toast.success(t('common:messages.saved')); onSuccess()
    } catch (err) { toast.error(getApiErrorMessage(err)) }
    finally { setIsSubmitting(false) }
  }

  return <ModalShell title={exercise ? t('exercises.edit') : t('exercises.create')} onClose={onClose}>
    <form onSubmit={handleSubmit} className="space-y-4">
      <div className="grid gap-4 md:grid-cols-2">
        <div><Label>{t('exercises.name')}</Label><Input className="mt-1" value={form.name} onChange={e => update('name', e.target.value)} required /></div>
        <div><Label>{t('exercises.category')}</Label><select value={form.category} onChange={e => update('category', e.target.value as ExerciseCategory)} className="mt-1 h-10 w-full rounded-xl border border-border bg-background px-3 text-sm">{exerciseCategories.map(cat => <option key={cat} value={cat}>{t(`common:enums.exerciseCategory.${cat}`)}</option>)}</select></div>
        <div><Label>{t('exercises.muscleGroup')}</Label><select value={form.primaryMuscleGroup} onChange={e => update('primaryMuscleGroup', e.target.value as MuscleGroup)} className="mt-1 h-10 w-full rounded-xl border border-border bg-background px-3 text-sm">{muscleGroups.map(mg => <option key={mg} value={mg}>{t(`common:enums.muscleGroup.${mg}`)}</option>)}</select></div>
        <div><Label>Equipamento / padrão</Label><Input className="mt-1" value={form.movementPattern ?? ''} onChange={e => update('movementPattern', e.target.value)} placeholder="Ex.: agachamento, puxada, empurrada..." /></div>
        <div><Label>URL do vídeo</Label><Input className="mt-1" type="url" value={form.videoUrl ?? ''} onChange={e => update('videoUrl', e.target.value)} placeholder="https://..." /></div>
        <div><Label>URL da imagem</Label><Input className="mt-1" type="url" value={form.imageUrl ?? ''} onChange={e => update('imageUrl', e.target.value)} placeholder="https://..." /></div>
      </div>
      <div><Label>{t('exercises.description')}</Label><textarea value={form.description} onChange={e => update('description', e.target.value)} required rows={3} className="mt-1 flex w-full rounded-xl border border-border bg-background px-3 py-2 text-sm" /></div>
      <div><Label>Instruções</Label><textarea value={form.instructions ?? ''} onChange={e => update('instructions', e.target.value)} rows={4} className="mt-1 flex w-full rounded-xl border border-border bg-background px-3 py-2 text-sm" /></div>
      <div className="grid gap-4 md:grid-cols-2"><div><Label>Tipo de exercício</Label><Input className="mt-1" value={form.exerciseType ?? ''} onChange={e => update('exerciseType', e.target.value)} /></div><div><Label>Unilateral</Label><select value={form.unilateral ? 'true' : 'false'} onChange={e => update('unilateral', e.target.value === 'true')} className="mt-1 h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"><option value="false">Não</option><option value="true">Sim</option></select></div></div>
      <div><Label>Cuidados / contraindicações</Label><textarea value={form.contraindications ?? ''} onChange={e => update('contraindications', e.target.value)} rows={3} className="mt-1 flex w-full rounded-xl border border-border bg-background px-3 py-2 text-sm" /></div>
      <div><Label>Coaching cues</Label><textarea value={form.coachingCues ?? ''} onChange={e => update('coachingCues', e.target.value)} rows={3} className="mt-1 flex w-full rounded-xl border border-border bg-background px-3 py-2 text-sm" /></div>
      <div className="flex justify-end gap-2"><Button type="button" variant="outline" onClick={onClose}>{t('common:buttons.cancel')}</Button><Button type="submit" disabled={isSubmitting}>{isSubmitting ? t('common:buttons.loading') : t('common:buttons.save')}</Button></div>
    </form>
  </ModalShell>
}

export default ExerciseManagement
