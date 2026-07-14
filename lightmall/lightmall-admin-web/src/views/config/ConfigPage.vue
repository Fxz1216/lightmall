<template>
  <div class="page">
    <h3>配置中心</h3>

    <!-- Banner 管理 -->
    <div class="section">
      <div class="section-header">
        <h4>Banner 管理</h4>
        <el-button type="primary" size="small" @click="showBannerDialog()">添加 Banner</el-button>
      </div>
      <el-table :data="bannerList" border v-loading="loadingBanners">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="title" label="标题" />
        <el-table-column prop="imageUrl" label="图片" width="200">
          <template #default="{row}">
            <img :src="row.imageUrl" style="height: 40px; border-radius: 4px;" v-if="row.imageUrl" />
          </template>
        </el-table-column>
        <el-table-column prop="linkUrl" label="跳转链接" />
        <el-table-column prop="sortOrder" label="排序" width="80" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{row}">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200">
          <template #default="{row}">
            <el-button size="small" @click="showBannerDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" @click="deleteBanner(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 公告管理 -->
    <div class="section">
      <div class="section-header">
        <h4>公告管理</h4>
        <el-button type="primary" size="small" @click="showNoticeDialog()">发布公告</el-button>
      </div>
      <el-table :data="noticeList" border v-loading="loadingNotices">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="title" label="标题" />
        <el-table-column prop="type" label="类型" width="100">
          <template #default="{row}">
            <el-tag :type="row.type === 1 ? 'info' : 'warning'">{{ row.type === 1 ? '系统公告' : '活动公告' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{row}">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="200">
          <template #default="{row}">
            <el-button size="small" @click="showNoticeDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" @click="deleteNotice(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- Banner 编辑对话框 -->
    <el-dialog v-model="bannerDialogVisible" :title="editingBannerId ? '编辑 Banner' : '添加 Banner'" width="500px">
      <el-form :model="bannerForm" label-width="100px">
        <el-form-item label="标题" required>
          <el-input v-model="bannerForm.title" placeholder="请输入标题" />
        </el-form-item>
        <el-form-item label="图片URL" required>
          <el-input v-model="bannerForm.imageUrl" placeholder="请输入图片URL" />
        </el-form-item>
        <el-form-item label="跳转链接">
          <el-input v-model="bannerForm.linkUrl" placeholder="请输入跳转链接" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="bannerForm.sortOrder" :min="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="bannerDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleBannerSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 公告编辑对话框 -->
    <el-dialog v-model="noticeDialogVisible" :title="editingNoticeId ? '编辑公告' : '发布公告'" width="500px">
      <el-form :model="noticeForm" label-width="100px">
        <el-form-item label="标题" required>
          <el-input v-model="noticeForm.title" placeholder="请输入标题" />
        </el-form-item>
        <el-form-item label="类型" required>
          <el-radio-group v-model="noticeForm.type">
            <el-radio :value="1">系统公告</el-radio>
            <el-radio :value="2">活动公告</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="内容" required>
          <el-input v-model="noticeForm.content" type="textarea" :rows="4" placeholder="请输入公告内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="noticeDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleNoticeSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '@/utils/http'

interface Banner {
  id: number
  title: string
  imageUrl: string
  linkUrl: string
  sortOrder: number
  status: number
}

interface Notice {
  id: number
  title: string
  content: string
  type: number
  status: number
  createTime: string
}

const bannerList = ref<Banner[]>([])
const noticeList = ref<Notice[]>([])
const loadingBanners = ref(false)
const loadingNotices = ref(false)
const bannerDialogVisible = ref(false)
const noticeDialogVisible = ref(false)
const submitting = ref(false)
const editingBannerId = ref<number | null>(null)
const editingNoticeId = ref<number | null>(null)

const bannerForm = reactive({ title: '', imageUrl: '', linkUrl: '', sortOrder: 0 })
const noticeForm = reactive({ title: '', content: '', type: 1 })

async function fetchBanners() {
  loadingBanners.value = true
  try {
    const res = await http.get('/system/banners')
    bannerList.value = res.data?.records || res.data?.list || res.data || []
  } catch { ElMessage.error('获取 Banner 列表失败') } finally { loadingBanners.value = false }
}

async function fetchNotices() {
  loadingNotices.value = true
  try {
    const res = await http.get('/system/notices')
    noticeList.value = res.data?.records || res.data?.list || res.data || []
  } catch { ElMessage.error('获取公告列表失败') } finally { loadingNotices.value = false }
}

function showBannerDialog(banner?: Banner) {
  if (banner) {
    editingBannerId.value = banner.id
    bannerForm.title = banner.title
    bannerForm.imageUrl = banner.imageUrl
    bannerForm.linkUrl = banner.linkUrl
    bannerForm.sortOrder = banner.sortOrder
  } else {
    editingBannerId.value = null
    bannerForm.title = ''
    bannerForm.imageUrl = ''
    bannerForm.linkUrl = ''
    bannerForm.sortOrder = 0
  }
  bannerDialogVisible.value = true
}

function showNoticeDialog(notice?: Notice) {
  if (notice) {
    editingNoticeId.value = notice.id
    noticeForm.title = notice.title
    noticeForm.content = notice.content
    noticeForm.type = notice.type
  } else {
    editingNoticeId.value = null
    noticeForm.title = ''
    noticeForm.content = ''
    noticeForm.type = 1
  }
  noticeDialogVisible.value = true
}

async function handleBannerSubmit() {
  if (!bannerForm.title || !bannerForm.imageUrl) {
    ElMessage.warning('请填写标题和图片URL')
    return
  }
  // 后端 System 模块目前仅提供 banners/notices 的查询,暂不支持新增/修改
  ElMessage.warning('该功能后端尚未实现')
  return
  submitting.value = true
  try {
    if (editingBannerId.value) {
      await http.put(`/admin/banners/${editingBannerId.value}`, bannerForm)
      ElMessage.success('更新成功')
    } else {
      await http.post('/admin/banners', bannerForm)
      ElMessage.success('添加成功')
    }
    bannerDialogVisible.value = false
    fetchBanners()
  } catch { ElMessage.error('操作失败') } finally { submitting.value = false }
}

async function handleNoticeSubmit() {
  if (!noticeForm.title || !noticeForm.content) {
    ElMessage.warning('请填写标题和内容')
    return
  }
  // 后端 System 模块目前仅提供 banners/notices 的查询,暂不支持新增/修改
  ElMessage.warning('该功能后端尚未实现')
  return
  submitting.value = true
  try {
    if (editingNoticeId.value) {
      await http.put(`/admin/notices/${editingNoticeId.value}`, noticeForm)
      ElMessage.success('更新成功')
    } else {
      await http.post('/admin/notices', noticeForm)
      ElMessage.success('发布成功')
    }
    noticeDialogVisible.value = false
    fetchNotices()
  } catch { ElMessage.error('操作失败') } finally { submitting.value = false }
}

async function deleteBanner(banner: Banner) {
  // 后端 System 模块目前仅提供查询,暂不支持删除
  ElMessage.warning('该功能后端尚未实现')
  return
  try {
    await ElMessageBox.confirm(`确定要删除 Banner "${banner.title}" 吗？`, '确认删除', { type: 'error' })
    await http.delete(`/admin/banners/${banner.id}`)
    ElMessage.success('删除成功')
    fetchBanners()
  } catch { /* 用户取消 */ }
}

async function deleteNotice(notice: Notice) {
  // 后端 System 模块目前仅提供查询,暂不支持删除
  ElMessage.warning('该功能后端尚未实现')
  return
  try {
    await ElMessageBox.confirm(`确定要删除公告 "${notice.title}" 吗？`, '确认删除', { type: 'error' })
    await http.delete(`/admin/notices/${notice.id}`)
    ElMessage.success('删除成功')
    fetchNotices()
  } catch { /* 用户取消 */ }
}

onMounted(() => {
  fetchBanners()
  fetchNotices()
})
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
.section {
  margin-bottom: 32px;
}
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
h4 {
  font-size: 16px;
  margin-bottom: 12px;
}
</style>
