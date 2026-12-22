import { defineConfig } from '@playwright/test'

/** Kërkon aplikacionin e ndezur me profilin demo (docker compose up). */
export default defineConfig({
  testDir: 'e2e',
  timeout: 90_000,
  workers: 1,
  reporter: 'list',
  use: {
    baseURL: process.env.BASE_URL ?? 'http://localhost:3000',
    locale: 'sq-AL',
    trace: 'retain-on-failure',
  },
})
