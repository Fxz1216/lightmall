<template>
  <div class="login-page">
    <div class="login-card">
      <div class="card-header">
        <h2>LightMall 登录</h2>
        <p>高并发电商系统</p>
      </div>

      <el-tabs v-model="loginType" class="login-tabs">
        <el-tab-pane label="密码登录" name="password">
          <el-form :model="pwdForm" :rules="pwdRules" ref="pwdFormRef" size="large">
            <el-form-item prop="phone">
              <el-input v-model="pwdForm.phone" placeholder="手机号" prefix-icon="Phone" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input v-model="pwdForm.password" type="password" placeholder="密码"
                show-password prefix-icon="Lock" @keyup.enter="loginByPassword" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="loading" style="width:100%" @click="loginByPassword">登录</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="短信登录" name="sms">
          <el-form :model="smsForm" :rules="smsRules" ref="smsFormRef" size="large">
            <el-form-item prop="phone">
              <el-input v-model="smsForm.phone" placeholder="手机号" prefix-icon="Phone" />
            </el-form-item>
            <el-form-item prop="smsCode">
              <el-input v-model="smsForm.smsCode" placeholder="验证码" prefix-icon="Message" style="width: 60%">
                <template #append>
                  <el-button :disabled="codeTimer > 0" @click="sendSms" style="width: 130px">
                    {{ codeTimer > 0 ? `${codeTimer}s后重发` : '发送验证码' }}
                  </el-button>
                </template>
              </el-input>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="loading" style="width:100%" @click="loginBySms">登录</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>

      <div class="card-footer" v-if="isDev">
        <span>开发环境验证码: 123456</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import http from '@/utils/http'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const loginType = ref('password')
const loading = ref(false)
const codeTimer = ref(0)
const isDev = import.meta.env.DEV
// 短信倒计时定时器,组件卸载时清理,避免泄漏
let smsTimer: ReturnType<typeof setInterval> | null = null

onUnmounted(() => {
  if (smsTimer !== null) {
    clearInterval(smsTimer)
    smsTimer = null
  }
})

// 生产环境默认空,避免凭据泄露;开发环境预填测试账号
const pwdForm = reactive({
  phone: isDev ? '13800138000' : '',
  password: isDev ? 'Abc@123456' : '',
})
const pwdRules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' },
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

const smsForm = reactive({ phone: isDev ? '13800138000' : '', smsCode: '' })
const smsRules = {
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }],
  smsCode: [{ required: true, message: '请输入验证码', trigger: 'blur' }],
}

async function sendSms() {
  if (codeTimer.value > 0) return
  try {
    await http.post('/user/sms/send', { phone: smsForm.phone, scene: 'LOGIN' })
    ElMessage.success(isDev ? '验证码已发送(开发环境固定 123456)' : '验证码已发送')
    codeTimer.value = 60
    if (smsTimer !== null) clearInterval(smsTimer)
    smsTimer = setInterval(() => {
      codeTimer.value--
      if (codeTimer.value <= 0) {
        clearInterval(smsTimer!)
        smsTimer = null
      }
    }, 1000)
  } catch (e) {
    // 拦截器已统一弹错
  }
}

// 安全跳转:仅允许站内相对路径,防止 Open Redirect
function safeRedirect(): string {
  const redirect = route.query.redirect as string
  if (redirect && redirect.startsWith('/') && !redirect.startsWith('//')) return redirect
  return '/'
}

async function loginByPassword() {
  loading.value = true
  try {
    await userStore.loginByPassword(pwdForm.phone, pwdForm.password)
    ElMessage.success('登录成功')
    router.push(safeRedirect())
  } catch (e) {
    // 拦截器已统一弹错
  } finally { loading.value = false }
}

async function loginBySms() {
  loading.value = true
  try {
    await userStore.loginBySms(smsForm.phone, smsForm.smsCode)
    ElMessage.success('登录成功')
    router.push(safeRedirect())
  } catch (e) {
    // 拦截器已统一弹错
  } finally { loading.value = false }
}
</script>

<style scoped lang="scss">
.login-page {
  display: flex; justify-content: center; align-items: center; min-height: 100vh;
  background: linear-gradient(135deg, #1890ff20 0%, #00152940 100%);
}
.login-card {
  width: 420px; padding: 40px; background: #fff; border-radius: 12px; box-shadow: 0 8px 24px rgba(0,0,0,.12);
  .card-header {
    text-align: center; margin-bottom: 32px;
    h2 { font-size: 24px; color: #262626; margin-bottom: 8px; }
    p { font-size: 14px; color: #8c8c8c; }
  }
  .login-tabs { :deep(.el-tabs__header) { margin-bottom: 8px; } }
  .card-footer { text-align: center; margin-top: 16px; color: #8c8c8c; font-size: 13px; }
}
</style>
