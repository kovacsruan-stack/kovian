import { useEffect, useState } from 'react'

type BeforeInstallPromptEvent = Event & {
  prompt: () => Promise<void>
  userChoice: Promise<{ outcome: 'accepted' | 'dismissed'; platform: string }>
}

const DISMISSED_KEY = 'kovian-fitness-pwa-install-dismissed'

const PwaInstallPrompt = () => {
  const [installEvent, setInstallEvent] = useState<BeforeInstallPromptEvent | null>(null)
  const [visible, setVisible] = useState(false)

  useEffect(() => {
    const handleBeforeInstall = (event: Event) => {
      event.preventDefault()
      setInstallEvent(event as BeforeInstallPromptEvent)
      if (localStorage.getItem(DISMISSED_KEY) !== '1') setVisible(true)
    }

    const handleInstalled = () => {
      setInstallEvent(null)
      setVisible(false)
    }

    window.addEventListener('beforeinstallprompt', handleBeforeInstall)
    window.addEventListener('appinstalled', handleInstalled)
    return () => {
      window.removeEventListener('beforeinstallprompt', handleBeforeInstall)
      window.removeEventListener('appinstalled', handleInstalled)
    }
  }, [])

  if (!visible || !installEvent) return null

  const install = async () => {
    await installEvent.prompt()
    const choice = await installEvent.userChoice
    setInstallEvent(null)
    setVisible(false)
    if (choice.outcome === 'dismissed') localStorage.setItem(DISMISSED_KEY, '1')
  }

  const dismiss = () => {
    localStorage.setItem(DISMISSED_KEY, '1')
    setVisible(false)
  }

  return (
    <aside className="pwa-install-prompt" role="dialog" aria-label="Instalar KOVIAN Fitness">
      <div className="pwa-install-icon" aria-hidden="true">K</div>
      <div className="pwa-install-copy">
        <strong>Instale o KOVIAN Fitness</strong>
        <span>Acesse mais rápido pelo celular, como um app.</span>
      </div>
      <button type="button" className="pwa-install-action" onClick={() => void install()}>
        Instalar
      </button>
      <button type="button" className="pwa-install-dismiss" onClick={dismiss} aria-label="Fechar">
        ×
      </button>
    </aside>
  )
}

export default PwaInstallPrompt
