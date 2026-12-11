import test from 'node:test'
import assert from 'node:assert/strict'
import { createProductsApi } from '../src/lib/products.js'

test('product and SKU mutations use the backend contract and admin token', async () => {
  const calls = []
  const api = createProductsApi({
    token: () => 'admin-token',
    fetcher: async (url, init) => {
      calls.push({
        url,
        method: init.method,
        authorization: init.headers.Authorization,
        body: init.body,
      })
      return { ok: true, status: 200, json: async () => ({ code: 200, data: 1 }) }
    },
  })
  await api.createProduct({ productName: '测试商品' })
  await api.updateProduct(3, { status: 2 })
  await api.skus(3)
  await api.createSku({ productId: 3, skuCode: 'TEST-1' })
  assert.deepEqual(
    calls.map(({ url, method }) => [url, method]),
    [
      ['/api/product', 'POST'],
      ['/api/product/3', 'PUT'],
      ['/api/product-sku/list?productId=3', 'GET'],
      ['/api/product-sku', 'POST'],
    ],
  )
  assert.ok(calls.every((call) => call.authorization === 'Bearer admin-token'))
  assert.equal(JSON.parse(calls[3].body).skuCode, 'TEST-1')
})
