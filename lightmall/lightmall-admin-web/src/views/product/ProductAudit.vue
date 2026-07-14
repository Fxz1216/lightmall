<template>
  <div class="page">
    <h3>商品审核</h3>
    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane label="待审核" name="pending" />
      <el-tab-pane label="已通过" name="approved" />
      <el-tab-pane label="已驳回" name="rejected" />
    </el-tabs>
    <el-table :data="productList" border v-loading="loading">
      <el-table-column prop="id" label="SPU ID" width="100" />
      <el-table-column prop="name" label="商品名称" />
      <el-table-column prop="categoryName" label="分类" width="120" />
      <el-table-column prop="brandName" label="品牌" width="120" />
      <el-table-column prop="minPrice" label="价格" width="120">
        <template #default="{row}">
          ¥{{ ((row.minPrice || 0) / 100).toFixed(2) }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{row}">
          <el-tag :type="statusTagType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="提交时间" width="180" />
      <el-table-column label="操作" width="200" v-if="activeTab === 'pending'">
        <template #default="{row}">
          <el-button size="small" type="success" @click="handleAudit(row, 1)">通过</el-button>
          <el-button size="small" type="danger" @click="handleAudit(row, 4)">驳回</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      v-if="total > pageSize"
      layout="total, prev, pager, next"
      :total="total"
      :page-size="pageSize"
      :current-page="currentPage"
      @current-change="handlePageChange"
      style="margin-top: 16px; justify-content: flex-end;"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '@/utils/http'

interface Product {
  id: number
  name: string
  categoryName: string
  brandName: string
  minPrice: number
  status: number
  createTime: string
}

const productList = ref<Product[]>([])
const loading = ref(false)
const activeTab = ref('pending')
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(20)

const statusMap: Record<string, number> = { pending: 3, approved: 1, rejected: 4 }

async function fetchProducts() {
  loading.value = true
  try {
    const res = await http.get('/admin/product/list', {
      params: { status: statusMap[activeTab.value], page: currentPage.value, size: pageSize.value }
    })
    const records = res.data?.records || res.data?.list || res.data || []
    // 后端 admin/product/list 返回的 VO 字段是 spuId,这里统一映射为 id 供表格与审核接口使用
    productList.value = records.map((p: any) => ({ ...p, id: p.id ?? p.spuId }))
    total.value = res.data?.total || productList.value.length
  } catch { ElMessage.error('获取商品列表失败') } finally { loading.value = false }
}

// 切换 Tab 时重置分页到第 1 页,避免停留在不存在的页码
function handleTabChange() {
  currentPage.value = 1
  fetchProducts()
}

async function handleAudit(product: Product, newStatus: number) {
  const action = newStatus === 1 ? '通过(上架)' : '驳回'
  try {
    await ElMessageBox.confirm(`确定要${action}商品 "${product.name}" 吗？`, '审核确认', { type: 'warning' })
    await http.put(`/admin/product/${product.id}/status`, null, { params: { status: newStatus } })
    ElMessage.success(`审核${action}成功`)
    fetchProducts()
  } catch { /* 用户取消 */ }
}

function statusText(status: number) {
  const map: Record<number, string> = { 0: '草稿', 1: '已通过', 2: '已下架', 3: '待审核', 4: '已驳回' }
  return map[status] || '未知'
}

function statusTagType(status: number) {
  const map: Record<number, string> = { 0: 'info', 1: 'success', 2: 'warning', 3: 'primary', 4: 'danger' }
  return map[status] || 'info'
}

function handlePageChange(page: number) {
  currentPage.value = page
  fetchProducts()
}

onMounted(() => fetchProducts())
</script>

<style scoped>
.page {
  background: #fff;
  border-radius: 8px;
  padding: 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, .08);
}
h3 {
  font-size: 20px;
  margin-bottom: 20px;
}
</style>
