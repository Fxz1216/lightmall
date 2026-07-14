<template>
  <div class="user-center">
    <h2>个人中心</h2>
    <el-row :gutter="24" v-loading="loading">
      <el-col :span="8">
        <el-card shadow="never">
          <div class="user-profile">
            <el-avatar :src="userStore.avatar" :size="80" />
            <h3>{{ userStore.nickname }}</h3>
            <el-tag>{{ userStore.levelName }}</el-tag>
            <p class="points">积分: {{ userStore.points }}</p>
          </div>
        </el-card>
      </el-col>
      <el-col :span="16">
        <el-card shadow="never" header="个人信息">
          <el-form :model="form" label-width="80px">
            <el-form-item label="昵称">
              <el-input v-model="form.nickname" />
            </el-form-item>
            <el-form-item label="头像">
              <el-input v-model="form.avatar" />
            </el-form-item>
            <el-form-item label="性别">
              <el-radio-group v-model="form.gender">
                <el-radio :value="1">男</el-radio>
                <el-radio :value="2">女</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="save">保存</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import http from '@/utils/http'

const userStore = useUserStore()
const loading = ref(true)
const saving = ref(false)
const form = reactive({ nickname: '', avatar: '', gender: 0 })

onMounted(async () => {
  try {
    await userStore.fetchUserInfo()
    form.nickname = userStore.nickname
    form.avatar = userStore.avatar
    form.gender = userStore.gender
  } catch {
    ElMessage.error('加载用户信息失败')
  } finally {
    loading.value = false
  }
})

async function save() {
  saving.value = true
  try {
    await http.put('/user/info', form)
    ElMessage.success('保存成功')
  } catch {} finally { saving.value = false }
}
</script>

<style scoped lang="scss">
.user-center { background:#fff; border-radius:8px; padding:24px; box-shadow:var(--shadow); h2{ margin-bottom:20px; } }
.user-profile { display:flex; flex-direction:column; align-items:center; gap:12px; .points{ color:var(--primary); font-weight:500; } }
</style>
