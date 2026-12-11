import { session, clearSession } from '../stores/session'
async function request(path = '', method = 'GET', body) {
  const base = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/$/, '')
  let response
  try {
    response = await fetch(`${base}/cart${path}`, {
      method,
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${session.token}` },
      body: body === undefined ? undefined : JSON.stringify(body),
      signal: AbortSignal.timeout(15000),
    })
  } catch {
    throw new Error('无法连接购物车服务，请稍后重试。')
  }
  const result = await response.json().catch(() => {
    throw new Error('购物车服务响应异常。')
  })
  if (response.status === 401 || Number(result.code) === 401) {
    clearSession()
    window.dispatchEvent(new Event('session-expired'))
  }
  if (!response.ok || Number(result.code) !== 200)
    throw new Error(result.info || '购物车操作失败。')
  return result.data
}
export const cartApi = {
  list: () => request(),
  add: (skuId, quantity = 1) => request('', 'POST', { skuId, quantity }),
  update: (id, quantity) => request(`/${encodeURIComponent(id)}`, 'PUT', { quantity }),
  remove: (id) => request(`/${encodeURIComponent(id)}`, 'DELETE'),
}
