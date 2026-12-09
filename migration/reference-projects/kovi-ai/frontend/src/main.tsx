import { Component, StrictMode, type ErrorInfo, type ReactNode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import { QueryClientProvider } from '@tanstack/react-query'
import App from './App'
import { queryClient } from './lib/queryClient'
import i18n from './i18n/config'
import './index.css'

class AppErrorBoundary extends Component<{ children: ReactNode }, { error: Error | null }> {
  state = { error: null as Error | null }
  static getDerivedStateFromError(error: Error) { return { error } }
  componentDidCatch(error: Error, info: ErrorInfo) { console.error('[KOVI] render error', error, info.componentStack) }
  render() {
    if (this.state.error) return <main className="page" style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', padding: 24 }}><section className="panel" style={{ maxWidth: 680, width: '100%' }}><span className="eyebrow">KOVI AI</span><h1>{i18n.t('errorTitle')}</h1><p>{i18n.t('errorDesc')}</p>{import.meta.env.DEV&&<pre style={{ whiteSpace: 'pre-wrap', opacity: .7 }}>{this.state.error.message}</pre>}<button type="button" className="primary" onClick={() => window.location.reload()}>{i18n.t('reload')}</button></section></main>
    return this.props.children
  }
}
const rootElement = document.getElementById('root')
if (!rootElement) throw new Error('KOVI root element #root not found')

// Vercel serves the app from "/", while local ecosystem development mounts it at "/app/".
const basePath = import.meta.env.BASE_URL
const routerBaseName = basePath === '/' ? undefined : basePath.replace(/\/$/, '')
if (import.meta.env.DEV && 'serviceWorker' in navigator && window.location.protocol === 'https:') {
  window.addEventListener('load', () => {
    void navigator.serviceWorker.register(`${basePath}sw.js`, { scope: basePath })
  })
}

createRoot(rootElement, { onUncaughtError: (error, info) => console.error('[KOVI] uncaught render error', error, info.componentStack) }).render(
  <StrictMode><QueryClientProvider client={queryClient}><BrowserRouter basename={routerBaseName}><AppErrorBoundary><App /></AppErrorBoundary></BrowserRouter></QueryClientProvider></StrictMode>,
)
