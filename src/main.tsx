import React from "react";
import { createRoot } from "react-dom/client";
import { AuthGate } from "./AuthGate";
import { KovianErrorBoundary } from "./components/KovianErrorBoundary";
import "./styles.css";

createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    <KovianErrorBoundary>
      <AuthGate />
    </KovianErrorBoundary>
  </React.StrictMode>,
);
