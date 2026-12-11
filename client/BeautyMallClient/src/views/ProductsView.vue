<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElPagination } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { catalogApi, productImage } from '../api/catalog'

const route = useRoute()
const router = useRouter()
const products = ref([])
const categories = ref([])
const skus = ref([])
const loading = ref(true)
const error = ref('')
const search = ref(String(route.query.q || ''))
const keyword = computed(() =>
  String(route.query.q || '')
    .trim()
    .toLowerCase(),
)
const categoryId = computed(() => String(route.query.category || ''))
const page = computed(() => Math.max(1, Number(route.query.page) || 1))
const size = computed(() =>
  [8, 12, 24].includes(Number(route.query.size)) ? Number(route.query.size) : 8,
)
const categoryNames = computed(
  () => new Map(categories.value.map((item) => [String(item.id), item.categoryName])),
)
const minPrices = computed(() => {
  const prices = new Map()
  for (const sku of skus.value) {
    const id = String(sku.productId)
    const price = Number(sku.price)
    if (Number.isFinite(price) && (!prices.has(id) || price < prices.get(id))) prices.set(id, price)
  }
  return prices
})
const descendants = computed(() => {
  if (!categoryId.value) return null
  const ids = new Set([categoryId.value])
  let changed = true
  while (changed) {
    changed = false
    for (const item of categories.value)
      if (ids.has(String(item.parentId)) && !ids.has(String(item.id))) {
        ids.add(String(item.id))
        changed = true
      }
  }
  return ids
})
const filtered = computed(() =>
  products.value.filter((item) => {
    const matchesCategory = !descendants.value || descendants.value.has(String(item.categoryId))
    const haystack =
      `${item.productName} ${item.brandName || ''} ${categoryNames.value.get(String(item.categoryId)) || ''}`.toLowerCase()
    return matchesCategory && (!keyword.value || haystack.includes(keyword.value))
  }),
)
const pages = computed(() => Math.max(1, Math.ceil(filtered.value.length / size.value)))
const currentPage = computed(() => Math.min(page.value, pages.value))
const visible = computed(() =>
  filtered.value.slice((currentPage.value - 1) * size.value, currentPage.value * size.value),
)
watch(
  () => route.query.q,
  (value) => {
    search.value = String(value || '')
  },
)
function navigate(next = {}) {
  const values = {
    q: route.query.q || '',
    category: route.query.category || '',
    size: size.value,
    ...next,
  }
  router.push({
    name: 'products',
    query: {
      ...(String(values.q).trim() ? { q: String(values.q).trim() } : {}),
      ...(values.category ? { category: String(values.category) } : {}),
      ...(Number(values.size) !== 8 ? { size: String(values.size) } : {}),
      ...(Number(values.page) > 1 ? { page: String(values.page) } : {}),
    },
  })
}
function resetSearch() {
  search.value = ''
  navigate({ q: '', category: '', page: 1 })
}
async function load() {
  loading.value = true
  error.value = ''
  try {
    const [items, groups, variants] = await Promise.all([
      catalogApi.products(),
      catalogApi.categories(),
      catalogApi.allSkus(),
    ])
    if (!Array.isArray(items) || !Array.isArray(groups) || !Array.isArray(variants))
      throw new Error('商品数据格式异常。')
    products.value = items
    categories.value = groups
    skus.value = variants
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>
<template>
  <div class="catalog-page section-wrap">
    <div class="catalog-heading">
      <div>
        <p class="section-label">发现美妆好物</p>
        <h1>全部商品</h1>
        <p>从日常护理到色彩表达，寻找适合自己的选择。</p>
      </div>
      <form class="catalog-search" role="search" @submit.prevent="navigate({ q: search, page: 1 })">
        <el-input
          v-model="search"
          aria-label="商品搜索关键词"
          placeholder="搜索商品、品牌或分类"
          :prefix-icon="Search"
          clearable
          maxlength="100"
          size="large"
        />
        <el-button type="primary" native-type="submit" size="large">搜索</el-button>
      </form>
    </div>
    <div class="catalog-toolbar">
      <p role="status" aria-live="polite">
        {{ loading ? '正在加载商品…' : error || `共 ${filtered.length} 件商品` }}
      </p>
      <div class="catalog-controls">
        <select
          aria-label="商品分类"
          :value="categoryId"
          @change="navigate({ category: $event.target.value, page: 1 })"
        >
          <option value="">全部分类</option>
          <option v-for="item in categories" :key="item.id" :value="item.id">
            {{ item.categoryName }}
          </option>
        </select>
        <label class="catalog-size"
          >每页显示<select
            aria-label="每页商品数量"
            :value="size"
            @change="navigate({ size: Number($event.target.value), page: 1 })"
          >
            <option :value="8">8 件</option>
            <option :value="12">12 件</option>
            <option :value="24">24 件</option>
          </select></label
        >
      </div>
    </div>
    <div v-if="error" class="catalog-empty" role="alert">
      <h2>商品加载失败</h2>
      <p>{{ error }}</p>
      <el-button @click="load">重试</el-button>
    </div>
    <div v-else-if="loading" class="catalog-empty" aria-busy="true">正在加载商品…</div>
    <div v-else-if="visible.length" class="product-grid">
      <router-link
        v-for="item in visible"
        :key="item.id"
        :to="{ name: 'product-detail', params: { id: item.id } }"
        class="product-item"
      >
        <div class="product-image">
          <img
            :src="productImage(item.coverImage)"
            :alt="item.productName"
            loading="lazy"
            @error="$event.target.src = productImage()"
          />
        </div>
        <p class="product-category">
          {{ item.brandName || categoryNames.get(String(item.categoryId)) || '美妆好物' }}
        </p>
        <h2>{{ item.productName }}</h2>
        <p class="product-caption">{{ item.subtitle || '查看商品详情与可选规格' }}</p>
        <p v-if="minPrices.has(String(item.id))" class="product-price">
          ¥{{ minPrices.get(String(item.id)).toFixed(2) }} 起
        </p>
      </router-link>
    </div>
    <div v-else class="catalog-empty">
      <el-icon><Search /></el-icon>
      <h2>没有找到相关商品</h2>
      <p>试试其他关键词或分类。</p>
      <el-button @click="resetSearch">查看全部商品</el-button>
    </div>
    <div v-if="!loading && !error && filtered.length" class="catalog-pagination">
      <span>第 {{ currentPage }} 页 / 共 {{ pages }} 页</span
      ><el-pagination
        :current-page="currentPage"
        :page-size="size"
        :total="filtered.length"
        layout="prev, pager, next"
        @current-change="navigate({ page: $event })"
      />
    </div>
  </div>
</template>
