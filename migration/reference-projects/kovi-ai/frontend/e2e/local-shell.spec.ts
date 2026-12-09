import { test, expect } from '@playwright/test'

const routes = ['/', '/chat', '/projects', '/development', '/research', '/automations', '/settings']

for (const route of routes) {
  test(`route ${route} renders an application main`, async ({ page }) => {
    const pageErrors: string[] = []
    page.on('pageerror', error => pageErrors.push(error.message))
    await page.goto(route)
    await expect(page.locator('#root')).not.toBeEmpty()
    await expect(page.locator('main')).toBeVisible()
    await expect(page.getByRole('link', { name: /skip to main content|ir para o conteúdo principal/i })).toBeVisible()
    await expect(page.locator('body')).not.toContainText(/GROUPS\.|skipToContent|professionalArea/)
    expect(pageErrors).toEqual([])
  })
}

test('chat route exposes an interactive composer', async ({ page }) => {
  await page.goto('/chat')
  await expect(page.locator('textarea')).toBeVisible()
  await expect(page.locator('textarea')).toBeEnabled()
})

test('command palette opens and closes with Escape', async ({ page }) => {
  await page.goto('/')
  const search = page.getByRole('button', { name: /search|buscar/i }).first()
  await expect(search).toBeVisible()
  await search.click()
  await expect(page.getByRole('dialog')).toBeVisible()
  await page.keyboard.press('Escape')
  await expect(page.getByRole('dialog')).toHaveCount(0)
})

test('language switcher changes between PT and EN', async ({ page }) => {
  await page.goto('/')
  const trigger = page.getByRole('button', { name: /change language|mudar idioma/i })
  await expect(trigger).toBeVisible()
  await trigger.click()
  await page.getByRole('menuitem', { name: 'English' }).click()
  await expect(trigger).toContainText('EN')
  await trigger.click()
  await page.getByRole('menuitem', { name: /Português/ }).click()
  await expect(trigger).toContainText('PT')
})

test('mobile shell does not overflow horizontally', async ({ page }) => {
  await page.goto('/')
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)
  expect(overflow).toBeLessThanOrEqual(1)
})


test('settings route exposes governed security controls', async ({ page }) => {
  await page.goto('/settings')
  await expect(page.locator('main')).toBeVisible()
  await expect(page.locator('body')).toContainText(/API keys|API key/i)
})


test('local runtime session is not persisted in localStorage', async ({ page }) => {
  await page.goto('/')
  const hasPersistentToken = await page.evaluate(() => Boolean(localStorage.getItem('kovi_access_token')))
  expect(hasPersistentToken).toBe(false)
})
