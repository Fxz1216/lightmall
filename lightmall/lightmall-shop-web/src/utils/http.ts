import axios, { type AxiosError } from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

const http = axios.create({
  baseURL: '/api/v1',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
})

http.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('shopToken')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (e) => Promise.reject(e)
)

function clearAuth() {
  localStorage.removeItem('shopToken')
  // 同步清空 user store,避免路由守卫仍认为已登录导致死循环
  // 动态 import 规避 http→router→stores 循环依赖(Vite ESM 不支持 require)
  import('@/stores/user').then((m) => m.useUserStore().$reset()).catch(() => {})
}

function redirectToLogin() {
  const current = router.currentRoute.value
  if (current.name !== 'login') {
    router.push({ name: 'login', query: { redirect: current.fullPath } })
  }
}

http.interceptors.response.use(
  (response) => {
    const res = response.data
    if (typeof res !== 'object' || res === null || !('code' in res)) {
      return response
    }
    if (res.code !== 200) {
      ElMessage.error(res.message || '请求失败')
      if (res.code === 401) {
        clearAuth()
        redirectToLogin()
      }
      return Promise.reject(new Error(res.message))
    }
    return res
  },
  (error: AxiosError) => {
    const status = error.response?.status
    if (status === 401) {
      // 登录接口本身 401 表示凭据错误,不应清登录态也不应跳转
      const isLoginReq = error.config?.url?.includes('/user/login')
      if (isLoginReq) {
        ElMessage.error('手机号或密码错误')
      } else {
        clearAuth()
        redirectToLogin()
        ElMessage.error('登录已过期,请重新登录')
      }
    } else if (status === 403) {
      ElMessage.error('无权限执行此操作')
    } else if (status === 404) {
      ElMessage.error('请求的资源不存在')
    } else if (status && status >= 500) {
      ElMessage.error('服务器异常,请稍后重试')
    } else if (error.code === 'ECONNABORTED') {
      ElMessage.error('请求超时,请检查网络')
    } else if (!error.response) {
      ElMessage.error('网络异常,请检查网络连接')
    } else {
      ElMessage.error(`请求失败(${status})`)
    }
    return Promise.reject(error)
  }
)

export default http
