<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { cartApi } from '../api/cart'
import { catalogApi, productImage } from '../api/catalog'
const rows = ref([]),
  busy = ref(false),
  error = ref(''),
  warning = ref('')
const total = computed(() =>
  rows.value.reduce((sum, r) => sum + (Number(r.sku?.price) || 0) * r.quantity, 0),
)
const count = computed(() => rows.value.reduce((sum, row) => sum + row.quantity, 0))
const money = (value) => '¥' + Number(value).toFixed(2)
const hasPrice = (row) => row.sku?.price != null && Number.isFinite(Number(row.sku.price))
async function load() {
  busy.value = true
  error.value = ''
  warning.value = ''
  try {
    const items = await cartApi.list()
    let skus = [],
      products = []
    try {
      ;[skus, products] = await Promise.all([catalogApi.allSkus(), catalogApi.products()])
    } catch {
      warning.value = '部分商品信息暂不可用，仍可调整数量或移除。'
    }
    rows.value = items.map((item) => {
      const sku = skus.find((s) => String(s.id) === String(item.skuId))
      return {
        ...item,
        sku,
        product: products.find((p) => String(p.id) === String(sku?.productId)),
      }
    })
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}
async function quantity(row, value) {
  if (!Number.isInteger(value) || value < 1 || value > 2147483647) return
  busy.value = true
  try {
    await cartApi.update(row.id, value)
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    busy.value = false
  }
}
async function remove(row) {
  try {
    await ElMessageBox.confirm(
      `确认将“${row.product?.productName || row.sku?.skuName || '此商品'}”移出购物车？`,
      '移除商品',
      {
        confirmButtonText: '移除',
        cancelButtonText: '取消',
      },
    )
  } catch {
    return
  }
  busy.value = true
  try {
    await cartApi.remove(row.id)
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    busy.value = false
  }
}
onMounted(load)
</script>
<template>
  <section class="section-wrap bag">
    <header class="bag-head">
      <h1>购物车</h1>
      <span v-if="rows.length && !error">{{ count }} 件商品</span>
    </header>
    <p v-if="busy" role="status">正在更新购物车…</p>
    <p v-if="warning" role="status">{{ warning }}</p>
    <div v-if="error" class="bag-state" role="alert">
      <h2>购物车暂时无法加载</h2>
      <p>{{ error }}</p>
      <el-button @click="load">重新加载</el-button>
    </div>
    <div v-else-if="!busy && !rows.length" class="bag-state">
      <h2>购物车还是空的</h2>
      <p>在商品详情页选择喜欢的规格，即可加入购物车。</p>
      <router-link class="bag-link" to="/products">浏览全部商品</router-link>
    </div>
    <div v-else-if="rows.length" class="bag-layout" :aria-busy="busy">
      <ul class="bag-list" aria-label="购物车商品">
        <li v-for="row in rows" :key="row.id" class="bag-row">
          <img
            class="bag-photo"
            :src="productImage(row.sku?.imageUrl || row.product?.coverImage)"
            alt=""
          />
          <div class="bag-info">
            <p v-if="row.product?.brandName" class="brand-name">{{ row.product.brandName }}</p>
            <h2>
              <router-link v-if="row.product" :to="'/products/' + row.product.id">{{
                row.product.productName
              }}</router-link
              ><template v-else>商品规格 #{{ row.skuId }}</template>
            </h2>
            <p>{{ row.sku?.skuName || '规格信息暂不可用' }}</p>
            <p>{{ hasPrice(row) ? '单价 ' + money(row.sku.price) : '价格暂不可用' }}</p>
            <div class="bag-tools">
              <div class="stepper">
                <button
                  :disabled="busy || row.quantity <= 1"
                  :aria-label="'减少规格 ' + row.skuId + ' 数量'"
                  @click="quantity(row, row.quantity - 1)"
                >
                  −</button
                ><output>{{ row.quantity }}</output
                ><button
                  :disabled="busy || (row.sku?.stock != null && row.quantity >= row.sku.stock)"
                  :aria-label="'增加规格 ' + row.skuId + ' 数量'"
                  @click="quantity(row, row.quantity + 1)"
                >
                  +
                </button>
              </div>
              <button class="remove" :disabled="busy" @click="remove(row)">移除</button>
            </div>
          </div>
          <div class="line-total">
            <small>小计</small
            ><strong>{{ hasPrice(row) ? money(row.quantity * row.sku.price) : '—' }}</strong>
          </div>
        </li>
      </ul>
      <aside class="bag-summary" aria-label="购物车汇总">
        <h2>购物清单</h2>
        <p>
          商品数量 <span>{{ count }} 件</span>
        </p>
        <div class="amount" aria-live="polite">
          <span>{{ rows.every(hasPrice) ? '商品合计' : '已知价格小计' }}</span
          ><strong>{{ rows.some(hasPrice) ? money(total) : '—' }}</strong>
        </div>
        <router-link class="bag-link" to="/products">继续选购</router-link>
      </aside>
    </div>
  </section>
</template>
<style scoped>
.bag {
  padding-block: clamp(32px, 5vw, 76px) 80px;
  min-height: 65vh;
  color: var(--ink);
}
.bag-head {
  display: flex;
  align-items: baseline;
  gap: 18px;
  border-bottom: 1px solid var(--ink);
  padding-bottom: 22px;
}
.bag-head h1 {
  font-size: clamp(30px, 4vw, 52px);
  font-weight: 500;
  margin: 0;
}
.bag-head span,
.bag-info p,
.line-total small {
  color: var(--muted);
}
.bag-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(240px, 30%);
  gap: clamp(24px, 5vw, 72px);
  align-items: start;
  padding-top: 32px;
}
.bag-list {
  margin: 0;
  padding: 0;
  list-style: none;
}
.bag-row {
  display: grid;
  grid-template-columns: clamp(90px, 10vw, 148px) minmax(0, 1fr) auto;
  align-items: center;
  gap: clamp(14px, 2vw, 30px);
  padding-bottom: 24px;
  margin-bottom: 24px;
  border-bottom: 1px solid var(--line);
}
.bag-photo {
  width: 100%;
  aspect-ratio: 4/5;
  object-fit: contain;
  background: #f5f4f2;
}
.bag-info {
  overflow-wrap: anywhere;
}
.bag-info h2,
.bag-summary h2,
.bag-state h2 {
  font-size: clamp(18px, 2vw, 24px);
  font-weight: 500;
  margin: 6px 0;
}
.bag-info p {
  font-size: 14px;
  margin: 6px 0;
}
.brand-name {
  letter-spacing: 0.06em;
}
.bag-tools,
.stepper {
  display: flex;
  align-items: center;
  gap: 12px;
}
.bag-tools {
  margin-top: 16px;
}
.stepper {
  gap: 0;
  border: 1px solid var(--line);
}
.stepper output {
  min-width: 24px;
  text-align: center;
}
.bag-tools button {
  min-width: 44px;
  min-height: 44px;
  background: transparent;
  border: 0;
  font: inherit;
  cursor: pointer;
}
.bag-tools button:disabled {
  color: #888;
  cursor: not-allowed;
}
.remove {
  text-decoration: underline;
  text-underline-offset: 4px;
}
.line-total {
  display: grid;
  gap: 8px;
  text-align: right;
}
.line-total strong,
.amount strong {
  font-variant-numeric: tabular-nums;
}
.bag-summary {
  position: sticky;
  top: 120px;
  background: #f5f4f2;
  padding: clamp(20px, 2.5vw, 36px);
}
.bag-summary p,
.amount {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
}
.bag-summary p {
  margin: 24px 0;
  color: var(--muted);
}
.amount {
  border-top: 1px solid var(--line);
  padding: 20px 0;
  flex-wrap: wrap;
}
.amount strong {
  font-size: 26px;
  font-weight: 500;
}
.bag-link {
  display: block;
  text-align: center;
  background: var(--ink);
  color: white;
  padding: 15px 20px;
}
.bag-state {
  padding: 64px 0;
  text-align: center;
}
.bag-state .bag-link {
  display: inline-block;
  margin-top: 12px;
}
.bag :focus-visible {
  outline: 2px solid currentColor;
  outline-offset: 3px;
}
.bag-link:focus-visible {
  outline-color: var(--ink);
}
@media (max-width: 760px) {
  .bag-layout {
    grid-template-columns: 1fr;
    gap: 12px;
  }
  .bag-summary {
    position: static;
  }
  .bag-row {
    grid-template-columns: 84px minmax(0, 1fr);
    align-items: start;
  }
  .line-total {
    grid-column: 2;
    display: flex;
    align-items: baseline;
    gap: 10px;
  }
  .bag-tools {
    flex-wrap: wrap;
  }
}
</style>
