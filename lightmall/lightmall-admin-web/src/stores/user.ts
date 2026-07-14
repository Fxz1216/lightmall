import { defineStore } from 'pinia'
import http from '@/utils/http'

interface AdminUserInfo {
  userId: number
  username: string
  realName: string
  nickname: string
  avatar: string
}

interface AdminLoginResult {
  accessToken: string
  userInfo: AdminUserInfo
}

interface UserState {
  userId: number | null
  username: string
  realName: string
  avatar: string
  token: string | null
}

export const useUserStore = defineStore('user', {
  state: (): UserState => ({
    userId: null,
    username: '',
    realName: '',
    avatar: '',
    token: localStorage.getItem('adminToken'),
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
    displayName: (state) => state.realName || state.username || '管理员',
  },

  actions: {
    async loginByUsername(username: string, password: string) {
      const res = await http.post('/admin/login', { username, password })
      this.setLoginData(res.data)
    },

    async fetchUserInfo() {
      // admin 登录接口已返回 userInfo,暂无单独查询接口
    },

    setLoginData(data: AdminLoginResult) {
      this.token = data.accessToken
      this.userId = data.userInfo.userId
      this.username = data.userInfo.username
      this.realName = data.userInfo.realName
      this.avatar = data.userInfo.avatar
      localStorage.setItem('adminToken', data.accessToken)
    },

    async logout() {
      // admin 暂无独立 logout 接口,仅清理本地状态
      this.$reset()
      localStorage.removeItem('adminToken')
    },

    $reset() {
      this.userId = null
      this.username = ''
      this.realName = ''
      this.avatar = ''
      this.token = null
    },
  },
})
