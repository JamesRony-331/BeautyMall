export function createProductsApi({
  fetcher = globalThis.fetch,
  token = () => '',
  unauthorized = () => {},
} = {}) {
  async function request(path, method = 'GET', body) {
    let response
    try {
      response = await fetcher(`/api${path}`, {
        method,
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token()}` },
        body: body === undefined ? undefined : JSON.stringify(body),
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
    if (response.status === 401 || Number(result.code) === 401) unauthorized()
    if (!response.ok || Number(result.code) !== 200)
      throw new Error(result.info || '商品操作失败。')
    return result.data
  }
  return {
    categories: () => request('/category/list'),
    products: () => request('/product/list'),
    product: (id) => request(`/product/${encodeURIComponent(id)}`),
    createProduct: (body) => request('/product', 'POST', body),
    updateProduct: (id, body) => request(`/product/${encodeURIComponent(id)}`, 'PUT', body),
    deleteProduct: (id) => request(`/product/${encodeURIComponent(id)}`, 'DELETE'),
    skus: (id) => request(`/product-sku/list?productId=${encodeURIComponent(id)}`),
    sku: (id) => request(`/product-sku/${encodeURIComponent(id)}`),
    createSku: (body) => request('/product-sku', 'POST', body),
    updateSku: (id, body) => request(`/product-sku/${encodeURIComponent(id)}`, 'PUT', body),
    deleteSku: (id) => request(`/product-sku/${encodeURIComponent(id)}`, 'DELETE'),
  }
}
