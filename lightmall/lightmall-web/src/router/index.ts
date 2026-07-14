import { createRouter, createWebHistory } from 'vue-router'
import { defineComponent, h } from 'vue'
import { useUserStore } from '@/stores/user'

// 404 兜底组件(内联,避免新增文件)
const NotFound = defineComponent({
  name: 'NotFound',
  setup() {
    return () =>
      h('div', { style: 'display:flex;flex-direction:column;align-items:center;justify-content:center;min-height:60vh;padding:40px;' }, [
        h('h1', { style: 'font-size:72px;color:#1890ff;margin:0' }, '404'),
        h('p', { style: 'color:#8c8c8c;margin:8px 0 24px' }, '页面不存在'),
        h('a', { href: '/', style: 'color:#1890ff' }, '返回首页'),
      ])
  },
})

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      component: () => import('@/components/layout/FrontLayout.vue'),
      children: [
        { path: '', name: 'home', meta: { title: '首页' }, component: () => import('@/views/home/HomePage.vue') },
        { path: 'search', name: 'search', meta: { title: '商品搜索' }, component: () => import('@/views/product/SearchPage.vue') },
        { path: 'product/:id', name: 'product-detail', meta: { title: '商品详情' }, component: () => import('@/views/product/DetailPage.vue') },
        { path: 'cart', name: 'cart', meta: { title: '购物车' }, component: () => import('@/views/cart/CartPage.vue') },
        { path: 'checkout', name: 'checkout', meta: { title: '结算', auth: true }, component: () => import('@/views/order/CheckoutPage.vue') },
        { path: 'pay/:orderNo', name: 'pay', meta: { title: '支付', auth: true }, component: () => import('@/views/payment/PayPage.vue') },
        { path: 'order', name: 'order-list', meta: { title: '我的订单', auth: true }, component: () => import('@/views/order/OrderListPage.vue') },
        { path: 'order/:orderNo', name: 'order-detail', meta: { title: '订单详情', auth: true }, component: () => import('@/views/order/OrderDetailPage.vue') },
        { path: 'user', name: 'user-center', meta: { title: '个人中心', auth: true }, component: () => import('@/views/user/UserCenter.vue') },
        { path: 'seckill', name: 'seckill', meta: { title: '限时秒杀' }, component: () => import('@/views/seckill/SeckillPage.vue') },
        { path: 'seckill/:id', name: 'seckill-detail', meta: { title: '秒杀详情', auth: true }, component: () => import('@/views/seckill/SeckillDetailPage.vue') },
      ],
    },
    {
      path: '/login',
      name: 'login',
      meta: { title: '登录' },
      component: () => import('@/views/user/LoginPage.vue'),
    },
    { path: '/:pathMatch(.*)*', name: 'not-found', meta: { title: '页面不存在' }, component: NotFound },
  ],
  // 切换路由回顶部
  scrollBehavior(_to, _from, savedPosition) {
    return savedPosition || { top: 0 }
  },
})

// 路由守卫: 需要登录的页面自动跳转
router.beforeEach((to, _from, next) => {
  document.title = (to.meta.title as string) || 'LightMall'
  // 通过 pinia store 判断登录态(避免直接读 localStorage 导致逻辑分散)
  const userStore = useUserStore()
  if (to.meta.auth && !userStore.isLoggedIn) {
    next({ name: 'login', query: { redirect: to.fullPath } })
  } else if (to.name === 'login' && userStore.isLoggedIn) {
    // 已登录访问登录页,直接回首页
    next({ path: '/' })
  } else {
    next()
  }
})

// 路由元信息类型扩展
declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    auth?: boolean
  }
}

export default router
