import { defineConfig, devices } from '@playwright/test';

/**
 * E2E suite (NFR-02). It runs against an app that is already up:
 *   - default: `docker compose up --build` on http://localhost:8080 (SPA inside the jar, PostgreSQL);
 *   - dev: backend on :8080 + `npm run dev` in frontend/, with E2E_BASE_URL=http://localhost:5173.
 * Every test registers its own user with a unique email, so the suite works on a fresh database and can run again
 * on one that already has data.
 */
export default defineConfig({
  testDir: './tests',
  timeout: 60_000,
  expect: { timeout: 10_000 },
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  workers: process.env.CI ? 2 : undefined,
  reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : [['list']],
  use: {
    baseURL: process.env.E2E_BASE_URL ?? 'http://localhost:8080',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
});
