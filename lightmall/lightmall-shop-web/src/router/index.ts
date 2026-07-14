import { createRouter, createWebHistory } from 'vue-router'
import { defineComponent, h } from 'vue'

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
      component: () => import('@/layouts/ShopLayout.vue'),
      redirect: '/products',
      children: [
        { path: 'products', name: 'products', meta: { title: '商品管理' }, component: () => import('@/views/product/ProductList.vue') },
        { path: 'orders', name: 'orders', meta: { title: '订单管理' }, component: () => import('@/views/order/OrderList.vue') },
        { path: 'data', name: 'data', meta: { title: '数据看板' }, component: () => import('@/views/data/Dashboard.vue') },
      ],
    },
    { path: '/login', name: 'login', meta: { title: '商家登录' }, component: () => import('@/views/LoginPage.vue') },
    { path: '/:pathMatch(.*)*', name: 'not-found', meta: { title: '页面不存在' }, component: NotFound },
  ],
  scrollBehavior(_to, _from, savedPosition) {
    return savedPosition || { top: 0 }
  },
})

router.beforeEach((to, _from, next) => {
  document.title = 'LightMall商家后台 - ' + ((to.meta.title as string) || '')
  // 以 localStorage 为登录态判定来源,确保 clearAuth 清除后守卫立即生效,
  // 避免 store 状态未及时同步导致与登录页之间死循环
  const token = localStorage.getItem('shopToken')
  if (to.name === 'login') {
    if (token) next({ path: '/' })
    else next()
  } else {
    if (!token) next({ name: 'login', query: { redirect: to.fullPath } })
    else next()
  }
})

declare module 'vue-router' {
  interface RouteMeta {
    title?: string
  }
}

export default router
