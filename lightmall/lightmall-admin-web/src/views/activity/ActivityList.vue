<template>
  <div class="page">
    <h3>活动管理</h3>
    <el-button type="primary" style="margin-bottom: 16px" @click="showDialog()">新建活动</el-button>
    <el-table :data="activityList" border v-loading="loading">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="活动名称" />
      <el-table-column prop="startTime" label="开始时间" width="180" />
      <el-table-column prop="endTime" label="结束时间" width="180" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{row}">
          <el-tag :type="statusTagType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="250">
        <template #default="{row}">
          <el-button size="small" @click="showDialog(row)">编辑</el-button>
          <el-button size="small" :type="row.status === 1 ? 'warning' : 'success'" @click="toggleStatus(row)">
            {{ row.status === 1 ? '停止' : '启动' }}
          </el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 新建/编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑活动' : '新建活动'" width="500px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="活动名称" required>
          <el-input v-model="form.name" placeholder="请输入活动名称" />
        </el-form-item>
        <el-form-item label="活动时间" required>
          <el-date-picker v-model="form.timeRange" type="datetimerange" range-separator="至" start-placeholder="开始时间" end-placeholder="结束时间" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '@/utils/http'

interface Activity {
  id: number
  name: string
  startTime: string
  endTime: string
  status: number
}

const activityList = ref<Activity[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({ name: '', timeRange: [] as Date[] })

// 本地时间格式化为 YYYY-MM-DD HH:mm:ss,避免 toISOString() 转成 UTC 导致时区错乱
const pad = (n: number) => String(n).padStart(2, '0')
const toLocal = (d: Date) => `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`

async function fetchActivities() {
  loading.value = true
  try {
    const res = await http.get('/seckill/sessions')
    activityList.value = res.data?.records || res.data?.list || res.data || []
  } catch { ElMessage.error('获取活动列表失败') } finally { loading.value = false }
}

function showDialog(activity?: Activity) {
  if (activity) {
    editingId.value = activity.id
    form.name = activity.name
    form.timeRange = [new Date(activity.startTime), new Date(activity.endTime)]
  } else {
    editingId.value = null
    form.name = ''
    form.timeRange = []
  }
  dialogVisible.value = true
}

async function handleSubmit() {
  if (!form.name || !form.timeRange?.length) {
    ElMessage.warning('请填写完整信息')
    return
  }
  // 后端 Seckill 模块目前无 admin CRUD 接口,仅支持场次/商品查询
  ElMessage.warning('该功能后端尚未实现')
  return
  submitting.value = true
  try {
    const data = {
      name: form.name,
      startTime: toLocal(form.timeRange[0]),
      endTime: toLocal(form.timeRange[1])
    }
    if (editingId.value) {
      await http.put(`/admin/seckill/sessions/${editingId.value}`, data)
      ElMessage.success('更新成功')
    } else {
      await http.post('/admin/seckill/sessions', data)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    fetchActivities()
  } catch { ElMessage.error('操作失败') } finally { submitting.value = false }
}

async function toggleStatus(activity: Activity) {
  // 后端 Seckill 模块目前无 admin CRUD 接口
  ElMessage.warning('该功能后端尚未实现')
  return
  const newStatus = activity.status === 1 ? 2 : 1
  const action = activity.status === 1 ? '停止' : '启动'
  try {
    await ElMessageBox.confirm(`确定要${action}活动 "${activity.name}" 吗？`, '确认操作', { type: 'warning' })
    await http.put(`/admin/seckill/sessions/${activity.id}/status`, { status: newStatus })
    ElMessage.success(`${action}成功`)
    fetchActivities()
  } catch { /* 用户取消 */ }
}

async function handleDelete(activity: Activity) {
  try {
    await ElMessageBox.confirm(`确定要删除活动 "${activity.name}" 吗？此操作不可恢复。`, '确认删除', { type: 'error' })
    await http.delete(`/admin/seckill/sessions/${activity.id}`)
    ElMessage.success('删除成功')
    fetchActivities()
  } catch { /* 用户取消 */ }
}

function statusText(status: number) {
  const map: Record<number, string> = { 0: '未开始', 1: '进行中', 2: '已结束' }
  return map[status] || '未知'
}

function statusTagType(status: number) {
  const map: Record<number, string> = { 0: 'info', 1: 'success', 2: 'warning' }
  return map[status] || 'info'
}

onMounted(() => fetchActivities())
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
