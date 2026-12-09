import React, { Suspense } from "react";
import { createRoot } from "react-dom/client";
import { isTauriDesktopRuntime } from "./lib/desktopBridge";
import { AuthGate } from "./AuthGate";
import { PwaInstallPrompt } from "./components/PwaInstallPrompt";
import { KovianErrorBoundary } from "./components/KovianErrorBoundary";
import "./styles.css";
import "./styles/studio-rk-redesign.css";

// Demo mode is deliberately separate from the private-pilot deployment flag.
// A stale Vercel variable must never route an operational Preview to localStorage.
const demoModeEnabled = import.meta.env.VITE_KOVIAN_DEMO_MODE === "true";
const PrivatePilotDashboard = React.lazy(() =>
  import("./App").then(module => ({ default: module.DemoDashboard })),
);

function PrivatePilotShell() {
  return (
    <div>
      <aside
        role="status"
        aria-live="polite"
        style={{
          position: "sticky",
          top: 0,
          zIndex: 10000,
          padding: "10px 16px",
          background: "#fff7ed",
          borderBottom: "1px solid #fed7aa",
          color: "#9a3412",
          fontSize: "13px",
          lineHeight: 1.5,
        }}
      >
        <strong>Ambiente privado de avaliação.</strong>{" "}
        Os dados exibidos são demonstrativos e ficam somente neste navegador
        (localStorage). Eles não são enviados à API, ao Supabase ou sincronizados
        com outros dispositivos. Não cadastre dados reais de alunos nem utilize
        estes registros para decisões operacionais ou financeiras.
      </aside>
      <Suspense
        fallback={
          <div role="status" style={{ padding: 24, color: "#475467" }}>
            Carregando painel privado...
          </div>
        }
      >
        <PrivatePilotDashboard />
      </Suspense>
    </div>
  );
}

async function clearDesktopPwaState(): Promise<void> {
  try {
    const registrations = await navigator.serviceWorker.getRegistrations();
    const sameOriginRegistrations = registrations.filter(
      (registration) => new URL(registration.scope).origin === window.location.origin,
    );

    await Promise.all(sameOriginRegistrations.map((registration) => registration.unregister()));

    if ("caches" in window) {
      const cacheNames = await caches.keys();
      await Promise.all(
        cacheNames
          .filter((cacheName) => cacheName.startsWith("kovian-shell-"))
          .map((cacheName) => caches.delete(cacheName)),
      );
    }
  } catch (error: unknown) {
    console.warn("KOVIAN Desktop: não foi possível limpar caches PWA antigos.", error);
  }
}

if (isTauriDesktopRuntime()) {
  // The desktop bundle is versioned and embedded by Tauri; a PWA service worker
  // can otherwise keep serving an obsolete index.html/CSS across app upgrades.
  if ("serviceWorker" in navigator) {
    void clearDesktopPwaState();
  }
} else if ("serviceWorker" in navigator && import.meta.env.PROD) {
  window.addEventListener("load", () => {
    navigator.serviceWorker
      .register("/sw.js", { updateViaCache: "none" })
      .then((registration) => registration.update())
      .catch((error: unknown) => {
        console.warn("KOVIAN: não foi possível atualizar o suporte offline.", error);
      });
  });
}

createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    <KovianErrorBoundary>
      <Suspense fallback={<div role="status" style={{ minHeight: "100vh", display: "grid", placeItems: "center", color: "#475467" }}>Carregando KOVIAN...</div>}>
        <>
          <PwaInstallPrompt />
          {demoModeEnabled ? <PrivatePilotShell /> : <AuthGate />}
        </>
      </Suspense>
    </KovianErrorBoundary>
  </React.StrictMode>,
);
