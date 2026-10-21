import React from "react";
import { createRoot } from "react-dom/client";
import { AuthGate } from "./AuthGate";
import { KovianErrorBoundary } from "./components/KovianErrorBoundary";
import "./styles.css";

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
      <AuthGate />
    </KovianErrorBoundary>
  </React.StrictMode>,
);
