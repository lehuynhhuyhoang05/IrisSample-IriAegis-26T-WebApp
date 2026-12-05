import { expect, test } from '@playwright/test'
import { randomUUID } from 'node:crypto'
import { readFile } from 'node:fs/promises'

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

test('Java Server manages a roster and records attendance through the Web', async ({ page, request }) => {
  test.setTimeout(60000)
  const id = `E2E-${randomUUID()}`
  const studentId = `E2E-SV-${randomUUID()}`
  const importedId = `E2E-CSV-${randomUUID()}`
  const apiBase = process.env.JAVA_API_TARGET || 'http://127.0.0.1:8080'
  try {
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
    await page.getByRole('button', { name: 'Nhập CSV vào môn', exact: true }).click()
    await dialog.getByLabel('File CSV UTF-8').setInputFiles({
      name: 'class.csv',
      mimeType: 'text/csv',
      buffer: Buffer.from(`student_id,full_name\r\n${importedId},Sinh viên nhập CSV\r\n`),
    })
    await dialog.getByRole('button', { name: 'Gửi file để xử lý' }).click()
    await expect(dialog.getByRole('heading', { name: 'Đã xử lý' })).toBeVisible({ timeout: 15000 })
    await expect(dialog.getByText('1 đã nhập · 0 cập nhật · 0 bỏ qua')).toBeVisible()
    await dialog.getByRole('button', { name: 'Đóng', exact: true }).last().click()
    await expect(page.getByRole('row').filter({ hasText: importedId })).toContainText('Enrolled')

    await page.goto(`/#/app/students/${studentId}`)
    await page.getByRole('button', { name: 'Sửa thông tin', exact: true }).click()
    await dialog.getByLabel(/^Họ tên/).fill('Sinh viên sau cập nhật')
    await dialog.getByRole('button', { name: 'Lưu sinh viên', exact: true }).click()
    await expect(page.getByRole('heading', { name: 'Sinh viên sau cập nhật', exact: true })).toBeVisible()
    await page.getByRole('button', { name: 'Xem / cập nhật ảnh' }).click()
    await dialog.getByLabel('Hoặc chọn ảnh JPEG / PNG').setInputFiles('frontend/src/assets/android/ic_app_logo.png')
    await dialog.getByRole('button', { name: 'Lưu ảnh lên server' }).click()
    await expect(dialog.getByText('Đã lưu ảnh lên server.')).toBeVisible()
    const closeDialog = dialog.getByRole('button', { name: 'Đóng', exact: true }).last()
    await closeDialog.click()
    await page.getByRole('button', { name: 'Xem / cập nhật ảnh' }).click()
    await dialog.getByRole('button', { name: 'Tải ảnh hiện tại' }).click()
    const stored = dialog.getByRole('img', { name: 'Ảnh khuôn mặt sinh viên' })
    await expect(stored).toBeVisible()
    await expect.poll(() => stored.evaluate(image => image.naturalWidth)).toBeGreaterThan(0)
    await closeDialog.click()

    await page.goto(`/#/app/courses/${id}`)
    await student.getByRole('button', { name: 'Bỏ khỏi môn', exact: true }).click()
    await dialog.getByRole('button', { name: 'Bỏ khỏi môn', exact: true }).click()
    await expect(student).toHaveCount(0)

    await page.goto(`/#/app/attendance?course=${id}`)
    const attendanceRow = page.getByRole('row').filter({ hasText: importedId })
    await attendanceRow.getByRole('button', { name: 'Điểm danh', exact: true }).click()
    await page.getByRole('checkbox', { name: /Tôi xác nhận sinh viên có mặt/ }).check()
    await page.getByRole('button', { name: 'Ghi nhận lên server', exact: true }).click()
    await expect(page.getByRole('heading', { name: 'Đã ghi nhận điểm danh', exact: true })).toBeVisible()
    await page.getByRole('link', { name: 'Xem lịch sử', exact: true }).click()
    await expect(attendanceRow).toContainText('Sinh viên nhập CSV')
    const [saved] = await Promise.all([
      page.waitForEvent('download'),
      page.getByRole('button', { name: 'Xuất CSV trang đang xem', exact: true }).click(),
    ])
    expect(await readFile(await saved.path(), 'utf8')).toContain(importedId)
    await page.getByRole('tab', { name: 'Tổng hợp học kỳ', exact: true }).click()
    await expect(attendanceRow).toContainText('100%')
    await page.getByRole('tab', { name: 'Lịch sử', exact: true }).click()
    await expect(attendanceRow).toBeVisible()
    await attendanceRow.getByRole('button', { name: 'Xóa lượt', exact: true }).click()
    await dialog.getByRole('button', { name: 'Xóa', exact: true }).click()
    await expect(attendanceRow).toHaveCount(0)

    await page.goto(`/#/app/email?course=${id}`)
    await expect(page.getByLabel('Môn học')).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Chưa có người nhận' })).toBeVisible()
    await page.getByRole('button', { name: 'Thêm người nhận', exact: true }).click()
    await dialog.getByLabel(/^Email người nhận/).fill('report-e2e@example.test')
    await dialog.getByLabel(/^Tên người nhận/).fill('Phòng đào tạo E2E')
    await dialog.getByRole('button', { name: 'Lưu người nhận', exact: true }).click()
    const recipientRow = page.getByRole('row').filter({ hasText: 'report-e2e@example.test' })
    await expect(recipientRow).toContainText('Phòng đào tạo E2E')
    await recipientRow.getByRole('button', { name: 'Sửa', exact: true }).click()
    await dialog.getByLabel(/^Tên người nhận/).fill('Đã cập nhật người nhận')
    await dialog.getByRole('button', { name: 'Lưu người nhận', exact: true }).click()
    await expect(recipientRow).toContainText('Đã cập nhật người nhận')
    await page.reload()
    await expect(recipientRow).toContainText('Đã cập nhật người nhận')
    await recipientRow.getByRole('button', { name: 'Xóa', exact: true }).click()
    await dialog.getByRole('button', { name: 'Xóa', exact: true }).click()
    await expect(recipientRow).toHaveCount(0)

    await page.goto('/#/app/courses')
    await row.getByRole('button', { name: `Xóa ${id}`, exact: true }).click()
    await dialog.getByRole('button', { name: 'Xóa', exact: true }).click()
    await expect(row).toHaveCount(0)
  } finally {
    const password = process.env.IRIAEGIS_DEMO_PASSWORD
    if (password) {
      const loginRes = await request.post(`${apiBase}/api/v1/auth/login`, {
        data: { admin_id: 'DEMO-01', password },
      }).catch(() => null)
      const body = loginRes?.ok() ? await loginRes.json().catch(() => null) : null
      if (body?.access_token) {
        const headers = { Authorization: `Bearer ${body.access_token}` }
        await request.delete(`${apiBase}/api/v1/subjects/${id}`, { headers }).catch(() => null)
        await request.delete(`${apiBase}/api/v1/students/${studentId}`, { headers }).catch(() => null)
        await request.delete(`${apiBase}/api/v1/students/${importedId}`, { headers }).catch(() => null)
      }
    }
  }
})
