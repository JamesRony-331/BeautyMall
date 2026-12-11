import { test } from 'node:test'
import assert from 'node:assert/strict'
import { allowedParents, createCategoriesApi } from '../src/lib/categories.js'
test('parent options exclude self and all descendants', () => {
  const rows = [
    { id: 1, parentId: 0 },
    { id: 2, parentId: 1 },
    { id: 3, parentId: 2 },
    { id: 4, parentId: 0 },
  ]
  assert.deepEqual(
    allowedParents(rows, 1).map((r) => r.id),
    [4],
  )
})
test('category mutations send actual contract and preserve permission errors', async () => {
  const calls = []
  const api = createCategoriesApi({
    token: () => 'token',
    fetcher: async (url, options) => {
      calls.push({ url, ...options })
      return { ok: true, status: 200, json: async () => ({ code: 200, data: [] }) }
    },
  })
  await api.list()
  await api.create({ parentId: 0, categoryName: '护肤', sortOrder: 0, status: 1 })
  await api.update(2, { status: 0 })
  await api.remove(2)
  assert.deepEqual(
    calls.map((c) => [c.url, c.method]),
    [
      ['/api/category/list', 'GET'],
      ['/api/category', 'POST'],
      ['/api/category/2', 'PUT'],
      ['/api/category/2', 'DELETE'],
    ],
  )
  assert.equal(calls[1].headers.Authorization, 'Bearer token')
  let cleared = false
  const denied = createCategoriesApi({
    unauthorized: () => {
      cleared = true
    },
    fetcher: async () => ({
      status: 403,
      ok: false,
      json: async () => ({ code: 403, info: '无权访问' }),
    }),
  })
  await assert.rejects(denied.list(), /无权访问/)
  assert.equal(cleared, false)
})
