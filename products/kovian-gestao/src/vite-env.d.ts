/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_KOVI_AI_URL?: string;
  readonly VITE_KOVIAN_FITNESS_URL?: string;
  readonly VITE_KOVIAN_FINANCE_URL?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
