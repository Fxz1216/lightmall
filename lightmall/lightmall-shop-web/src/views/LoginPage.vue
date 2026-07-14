<template>
  <div class="login-box">
    <el-card class="login-card">
      <h2>商家登录</h2>
      <el-form :model="form" :rules="rules" ref="formRef" size="large">
        <el-form-item prop="phone"><el-input v-model="form.phone" placeholder="手机号" /></el-form-item>
        <el-form-item prop="password"><el-input v-model="form.password" type="password" placeholder="密码" show-password @keyup.enter="login" /></el-form-item>
        <el-form-item><el-button type="primary" :loading="loading" style="width:100%" @click="login">登录</el-button></el-form-item>
      </el-form>
      <p class="hint" v-if="isDev">开发环境预填测试账号(商家身份校验待后端补齐)</p>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const loading = ref(false)
const formRef = ref<FormInstance>()
const isDev = import.meta.env.DEV

// 生产环境默认空,避免凭据泄露;开发环境预填测试账号
const form = reactive({
  phone: isDev ? '13800138000' : '',
  password: isDev ? 'Abc@123456' : '',
})
const rules: FormRules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' },
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

async function login() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  loading.value = true
  try {
    // 登录走 user store,同步 store 中的用户信息
    await userStore.loginByPassword(form.phone, form.password)
    ElMessage.success('登录成功')
    // 优先跳转到登录前被拦截的页面,无 redirect 时回首页
    const redirect = (route.query.redirect as string) || '/'
    router.push(redirect)
  } catch (e) {
    // 拦截器已统一弹错
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-box{display:flex;justify-content:center;align-items:center;min-height:100vh;background:linear-gradient(135deg,#1890ff20,#00152940)}
.login-card{width:400px;padding:32px;h2{text-align:center;margin-bottom:24px;color:#262626}}
.hint{text-align:center;color:#8c8c8c;font-size:13px;margin-top:16px}
</style>
