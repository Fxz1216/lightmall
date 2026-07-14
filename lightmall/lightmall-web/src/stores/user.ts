import { defineStore } from 'pinia'
import http from '@/utils/http'

interface UserInfo {
  userId: number
  nickname: string
  avatar: string
  gender: number
  points: number
  level: number
}

interface LoginResult {
  accessToken: string
  refreshToken: string
  userInfo: UserInfo
}

interface UserState {
  userId: number | null
  nickname: string
  avatar: string
  gender: number
  points: number
  level: number
  token: string | null
  refreshToken: string | null
}

export const useUserStore = defineStore('user', {
  state: (): UserState => ({
    userId: null,
    nickname: '',
    avatar: '',
    gender: 0,
    points: 0,
    level: 0,
    token: localStorage.getItem('accessToken'),
    refreshToken: localStorage.getItem('refreshToken'),
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
    levelName: (state) => ['普通', '银卡', '金卡', '钻石'][state.level] || '普通',
  },

  actions: {
    async loginByPassword(phone: string, password: string) {
      const res = await http.post('/user/login/password', { phone, password })
      this.setLoginData(res.data)
    },

    async loginBySms(phone: string, smsCode: string) {
      const res = await http.post('/user/login/sms', { phone, smsCode })
      this.setLoginData(res.data)
    },

    async fetchUserInfo() {
      const res = await http.get('/user/info')
      const u = res.data
      this.userId = u.userId
      this.nickname = u.nickname
      this.avatar = u.avatar
      this.gender = u.gender || 0
      this.points = u.points
      this.level = u.level
    },

    setLoginData(data: LoginResult) {
      this.token = data.accessToken
      this.refreshToken = data.refreshToken
      this.userId = data.userInfo.userId
      this.nickname = data.userInfo.nickname
      this.avatar = data.userInfo.avatar
      this.gender = data.userInfo.gender || 0
      this.points = data.userInfo.points
      this.level = data.userInfo.level
      localStorage.setItem('accessToken', data.accessToken)
      localStorage.setItem('refreshToken', data.refreshToken)
    },

    async logout() {
      try { await http.post('/user/logout') } catch {}
      // 先清除本地存储,再重置状态,避免重置后仍读取到旧 token
      localStorage.removeItem('accessToken')
      localStorage.removeItem('refreshToken')
      this.resetState()
    },

    // 自定义重置方法,避免与 Pinia 内置 $reset 冲突
    resetState() {
      this.userId = null
      this.nickname = ''
      this.avatar = ''
      this.gender = 0
      this.points = 0
      this.level = 0
      this.token = null
      this.refreshToken = null
    },
  },
})
