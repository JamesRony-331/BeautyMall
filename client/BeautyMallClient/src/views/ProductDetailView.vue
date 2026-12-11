<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { catalogApi, productImage } from '../api/catalog'

import { cartApi } from '../api/cart'
import { session } from '../stores/session'
import { ElMessage } from 'element-plus'
const router = useRouter()
const adding = ref(false)
const quantity = ref(1)
const imageFailed = ref(false)
const canBuy = computed(
  () => chosen.value && Number(chosen.value.stock) > 0 && Number(chosen.value.status) !== 0,
)

async function addToCart() {
  if (!session.token) {
    router.push('/login')
    return
  }
  if (!canBuy.value || adding.value) return
  adding.value = true
  try {
    await cartApi.add(chosen.value.id, quantity.value)
    ElMessage.success('已加入购物车')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    adding.value = false
  }
}
const route = useRoute()
const product = ref(null)
const skus = ref([])
const selected = ref(null)
watch(
  () => selected.value,
  () => {
    quantity.value = 1
    imageFailed.value = false
  },
)
const busy = ref(true)
const error = ref('')
const chosen = computed(() => skus.value.find((sku) => String(sku.id) === String(selected.value)))
async function load(id) {
  busy.value = true
  error.value = ''
  try {
    const [item, variants] = await Promise.all([catalogApi.detail(id), catalogApi.skus(id)])
    product.value = item
    skus.value = Array.isArray(variants) ? variants : []
    selected.value =
      skus.value.find((s) => Number(s.stock) > 0 && Number(s.status) !== 0)?.id ??
      skus.value[0]?.id ??
      null
  } catch (e) {
    product.value = null
    error.value = e.message
  } finally {
    busy.value = false
  }
}
watch(() => route.params.id, load, { immediate: true })
</script>
<template>
  <div class="detail-page section-wrap">
    <router-link to="/products" class="detail-back">← 返回全部商品</router-link>
    <div v-if="busy" class="catalog-empty" aria-busy="true">正在加载商品…</div>
    <div v-else-if="error" class="catalog-empty" role="alert">
      <h1>商品暂不可查看</h1>
      <p>{{ error }}</p>
      <router-link to="/products">浏览其他商品</router-link>
    </div>
    <div v-else class="detail-layout">
      <div class="detail-image">
        <img
          :src="imageFailed ? productImage() : productImage(chosen?.imageUrl || product.coverImage)"
          :alt="product.productName"
          @error="imageFailed = true"
        />
      </div>
      <div class="detail-copy">
        <p class="product-brand">{{ product.brandName || '美妆好物' }}</p>
        <h1>{{ product.productName }}</h1>
        <p class="detail-subtitle">{{ product.subtitle }}</p>
        <p class="detail-price" aria-live="polite">
          {{ chosen ? `¥${Number(chosen.price).toFixed(2)}` : '暂无可选规格' }}
        </p>
        <div class="detail-variants">
          <h2>选择规格</h2>
          <div class="variant-options">
            <button
              v-for="sku in skus"
              :key="sku.id"
              type="button"
              :class="{ selected: selected === sku.id }"
              :aria-pressed="selected === sku.id"
              :disabled="adding"
              @click="selected = sku.id"
            >
              {{ sku.skuName }}
            </button>
          </div>
        </div>
        <div class="purchase-actions">
          <div class="quantity-control" aria-label="购买数量">
            <button aria-label="减少数量" :disabled="adding || quantity <= 1" @click="quantity--">
              −</button
            ><output aria-live="polite">{{ quantity }}</output
            ><button
              aria-label="增加数量"
              :disabled="adding || !canBuy || quantity >= Number(chosen.stock)"
              @click="quantity++"
            >
              +
            </button>
          </div>
          <el-button
            class="add-cart-button"
            type="primary"
            :disabled="!canBuy"
            :loading="adding"
            @click="addToCart"
            >{{ canBuy ? '加入购物车' : '暂时缺货' }}</el-button
          >
        </div>
        <router-link class="view-cart-link" to="/cart">查看购物车</router-link>
        <p v-if="chosen" class="detail-stock">
          {{ chosen.stock > 0 ? `库存 ${chosen.stock} 件` : '暂时缺货' }}
        </p>
        <dl v-if="chosen && Object.keys(chosen.specValues || {}).length" class="detail-spec">
          <template v-for="(value, key) in chosen.specValues" :key="key"
            ><dt>{{ key }}</dt>
            <dd>{{ value }}</dd></template
          >
        </dl>
        <p v-if="imageFailed || !(chosen?.imageUrl || product.coverImage)" class="detail-note">
          暂无商品实拍图，当前展示为示意图。
        </p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.detail-page {
  max-width: 1360px;
}
.detail-image {
  background: #f5f4f2;
  aspect-ratio: 4 / 5;
  position: sticky;
  top: 128px;
}
.detail-image img {
  padding: 28px;
  box-sizing: border-box;
}
.product-brand {
  font-size: 15px;
  color: var(--muted);
  margin: 0 0 18px;
}
.detail-copy h1 {
  font-weight: 500;
  line-height: 1.4;
  letter-spacing: 0.02em;
}
.detail-price {
  margin: 30px 0;
  font-size: 30px;
  font-weight: 500;
}
.variant-options button {
  min-height: 48px;
  transition:
    border-color 0.18s,
    background-color 0.18s;
}
.variant-options button:hover {
  border-color: #171717;
}
.variant-options button.selected {
  background: #f5f4f2;
}
.purchase-actions {
  display: flex;
  gap: 16px;
  margin: 32px 0 20px;
}
.quantity-control {
  display: flex;
  align-items: center;
  border: 1px solid var(--line);
}
.quantity-control button {
  width: 44px;
  height: 48px;
  border: 0;
  background: transparent;
  font: inherit;
  cursor: pointer;
}
.quantity-control output {
  min-width: 28px;
  text-align: center;
}
.quantity-control button:disabled {
  color: #aaa;
  cursor: not-allowed;
}
.add-cart-button {
  flex: 1;
  height: 50px;
}
.view-cart-link {
  display: inline-block;
  font-size: 14px;
  text-underline-offset: 5px;
  padding: 8px 0;
}
.detail-spec {
  line-height: 1.8;
}
@media (max-width: 700px) {
  .detail-image {
    position: static;
    aspect-ratio: 1;
  }
  .detail-image img {
    padding: 16px;
  }
  .detail-copy {
    padding-top: 0;
  }
  .purchase-actions {
    gap: 10px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .variant-options button {
    transition: none;
  }
}
</style>
