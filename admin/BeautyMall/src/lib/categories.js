export function createCategoriesApi({
  fetcher = globalThis.fetch,
  token = () => '',
  unauthorized = () => {},
} = {}) {
  async function request(path = '', method = 'GET', body) {
    let response
    try {
      response = await fetcher(`/api/category${path}`, {
        method,
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token()}` },
        body: body === undefined ? undefined : JSON.stringify(body),
        signal: AbortSignal.timeout(15000),
      })
    } catch {
      throw new Error('无法连接分类服务，请稍后重试。')
    }
    let result
    try {
      result = await response.json()
    } catch {
      throw new Error('分类服务响应异常。')
    }
    if (response.status === 401 || Number(result.code) === 401) unauthorized()
    if (!response.ok || Number(result.code) !== 200)
      throw new Error(result.info || '分类操作失败。')
    return result.data
  }
  return {
    list: () => request('/list'),
    detail: (id) => request(`/${encodeURIComponent(id)}`),
    create: (body) => request('', 'POST', body),
    update: (id, body) => request(`/${encodeURIComponent(id)}`, 'PUT', body),
    remove: (id) => request(`/${encodeURIComponent(id)}`, 'DELETE'),
  }
}
export function allowedParents(rows, id) {
  if (id == null) return rows
  const excluded = new Set([String(id)])
  let changed = true
  while (changed) {
    changed = false
    for (const row of rows)
      if (excluded.has(String(row.parentId)) && !excluded.has(String(row.id))) {
        excluded.add(String(row.id))
        changed = true
      }
  }
  return rows.filter((row) => !excluded.has(String(row.id)))
}
