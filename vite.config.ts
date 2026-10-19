import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  server: {
    host: "0.0.0.0",
    port: 3000,
    allowedHosts: true,
    watch: {
      ignored: ["**/apps/api/**", "**/target/**", "**/.git/**"],
    },
    proxy: {
      "/api": {
        target: "http://127.0.0.1:8080",
        changeOrigin: true,
        // Production builds still use the explicitly configured absolute API URL
        configure: (proxy) => {
          proxy.on("error", (_err, _req, res) => {
            if ("writeHead" in res && !res.headersSent) {
              res.writeHead(503, { "Content-Type": "application/json; charset=utf-8" });
              res.end(
                JSON.stringify({
                  status: 503,
                  code: "API_UNAVAILABLE",
                  message:
                    "A API do KOVIAN (porta 8080) ou o banco PostgreSQL não está em execução neste momento. Inicie o backend e o PostgreSQL para concluir a autenticação.",
                  requestId: null,
                  fieldErrors: [],
                }),
              );
            }
          });
        },
      },
    },
  },
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (id.includes("node_modules/oidc-client-ts")) {
            return "oidc-vendor";
          }
          if (id.includes("node_modules/lucide-react")) {
            return "icons-vendor";
          }
        },
      },
    },
  },
});
