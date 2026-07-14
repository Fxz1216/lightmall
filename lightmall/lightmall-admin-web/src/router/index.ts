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
      path: '/', component: () => import('@/layouts/AdminLayout.vue'), redirect: '/dashboard', children: [
        { path: 'dashboard', name: 'dashboard', meta: { title: '数据大盘' }, component: () => import('@/views/dashboard/Dashboard.vue') },
        { path: 'users', name: 'users', meta: { title: '用户管理' }, component: () => import('@/views/user/UserList.vue') },
        { path: 'shops', name: 'shops', meta: { title: '商家管理' }, component: () => import('@/views/shop/ShopList.vue') },
        { path: 'activities', name: 'activities', meta: { title: '活动管理' }, component: () => import('@/views/activity/ActivityList.vue') },
        { path: 'products', name: 'product-audit', meta: { title: '商品审核' }, component: () => import('@/views/product/ProductAudit.vue') },
        { path: 'rbac', name: 'rbac', meta: { title: '权限管理' }, component: () => import('@/views/rbac/RbacPage.vue') },
        { path: 'config', name: 'config', meta: { title: '配置中心' }, component: () => import('@/views/config/ConfigPage.vue') },
      ],
    },
    { path: '/login', name: 'login', meta: { title: '管理员登录' }, component: () => import('@/views/LoginPage.vue') },
    { path: '/:pathMatch(.*)*', name: 'not-found', meta: { title: '页面不存在' }, component: NotFound },
  ],
  scrollBehavior(_to, _from, savedPosition) {
    return savedPosition || { top: 0 }
  },
})

router.beforeEach((to, _from, next) => {
  document.title = 'LightMall运营后台 - ' + ((to.meta.title as string) || '')
  // 通过 pinia store 判断登录态(避免直接读 localStorage)
  const userStore = useUserStore()
  if (to.name === 'login') {
    // 已登录访问登录页,直接回首页
    if (userStore.isLoggedIn) next({ path: '/' })
    else next()
  } else {
    // 未登录跳登录页,并带 redirect
    if (!userStore.isLoggedIn) next({ name: 'login', query: { redirect: to.fullPath } })
    else next()
  }
})

declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    roles?: string[]
    permissions?: string[]
    keepAlive?: boolean
  }
}

export default router
