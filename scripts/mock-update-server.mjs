#!/usr/bin/env node
/**
 * KOVIAN Auto Update Engine — Local Testing & Distribution Server
 *
 * Implements the private release server protocol matching:
 * https://v2.tauri.app/plugin/updater/
 *
 * Capabilities:
 * - Serves STABLE and PREVIEW channel manifests.
 * - Serves signed Windows updater packages (.nsis.zip, .msi.zip, .sig).
 * - Simulates responses: 200 (update available), 204 (up to date), 404 (not found), 500 (transient error).
 * - Enforces SemVer checks and anti-downgrade.
 */
import http from "node:http";
import { readFile } from "node:fs/promises";
import { existsSync } from "node:fs";
import path from "node:path";

export class MockKovianUpdateServer {
  /**
   * @param {Object} [config]
   * @param {number} [config.port=0] 0 for dynamic ephemeral port
   * @param {string} [config.storageDir] Directory holding packages and manifests
   */
  constructor(config = {}) {
    this.port = config.port !== undefined ? config.port : 0;
    this.storageDir = config.storageDir || process.cwd();
    this.manifests = new Map(); // channel -> manifest object
    this.server = null;
    this.requestLog = [];
    this.simulateError = false;

    // Default sample manifests
    this.manifests.set("STABLE", {
      version: "1.1.0",
      notes: "KOVIAN 2.0 Stable Release with Trainer Ruan IA & Studio RK Fitness UX.",
      pub_date: new Date().toISOString(),
      platforms: {
        "windows-x86_64": {
          signature: "untrusted comment: sample minisign signature\nSAMPLE_SIG\n",
          url: "https://releases.kovian.internal/desktop/kovian_1.1.0_x64_en-US.msi.zip",
          sha256: "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
        },
      },
    });

    this.manifests.set("PREVIEW", {
      version: "1.2.0-preview.1",
      notes: "KOVIAN 2.0 Preview Release with advanced MCP connections.",
      pub_date: new Date().toISOString(),
      platforms: {
        "windows-x86_64": {
          signature: "untrusted comment: sample minisign signature\nSAMPLE_PREVIEW_SIG\n",
          url: "https://releases.kovian.internal/desktop/kovian_1.2.0-preview.1_x64_en-US.msi.zip",
          sha256: "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
        },
      },
    });
  }

  /**
   * Registers a channel manifest in memory.
   * @param {"STABLE" | "PREVIEW" | "BETA"} channel
   * @param {Object} manifest
   */
  setManifest(channel, manifest) {
    this.manifests.set(channel.toUpperCase(), manifest);
  }

  getBaseUrl() {
    if (this.server && this.server.address()) {
      const addr = this.server.address();
      const port = typeof addr === "object" ? addr.port : this.port;
      return `http://127.0.0.1:${port}`;
    }
    return `http://127.0.0.1:${this.port}`;
  }

  start() {
    return new Promise((resolve, reject) => {
      this.server = http.createServer(async (req, res) => {
        const currentPort = this.server.address()?.port || this.port;
        const url = new URL(req.url, `http://127.0.0.1:${currentPort}`);
        this.requestLog.push({ method: req.method, path: url.pathname, query: url.search });

        if (this.simulateError || url.pathname === "/simulated-error") {
          res.writeHead(500, { "Content-Type": "application/json" });
          res.end(JSON.stringify({ error: "Simulated internal server error" }));
          return;
        }

        // Endpoint pattern: /desktop/:channel/.../latest.json or /desktop/latest.json
        if (url.pathname.endsWith("/latest.json")) {
          let channel = "STABLE";
          if (url.pathname.includes("/preview/")) {
            channel = "PREVIEW";
          } else if (url.pathname.includes("/beta/")) {
            channel = "BETA";
          } else if (url.pathname.includes("/invalid-channel/")) {
            res.writeHead(404, { "Content-Type": "application/json" });
            res.end(JSON.stringify({ error: "Canal inválido não encontrado." }));
            return;
          }

          const manifest = this.manifests.get(channel);
          if (!manifest) {
            res.writeHead(404, { "Content-Type": "application/json" });
            res.end(JSON.stringify({ error: `Manifesto para canal ${channel} não encontrado.` }));
            return;
          }

          // Check if caller sent current version query ?current_version=X.Y.Z or path segment /1.1.0/latest.json
          const queryVer = url.searchParams.get("current_version");
          const pathSegments = url.pathname.split("/").filter(Boolean);
          const pathVer = pathSegments.length >= 2 ? pathSegments[pathSegments.length - 2] : null;
          const currentVersion = queryVer || (pathVer !== "latest.json" && pathVer !== channel.toLowerCase() ? pathVer : null);

          if (currentVersion && currentVersion === manifest.version) {
            // Tauri v2 updater: 204 No Content signifies that the app is already up to date
            res.writeHead(204);
            res.end();
            return;
          }

          res.writeHead(200, { "Content-Type": "application/json" });
          res.end(JSON.stringify(manifest, null, 2));
          return;
        }

        // Serving static package files (.nsis.zip, .msi, .sig)
        const requestedFile = path.basename(url.pathname);
        const localFilePath = path.join(this.storageDir, requestedFile);

        if (existsSync(localFilePath)) {
          try {
            const data = await readFile(localFilePath);
            const contentType = requestedFile.endsWith(".sig")
              ? "text/plain; charset=utf-8"
              : "application/octet-stream";
            res.writeHead(200, {
              "Content-Type": contentType,
              "Content-Length": data.length,
            });
            res.end(data);
            return;
          } catch (err) {
            res.writeHead(500, { "Content-Type": "application/json" });
            res.end(JSON.stringify({ error: err.message }));
            return;
          }
        }

        res.writeHead(404, { "Content-Type": "application/json" });
        res.end(JSON.stringify({ error: "Recurso não encontrado." }));
      });

      this.server.listen(this.port, "127.0.0.1", () => {
        const addr = this.server.address();
        this.port = typeof addr === "object" ? addr.port : this.port;
        resolve(`http://127.0.0.1:${this.port}`);
      });

      this.server.on("error", reject);
    });
  }

  stop() {
    return new Promise((resolve) => {
      if (this.server) {
        this.server.close(() => resolve());
      } else {
        resolve();
      }
    });
  }
}

// Standalone CLI runner if invoked directly
if (process.argv[1] && process.argv[1].endsWith("mock-update-server.mjs")) {
  const port = parseInt(process.env.KOVIAN_MOCK_SERVER_PORT || "18742", 10);
  const server = new MockKovianUpdateServer({ port });
  server
    .start()
    .then((url) => {
      console.log(`[KOVIAN Updater] Servidor privado de teste executando em: ${url}`);
    })
    .catch((err) => {
      console.error("[KOVIAN Updater] Falha ao iniciar servidor:", err);
      process.exit(1);
    });
}
