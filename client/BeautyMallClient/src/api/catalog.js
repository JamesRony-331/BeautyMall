export function createCatalogApi({ fetcher = globalThis.fetch, base = '/api' } = {}) {
  async function get(path) {
    let response
    try {
      response = await fetcher(`${base.replace(/\/$/, '')}${path}`, {
        signal: AbortSignal.timeout(15000),
      })
    } catch {
      throw new Error('无法连接商品服务，请稍后重试。')
    }
    let result
    try {
      result = await response.json()
    } catch {
      throw new Error('商品服务响应异常。')
    }
    if (!response.ok || Number(result.code) !== 200)
      throw new Error(result.info || '商品加载失败，请稍后重试。')
    return result.data
  }
  return {
    products: () => get('/catalog/list'),
    allSkus: () => get('/catalog/skus'),
    categories: () => get('/category/list?status=1'),
    detail: (id) => get(`/catalog/${encodeURIComponent(id)}`),
    skus: (id) => get(`/catalog/${encodeURIComponent(id)}/skus`),
  }
}
export const catalogApi = createCatalogApi({ base: import.meta.env?.VITE_API_BASE_URL || '/api' })
export function productImage(path) {
  const base = (import.meta.env?.VITE_API_BASE_URL || '/api').replace(/\/$/, '')
  if (typeof path === 'string' && /^https?:\/\//.test(path)) return path
  if (typeof path === 'string' && path.startsWith('/')) return `${base}${path}`
  return `${base}/images/product-default.svg`
}
