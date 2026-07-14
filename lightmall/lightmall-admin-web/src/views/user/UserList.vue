<template>
  <div class="page">
    <h3>用户管理</h3>
    <el-table :data="userList" border v-loading="loading">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="nickname" label="昵称" />
      <el-table-column prop="phone" label="手机号" />
      <el-table-column prop="email" label="邮箱" />
      <el-table-column prop="level" label="会员等级" width="100">
        <template #default="{row}">
          <el-tag :type="levelTagType(row.level)">{{ levelText(row.level) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{row}">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '正常' : '禁用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="注册时间" width="180" />
      <el-table-column label="操作" width="120">
        <template #default="{row}">
          <el-button size="small" :type="row.status === 1 ? 'danger' : 'success'" @click="toggle(row)">
            {{ row.status === 1 ? '禁用' : '启用' }}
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

interface User {
  id: number
  nickname: string
  phone: string
  email: string
  level: number
  status: number
  createTime: string
}

const userList = ref<User[]>([])
const loading = ref(false)
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(20)

async function fetchUsers() {
  loading.value = true
  try {
    const res = await http.get('/admin/users', {
      params: { page: currentPage.value, size: pageSize.value }
    })
    userList.value = res.data?.records || res.data?.list || res.data || []
    total.value = res.data?.total || userList.value.length
  } catch { ElMessage.error('获取用户列表失败') } finally { loading.value = false }
}

async function toggle(user: User) {
  const action = user.status === 1 ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确定要${action}用户 "${user.nickname}" 吗？`, '确认操作', { type: 'warning' })
    await http.put(`/admin/users/${user.id}/status`, { status: user.status === 1 ? 0 : 1 })
    ElMessage.success(`${action}成功`)
    fetchUsers()
  } catch { /* 用户取消或请求失败 */ }
}

function levelText(level: number) {
  const map: Record<number, string> = { 0: '普通', 1: '银卡', 2: '金卡', 3: '钻石' }
  return map[level] || '普通'
}

function levelTagType(level: number) {
  const map: Record<number, string> = { 0: 'info', 1: 'primary', 2: 'warning', 3: 'danger' }
  return map[level] || 'info'
}

function handlePageChange(page: number) {
  currentPage.value = page
  fetchUsers()
}

onMounted(() => fetchUsers())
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
