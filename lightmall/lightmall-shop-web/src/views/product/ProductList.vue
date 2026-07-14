<template>
  <div class="product-list">
    <div class="toolbar">
      <h3>商品管理</h3>
      <el-button type="primary" @click="showAddDialog">+ 添加商品</el-button>
    </div>
    <el-table :data="products" border stripe v-loading="loading">
      <el-table-column prop="spuId" label="ID" width="80" />
      <el-table-column label="图片" width="100">
        <template #default="{row}">
          <img :src="row.mainImage || NO_IMG" width="60" height="60" style="border-radius:6px;object-fit:cover" />
        </template>
      </el-table-column>
      <el-table-column prop="name" label="名称" min-width="200" show-overflow-tooltip />
      <el-table-column label="价格" width="120">
        <template #default="{row}">¥{{ ((row.minPrice ?? 0) / 100).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column prop="totalSales" label="销量" width="80" />
      <el-table-column label="状态" width="100">
        <template #default="{row}">
          <el-tag :type="statusTagType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240">
        <template #default="{row}">
          <el-button size="small" @click="editStock(row)" :loading="editingId === row.spuId">库存</el-button>
          <!-- 草稿(0)/驳回(4):提交审核 -->
          <el-button
            v-if="row.status === 0 || row.status === 4"
            size="small" type="primary"
            :loading="actingId === row.spuId"
            @click="submitAudit(row)"
          >提交审核</el-button>
          <!-- 待审核(3):不可操作 -->
          <el-button v-if="row.status === 3" size="small" disabled>审核中</el-button>
          <!-- 上架(1):下架 -->
          <el-button
            v-if="row.status === 1"
            size="small" type="warning"
            :loading="actingId === row.spuId"
            @click="toggleStatus(row)"
          >下架</el-button>
          <!-- 下架(2):上架 -->
          <el-button
            v-if="row.status === 2"
            size="small" type="success"
            :loading="actingId === row.spuId"
            @click="toggleStatus(row)"
          >上架</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 库存编辑对话框:先获取 SPU 详情,展示 SKU 列表,逐个改库存 -->
    <el-dialog v-model="stockDialogVisible" title="库存管理" width="640px" :close-on-click-modal="false">
      <el-table :data="skus" border v-loading="skuLoading">
        <el-table-column label="规格" min-width="200">
          <template #default="{row}">
            <span v-if="row.specValues && Object.keys(row.specValues).length">
              {{ Object.entries(row.specValues).map(([k, v]) => `${k}:${v}`).join(' / ') }}
            </span>
            <span v-else>默认规格</span>
          </template>
        </el-table-column>
        <el-table-column label="价格" width="120">
          <template #default="{row}">¥{{ ((row.price ?? 0) / 100).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column prop="stock" label="当前库存" width="100" />
        <el-table-column label="新库存" width="180">
          <template #default="{row}">
            <el-input-number v-model="row.newStock" :min="0" :max="999999" size="small" controls-position="right" />
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="stockDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="stockSaving" @click="saveStock">保存</el-button>
      </template>
    </el-dialog>

    <!-- 新增商品对话框 -->
    <el-dialog v-model="addDialogVisible" title="添加商品" width="600px" :close-on-click-modal="false">
      <el-form :model="addForm" :rules="addRules" ref="addFormRef" label-width="100px">
        <el-form-item label="商品名称" prop="name">
          <el-input v-model="addForm.name" placeholder="请输入商品名称" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="副标题">
          <el-input v-model="addForm.subtitle" placeholder="可选,商品卖点描述" maxlength="200" />
        </el-form-item>
        <el-form-item label="主图URL" prop="mainImage">
          <el-input v-model="addForm.mainImage" placeholder="请输入图片URL" />
        </el-form-item>
        <el-form-item label="商品描述">
          <el-input v-model="addForm.description" type="textarea" :rows="3" placeholder="可选,商品详细描述" />
        </el-form-item>
        <el-form-item label="售价(元)" prop="price">
          <el-input-number v-model="addForm.price" :min="0.01" :precision="2" :step="10" controls-position="right" />
        </el-form-item>
        <el-form-item label="库存" prop="stock">
          <el-input-number v-model="addForm.stock" :min="0" :max="999999" controls-position="right" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="adding" @click="handleAdd">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import http from '@/utils/http'

// 占位图常量(避免重复内联 SVG)
const NO_IMG = 'data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%2260%22 height=%2260%22%3E%3Crect fill=%22%23f0f0f0%22 width=%2260%22 height=%2260%22/%3E%3C/svg%3E'

// 商品状态:0-草稿,1-上架,2-下架,3-待审核,4-审核驳回
const STATUS_TEXT: Record<number, string> = { 0: '草稿', 1: '上架', 2: '下架', 3: '待审核', 4: '审核驳回' }
const STATUS_TAG_TYPE: Record<number, 'info' | 'success' | 'warning' | 'danger' | 'primary'> = { 0: 'info', 1: 'success', 2: 'warning', 3: 'primary', 4: 'danger' }
const statusText = (s?: number) => STATUS_TEXT[s ?? 0] ?? '未知'
const statusTagType = (s?: number) => STATUS_TAG_TYPE[s ?? 0] ?? 'info'

interface SpuRow {
  spuId: number
  name: string
  mainImage?: string
  minPrice?: number
  maxPrice?: number
  totalSales?: number
  status: number // 0-草稿,1-上架,2-下架(/admin/product/list 返回真实状态)
}

interface SkuRow {
  id: number
  skuCode?: string
  specValues?: Record<string, string>
  price?: number
  stock: number
  newStock: number
}

const loading = ref(true)
const products = ref<SpuRow[]>([])
const actingId = ref<number | null>(null) // 当前操作中的 SPU id,用于上下架按钮 loading
const editingId = ref<number | null>(null) // 库存按钮 loading(独立于上下架,避免互相影响)

// 库存对话框状态
const stockDialogVisible = ref(false)
const skuLoading = ref(false)
const stockSaving = ref(false)
const skus = ref<SkuRow[]>([])

async function fetchProducts() {
  loading.value = true
  try {
    // 走 B 端列表接口,返回全部状态商品(草稿/上架/下架)
    const r = await http.get('/admin/product/list', { params: { page: 1, size: 100 } })
    products.value = r.data?.records || []
  } catch (e) {
    // http 拦截器已统一弹错
  } finally {
    loading.value = false
  }
}

async function toggleStatus(row: SpuRow) {
  // 仅允许 1 ↔ 2 切换(上架/下架)
  const ns = row.status === 1 ? 2 : 1
  actingId.value = row.spuId
  try {
    await http.put(`/admin/product/${row.spuId}/status`, null, { params: { status: ns } })
    row.status = ns
    ElMessage.success(ns === 1 ? '已上架' : '已下架')
  } catch (e) {
    // 拦截器已弹错
  } finally {
    actingId.value = null
  }
}

/** 提交审核(草稿/驳回 → 待审核) */
async function submitAudit(row: SpuRow) {
  actingId.value = row.spuId
  try {
    await http.put(`/admin/product/${row.spuId}/status`, null, { params: { status: 3 } })
    row.status = 3
    ElMessage.success('已提交审核,等待后台审核')
  } catch (e) {
    // 拦截器已弹错
  } finally {
    actingId.value = null
  }
}

async function editStock(row: SpuRow) {
  editingId.value = row.spuId
  stockDialogVisible.value = true
  skuLoading.value = true
  skus.value = []
  try {
    // 获取 SPU 详情拿到 SKU 列表(避免 SPU/SKU id 混用)
    const r = await http.get(`/product/detail/${row.spuId}`)
    const list: any[] = r.data?.skus || []
    skus.value = list.map((s) => ({ ...s, newStock: s.stock ?? 0 }))
  } catch (e) {
    // http 拦截器已统一弹错,仅关闭对话框
    stockDialogVisible.value = false
  } finally {
    skuLoading.value = false
    editingId.value = null
  }
}

async function saveStock() {
  // 仅提交有变更的 SKU
  const changed = skus.value.filter((s) => s.newStock !== s.stock)
  if (changed.length === 0) {
    ElMessage.info('未检测到库存变更')
    return
  }
  stockSaving.value = true
  let ok = 0
  let fail = 0
  for (const s of changed) {
    try {
      // 后端 @RequestParam,用 query 传参;路径变量是 skuId 而非 spuId
      await http.put(`/admin/product/sku/${s.id}/stock`, null, { params: { stock: s.newStock } })
      s.stock = s.newStock
      ok++
    } catch (e) {
      // 单条失败由 http 拦截器统一弹错,此处仅计数,最后汇总提示
      fail++
    }
  }
  stockSaving.value = false
  if (ok > 0) ElMessage.success(`已更新 ${ok} 个 SKU 库存`)
  if (fail > 0) ElMessage.error(`${fail} 个 SKU 更新失败`)
  if (fail === 0) stockDialogVisible.value = false
}

onMounted(fetchProducts)

// ===== 新增商品 =====
const addDialogVisible = ref(false)
const adding = ref(false)
const addFormRef = ref<FormInstance>()
const addForm = reactive({
  name: '',
  subtitle: '',
  mainImage: '',
  description: '',
  price: 0.01,
  stock: 0,
})
const addRules: FormRules = {
  name: [{ required: true, message: '请输入商品名称', trigger: 'blur' }],
  mainImage: [{ required: true, message: '请输入主图URL', trigger: 'blur' }],
  price: [{ required: true, message: '请输入售价', trigger: 'blur' }],
  stock: [{ required: true, message: '请输入库存', trigger: 'blur' }],
}

function showAddDialog() {
  addForm.name = ''
  addForm.subtitle = ''
  addForm.mainImage = ''
  addForm.description = ''
  addForm.price = 0.01
  addForm.stock = 0
  addDialogVisible.value = true
}

async function handleAdd() {
  if (!addFormRef.value) return
  try {
    await addFormRef.value.validate()
  } catch {
    return
  }
  adding.value = true
  try {
    // 1. 创建 SPU(默认草稿状态)
    const spuRes = await http.post('/admin/product', {
      name: addForm.name,
      subtitle: addForm.subtitle,
      mainImage: addForm.mainImage,
      description: addForm.description,
      status: 0, // 草稿
    })
    const spuId = spuRes.data
    // 2. 创建默认 SKU(无规格)
    const priceCents = Math.round(addForm.price * 100)
    await http.post('/admin/product/sku', {
      spuId: spuId,
      specValues: '{}',
      price: priceCents,
      stock: addForm.stock,
      image: addForm.mainImage,
      status: 1,
    })
    ElMessage.success('商品创建成功(草稿状态),可点击"上架"发布')
    addDialogVisible.value = false
    fetchProducts()
  } catch (e) {
    // http 拦截器已统一弹错
  } finally {
    adding.value = false
  }
}
</script>

<style scoped lang="scss">
.product-list {
  background: #fff;
  border-radius: 8px;
  padding: 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  h3 { font-size: 20px; margin: 0; }
}
</style>
