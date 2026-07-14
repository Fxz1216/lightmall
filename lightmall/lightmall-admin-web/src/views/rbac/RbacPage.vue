<template>
  <div class="page">
    <h3>权限管理 (RBAC)</h3>

    <!-- 角色列表 -->
    <div class="section">
      <div class="section-header">
        <h4>角色列表</h4>
        <el-button type="primary" size="small" @click="showRoleDialog()">新增角色</el-button>
      </div>
      <el-table :data="roleList" border v-loading="loadingRoles">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="角色名称" />
        <el-table-column prop="code" label="角色编码" />
        <el-table-column prop="description" label="描述" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{row}">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '正常' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="250">
          <template #default="{row}">
            <el-button size="small" @click="showRoleDialog(row)">编辑</el-button>
            <el-button size="small" type="warning" @click="showPermissionDialog(row)">分配权限</el-button>
            <el-button size="small" type="danger" @click="handleDeleteRole(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 权限列表 -->
    <div class="section">
      <h4>权限列表</h4>
      <el-table :data="permissionList" border v-loading="loadingPermissions" row-key="id" default-expand-all>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="权限名称" />
        <el-table-column prop="code" label="权限编码" />
        <el-table-column prop="type" label="类型" width="100">
          <template #default="{row}">
            <el-tag :type="typeTagType(row.type)">{{ typeText(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="url" label="URL/路由" />
        <el-table-column prop="sortOrder" label="排序" width="80" />
      </el-table>
    </div>

    <!-- 角色编辑对话框 -->
    <el-dialog v-model="roleDialogVisible" :title="editingRoleId ? '编辑角色' : '新增角色'" width="500px">
      <el-form :model="roleForm" label-width="100px">
        <el-form-item label="角色名称" required>
          <el-input v-model="roleForm.name" placeholder="请输入角色名称" />
        </el-form-item>
        <el-form-item label="角色编码" required>
          <el-input v-model="roleForm.code" placeholder="请输入角色编码" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="roleForm.description" type="textarea" placeholder="请输入描述" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roleDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleRoleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 权限分配对话框 -->
    <el-dialog v-model="permissionDialogVisible" title="分配权限" width="600px" @opened="handlePermissionDialogOpened">
      <p style="margin-bottom: 16px;">为角色 <strong>{{ currentRole?.name }}</strong> 分配权限：</p>
      <el-tree
        ref="treeRef"
        :data="permissionTree"
        :props="{ label: 'name', children: 'children' }"
        show-checkbox
        node-key="id"
      />
      <template #footer>
        <el-button @click="permissionDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handlePermissionSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '@/utils/http'

interface Role {
  id: number
  name: string
  code: string
  description: string
  status: number
}

interface Permission {
  id: number
  name: string
  code: string
  type: number
  url: string
  parentId: number
  sortOrder: number
  children?: Permission[]
}

const roleList = ref<Role[]>([])
const permissionList = ref<Permission[]>([])
const permissionTree = ref<Permission[]>([])
const loadingRoles = ref(false)
const loadingPermissions = ref(false)
const roleDialogVisible = ref(false)
const permissionDialogVisible = ref(false)
const submitting = ref(false)
const editingRoleId = ref<number | null>(null)
const currentRole = ref<Role | null>(null)
const checkedKeys = ref<number[]>([])
const treeRef = ref<any>(null)
const roleForm = reactive({ name: '', code: '', description: '' })

async function fetchRoles() {
  loadingRoles.value = true
  try {
    const res = await http.get('/admin/roles')
    roleList.value = res.data?.records || res.data?.list || res.data || []
  } catch { ElMessage.error('获取角色列表失败') } finally { loadingRoles.value = false }
}

async function fetchPermissions() {
  loadingPermissions.value = true
  try {
    const res = await http.get('/admin/permissions')
    permissionList.value = res.data?.records || res.data?.list || res.data || []
    permissionTree.value = buildTree(permissionList.value)
  } catch { ElMessage.error('获取权限列表失败') } finally { loadingPermissions.value = false }
}

function buildTree(list: Permission[]): Permission[] {
  const map = new Map<number, Permission>()
  const roots: Permission[] = []
  list.forEach(item => { map.set(item.id, { ...item, children: [] }) })
  list.forEach(item => {
    const node = map.get(item.id)!
    if (item.parentId && map.has(item.parentId)) {
      map.get(item.parentId)!.children!.push(node)
    } else {
      roots.push(node)
    }
  })
  return roots
}

function showRoleDialog(role?: Role) {
  if (role) {
    editingRoleId.value = role.id
    roleForm.name = role.name
    roleForm.code = role.code
    roleForm.description = role.description
  } else {
    editingRoleId.value = null
    roleForm.name = ''
    roleForm.code = ''
    roleForm.description = ''
  }
  roleDialogVisible.value = true
}

async function handleRoleSubmit() {
  if (!roleForm.name || !roleForm.code) {
    ElMessage.warning('请填写角色名称和编码')
    return
  }
  submitting.value = true
  try {
    if (editingRoleId.value) {
      await http.put(`/admin/roles/${editingRoleId.value}`, roleForm)
      ElMessage.success('更新成功')
    } else {
      await http.post('/admin/roles', roleForm)
      ElMessage.success('创建成功')
    }
    roleDialogVisible.value = false
    fetchRoles()
  } catch { ElMessage.error('操作失败') } finally { submitting.value = false }
}

async function handleDeleteRole(role: Role) {
  try {
    await ElMessageBox.confirm(`确定要删除角色 "${role.name}" 吗？`, '确认删除', { type: 'error' })
    await http.delete(`/admin/roles/${role.id}`)
    ElMessage.success('删除成功')
    fetchRoles()
  } catch { /* 用户取消 */ }
}

async function showPermissionDialog(role: Role) {
  currentRole.value = role
  let rolePermissionIds: number[] = []
  try {
    const res = await http.get(`/admin/roles/${role.id}/permissions`)
    rolePermissionIds = (res.data || []).map((p: any) => p.id || p)
  } catch { rolePermissionIds = [] }
  checkedKeys.value = rolePermissionIds
  permissionDialogVisible.value = true
  // setCheckedKeys 移至 el-dialog @opened 回调,确保树已完全渲染后再勾选,
  // 比 nextTick 更可靠(避免弹窗动画期间树未挂载完成)。
}

// 弹窗打开动画结束后再 setCheckedKeys,仅勾选叶子节点,
// 由 el-tree 的父子联动自动计算父节点的全选/半选状态。
function handlePermissionDialogOpened() {
  if (treeRef.value) {
    const leafKeys = filterLeafKeys(checkedKeys.value)
    treeRef.value.setCheckedKeys(leafKeys)
  }
}

// 从给定权限 ID 中过滤出叶子节点 ID(即在权限树中没有子节点的节点)。
// 仅勾选叶子可避免父节点被直接勾选后破坏父子联动。
function filterLeafKeys(ids: number[]): number[] {
  const idSet = new Set(ids)
  const leafIds: number[] = []
  const walk = (nodes: Permission[]) => {
    for (const node of nodes) {
      const children = node.children || []
      if (children.length === 0) {
        if (idSet.has(node.id)) leafIds.push(node.id)
      } else {
        walk(children)
      }
    }
  }
  walk(permissionTree.value)
  return leafIds
}

async function handlePermissionSubmit() {
  if (!currentRole.value || !treeRef.value) return
  submitting.value = true
  try {
    const checked = treeRef.value.getCheckedKeys()
    const halfCheckedKeys = treeRef.value.getHalfCheckedKeys()
    await http.put(`/admin/roles/${currentRole.value.id}/permissions`, { permissionIds: [...checked, ...halfCheckedKeys] })
    ElMessage.success('权限分配成功')
    permissionDialogVisible.value = false
  } catch { ElMessage.error('权限分配失败') } finally { submitting.value = false }
}

function typeText(type: number) {
  const map: Record<number, string> = { 1: '菜单', 2: '按钮', 3: '接口' }
  return map[type] || '未知'
}

function typeTagType(type: number) {
  const map: Record<number, string> = { 1: 'success', 2: 'warning', 3: 'info' }
  return map[type] || 'info'
}

onMounted(() => {
  fetchRoles()
  fetchPermissions()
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
