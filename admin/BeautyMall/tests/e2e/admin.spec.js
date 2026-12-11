import { test, expect } from '@playwright/test'
test.beforeEach(async ({ page }) => {
  await page.route('**/api/category/list', (route) =>
    route.fulfill({
      json: {
        code: 200,
        data: [
          { id: 1, parentId: 0, categoryName: '测试分类甲', status: 0, sortOrder: 0 },
          { id: 2, parentId: 0, categoryName: '测试分类乙', status: 0, sortOrder: 1 },
        ],
      },
    }),
  )
  await page.route('**/api/sys-user/page?**', (route) =>
    route.fulfill({ json: { code: 200, data: { records: [], totalCount: 0 } } }),
  )
  await page.addInitScript(() => sessionStorage.setItem('beauty-admin-token', 'test-token'))
})
test('product management loads live contract and opens SKU editor', async ({ page }) => {
  const products = [
    {
      id: 1,
      categoryId: 1,
      productName: '水润保湿精华',
      brandName: '测试品牌',
      subtitle: '清爽保湿',
      status: 1,
      sortOrder: 0,
    },
    {
      id: 2,
      categoryId: 2,
      productName: '清洁面霜',
      brandName: '测试品牌',
      subtitle: '',
      status: 2,
      sortOrder: 0,
    },
  ]
  await page.route('**/api/product/list', (route) =>
    route.fulfill({ json: { code: 200, data: products } }),
  )
  await page.route('**/api/product/1', (route) =>
    route.fulfill({ json: { code: 200, data: products[0] } }),
  )
  await page.route('**/api/product-sku/list?productId=1', (route) =>
    route.fulfill({
      json: {
        code: 200,
        data: [
          {
            id: 8,
            productId: 1,
            skuCode: 'SKU-8',
            skuName: '30ml',
            price: 129,
            stock: 10,
            status: 1,
          },
        ],
      },
    }),
  )
  await page.goto('/products')
  await expect(page.getByRole('heading', { name: '商品管理', exact: true })).toBeVisible()
  await expect(page.getByText('水润保湿精华')).toBeVisible()
  await page.getByRole('textbox', { name: '商品搜索' }).fill('精华')
  await page.getByRole('button', { name: '查询', exact: true }).click()
  await expect(page.getByText('清洁面霜')).toBeHidden()
  await page.getByRole('button', { name: 'SKU', exact: true }).click()
  await expect(page.getByRole('dialog').getByText('SKU-8')).toBeVisible()
  await page.getByRole('dialog').getByRole('button', { name: '新增 SKU' }).click()
  await expect(page.getByRole('dialog', { name: '新增 SKU' })).toBeVisible()
})
test('categories and truthful user unavailable state', async ({ page }) => {
  await page.goto('/categories')
  await page.getByLabel('分类状态', { exact: true }).selectOption('0')
  await expect(page.locator('.el-table__body-wrapper tbody tr')).toHaveCount(2)
  await page.getByRole('link', { name: '用户管理', exact: true }).click()
  await expect(page.getByRole('heading', { name: '用户管理', exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: '刷新' })).toBeVisible()
})
test('responsive routes render without runtime errors or document overflow', async ({ page }) => {
  const errors = []
  page.on('pageerror', (error) => errors.push(error.message))
  for (const width of [1440, 768, 375]) {
    await page.setViewportSize({ width, height: 950 })
    for (const route of ['products', 'users', 'categories']) {
      await page.goto('/' + route)
      await expect(page.locator('h1')).toBeVisible()
      await page.evaluate(
        () => new Promise((resolve) => requestAnimationFrame(() => requestAnimationFrame(resolve))),
      )
      expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(
        true,
      )
      await page.screenshot({
        path: `docs/previews/${route}-${width}.png`,
        fullPage: true,
        animations: 'disabled',
      })
    }
  }
  await page.getByRole('button', { name: '打开管理菜单' }).click()
  await page.getByRole('dialog').getByRole('link', { name: '商品管理' }).click()
  await expect(page).toHaveURL(/products$/)
  await expect(page.getByRole('dialog')).toBeHidden()
  expect(errors).toEqual([])
})
