import { useEffect, useState } from 'react'
import { BarChart3, BookOpen, FileText } from 'lucide-react'
import { createContentPost, publishContentPost, getContentMetrics } from '../services/contentHub.service'
import { createLearningCourse, publishLearningCourse, createLearningModule, createLearningLesson } from '../services/learningHub.service'

type ContentMetrics = { posts:number; publishedPosts:number; courses:number }

export default function ContentPublishingPanel() {
  const [post, setPost] = useState({ contentType: 'ARTICLE', title: '', body: '', mediaUrl: '', audience: 'CLIENTS' })
  const [course, setCourse] = useState({ title: '', description: '', audience: 'CLIENTS' })
  const [metrics, setMetrics] = useState<ContentMetrics | null>(null)
  const [courseId, setCourseId] = useState<string | null>(null)
  const [moduleId, setModuleId] = useState<string | null>(null)
  const [moduleTitle, setModuleTitle] = useState('')
  const [lessonTitle, setLessonTitle] = useState('')
  const [lessonBody, setLessonBody] = useState('')

  const load = async () => {
    try { setMetrics(await getContentMetrics()) } catch { setMetrics(null) }
  }

  useEffect(() => { void load() }, [])

  const publishPost = async (event: React.FormEvent) => {
    event.preventDefault()
    const created = await createContentPost(post)
    await publishContentPost(created.id, true)
    setPost(current => ({ ...current, title: '', body: '', mediaUrl: '' }))
    await load()
  }

  const publishCourse = async (event: React.FormEvent) => {
    event.preventDefault()
    const created = await createLearningCourse(course)
    await publishLearningCourse(created.id, true)
    setCourseId(created.id)
    setCourse(current => ({ ...current, title: '', description: '' }))
    await load()
  }

  return (
    <div className="space-y-4">
      <div className="grid gap-4 md:grid-cols-3">
        {[
          ['posts', metrics?.posts ?? 0],
          ['publishedPosts', metrics?.publishedPosts ?? 0],
          ['courses', metrics?.courses ?? 0],
        ].map(([key, value]) => (
          <div key={String(key)} className="rounded-2xl border bg-card p-4">
            <BarChart3 className="h-5 w-5 text-emerald-600" />
            <div className="mt-2 text-2xl font-bold">{value}</div>
            <div className="text-xs text-muted-foreground">{key}</div>
          </div>
        ))}
      </div>

      <form onSubmit={publishPost} className="space-y-3 rounded-2xl border bg-card p-5">
        <h2 className="font-bold"><FileText className="mr-2 inline h-5 w-5" />Publicar conteúdo</h2>
        <input required className="w-full rounded-xl border bg-background p-3" placeholder="Título" value={post.title} onChange={e => setPost(current => ({ ...current, title: e.target.value }))} />
        <select className="rounded-xl border bg-background p-3" value={post.contentType} onChange={e => setPost(current => ({ ...current, contentType: e.target.value }))}>
          <option>ARTICLE</option><option>VIDEO</option><option>ANNOUNCEMENT</option>
        </select>
        <textarea className="min-h-28 w-full rounded-xl border bg-background p-3" placeholder="Conteúdo" value={post.body} onChange={e => setPost(current => ({ ...current, body: e.target.value }))} />
        <input className="w-full rounded-xl border bg-background p-3" placeholder="URL da mídia (opcional)" value={post.mediaUrl} onChange={e => setPost(current => ({ ...current, mediaUrl: e.target.value }))} />
        <button className="rounded-xl bg-emerald-600 px-4 py-2 text-sm font-semibold text-white">Publicar</button>
      </form>

      <form onSubmit={publishCourse} className="space-y-3 rounded-2xl border bg-card p-5">
        <h2 className="font-bold"><BookOpen className="mr-2 inline h-5 w-5" />Criar trilha de curso</h2>
        <input required className="w-full rounded-xl border bg-background p-3" placeholder="Título do curso" value={course.title} onChange={e => setCourse(current => ({ ...current, title: e.target.value }))} />
        <textarea className="min-h-24 w-full rounded-xl border bg-background p-3" placeholder="Descrição" value={course.description} onChange={e => setCourse(current => ({ ...current, description: e.target.value }))} />
        <button className="rounded-xl bg-emerald-600 px-4 py-2 text-sm font-semibold text-white">Publicar curso</button>
      </form>

      {courseId && (
        <div className="grid gap-4 rounded-2xl border bg-card p-5 md:grid-cols-2">
          <div>
            <h3 className="font-bold">Estrutura do curso</h3>
            <form onSubmit={async event => {
              event.preventDefault()
              const created = await createLearningModule(courseId, { title: moduleTitle, position: 1 })
              setModuleId(created.id)
              setModuleTitle('')
            }} className="mt-3 space-y-2">
              <input required className="w-full rounded-xl border bg-background p-3" placeholder="Nome do módulo" value={moduleTitle} onChange={e => setModuleTitle(e.target.value)} />
              <button className="rounded-xl bg-emerald-600 px-4 py-2 text-sm font-semibold text-white">Adicionar módulo</button>
            </form>
          </div>

          {moduleId && (
            <div>
              <h3 className="font-bold">Primeira aula do módulo</h3>
              <form onSubmit={async event => {
                event.preventDefault()
                await createLearningLesson(moduleId, { title: lessonTitle, body: lessonBody, lessonType: 'ARTICLE', position: 1 })
                setLessonTitle('')
                setLessonBody('')
              }} className="mt-3 space-y-2">
                <input required className="w-full rounded-xl border bg-background p-3" placeholder="Título da aula" value={lessonTitle} onChange={e => setLessonTitle(e.target.value)} />
                <textarea className="min-h-24 w-full rounded-xl border bg-background p-3" placeholder="Conteúdo da aula" value={lessonBody} onChange={e => setLessonBody(e.target.value)} />
                <button className="rounded-xl bg-emerald-600 px-4 py-2 text-sm font-semibold text-white">Adicionar aula</button>
              </form>
            </div>
          )}
        </div>
      )}
    </div>
  )
}
