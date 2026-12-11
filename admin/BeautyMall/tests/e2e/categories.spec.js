import { test, expect } from '@playwright/test'
test('category create edit delete and hierarchy use backend contract', async ({ page }) => {
  await page.addInitScript(() => sessionStorage.setItem('beauty-admin-token', 'test-token'))
  let rows = [
    { id: 1, parentId: 0, categoryName: '护肤', status: 1, sortOrder: 0 },
    { id: 2, parentId: 1, categoryName: '精华', status: 1, sortOrder: 1 },
  ]
  await page.route('**/api/category**', async (route) => {
    const req = route.request(),
      method = req.method(),
      path = new URL(req.url()).pathname
    let data = rows
    if (method === 'POST') {
      const body = req.postDataJSON()
      expect(body.categoryName).toBe('香氛')
      rows.push({ ...body, id: 3 })
      data = 3
    } else if (method === 'PUT') {
      const body = req.postDataJSON()
      rows = rows.map((r) => (r.id === 3 ? { ...body, id: 3 } : r))
      data = '成功'
    } else if (method === 'DELETE') {
      rows = rows.filter((r) => r.id !== 3)
      data = '成功'
    } else if (path.endsWith('/3')) data = rows.find((r) => r.id === 3)
    await route.fulfill({ json: { code: 200, data } })
  })
  await page.goto('/categories')
  await expect(page.getByRole('cell', { name: '精华', exact: true })).toBeVisible()
  await expect(
    page
      .getByRole('row')
      .filter({ has: page.getByRole('cell', { name: '护肤', exact: true }) })
      .first()
      .getByRole('button', { name: '删除', exact: true }),
  ).toBeDisabled()
  await page.getByRole('button', { name: '新增分类' }).click()
  await page.getByLabel('分类名称', { exact: true }).fill('香氛')
  await page.getByRole('button', { name: '保存分类' }).click()
  const row = page
    .getByRole('row')
    .filter({ has: page.getByRole('cell', { name: '香氛', exact: true }) })
  await row.getByRole('button', { name: '编辑', exact: true }).click()
  await page.getByLabel('分类名称', { exact: true }).fill('香水')
  await page.getByRole('button', { name: '保存分类' }).click()
  await page
    .getByRole('row')
    .filter({ has: page.getByRole('cell', { name: '香水', exact: true }) })
    .getByRole('button', { name: '删除', exact: true })
    .click()
  await page.getByRole('button', { name: '确认删除' }).click()
  await expect(page.getByRole('cell', { name: '香水', exact: true })).toHaveCount(0)
})
