<template>
  <el-container class="front-layout">
    <!-- 顶部导航 -->
    <el-header class="header" height="64px">
      <div class="header-inner">
        <router-link to="/" class="logo">
          <span class="logo-icon">⚡</span>
          <span class="logo-text">LightMall</span>
        </router-link>

        <div class="search-bar">
          <el-input v-model="keyword" placeholder="搜索商品" size="large" clearable
            @keyup.enter="goSearch" class="search-input">
            <template #prefix><el-icon><Search /></el-icon></template>
            <template #append>
              <el-button type="primary" @click="goSearch">搜索</el-button>
            </template>
          </el-input>
        </div>

        <div class="header-actions">
          <router-link to="/seckill" class="seckill-link">
            <el-tag type="danger" effect="dark">限时秒杀</el-tag>
          </router-link>

          <router-link to="/cart" class="cart-link">
            <el-badge :value="cartStore.count" :hidden="!cartStore.count">
              <el-button color="#ffffff10" :icon="ShoppingCart" circle />
            </el-badge>
          </router-link>

          <template v-if="userStore.isLoggedIn">
            <el-dropdown @command="handleUserCmd">
              <span class="user-info">
                <el-avatar :src="userStore.avatar" :size="32" />
                <span class="nickname">{{ userStore.nickname }}</span>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="orders">我的订单</el-dropdown-item>
                  <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button type="primary" size="small" @click="$router.push('/login')">登录</el-button>
          </template>
        </div>
      </div>
    </el-header>

    <!-- 二级分类导航 -->
    <div class="category-nav">
      <div class="nav-inner">
        <span class="nav-item" :class="{ active: activeCat === 0 }" @click="goCategory(0)">全部</span>
        <span v-for="cat in categories" :key="cat.id" class="nav-item"
          :class="{ active: activeCat === cat.id }"
          @click="goCategory(cat.id)">{{ cat.name }}</span>
      </div>
    </div>

    <!-- 主体 -->
    <el-main class="main-content">
      <router-view />
    </el-main>

    <!-- 底部 -->
    <el-footer class="footer" height="60px">
      <div class="footer-inner">
        <span>© 2026 LightMall 高并发电商系统 - 长江大学 Web 程序设计课程设计</span>
      </div>
    </el-footer>
  </el-container>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ShoppingCart } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { useCartStore } from '@/stores/cart'
import http from '@/utils/http'
import { ElMessage } from 'element-plus'

const router = useRouter()
const userStore = useUserStore()
const cartStore = useCartStore()
const keyword = ref('')
const categories = ref<any[]>([])
const activeCat = ref(0)

onMounted(async () => {
  try {
    const res = await http.get('/category/tree')
    categories.value = res.data || []
  } catch {}
  if (userStore.isLoggedIn) {
    userStore.fetchUserInfo().catch(() => {})
    cartStore.fetchCount().catch(() => {})
  }
})

function goSearch() {
  if (keyword.value.trim()) {
    router.push({ name: 'search', query: { keyword: keyword.value.trim() } })
  }
}

function goCategory(id: number) {
  activeCat.value = id
  router.push({ name: 'search', query: id > 0 ? { categoryId: String(id) } : {} })
}

async function handleUserCmd(cmd: string) {
  if (cmd === 'orders') router.push('/order')
  else if (cmd === 'profile') router.push('/user')
  else if (cmd === 'logout') {
    // await 等待后端 logout 完成(含 token 黑名单)再提示与跳转
    await userStore.logout()
    ElMessage.success('已退出登录')
    router.push('/')
  }
}
</script>

<style scoped lang="scss">
.front-layout { min-height: 100vh; }
.header {
  background: #001529;
  .header-inner {
    max-width: 1400px; margin: 0 auto;
    display: flex; align-items: center; height: 64px; padding: 0 24px;
    .logo {
      display: flex; align-items: center; gap: 8px; color: #fff; font-size: 22px; font-weight: 700;
      .logo-icon { font-size: 28px; }
    }
    .search-bar { flex: 1; margin: 0 40px; max-width: 600px; }
    .header-actions {
      display: flex; align-items: center; gap: 20px;
      .seckill-link { text-decoration: none; }
      .cart-link .el-button { color: #fff; &:hover { background: #ffffff20 !important; } }
      .user-info {
        display: flex; align-items: center; gap: 8px; cursor: pointer; color: #fff;
        .nickname { max-width: 100px; overflow: hidden; text-overflow: ellipsis; }
      }
    }
  }
}
.category-nav {
  background: #fff; box-shadow: 0 2px 4px rgba(0,0,0,.06);
  .nav-inner {
    max-width: 1400px; margin: 0 auto; padding: 0 24px;
    display: flex; align-items: center; height: 44px; gap: 4px;
    .nav-item {
      padding: 6px 16px; border-radius: 6px; cursor: pointer; font-size: 14px; color: #595959;
      transition: all .2s;
      &:hover { color: var(--primary); background: #e6f7ff; }
      &.active { color: var(--primary); background: #e6f7ff; font-weight: 500; }
    }
  }
}
.main-content { max-width: 1400px; margin: 0 auto; width: 100%; padding: 24px; }
.footer {
  background: #001529; color: #ffffff80; font-size: 13px;
  .footer-inner { max-width: 1400px; margin: 0 auto; display: flex; justify-content: center; height: 60px; align-items: center; }
}
</style>
