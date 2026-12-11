<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createProductsApi } from '../lib/products'

const router = useRouter()
const api = createProductsApi({
  token: () => sessionStorage.getItem('beauty-admin-token') || '',
  unauthorized: () => {
    sessionStorage.removeItem('beauty-admin-token')
    sessionStorage.removeItem('beauty-admin-id')
    router.replace('/login')
  },
})
const rows = ref([])
const categories = ref([])
const busy = ref(false)
const saving = ref(false)
const error = ref('')
const keyword = ref('')
const applied = ref('')
const category = ref('')
const status = ref('')
const page = ref(1)
const dialog = ref(false)
const editId = ref(null)
const skuDialog = ref(false)
const skuFormDialog = ref(false)
const skuProduct = ref(null)
const skuRows = ref([])
const skuEditId = ref(null)
const form = reactive({
  categoryId: '',
  productName: '',
  subtitle: '',
  brandName: '',
  status: 0,
  sortOrder: 0,
})
const skuForm = reactive({
  skuCode: '',
  skuName: '',
  barcode: '',
  specText: '{}',
  imageUrl: '',
  price: 0,
  stock: 0,
  status: 1,
  sortOrder: 0,
})
const categoryNames = computed(
  () => new Map(categories.value.map((item) => [String(item.id), item.categoryName])),
)
const filtered = computed(() =>
  rows.value.filter((row) => {
    const text = `${row.productName} ${row.brandName || ''} ${row.id}`.toLowerCase()
    return (
      (!applied.value || text.includes(applied.value.toLowerCase())) &&
      (!category.value || String(row.categoryId) === category.value) &&
      (status.value === '' || String(row.status) === status.value)
    )
  }),
)
const visible = computed(() => filtered.value.slice((page.value - 1) * 10, page.value * 10))
watch([applied, category, status], () => {
  page.value = 1
})
function reset() {
  keyword.value = ''
  applied.value = ''
  category.value = ''
  status.value = ''
}
function state(value) {
  return { 0: '草稿', 1: '上架', 2: '下架' }[Number(value)] || '未知'
}
async function load() {
  busy.value = true
  error.value = ''
  try {
    const [products, groups] = await Promise.all([api.products(), api.categories()])
    if (!Array.isArray(products) || !Array.isArray(groups)) throw new Error('商品数据格式异常。')
    rows.value = products
    categories.value = groups
    page.value = Math.min(page.value, Math.max(1, Math.ceil(filtered.value.length / 10)))
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}
async function openProduct(row) {
  editId.value = row?.id ?? null
  if (row) {
    busy.value = true
    try {
      const item = await api.product(row.id)
      Object.assign(form, {
        categoryId: String(item.categoryId),
        productName: item.productName,
        subtitle: item.subtitle || '',
        brandName: item.brandName || '',
        status: Number(item.status),
        sortOrder: Number(item.sortOrder),
      })
      dialog.value = true
    } catch (e) {
      ElMessage.error(e.message)
    } finally {
      busy.value = false
    }
  } else {
    Object.assign(form, {
      categoryId: '',
      productName: '',
      subtitle: '',
      brandName: '',
      status: 0,
      sortOrder: 0,
    })
    dialog.value = true
  }
}
async function saveProduct() {
  const body = {
    categoryId: Number(form.categoryId),
    productName: form.productName.trim(),
    subtitle: form.subtitle.trim(),
    brandName: form.brandName.trim(),
    status: Number(form.status),
    sortOrder: Number(form.sortOrder),
  }
  if (!body.categoryId || !body.productName || !Number.isInteger(body.sortOrder))
    return ElMessage.error('请填写分类、名称和有效排序值。')
  saving.value = true
  try {
    if (editId.value == null) await api.createProduct(body)
    else await api.updateProduct(editId.value, body)
    dialog.value = false
    ElMessage.success('商品已保存')
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}
async function changeState(row) {
  busy.value = true
  try {
    await api.updateProduct(row.id, {
      categoryId: row.categoryId,
      productName: row.productName,
      subtitle: row.subtitle,
      brandName: row.brandName,
      status: Number(row.status) === 1 ? 2 : 1,
      sortOrder: row.sortOrder,
    })
    ElMessage.success('商品状态已更新')
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    busy.value = false
  }
}
async function removeProduct(row) {
  try {
    await ElMessageBox.confirm(`确认删除“${row.productName}”？`, '删除商品', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  busy.value = true
  try {
    await api.deleteProduct(row.id)
    ElMessage.success('商品已删除')
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    busy.value = false
  }
}
async function openSkus(row) {
  skuProduct.value = row
  skuDialog.value = true
  await loadSkus()
}
async function loadSkus() {
  if (!skuProduct.value) return
  busy.value = true
  try {
    skuRows.value = await api.skus(skuProduct.value.id)
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    busy.value = false
  }
}
async function openSku(row) {
  skuEditId.value = row?.id ?? null
  if (row) {
    busy.value = true
    try {
      const item = await api.sku(row.id)
      Object.assign(skuForm, {
        skuCode: item.skuCode,
        skuName: item.skuName,
        barcode: item.barcode || '',
        specText: JSON.stringify(item.specValues || {}, null, 2),
        imageUrl: item.imageUrl || '',
        price: item.price,
        stock: item.stock,
        status: Number(item.status),
        sortOrder: item.sortOrder,
      })
      skuFormDialog.value = true
    } catch (e) {
      ElMessage.error(e.message)
    } finally {
      busy.value = false
    }
  } else {
    Object.assign(skuForm, {
      skuCode: '',
      skuName: '',
      barcode: '',
      specText: '{}',
      imageUrl: '',
      price: 0,
      stock: 0,
      status: 1,
      sortOrder: 0,
    })
    skuFormDialog.value = true
  }
}
async function saveSku() {
  let specValues
  try {
    specValues = JSON.parse(skuForm.specText)
  } catch {
    return ElMessage.error('规格必须是有效 JSON。')
  }
  if (!specValues || Array.isArray(specValues) || typeof specValues !== 'object')
    return ElMessage.error('规格必须是 JSON 对象。')
  const body = {
    productId: skuProduct.value.id,
    skuCode: skuForm.skuCode.trim(),
    skuName: skuForm.skuName.trim(),
    barcode: skuForm.barcode.trim() || null,
    specValues,
    imageUrl: skuForm.imageUrl.trim() || null,
    price: Number(skuForm.price),
    stock: Number(skuForm.stock),
    status: Number(skuForm.status),
    sortOrder: Number(skuForm.sortOrder),
  }
  if (
    !body.skuCode ||
    !body.skuName ||
    !Number.isFinite(body.price) ||
    body.price < 0 ||
    !Number.isInteger(body.stock) ||
    body.stock < 0 ||
    !Number.isInteger(body.sortOrder)
  )
    return ElMessage.error('请检查 SKU 编码、名称、价格、库存和排序。')
  saving.value = true
  try {
    if (skuEditId.value == null) await api.createSku(body)
    else await api.updateSku(skuEditId.value, body)
    skuFormDialog.value = false
    ElMessage.success('SKU 已保存')
    await loadSkus()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}
async function removeSku(row) {
  try {
    await ElMessageBox.confirm(`确认删除 SKU“${row.skuName}”？`, '删除 SKU', { type: 'warning' })
  } catch {
    return
  }
  try {
    await api.deleteSku(row.id)
    ElMessage.success('SKU 已删除')
    await loadSkus()
  } catch (e) {
    ElMessage.error(e.message)
  }
}
onMounted(load)
</script>
<template>
  <section class="data-workspace" aria-label="商品管理">
    <p v-if="error" role="alert" class="service-banner">{{ error }}</p>
    <form class="filter-bar" @submit.prevent="applied = keyword.trim()">
      <label class="search-field"
        ><span>商品搜索</span><el-input v-model="keyword" placeholder="名称、品牌或编号" clearable
      /></label>
      <label class="select-field"
        ><span>商品分类</span
        ><select v-model="category">
          <option value="">全部分类</option>
          <option v-for="item in categories" :key="item.id" :value="String(item.id)">
            {{ item.categoryName }}
          </option>
        </select></label
      >
      <label class="select-field"
        ><span>状态</span
        ><select v-model="status">
          <option value="">全部状态</option>
          <option value="0">草稿</option>
          <option value="1">上架</option>
          <option value="2">下架</option>
        </select></label
      >
      <div class="filter-actions">
        <el-button native-type="submit" type="primary">查询</el-button
        ><el-button @click="reset">重置</el-button>
      </div>
    </form>
    <div class="table-caption">
      <div>
        <h2>商品列表</h2>
        <span>共 {{ filtered.length }} 件商品</span>
      </div>
      <div>
        <el-button :disabled="busy" @click="load">刷新</el-button
        ><el-button type="primary" :disabled="busy" @click="openProduct()">新增商品</el-button>
      </div>
    </div>
    <el-table
      :data="visible"
      class="admin-table"
      v-loading="busy"
      :empty-text="error ? '加载失败' : '暂无商品'"
    >
      <el-table-column prop="id" label="编号" width="85" /><el-table-column
        prop="productName"
        label="商品名称"
        min-width="190"
      /><el-table-column prop="brandName" label="品牌" min-width="100" />
      <el-table-column label="分类" min-width="120"
        ><template #default="{ row }">{{
          categoryNames.get(String(row.categoryId)) || row.categoryId
        }}</template></el-table-column
      >
      <el-table-column label="状态" width="85"
        ><template #default="{ row }">{{ state(row.status) }}</template></el-table-column
      ><el-table-column prop="sortOrder" label="排序" width="75" />
      <el-table-column label="操作" min-width="240" fixed="right"
        ><template #default="{ row }"
          ><el-button link @click="openProduct(row)">编辑</el-button
          ><el-button link @click="openSkus(row)">SKU</el-button
          ><el-button link @click="changeState(row)">{{
            Number(row.status) === 1 ? '下架' : '上架'
          }}</el-button
          ><el-button link type="danger" @click="removeProduct(row)">删除</el-button></template
        ></el-table-column
      >
    </el-table>
    <div class="table-bottom">
      <p>每页 10 条</p>
      <el-pagination
        v-model:current-page="page"
        :page-size="10"
        :total="filtered.length"
        layout="prev, pager, next"
      />
    </div>
    <el-dialog
      v-model="dialog"
      :title="editId == null ? '新增商品' : '编辑商品'"
      width="560px"
      :close-on-click-modal="false"
      ><form class="catalog-admin-form" @submit.prevent="saveProduct">
        <label>商品名称<input v-model="form.productName" required maxlength="200" /></label
        ><label>品牌<input v-model="form.brandName" maxlength="100" /></label>
        <label
          >分类<select v-model="form.categoryId" required>
            <option value="" disabled>选择分类</option>
            <option
              v-for="item in categories.filter((group) => Number(group.status) === 1)"
              :key="item.id"
              :value="String(item.id)"
            >
              {{ item.categoryName }}
            </option>
          </select></label
        >
        <label>副标题<input v-model="form.subtitle" maxlength="255" /></label
        ><label
          >状态<select v-model="form.status">
            <option :value="0">草稿</option>
            <option :value="1">上架</option>
            <option :value="2">下架</option>
          </select></label
        >
        <label>排序<input v-model="form.sortOrder" type="number" step="1" required /></label>
        <div class="form-actions">
          <el-button @click="dialog = false">取消</el-button
          ><el-button type="primary" native-type="submit" :loading="saving">保存商品</el-button>
        </div>
      </form></el-dialog
    >
    <el-dialog
      v-model="skuDialog"
      :title="`${skuProduct?.productName || ''} · SKU 管理`"
      width="900px"
      ><div class="sku-toolbar">
        <span>共 {{ skuRows.length }} 个 SKU</span
        ><el-button type="primary" @click="openSku()">新增 SKU</el-button>
      </div>
      <el-table :data="skuRows" v-loading="busy"
        ><el-table-column prop="skuCode" label="SKU 编码" min-width="150" /><el-table-column
          prop="skuName"
          label="规格名称"
          min-width="160"
        /><el-table-column prop="price" label="价格" width="95" /><el-table-column
          prop="stock"
          label="库存"
          width="80"
        /><el-table-column label="状态" width="80"
          ><template #default="{ row }">{{
            Number(row.status) === 1 ? '启用' : '停用'
          }}</template></el-table-column
        ><el-table-column label="操作" width="130"
          ><template #default="{ row }"
            ><el-button link @click="openSku(row)">编辑</el-button
            ><el-button link type="danger" @click="removeSku(row)">删除</el-button></template
          ></el-table-column
        ></el-table
      ></el-dialog
    >
    <el-dialog
      v-model="skuFormDialog"
      :title="skuEditId == null ? '新增 SKU' : '编辑 SKU'"
      width="560px"
      append-to-body
      :close-on-click-modal="false"
      ><form class="catalog-admin-form" @submit.prevent="saveSku">
        <label>SKU 编码<input v-model="skuForm.skuCode" required maxlength="64" /></label
        ><label>规格名称<input v-model="skuForm.skuName" required maxlength="200" /></label>
        <label>规格 JSON<textarea v-model="skuForm.specText" rows="4" spellcheck="false" /></label
        ><label
          >价格（元）<input v-model="skuForm.price" type="number" min="0" step="0.01" required
        /></label>
        <label>库存<input v-model="skuForm.stock" type="number" min="0" step="1" required /></label
        ><label>条形码<input v-model="skuForm.barcode" maxlength="64" /></label>
        <label>图片地址<input v-model="skuForm.imageUrl" maxlength="500" /></label
        ><label
          >状态<select v-model="skuForm.status">
            <option :value="1">启用</option>
            <option :value="0">停用</option>
          </select></label
        >
        <label>排序<input v-model="skuForm.sortOrder" type="number" step="1" required /></label>
        <div class="form-actions">
          <el-button @click="skuFormDialog = false">取消</el-button
          ><el-button type="primary" native-type="submit" :loading="saving">保存 SKU</el-button>
        </div>
      </form></el-dialog
    >
  </section>
</template>
<style scoped>
.catalog-admin-form {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}
.catalog-admin-form label {
  display: grid;
  gap: 7px;
  font-size: 13px;
  color: #555;
}
.catalog-admin-form input,
.catalog-admin-form select,
.catalog-admin-form textarea {
  width: 100%;
  min-height: 40px;
  padding: 9px 11px;
  border: 1px solid #d9d9de;
  border-radius: 5px;
  background: white;
  color: #171717;
}
.catalog-admin-form textarea {
  font:
    13px/1.5 ui-monospace,
    monospace;
  resize: vertical;
}
.catalog-admin-form .form-actions {
  grid-column: 1/-1;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 8px;
}
.sku-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  color: #626267;
  font-size: 13px;
}
@media (max-width: 620px) {
  .catalog-admin-form {
    grid-template-columns: 1fr;
  }
}
</style>
