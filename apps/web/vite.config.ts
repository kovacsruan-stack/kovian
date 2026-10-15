import { readFileSync } from "node:fs";
import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// Optional trusted local HTTPS for phone/browser OIDC testing. Never commit the
// certificate or private key; keep them outside the repository and opt in via env.
const tlsPfxPath = process.env.KOVIAN_DEV_TLS_PFX?.trim();
const tlsPfxPassword = process.env.KOVIAN_DEV_TLS_PFX_PASSWORD;
const https = tlsPfxPath
  ? { pfx: readFileSync(tlsPfxPath), ...(tlsPfxPassword ? { passphrase: tlsPfxPassword } : {}) }
  : undefined;

export default defineConfig({
  plugins: [react()],
  server: {
    host: "0.0.0.0",
    port: 5173,
    ...(https ? { https } : {}),
    // Local development uses a same-origin API proxy, avoiding CORS drift during OIDC flows.
    // Production builds still use the explicitly configured absolute API URL.
    proxy: {
      "/api": {
        target: "http://127.0.0.1:8080",
        changeOrigin: true,
      },
    },
  },
});
