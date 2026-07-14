import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

const http = axios.create({
  baseURL: '/api/v1',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
})

// 请求拦截器: 自动带 Token
http.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('accessToken')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// ===== Token 刷新机制 =====
let isRefreshing = false
let pendingQueue: Array<(token: string | null) => void> = []

function clearAuth() {
  localStorage.removeItem('accessToken')
  localStorage.removeItem('refreshToken')
}

function redirectToLogin() {
  const current = router.currentRoute.value
  if (current.name !== 'login') {
    router.push({ name: 'login', query: { redirect: current.fullPath } })
  }
}

// 用原生 axios 调刷新接口,避免触发 http 自身拦截器造成循环
async function refreshAccessToken(): Promise<string | null> {
  const refreshToken = localStorage.getItem('refreshToken')
  if (!refreshToken) return null
  try {
    const res = await axios.post('/api/v1/user/token/refresh', { refreshToken })
    const data = res.data?.data || {}
    const newAccessToken = data.accessToken
    if (!newAccessToken) return null
    localStorage.setItem('accessToken', newAccessToken)
    if (data.refreshToken) localStorage.setItem('refreshToken', data.refreshToken)
    return newAccessToken
  } catch {
    return null
  }
}

// 响应拦截器: 统一错误处理
http.interceptors.response.use(
  (response) => {
    const res = response.data
    // 非标准 JSON 响应(如文件下载、纯字符串)直接返回原始 response
    if (typeof res !== 'object' || res === null || !('code' in res)) {
      return response
    }
    if (res.code !== 200) {
      ElMessage.error(res.message || '请求失败')
      // 业务码 401:后端明确拒绝鉴权(非 token 过期),直接清理跳登录
      if (res.code === 401) {
        clearAuth()
        redirectToLogin()
      }
      return Promise.reject(new Error(res.message))
    }
    return res
  },
  async (error: AxiosError) => {
    const status = error.response?.status
    const originalRequest = error.config as InternalAxiosRequestConfig & { _retry?: boolean }

    // HTTP 401:尝试用 refreshToken 刷新后重试一次
    if (status === 401 && originalRequest && !originalRequest._retry) {
      if (isRefreshing) {
        // 正在刷新,排队等待新 token
        return new Promise((resolve, reject) => {
          pendingQueue.push((token) => {
            if (!token) {
              reject(error)
              return
            }
            originalRequest._retry = true
            originalRequest.headers!.Authorization = `Bearer ${token}`
            resolve(http(originalRequest))
          })
        })
      }
      isRefreshing = true
      originalRequest._retry = true
      try {
        const newToken = await refreshAccessToken()
        pendingQueue.forEach((cb) => cb(newToken))
        pendingQueue = []
        if (!newToken) {
          clearAuth()
          redirectToLogin()
          ElMessage.error('登录已过期,请重新登录')
          return Promise.reject(error)
        }
        originalRequest.headers!.Authorization = `Bearer ${newToken}`
        return http(originalRequest)
      } catch (e) {
        pendingQueue.forEach((cb) => cb(null))
        pendingQueue = []
        clearAuth()
        redirectToLogin()
        return Promise.reject(e)
      } finally {
        isRefreshing = false
      }
    }

    // 其他错误差异化提示
    if (status === 401) {
      // 已重试过仍 401,或没有 originalRequest
      clearAuth()
      redirectToLogin()
      ElMessage.error('登录已过期,请重新登录')
    } else if (status === 403) {
      ElMessage.error('无权限执行此操作')
    } else if (status === 400) {
      // 参数校验失败:显示后端返回的具体错误信息(如"receiverPhone:手机号格式不正确")
      ElMessage.error((error.response?.data as any)?.message || '请求参数有误')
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
