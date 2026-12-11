<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createCategoriesApi, allowedParents } from '../lib/categories'
const router = useRouter()
const rows = ref([]),
  busy = ref(false),
  saving = ref(false),
  error = ref(''),
  dialog = ref(false),
  editId = ref(null),
  page = ref(1)
const keyword = ref(''),
  status = ref(''),
  applied = ref('')
const form = reactive({ categoryName: '', parentId: '0', sortOrder: 0, status: 1 })
const api = createCategoriesApi({
  token: () => sessionStorage.getItem('beauty-admin-token') || '',
  unauthorized: () => {
    sessionStorage.removeItem('beauty-admin-token')
    sessionStorage.removeItem('beauty-admin-id')
    router.replace('/login')
  },
})
const filtered = computed(() =>
  rows.value.filter(
    (r) =>
      (!applied.value ||
        r.categoryName.toLowerCase().includes(applied.value.toLowerCase()) ||
        String(r.id).includes(applied.value)) &&
      (status.value === '' || String(r.status) === status.value),
  ),
)
const visible = computed(() => filtered.value.slice((page.value - 1) * 10, page.value * 10))
const parents = computed(() => allowedParents(rows.value, editId.value))
watch([applied, status], () => {
  page.value = 1
})
function resetFilters() {
  keyword.value = ''
  applied.value = ''
  status.value = ''
}
function parentName(id) {
  return String(id) === '0'
    ? '一级分类'
    : rows.value.find((r) => String(r.id) === String(id))?.categoryName || `分类 ${id}`
}
async function load() {
  busy.value = true
  error.value = ''
  try {
    const data = await api.list()
    if (!Array.isArray(data)) throw new Error('分类列表格式异常。')
    rows.value = data
    page.value = Math.min(page.value, Math.max(1, Math.ceil(filtered.value.length / 10)))
  } catch (e) {
    rows.value = []
    error.value = e.message
  } finally {
    busy.value = false
  }
}
async function open(row) {
  editId.value = row?.id ?? null
  if (row) {
    busy.value = true
    try {
      const data = await api.detail(row.id)
      Object.assign(form, {
        categoryName: data.categoryName,
        parentId: String(data.parentId),
        sortOrder: data.sortOrder,
        status: data.status,
      })
      dialog.value = true
    } catch (e) {
      ElMessage.error(e.message)
    } finally {
      busy.value = false
    }
  } else {
    Object.assign(form, { categoryName: '', parentId: '0', sortOrder: 0, status: 1 })
    dialog.value = true
  }
}
async function save() {
  const body = {
    ...form,
    categoryName: form.categoryName.trim(),
    sortOrder: Number(form.sortOrder),
    status: Number(form.status),
  }
  if (
    !body.categoryName ||
    !Number.isInteger(body.sortOrder) ||
    body.sortOrder < -2147483648 ||
    body.sortOrder > 2147483647
  ) {
    ElMessage.error('请填写分类名称和有效的整数排序值。')
    return
  }
  saving.value = true
  try {
    if (editId.value == null) await api.create(body)
    else await api.update(editId.value, body)
    dialog.value = false
    ElMessage.success('分类已保存')
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}
async function remove(row) {
  try {
    await ElMessageBox.confirm(`确认删除“${row.categoryName}”？此操作不可撤销。`, '删除分类', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  busy.value = true
  try {
    await api.remove(row.id)
    ElMessage.success('分类已删除')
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
  <section class="data-workspace" aria-label="分类管理">
    <p v-if="error" role="alert" class="service-banner">{{ error }}</p>
    <form class="filter-bar" @submit.prevent="applied = keyword.trim()">
      <label class="search-field"
        ><span>分类搜索</span
        ><el-input
          v-model="keyword"
          aria-label="分类搜索"
          placeholder="搜索分类名称或编号"
          clearable
      /></label>
      <label class="select-field"
        ><span>分类状态</span
        ><select v-model="status" aria-label="分类状态">
          <option value="">全部状态</option>
          <option value="1">启用</option>
          <option value="0">停用</option>
        </select></label
      >
      <div class="filter-actions">
        <el-button native-type="submit" type="primary">查询</el-button
        ><el-button @click="resetFilters">重置</el-button>
      </div>
    </form>
    <div class="table-caption">
      <div>
        <h2>分类列表</h2>
        <span>共 {{ filtered.length }} 个分类</span>
      </div>
      <div>
        <el-button :disabled="busy" @click="load">刷新</el-button
        ><el-button type="primary" :disabled="busy || !!error" @click="open()">新增分类</el-button>
      </div>
    </div>
    <div :aria-busy="busy">
      <el-table
        :data="visible"
        class="admin-table"
        :empty-text="busy ? '正在加载分类…' : error ? '加载失败，请刷新重试' : '暂无匹配分类'"
      >
        <el-table-column prop="id" label="编号" min-width="85" />
        <el-table-column prop="categoryName" label="分类名称" min-width="170" />
        <el-table-column label="父分类" min-width="140"
          ><template #default="{ row }">{{ parentName(row.parentId) }}</template></el-table-column
        >
        <el-table-column prop="sortOrder" label="排序" min-width="80" />
        <el-table-column label="状态" min-width="90"
          ><template #default="{ row }">{{
            Number(row.status) === 1 ? '启用' : Number(row.status) === 0 ? '停用' : '未知'
          }}</template></el-table-column
        >
        <el-table-column label="操作" min-width="150" fixed="right"
          ><template #default="{ row }"
            ><el-button link :disabled="busy" @click="open(row)">编辑</el-button
            ><el-button
              link
              :disabled="busy || rows.some((r) => String(r.parentId) === String(row.id))"
              @click="remove(row)"
              >删除</el-button
            ></template
          ></el-table-column
        >
      </el-table>
    </div>
    <div class="table-bottom">
      <p>每页 10 条 · 有子分类时不可删除</p>
      <el-pagination
        v-model:current-page="page"
        :page-size="10"
        :total="filtered.length"
        :pager-count="5"
        layout="prev, pager, next"
        :disabled="busy"
      />
    </div>
    <el-dialog
      v-model="dialog"
      :title="editId == null ? '新增分类' : '编辑分类'"
      width="480px"
      :close-on-click-modal="false"
      :close-on-press-escape="!saving"
      :show-close="!saving"
    >
      <form class="category-form" @submit.prevent="save">
        <label
          >分类名称<input v-model="form.categoryName" required maxlength="100" :disabled="saving"
        /></label>
        <label
          >父分类<select v-model="form.parentId" :disabled="saving">
            <option value="0">无（一级分类）</option>
            <option v-for="parent in parents" :key="parent.id" :value="String(parent.id)">
              {{ parent.categoryName }}（{{ parent.id }}）
            </option>
          </select></label
        >
        <label
          >排序值<input
            v-model="form.sortOrder"
            required
            type="number"
            step="1"
            min="-2147483648"
            max="2147483647"
            :disabled="saving"
        /></label>
        <label
          >状态<select v-model="form.status" :disabled="saving">
            <option :value="1">启用</option>
            <option :value="0">停用</option>
          </select></label
        >
        <div>
          <el-button :disabled="saving" @click="dialog = false">取消</el-button
          ><el-button type="primary" native-type="submit" :loading="saving">保存分类</el-button>
        </div>
      </form>
    </el-dialog>
  </section>
</template>
<style scoped>
.category-form label {
  display: grid;
  gap: 10px;
  margin-bottom: 20px;
}
.category-form input,
.category-form select {
  min-height: 44px;
  width: 100%;
  box-sizing: border-box;
  padding: 10px 12px;
  font: inherit;
  background: white;
  color: #171717;
  border: 1px solid #d6d6db;
  border-radius: 5px;
}
.category-form :focus-visible {
  outline: 2px solid #171717;
  outline-offset: 2px;
}
</style>
