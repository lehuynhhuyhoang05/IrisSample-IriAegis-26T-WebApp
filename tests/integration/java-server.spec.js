import { expect, test } from '@playwright/test'
import { randomUUID } from 'node:crypto'

async function login(page, identifier) {
  const password = process.env.IRIAEGIS_DEMO_PASSWORD
  expect(password, 'Set IRIAEGIS_DEMO_PASSWORD to the seed password').toBeTruthy()
  await page.getByLabel('Email hoặc mã tài khoản').fill(identifier)
  await page.getByLabel(/^Mật khẩu/).fill(password)
  await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click()
  await expect(page).toHaveURL(/#\/app\/home$/)
}

test('Java Server authenticates two teachers and scopes subjects after reload', async ({ page }) => {
  await page.goto('/#/app/login')
  for (const [identifier, visible, hidden] of [['teacher.one@example.test', 'WEB301', 'DB201'], ['DEMO-02', 'DB201', 'WEB301']]) {
    await login(page, identifier)
    await expect(page.getByText(visible, { exact: false })).toBeVisible()
    await expect(page.getByText(hidden, { exact: false })).toHaveCount(0)
    await page.reload()
    await expect(page.getByText(visible, { exact: false })).toBeVisible()
    const menu = page.getByRole('button', { name: 'Mở menu điều hướng' })
    if (await menu.isVisible()) await menu.click()
    await page.getByRole('button', { name: 'Đăng xuất', exact: true }).first().click()
    await page.getByRole('dialog', { name: 'Đăng xuất?' }).getByRole('button', { name: 'Đăng xuất', exact: true }).click()
    await expect(page.getByRole('heading', { name: 'Đăng nhập', exact: true })).toBeVisible()
  }
})

test('Java Server saves a course and manages its roster from the Web catalog', async ({ page }) => {
  const id = `E2E-${randomUUID()}`
  const studentId = `E2E-SV-${randomUUID()}`
  await page.goto('/#/app/login')
  await login(page, 'DEMO-01')
  await page.goto('/#/app/courses')
  const row = page.getByRole('row').filter({ hasText: id })
  const dialog = page.getByRole('dialog')

  await page.getByRole('button', { name: 'Thêm môn học', exact: true }).first().click()
  await dialog.getByLabel(/^Mã môn học/).fill(id)
  await dialog.getByLabel(/^Tên môn học/).fill('Môn kiểm thử Java')
  await dialog.getByLabel(/^Bắt đầu học kỳ/).fill('25/11/2026')
  await dialog.getByRole('button', { name: 'Lưu môn học' }).click()
  await expect(row).toBeVisible()
  await row.getByRole('button', { name: `Sửa ${id}`, exact: true }).click()
  await dialog.getByLabel(/^Tên môn học/).fill('Đã cập nhật môn Java')
  await dialog.getByRole('button', { name: 'Lưu môn học' }).click()
  await expect(row).toContainText('Đã cập nhật môn Java')
  await page.reload()
  await expect(row).toContainText('Đã cập nhật môn Java')
  await row.getByRole('link', { name: 'Đã cập nhật môn Java' }).click()
  await page.getByRole('button', { name: 'Tạo sinh viên mới', exact: true }).click()
  await dialog.getByLabel(/^Mã sinh viên/).fill(studentId)
  await dialog.getByLabel(/^Họ tên/).fill('Sinh viên kiểm thử')
  await dialog.getByRole('button', { name: 'Lưu sinh viên' }).click()
  const student = page.getByRole('row').filter({ hasText: studentId })
  await expect(student).toContainText('Enrolled')
  await student.getByRole('button', { name: 'Bỏ khỏi môn', exact: true }).click()
  await dialog.getByRole('button', { name: 'Bỏ khỏi môn', exact: true }).click()
  await expect(student).toHaveCount(0)
  await page.goto('/#/app/courses')
  await row.getByRole('button', { name: `Xóa ${id}`, exact: true }).click()
  await dialog.getByRole('button', { name: 'Xóa', exact: true }).click()
  await expect(row).toHaveCount(0)
})
