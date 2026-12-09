import { test, expect } from '@playwright/test'

test('public landing renders without a blank screen', async ({ page }) => {
  const pageErrors: string[] = []
  page.on('pageerror', error => pageErrors.push(error.message))
  await page.goto('/')
  await expect(page.locator('#root')).not.toBeEmpty()
  await expect(page.locator('body')).not.toContainText(/GROUPS\.|skipToContent|professionalArea/)
  expect(pageErrors).toEqual([])
})

test('login route renders an interactive form', async ({ page }) => {
  await page.goto('/login')
  await expect(page.locator('#root')).not.toBeEmpty()
  await expect(page.locator('form')).toBeVisible()
  await expect(page.locator('input[type="email"]')).toBeVisible()
  await expect(page.locator('input[type="password"]')).toBeVisible()
})

test('protected student route fails closed to authentication', async ({ page }) => {
  await page.goto('/alunos')
  await expect(page).toHaveURL(/\/login(?:\?|$)/)
  await expect(page.locator('form')).toBeVisible()
})

test('language switcher changes between PT and EN', async ({ page }) => {
  await page.goto('/login')
  const trigger = page.getByRole('button', { name: /change language|mudar idioma/i })
  await expect(trigger).toBeVisible()
  await trigger.click()
  await page.getByRole('menuitem', { name: 'English' }).click()
  await expect(trigger).toContainText('EN')
  await trigger.click()
  await page.getByRole('menuitem', { name: /Português/ }).click()
  await expect(trigger).toContainText('PT')
})

test('mobile login shell does not overflow horizontally', async ({ page }) => {
  await page.goto('/login')
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)
  expect(overflow).toBeLessThanOrEqual(1)
})

const publicRoutes = ['/login', '/register', '/forgot-password', '/reset-password', '/verify-email']
for (const route of publicRoutes) {
  test(`public route ${route} renders without a blank screen`, async ({ page }) => {
    const pageErrors: string[] = []
    page.on('pageerror', error => pageErrors.push(error.message))
    await page.goto(route)
    await expect(page.locator('#root')).not.toBeEmpty()
    expect(pageErrors).toEqual([])
  })
}


test('does not persist auth tokens in localStorage', async ({ page }) => {
  await page.goto('/')
  const hasPersistentToken = await page.evaluate(() => Boolean(localStorage.getItem('access_token') || localStorage.getItem('refresh_token')))
  expect(hasPersistentToken).toBe(false)
})
