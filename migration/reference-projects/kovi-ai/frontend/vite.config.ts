declare const process: { env: Record<string, string | undefined> };

import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  base: process.env.VERCEL ? '/' : '/app/',
  plugins: [react()],
  server: { host: '0.0.0.0', port: 5176, strictPort: true, proxy: { '/v1': 'http://127.0.0.1:3003', '/health': 'http://127.0.0.1:3003' } },
  preview: { host: '0.0.0.0', port: 5176, strictPort: true, proxy: { '/v1': 'http://127.0.0.1:3003', '/health': 'http://127.0.0.1:3003' } },
  build: {
    outDir: process.env.VERCEL ? 'dist' : '../public/app',
    emptyOutDir: false,
  },
})
