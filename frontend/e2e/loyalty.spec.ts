import { chromium, expect, test, type APIRequestContext, type Page } from '@playwright/test'
import { writeCameraVideo } from './camera'

const MAILPIT = process.env.MAILPIT_URL ?? 'http://localhost:8025'
const OWNER = { email: process.env.OWNER_EMAIL ?? '', password: process.env.OWNER_PASSWORD ?? '' }
const phone = { viewport: { width: 390, height: 844 }, locale: 'sq-AL' }

/** SHOTS=dosja ruan pamjet që përdor README. */
async function shot(page: Page, name: string) {
  if (!process.env.SHOTS) return
  await page.waitForTimeout(700)
  await page.screenshot({ path: `${process.env.SHOTS}/${name}.png` })
}

async function codeFor(request: APIRequestContext, email: string): Promise<string> {
  let code = ''
  await expect(async () => {
    const found = await (await request.get(`${MAILPIT}/api/v1/search?query=${encodeURIComponent(`to:"${email}"`)}`)).json()
    code = found.messages[0].Subject.slice(0, 6)
    expect(code).toMatch(/^\d{6}$/)
  }).toPass({ timeout: 10_000 })
  return code
}

async function post(request: APIRequestContext, path: string, data: object) {
  const csrf = (await request.storageState()).cookies.find(c => c.name === 'XSRF-TOKEN')?.value ?? ''
  return request.post(path, { data, headers: { 'X-XSRF-TOKEN': csrf } })
}

/** Përgatit vetë produktet, punonjësen dhe klienten; një përsëritje i gjen gati (409). */
test.beforeAll(async ({ playwright, baseURL }) => {
  const request = await playwright.request.newContext({ baseURL })
  await request.get('/api/owner/me')
  expect((await post(request, '/api/owner/login', OWNER)).status(), 'OWNER_EMAIL dhe OWNER_PASSWORD').toBe(204)
  await request.get('/api/owner/me')
  for (const [path, data] of [
    ['/api/owner/products', { name: 'Tacos pule', active: true, sortOrder: 10 }],
    ['/api/owner/products', { name: 'Tacos mix', active: true, sortOrder: 20 }],
    ['/api/owner/staff', { name: 'Klea', active: true, pin: '2222' }],
  ] as const) {
    expect([200, 201, 409]).toContain((await post(request, path, data)).status())
  }
  const email = `elira${Date.now()}@example.com`
  const sent = await post(request, '/api/auth/register', {
    name: 'Elira', email, ageConfirmed: true, termsAccepted: true, marketingOptIn: false, language: 'SQ',
  })
  expect(sent.ok()).toBe(true)
  const { challengeId } = await sent.json()
  expect((await post(request, '/api/auth/verify', { challengeId, code: await codeFor(request, email) })).ok()).toBe(true)
  await request.dispose()
})

test('paneli i pronarit tregon numrat dhe fsheh emailet', async ({ page }) => {
  await page.setViewportSize({ width: 1280, height: 980 })
  await page.goto('/paneli')
  await page.getByLabel('Email').fill(OWNER.email)
  await page.getByLabel('Fjalëkalimi').fill('gabim')
  await page.getByRole('button', { name: 'Hyr' }).click()
  await expect(page.getByRole('alert')).toHaveText('Emaili ose fjalëkalimi nuk është i saktë.')
  await page.getByLabel('Fjalëkalimi').fill(OWNER.password)
  await page.getByRole('button', { name: 'Hyr' }).click()

  await expect(page.getByRole('heading', { name: 'Përmbledhje' })).toBeVisible()
  await expect(page.locator('.visits-chart li')).toHaveCount(30)
  await shot(page, '13-permbledhja')
  await page.getByRole('button', { name: '7 ditë' }).click()
  await expect(page.locator('.visits-chart li')).toHaveCount(7)

  await page.getByRole('link', { name: 'Klientët' }).click()
  await expect(page.getByText('•••@').first()).toBeVisible()
  await shot(page, '14-klientet')
  await page.getByRole('searchbox').fill('elira')
  await expect(page.locator('tbody tr').first()).toContainText('Elira')
  await page.getByRole('button', { name: /Hap llogarinë/ }).first().click()
  await expect(page.getByRole('dialog').getByText(/^elira\d*@example/)).toBeVisible()
  await page.getByRole('dialog').getByRole('button', { name: 'Mbyll' }).click()
  await expect(page.getByText(/hapi llogarinë: Elira/).first()).toBeVisible()
})

test('nga regjistrimi te porosia falas', async ({ browser, request, baseURL }, testInfo) => {
  const email = process.env.SHOTS ? 'arta.b@example.com' : `arta.${Date.now()}@example.com`

  // Klienti krijon kartën me kodin që vjen në email
  const customer = await (await browser.newContext({ ...phone, baseURL })).newPage()
  await customer.goto('/')
  await expect(customer.getByRole('heading', { name: '9 porosi. E dhjeta falas.' })).toBeVisible()
  await shot(customer, '01-mireseardhja')
  await customer.getByRole('button', { name: 'Italiano' }).click()
  await expect(customer.getByRole('link', { name: 'Crea la carta' })).toBeVisible()
  await customer.getByRole('button', { name: 'Shqip' }).click()
  await customer.getByRole('link', { name: 'Krijo kartën' }).click()
  await customer.getByLabel('Emri').fill('Arta')
  await customer.getByLabel('Email', { exact: true }).fill(email)
  await customer.getByLabel('Kam mbushur 16 vjeç.').check()
  await customer.getByLabel(/Pranoj/).check()
  await shot(customer, '02-regjistrimi')
  await customer.getByRole('button', { name: 'Dërgo kodin' }).click()
  await expect(customer).toHaveURL(/\/kodi$/)
  const code = await codeFor(request, email)
  await customer.getByLabel('Kodi me 6 shifra').pressSequentially(code.slice(0, 4))
  await shot(customer, '03-kodi')
  await customer.getByLabel('Kodi me 6 shifra').pressSequentially(code.slice(4))
  await expect(customer.getByRole('heading', { name: 'Përshëndetje, Arta' })).toBeVisible()
  await expect(customer.getByRole('img', { name: '0 nga 9 vula' })).toBeVisible()

  // Telefoni e njeh klientin pa kod
  await customer.goto('/')
  await expect(customer).toHaveURL(/\/karta$/)
  const { qrPayload } = await (await customer.request.get('/api/customer/card')).json()

  // Pronari i jep arkës një kod çiftimi
  const owner = await (await browser.newContext({ viewport: { width: 1280, height: 980 }, baseURL, locale: 'sq-AL' })).newPage()
  await owner.goto('/paneli')
  await owner.getByLabel('Email').fill(OWNER.email)
  await owner.getByLabel('Fjalëkalimi').fill(OWNER.password)
  await owner.getByRole('button', { name: 'Hyr' }).click()
  await owner.getByRole('link', { name: 'Stafi' }).click()
  await owner.getByRole('button', { name: 'Shto arkë' }).click()
  const registerName = process.env.SHOTS ? 'Arka 2' : `Arka ${Date.now()}`
  await owner.getByLabel('Emri').fill(registerName)
  await owner.getByRole('button', { name: 'Merr kodin' }).click()
  const pairing = (await owner.locator('.pairing-code').textContent())!
  await owner.getByRole('button', { name: 'U krye' }).click()

  // Stafi lidh telefonin, hyn me PIN dhe skanon me kamerë
  const video = testInfo.outputPath('qr.y4m')
  writeCameraVideo(video, qrPayload)
  const camera = await chromium.launch({
    args: ['--use-fake-device-for-media-stream', '--use-fake-ui-for-media-stream', `--use-file-for-fake-video-capture=${video}`],
  })
  const staff = await (await camera.newContext({ ...phone, baseURL, permissions: ['camera'] })).newPage()
  await staff.goto('/stafi')
  await staff.getByLabel('Kodi i arkës').fill(pairing)
  await staff.getByRole('button', { name: 'Lidh telefonin' }).click()
  await staff.getByRole('button', { name: 'Klea' }).click()
  for (const digit of '22') await staff.getByRole('button', { name: digit, exact: true }).click()
  await shot(staff, '08-hyrja-e-stafit')
  for (const digit of '22') await staff.getByRole('button', { name: digit, exact: true }).click()
  if (process.env.SHOTS) {
    // Kodi lexohet menjëherë; përgjigjja vonohet sa për të fotografuar kamerën.
    await staff.route('**/cards/lookup', async route => {
      await new Promise(done => setTimeout(done, 2500))
      await route.continue()
    }, { times: 1 })
  }
  await staff.getByRole('button', { name: 'Hyr' }).click()
  await expect(staff.getByText('Mbaje kodin QR brenda kornizës')).toBeVisible()
  await shot(staff, '09-skanimi')

  const addStamp = async (n: number) => {
    await expect(staff.getByText(`Vula ${n - 1} nga 9`)).toBeVisible()
    await staff.getByRole('button', { name: 'Tacos pule' }).click()
    await expect(staff.getByText(`Kjo bëhet vula ${n} nga 9.`)).toBeVisible()
    if (n === 4) await shot(staff, '10-shto-vulen')
    await staff.getByRole('button', { name: 'Shto vulën' }).click()
    await expect(staff.getByRole('heading', { name: 'Vula u shtua' })).toBeVisible()
    if (n === 4) await shot(staff, '12-vula-u-shtua')
  }

  await addStamp(1)
  // Gabim: anulohet dhe karta e klientit kthehet në zero
  await staff.getByRole('button', { name: /Anuloje brenda/ }).click()
  await expect(staff.getByRole('heading', { name: 'U anulua' })).toBeVisible()
  for (let n = 1; n <= 9; n++) {
    await staff.getByRole('button', { name: 'Skano klientin tjetër' }).click()
    await addStamp(n)
    if (n === 3) {
      // Karta e hapur te klienti rifreskohet vetë
      await expect(customer.getByRole('img', { name: '3 nga 9 vula' })).toBeVisible({ timeout: 10_000 })
      await shot(customer, '04-karta-ime')
    }
  }

  await expect(customer.getByRole('heading', { name: /Urime, Arta!/ })).toBeVisible({ timeout: 10_000 })
  await shot(customer, '05-porosia-falas')
  await staff.getByRole('button', { name: 'Skano klientin tjetër' }).click()
  await expect(staff.getByRole('heading', { name: 'Ka një porosi falas' })).toBeVisible()
  await staff.getByRole('button', { name: 'Tacos mix' }).click()
  await shot(staff, '11-porosia-falas-stafi')
  await staff.getByRole('button', { name: 'Jep falas: Tacos mix' }).click()
  await expect(staff.getByRole('heading', { name: 'Porosia falas u dha' })).toBeVisible()
  await camera.close()

  await customer.getByRole('link', { name: 'Historiku' }).click()
  await expect(customer.getByText('Falas', { exact: true })).toHaveCount(1)
  await expect(customer.getByText('Vula 9', { exact: true })).toBeVisible()
  await shot(customer, '06-historiku')

  // Klienti shkarkon të dhënat dhe kërkon fshirjen; pronari e përfundon
  await customer.getByRole('link', { name: 'Të dhënat' }).click()
  await shot(customer, '07-te-dhenat-e-mia')
  const download = customer.waitForEvent('download')
  await customer.getByRole('button', { name: 'Shkarko të dhënat e mia' }).click()
  expect((await download).suggestedFilename()).toBe('french-tacos-te-dhenat.json')
  await customer.getByRole('button', { name: 'Fshi llogarinë' }).click()
  await customer.getByRole('button', { name: 'Po, fshije' }).click()
  await expect(customer.getByRole('link', { name: 'Krijo kartën' })).toBeVisible()

  await owner.getByRole('link', { name: 'Privatësia' }).click()
  const card = owner.locator('.urgent', { hasText: 'Arta' })
  await card.getByRole('button', { name: 'Fshi të dhënat' }).click()
  await owner.getByRole('button', { name: 'Po, fshi të dhënat' }).click()
  await expect(card).toHaveCount(0)
  await expect(owner.getByText('fshiu një llogari me kërkesë të klientit').first()).toBeVisible()

  // Arka e provës hiqet, që testi të mund të përsëritet
  await owner.getByRole('link', { name: 'Stafi' }).click()
  await owner.getByRole('button', { name: `Hiq ${registerName}` }).click()
  await owner.getByRole('button', { name: 'Hiqe arkën' }).click()
  await expect(owner.getByText(registerName)).toHaveCount(0)
})
