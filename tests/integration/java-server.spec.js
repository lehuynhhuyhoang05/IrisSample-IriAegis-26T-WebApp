import { expect, test } from '@playwright/test'

test('Java Server authenticates two teachers and scopes subjects after reload', async ({ page }) => {
  const password = process.env.IRIAEGIS_DEMO_PASSWORD
  expect(password, 'Set IRIAEGIS_DEMO_PASSWORD to the seed password').toBeTruthy()
  await page.goto('/#/app/login')
  for (const [identifier, visible, hidden] of [['teacher.one@example.test', 'WEB301', 'DB201'], ['DEMO-02', 'DB201', 'WEB301']]) {
    await page.getByLabel('Email hoặc mã tài khoản').fill(identifier)
    await page.getByLabel('Mật khẩu', { exact: true }).fill(password)
    await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click()
    await expect(page).toHaveURL(/#\/app\/home$/)
    await expect(page.getByText(visible, { exact: false })).toBeVisible()
    await expect(page.getByText(hidden, { exact: false })).toHaveCount(0)
    await page.reload()
    await expect(page.getByText(visible, { exact: false })).toBeVisible()
    const menu = page.getByRole('button', { name: 'Mở menu điều hướng' })
    if (await menu.isVisible()) await menu.click()
    await page.getByRole('button', { name: 'Đăng xuất', exact: true }).first().click()
    await expect(page.getByRole('heading', { name: 'Đăng nhập', exact: true })).toBeVisible()
  }
})
