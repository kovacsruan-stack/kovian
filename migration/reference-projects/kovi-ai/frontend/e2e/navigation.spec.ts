import { test, expect } from '@playwright/test'

test.describe('KOVI workspace navigation', () => {
  test('opens chat and command palette in the current language', async ({ page }) => {
    const pageErrors: string[] = []
    page.on('pageerror', error => pageErrors.push(error.message))
    await page.goto('/')
    await expect(page.getByText('KOVI', { exact: false }).first()).toBeVisible()
    const chat = page.getByRole('link', { name: /Conversar com KOVI|Chat with KOVI/ }).first()
    await chat.click()
    await expect(page).toHaveURL(/\/chat$/)
    await page.keyboard.press(process.platform === 'darwin' ? 'Meta+K' : 'Control+K')
    await expect(page.getByRole('dialog')).toBeVisible()
    await page.keyboard.press('Escape')
    await expect(page.getByRole('dialog')).toHaveCount(0)
    expect(pageErrors).toEqual([])
  })
})


test('KOVI local chat completes a mock round trip', async ({ page }) => {
  await page.goto('/chat')
  const composer = page.locator('textarea').first()
  await expect(composer).toBeVisible()
  await composer.fill('QA local KOVI')
  await composer.press('Enter')
  await expect(page.locator('.chat-messages')).toContainText(/KOVI|QA local KOVI/i, { timeout: 15000 })
  await expect(page.locator('.composer textarea')).toBeEnabled({ timeout: 15000 })
})


test('KOVI command palette restores focus to its trigger', async ({ page }) => {
  await page.goto('/')
  const trigger = page.getByRole('button', { name: /search|pesquisar/i }).last()
  await trigger.click()
  await expect(page.getByRole('dialog')).toBeVisible()
  await page.keyboard.press('Escape')
  await expect(trigger).toBeFocused()
})
