import { defineConfig, devices } from '@playwright/test'

const baseURL = process.env.KOVI_QA_BASE_URL || 'http://127.0.0.1:5176/app/'
const localDevUrl = process.env.KOVI_QA_BASE_URL || 'http://127.0.0.1:5176/app/'

export default defineConfig({
  testDir: './e2e',
  globalSetup: './e2e/global-setup.ts',
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  workers: process.env.CI ? 1 : undefined,
  reporter: process.env.CI ? 'github' : 'list',
  use: {
    baseURL,
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    video: 'retain-on-failure',
    actionTimeout: 10000,
    navigationTimeout: 30000,
  },
  projects: [
    { name: 'chromium', use: { ...devices['Desktop Chrome'] } },
    { name: 'mobile-chromium', use: { ...devices['Pixel 7'] } },
  ],
  webServer: process.env.PLAYWRIGHT_SKIP_WEBSERVER ? undefined : {
    command: 'npm run dev -- --host 127.0.0.1 --port 5176',
    url: localDevUrl,
    reuseExistingServer: true,
    timeout: 120000,
  },
})
