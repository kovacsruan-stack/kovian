import { useEffect, useMemo, useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { Bot, CheckCircle2, Code2, GitBranch, Play, ShieldCheck, Terminal, Workflow, XCircle } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { createDevTask, startProjectOrchestration, transitionDevTask, sendChatWithEvents, type DevTask, type DevTaskStatus, type OrchestrationTrigger, type Project } from '../lib/api'
import { useKoviDevelopment } from '../lib/queries'

type CodeMode = 'plan' | 'code' | 'review' | 'debug'

const modeMeta: Record<CodeMode, { label: string; icon: typeof Code2; trigger: OrchestrationTrigger }> = {
  plan: { label: 'Plan', icon: Workflow, trigger: 'PLANNING' },
  code: { label: 'Code', icon: Code2, trigger: 'BUILD' },
  review: { label: 'Review', icon: ShieldCheck, trigger: 'VERIFY' },
  debug: { label: 'Debug', icon: Terminal, trigger: 'BUILD' },
}

const nextStatus: Partial<Record<DevTaskStatus, DevTaskStatus>> = {
  queued: 'inspecting',
  inspecting: 'planned',
  planned: 'awaiting_approval',
  implementing: 'testing',
  testing: 'reviewing',
  repairing: 'testing',
  reviewing: 'awaiting_ci',
  awaiting_ci: 'ready_for_human',
}

export default function CodePage() {
  const { t } = useTranslation()
  const q = useKoviDevelopment()
  const queryClient = useQueryClient()
  const projects = q.data?.projects ?? []
  const tasks = q.data?.tasks ?? []
  const agents = q.data?.agents ?? []
  const [mode, setMode] = useState<CodeMode>('code')
  const [projectId, setProjectId] = useState('')
  const [request, setRequest] = useState('')
  const [repository, setRepository] = useState('')
  const [branch, setBranch] = useState('main')
  const [selectedTask, setSelectedTask] = useState<DevTask | null>(null)
  const [output, setOutput] = useState<string[]>([])
  const [error, setError] = useState('')

  useEffect(() => {
    if (!projectId && projects[0]) {
      setProjectId(projects[0].id)
      setRepository(projects[0].repository ?? '')
      setBranch(projects[0].default_branch ?? 'main')
    }
  }, [projectId, projects])

  const selectedProject = useMemo(() => projects.find(p => p.id === projectId), [projectId, projects])
  const [busy, setBusy] = useState(false)
  const [conversationId] = useState(() => crypto.randomUUID())

  const log = (line: string) => setOutput(items => [...items.slice(-30), line])

  const create = async () => {
    const taskRequest = request.trim()
    const taskRepository = repository.trim()
    const taskBranch = branch.trim() || 'main'
    const taskProjectId = projectId
    const taskMode = mode
    if (!taskRequest || !taskRepository || !taskProjectId || busy) return
    setError('')
    setOutput([])
    setBusy(true)
    try {
      const modeInfo = modeMeta[taskMode]
      log(`KOVI CODE · ${modeInfo.label}`)
      log(`Workspace: ${taskRepository} · ${taskBranch}`)
      log('Preparing governed development task…')
      const task = await createDevTask({
        repository: taskRepository,
        baseBranch: taskBranch,
        title: taskRequest.slice(0, 100),
        request: `[KOVI CODE / ${modeInfo.label.toUpperCase()}] ${taskRequest}`,
        projectId: taskProjectId,
      })
      setSelectedTask(task)
      await queryClient.invalidateQueries({ queryKey: ['kovi', 'development'] })
      log(`Task created: ${task.id}`)
      try {
        const runtime = await sendChatWithEvents([{ role: 'user', content: `KOVI CODE task ${task.id} · project ${taskProjectId} · repository ${taskRepository} · branch ${taskBranch}\n\n${taskRequest}` }], conversationId)
        for (const event of runtime.events) log(`${event.type}${event.toolName ? ` · ${event.toolName}` : ''}`)
      } catch {
        log('Agent event stream unavailable; task remains governed by project orchestration.')
      }
      log(`State: ${task.status} · approval: ${task.approval_status}`)
      if (taskMode !== 'plan') {
        const orchestration = await startProjectOrchestration(taskProjectId, modeInfo.trigger)
        log(`Orchestration: ${orchestration.run.id}`)
        if (orchestration.assignment) log(`Agent: ${orchestration.assignment.agent_id} · phase: ${orchestration.assignment.phase}`)
        else log('Orchestration already active; assignment is still being materialized.')
      } else {
        log('Plan mode keeps execution gated for human review.')
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : t('requestFailed'))
      log('Execution stopped safely.')
    } finally {
      setBusy(false)
    }
  }

  const advance = async (task: DevTask) => {
    const next = nextStatus[task.status]
    if (!next || busy) return
    setBusy(true)
    try {
      const updated = await transitionDevTask(task.id, next)
      setSelectedTask(updated)
      await queryClient.invalidateQueries({ queryKey: ['kovi', 'development'] })
      log(`Transition: ${task.status} → ${updated.status}`)
    } catch (e) {
      setError(e instanceof Error ? e.message : t('requestFailed'))
    } finally {
      setBusy(false)
    }
  }

  const reset = () => {
    setSelectedTask(null)
    setOutput([])
    setError('')
    setRequest('')
  }

  return (
    <main className="page code-page">
      <section className="code-header">
        <div>
          <span className="eyebrow">KOVI CODE</span>
          <h1>AI software workspace</h1>
          <p>Plan, implement, verify and debug inside the governed KOVIAN runtime.</p>
        </div>
        <div className="code-runtime-pill"><span className="status-dot" />{agents.length} agents · governed runtime</div>
      </section>

      <section className="code-mode-bar panel">
        <div className="code-mode-tabs" role="tablist" aria-label="KOVI Code modes">
          {(Object.keys(modeMeta) as CodeMode[]).map(key => {
            const item = modeMeta[key]
            const Icon = item.icon
            return <button key={key} type="button" className={mode === key ? 'code-mode active' : 'code-mode'} onClick={() => setMode(key)}><Icon size={16}/><span>{item.label}</span></button>
          })}
        </div>
        <span className="pill">Human approval · fail-closed</span>
      </section>

      <section className="code-ide">
        <aside className="code-sidebar panel">
          <div className="code-sidebar-title"><GitBranch size={15}/><strong>Workspace</strong></div>
          <select aria-label="Project" value={projectId} onChange={e => {
            const next = projects.find(p => p.id === e.target.value)
            setProjectId(e.target.value)
            setRepository(next?.repository ?? '')
            setBranch(next?.default_branch ?? 'main')
          }}>
            <option value="">Select project</option>
            {projects.map((p: Project) => <option key={p.id} value={p.id}>{p.name}</option>)}
          </select>
          <input aria-label="Repository" value={repository} onChange={e => setRepository(e.target.value)} placeholder="owner/repository" />
          <input aria-label="Branch" value={branch} onChange={e => setBranch(e.target.value)} placeholder="branch" />
          <div className="code-agent-list">
            <small>Agents</small>
            {agents.slice(0, 8).map(agent => <div className="code-agent" key={agent.id}><Bot size={14}/><span>{agent.name}</span><i>{agent.enabled === false ? 'off' : 'ready'}</i></div>)}
          </div>
          {selectedProject && <div className="code-project-meta"><strong>{selectedProject.name}</strong><span>{selectedProject.status}</span></div>}
        </aside>

        <div className="code-main panel">
          <div className="code-editor-toolbar">
            <span><Code2 size={15}/> request.md</span>
            <span className="code-toolbar-right"><span className="pill">{modeMeta[mode].label}</span><span>{branch || 'main'}</span></span>
          </div>
          <textarea aria-label="Development request" className="code-editor-input" value={request} onChange={e => setRequest(e.target.value)} placeholder={
            mode === 'plan' ? 'Describe the architecture, files and acceptance criteria you want KOVI to plan…' :
            mode === 'review' ? 'Paste the change or describe the PR you want KOVI to review…' :
            mode === 'debug' ? 'Describe the failure, symptoms, logs or test that is failing…' :
            'Describe the feature or change KOVI should implement…'
          } />
          <div className="code-actions">
            <button type="button" className="secondary" disabled={busy} onClick={reset}><XCircle size={15}/>Reset</button>
            <button type="button" className="primary" disabled={busy || !request.trim() || !projectId || !repository.trim()} onClick={() => void create()}><Play size={15}/>{busy ? 'Running…' : `Run ${modeMeta[mode].label}`}</button>
          </div>
        </div>

        <aside className="code-output panel">
          <div className="code-editor-toolbar"><span><Terminal size={15}/> Agent output</span><span>{selectedTask?.status ?? 'idle'}</span></div>
          {error && <div className="error-banner">{error}</div>}
          <div className="code-log" role="log" aria-live="polite" aria-label="Agent output">
            {output.length ? output.map((line, index) => <div key={index} className="code-log-line"><span>›</span><code>{line}</code></div>) : <div className="code-empty"><Terminal size={25}/><strong>Runtime output</strong><span>Agent events, approvals, evidence and execution results will appear here.</span></div>}
          </div>
          {selectedTask && <div className="code-task-card"><div><strong>{selectedTask.title}</strong><span>{selectedTask.repository} · {selectedTask.base_branch}</span></div>{nextStatus[selectedTask.status] ? <button type="button" className="secondary" disabled={busy} onClick={() => void advance(selectedTask)}><CheckCircle2 size={14}/>{nextStatus[selectedTask.status]}</button> : <span className="pill">{selectedTask.status}</span>}</div>}
        </aside>
      </section>

      <section className="panel code-task-history" aria-labelledby="code-task-history-title">
        <div className="section-title">
          <div><span className="eyebrow">WORKSPACE</span><h2 id="code-task-history-title">Development tasks</h2></div>
          <span className="pill">{tasks.length}</span>
        </div>
        {q.isLoading ? <div className="empty-state compact">Loading tasks…</div> :
          q.isError ? <div className="error-banner" role="alert">Could not load development tasks. Refresh the page and try again.</div> :
          tasks.length ? <div className="code-task-history-list">
            {tasks.slice(0, 8).map(task => <button key={task.id} type="button" className={selectedTask?.id === task.id ? 'code-task-history-item active' : 'code-task-history-item'} onClick={() => { setSelectedTask(task); setError(''); log(`Selected task: ${task.id} · ${task.status}`) }}>
              <span className="code-task-history-copy"><strong>{task.title}</strong><small>{task.repository} · {task.base_branch}</small></span>
              <span className="pill">{task.status}</span>
            </button>)}
          </div> : <div className="empty-state compact"><Workflow size={24}/><div><strong>No development tasks yet</strong><p>Create a task above to see its status and history here.</p></div></div>}
        {q.data?.partialFailure && <p className="muted" role="status">Some workspace data could not be loaded. The task list may be incomplete.</p>}
      </section>

      <section className="dashboard-grid code-capabilities">
        <article className="panel"><div className="section-title"><div><span className="eyebrow">RUNTIME</span><h2>Governed execution</h2></div></div><p className="muted">Workspace, sandbox, approvals, audit and release controls remain behind the same agent core used by KOVI Chat.</p></article>
        <article className="panel"><div className="section-title"><div><span className="eyebrow">REFERENCE</span><h2>Chat + Code</h2></div></div><p className="muted">The UI follows the same conceptual split used by modern agent runtimes: conversation for intent, code workspace for execution, shared sessions and tools underneath.</p></article>
      </section>
    </main>
  )
}
