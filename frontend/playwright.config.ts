import { defineConfig } from '@playwright/test'

/** Kërkon aplikacionin e ndezur me docker compose, Mailpit, dhe OWNER_EMAIL e OWNER_PASSWORD si te .env. */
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
