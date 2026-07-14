<template>
  <div class="page">
    <h3>商家管理</h3>
    <el-table :data="shopList" border v-loading="loading">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="商家名称" />
      <el-table-column prop="phone" label="联系电话" />
      <el-table-column prop="ownerName" label="店主" />
      <el-table-column prop="level" label="等级" width="100">
        <template #default="{row}">
          <el-tag :type="levelTagType(row.level)">{{ levelText(row.level) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="totalSales" label="总销量" width="100" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{row}">
          <el-tag :type="statusTagType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200">
        <template #default="{row}">
          <el-button size="small" type="success" v-if="row.status === 0" @click="approve(row)">审核通过</el-button>
          <el-button size="small" :type="row.status === 1 ? 'danger' : 'warning'" v-if="row.status === 1 || row.status === 2" @click="toggleFreeze(row)">
            {{ row.status === 2 ? '解冻' : '冻结' }}
          </el-button>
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

interface Shop {
  id: number
  name: string
  phone: string
  ownerName: string
  level: number
  totalSales: number
  status: number
}

const shopList = ref<Shop[]>([])
const loading = ref(false)
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(20)

async function fetchShops() {
  loading.value = true
  try {
    const res = await http.get('/admin/shops', {
      params: { page: currentPage.value, size: pageSize.value }
    })
    shopList.value = res.data?.records || res.data?.list || res.data || []
    total.value = res.data?.total || shopList.value.length
  } catch { ElMessage.error('获取商家列表失败') } finally { loading.value = false }
}

async function approve(shop: Shop) {
  try {
    await ElMessageBox.confirm(`确定要审核通过商家 "${shop.name}" 吗？`, '审核确认', { type: 'warning' })
    await http.put(`/admin/shops/${shop.id}/status`, { status: 1 })
    ElMessage.success('审核通过')
    fetchShops()
  } catch { /* 用户取消 */ }
}

async function toggleFreeze(shop: Shop) {
  const action = shop.status === 2 ? '解冻' : '冻结'
  try {
    await ElMessageBox.confirm(`确定要${action}商家 "${shop.name}" 吗？`, '确认操作', { type: 'warning' })
    await http.put(`/admin/shops/${shop.id}/status`, { status: shop.status === 2 ? 1 : 2 })
    ElMessage.success(`${action}成功`)
    fetchShops()
  } catch { /* 用户取消 */ }
}

function levelText(level: number) {
  const map: Record<number, string> = { 1: '普通', 2: '优质', 3: '旗舰' }
  return map[level] || '普通'
}

function levelTagType(level: number) {
  const map: Record<number, string> = { 1: 'info', 2: 'warning', 3: 'danger' }
  return map[level] || 'info'
}

function statusText(status: number) {
  const map: Record<number, string> = { 0: '待审核', 1: '营业中', 2: '已冻结' }
  return map[status] || '未知'
}

function statusTagType(status: number) {
  const map: Record<number, string> = { 0: 'warning', 1: 'success', 2: 'danger' }
  return map[status] || 'info'
}

function handlePageChange(page: number) {
  currentPage.value = page
  fetchShops()
}

onMounted(() => fetchShops())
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
