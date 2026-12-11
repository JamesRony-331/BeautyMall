import test from 'node:test'
import assert from 'node:assert/strict'
import { createCatalogApi } from '../src/api/catalog.js'

test('storefront reads only public catalog and category endpoints', async () => {
  const paths = []
  const api = createCatalogApi({
    fetcher: async (path) => {
      paths.push(path)
      return { ok: true, status: 200, json: async () => ({ code: 200, data: [] }) }
    },
  })
  await Promise.all([api.products(), api.categories(), api.allSkus(), api.detail(42), api.skus(42)])
  assert.deepEqual(paths, [
    '/api/catalog/list',
    '/api/category/list?status=1',
    '/api/catalog/skus',
    '/api/catalog/42',
    '/api/catalog/42/skus',
  ])
})

test('storefront surfaces backend failures', async () => {
  const api = createCatalogApi({
    fetcher: async () => ({
      ok: false,
      status: 404,
      json: async () => ({ code: 404, info: '商品不存在或已下架' }),
    }),
  })
  await assert.rejects(api.detail(1), /商品不存在或已下架/)
})
