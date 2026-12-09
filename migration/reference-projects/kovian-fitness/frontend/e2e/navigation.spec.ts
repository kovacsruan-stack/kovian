import { test, expect } from '@playwright/test'

test('Fitness public routes do not surface auth regression errors', async ({ page }) => {
  const errors: string[] = []
  page.on('pageerror', error => errors.push(error.message))
  await page.goto('/')
  await expect(page.locator('body')).toBeVisible()
  await expect(page.locator('body')).not.toContainText('Missing refresh token')
  await expect(page.locator('body')).not.toContainText('Cannot read properties')
  expect(errors.filter(error => !/ResizeObserver loop/i.test(error))).toEqual([])
})


test('Fitness auth routes render and password visibility controls work', async ({ page }) => {
  for (const route of ['/login', '/register', '/forgot-password', '/verify-email', '/reset-password']) {
    await page.goto(route)
    await expect(page.locator('body')).toBeVisible()
    await expect(page.locator('main')).toBeVisible()
    await expect(page.locator('body')).not.toContainText('Cannot read properties')
  }
  await page.goto('/login')
  const password = page.locator('#password')
  await expect(password).toHaveAttribute('type', 'password')
  const toggle = page.getByRole('button', { name: /show password|mostrar senha/i })
  await expect(toggle).toBeVisible()
  await toggle.click()
  await expect(password).toHaveAttribute('type', 'text')
  await expect(page.getByRole('button', { name: /hide password|ocultar senha/i })).toBeVisible()
})


test('Fitness language menu restores focus after Escape', async ({ page }) => {
  await page.goto('/login')
  const trigger = page.getByRole('button', { name: /change language|alterar idioma/i })
  await trigger.click()
  await expect(page.getByRole('menu')).toBeVisible()
  await page.keyboard.press('Escape')
  await expect(page.getByRole('menu')).toHaveCount(0)
  await expect(trigger).toBeFocused()
})
