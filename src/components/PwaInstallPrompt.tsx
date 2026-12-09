import { useEffect, useState } from "react";
import { isTauriDesktopRuntime } from "../lib/desktopBridge";

type InstallChoice = "accepted" | "dismissed";

type BeforeInstallPromptEvent = Event & {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: InstallChoice; platform: string }>;
};

function isStandalone(): boolean {
  const displayMode = window.matchMedia("(display-mode: standalone)").matches;
  const legacyStandalone = (navigator as Navigator & { standalone?: boolean }).standalone === true;
  return displayMode || legacyStandalone;
}

function isAppleMobileDevice(): boolean {
  const userAgent = navigator.userAgent;
  return /iPhone|iPad|iPod/i.test(userAgent) ||
    (/Macintosh/i.test(userAgent) && navigator.maxTouchPoints > 1);
}

export function PwaInstallPrompt() {
  const [installEvent, setInstallEvent] = useState<BeforeInstallPromptEvent | null>(null);
  const [showAppleInstructions, setShowAppleInstructions] = useState(false);
  const [installing, setInstalling] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (isTauriDesktopRuntime() || isStandalone()) return;

    const handleBeforeInstallPrompt = (event: Event) => {
      event.preventDefault();
      setInstallEvent(event as BeforeInstallPromptEvent);
    };
    const handleInstalled = () => {
      setInstallEvent(null);
      setShowAppleInstructions(false);
    };

    setShowAppleInstructions(isAppleMobileDevice());
    window.addEventListener("beforeinstallprompt", handleBeforeInstallPrompt);
    window.addEventListener("appinstalled", handleInstalled);

    return () => {
      window.removeEventListener("beforeinstallprompt", handleBeforeInstallPrompt);
      window.removeEventListener("appinstalled", handleInstalled);
    };
  }, []);

  const install = async () => {
    if (!installEvent || installing) return;
    setInstalling(true);
    setError(null);

    try {
      await installEvent.prompt();
      const choice = await installEvent.userChoice;
      setInstallEvent(null);
      if (choice.outcome === "dismissed") setError("A instalação não foi concluída. Você pode tentar novamente pelo menu do navegador.");
    } catch {
      setError("Não foi possível iniciar a instalação. Tente novamente pelo menu do navegador.");
    } finally {
      setInstalling(false);
    }
  };

  if (!installEvent && !showAppleInstructions) return null;

  return (
    <aside
      aria-label="Instalar aplicativo KOVIAN"
      style={{
        position: "fixed",
        right: 16,
        bottom: "max(16px, env(safe-area-inset-bottom))",
        zIndex: 11000,
        width: "min(360px, calc(100vw - 32px))",
        padding: 16,
        border: "1px solid #d0d5dd",
        borderRadius: 16,
        background: "#ffffff",
        color: "#101828",
        boxShadow: "0 12px 32px rgba(16, 24, 40, 0.18)",
      }}
    >
      <div style={{ display: "flex", alignItems: "flex-start", justifyContent: "space-between", gap: 12 }}>
        <div>
          <strong style={{ display: "block", fontSize: 14 }}>Instale o KOVIAN</strong>
          <p style={{ margin: "6px 0 0", color: "#475467", fontSize: 12, lineHeight: 1.5 }}>
            Acesse sua plataforma como um aplicativo no celular ou computador.
          </p>
        </div>
        <button
          type="button"
          aria-label="Fechar instrução de instalação"
          onClick={() => { setInstallEvent(null); setShowAppleInstructions(false); }}
          style={{ border: 0, background: "transparent", color: "#667085", cursor: "pointer", fontSize: 20, lineHeight: 1 }}
        >
          ×
        </button>
      </div>

      {installEvent ? (
        <button
          type="button"
          onClick={install}
          disabled={installing}
          style={{
            width: "100%",
            marginTop: 12,
            padding: "10px 14px",
            border: 0,
            borderRadius: 10,
            background: "#111827",
            color: "#ffffff",
            fontWeight: 600,
            cursor: installing ? "wait" : "pointer",
            opacity: installing ? 0.7 : 1,
          }}
        >
          {installing ? "Preparando instalação..." : "Instalar aplicativo"}
        </button>
      ) : (
        <p style={{ margin: "10px 0 0", color: "#344054", fontSize: 12, lineHeight: 1.5 }}>
          No Safari, toque em <strong>Compartilhar</strong> e depois em <strong>Adicionar à Tela de Início</strong>.
        </p>
      )}

      {error && <p role="alert" style={{ margin: "8px 0 0", color: "#b42318", fontSize: 12 }}>{error}</p>}
    </aside>
  );
}
