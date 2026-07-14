import { defineStore } from 'pinia'
import http from '@/utils/http'

interface CartState {
  count: number
}

export const useCartStore = defineStore('cart', {
  state: (): CartState => ({ count: 0 }),

  actions: {
    async fetchCount() {
      try {
        const res = await http.get('/cart/list')
        this.count = res.data?.items?.length || 0
      } catch {
        this.count = 0
      }
    },

    async addToCart(skuId: number, quantity = 1): Promise<number> {
      const res = await http.post('/cart/add', { skuId, quantity })
      await this.fetchCount()
      // 后端返回购物车项 ID,供"立即购买"流程直接跳转结算
      return res.data
    },

    async removeFromCart(cartId: number) {
      await http.delete(`/cart/${cartId}`)
      await this.fetchCount()
    },
  },
})
