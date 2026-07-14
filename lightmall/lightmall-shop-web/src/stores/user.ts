import { defineStore } from 'pinia'
import http from '@/utils/http'

interface ShopUserInfo {
  userId: number
  nickname: string
  avatar: string
  phone: string
}

interface ShopLoginResult {
  accessToken: string
  userInfo: ShopUserInfo
}

interface UserState {
  userId: number | null
  nickname: string
  avatar: string
  phone: string
  token: string | null
}

export const useUserStore = defineStore('user', {
  state: (): UserState => ({
    userId: null,
    nickname: '',
    avatar: '',
    phone: '',
    token: localStorage.getItem('shopToken'),
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
  },

  actions: {
    async loginByPassword(phone: string, password: string) {
      const res = await http.post('/user/login/password', { phone, password })
      this.setLoginData(res.data)
    },

    async fetchUserInfo() {
      const res = await http.get('/user/info')
      const u = res.data
      this.userId = u.userId
      this.nickname = u.nickname
      this.avatar = u.avatar
      this.phone = u.phone
    },

    setLoginData(data: ShopLoginResult) {
      this.token = data.accessToken
      this.userId = data.userInfo.userId
      this.nickname = data.userInfo.nickname
      this.avatar = data.userInfo.avatar
      this.phone = data.userInfo.phone
      localStorage.setItem('shopToken', data.accessToken)
    },

    async logout() {
      try { await http.post('/user/logout') } catch {}
      // 先清 localStorage,再 $reset;内置 $reset 会从 localStorage 重新读取 token
      localStorage.removeItem('shopToken')
      this.$reset()
    },
  },
})
