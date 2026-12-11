import { test } from 'node:test'
import assert from 'node:assert/strict'
import { userStatusLabel } from '../src/lib/users.js'
test('missing status is not treated as disabled', () => {
  for (const value of [undefined, null, '', 2]) assert.equal(userStatusLabel(value), '状态未返回')
  for (const value of [1, '1']) assert.equal(userStatusLabel(value), '正常')
  for (const value of [0, '0']) assert.equal(userStatusLabel(value), '已禁用')
})
