import React, { Suspense } from "react";
import { createRoot } from "react-dom/client";
import { AuthGate } from "./AuthGate";
import { PwaInstallPrompt } from "./components/PwaInstallPrompt";
import { KovianErrorBoundary } from "./components/KovianErrorBoundary";
import "./styles.css";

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

if ("serviceWorker" in navigator && import.meta.env.PROD) {
  window.addEventListener("load", () => {
    navigator.serviceWorker.register("/sw.js").catch((error: unknown) => {
      console.warn("KOVIAN: não foi possível ativar o suporte offline.", error);
    });
  });
}

createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    <KovianErrorBoundary>
      <>
        <PwaInstallPrompt />
        {demoModeEnabled ? <PrivatePilotShell /> : <AuthGate />}
      </>
    </KovianErrorBoundary>
  </React.StrictMode>,
);
