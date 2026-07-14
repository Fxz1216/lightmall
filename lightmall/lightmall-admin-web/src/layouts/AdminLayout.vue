<template>
  <el-container class="admin-layout">
    <el-aside width="220px" class="sider">
      <div class="logo">LightMall 运营</div>
      <el-menu :default-active="activeMenu" router background-color="#001529" text-color="#ffffff80" active-text-color="#fff">
        <el-menu-item index="/dashboard"><el-icon><Odometer /></el-icon> 数据大盘</el-menu-item>
        <el-menu-item index="/users"><el-icon><User /></el-icon> 用户管理</el-menu-item>
        <el-menu-item index="/shops"><el-icon><Shop /></el-icon> 商家管理</el-menu-item>
        <el-menu-item index="/activities"><el-icon><Calendar /></el-icon> 活动管理</el-menu-item>
        <el-menu-item index="/products"><el-icon><Goods /></el-icon> 商品审核</el-menu-item>
        <el-menu-item index="/rbac"><el-icon><Lock /></el-icon> 权限管理</el-menu-item>
        <el-menu-item index="/config"><el-icon><Setting /></el-icon> 配置中心</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header"><span>运营总后台</span><el-button text @click="logout">退出</el-button></el-header>
      <el-main class="main"><router-view /></el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Odometer, User, Shop, Calendar, Goods, Lock, Setting } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const activeMenu = computed(() => route.path)
async function logout() {
  // 走 store:通知后端 token 黑名单 + 清理 store 状态 + 清 localStorage
  await userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.admin-layout{height:100vh}.sider{background:#001529}.logo{height:64px;display:flex;align-items:center;justify-content:center;color:#fff;font-size:18px;font-weight:700;border-bottom:1px solid #ffffff10}
.header{background:#fff;display:flex;justify-content:space-between;align-items:center;box-shadow:0 1px 4px rgba(0,0,0,.08);padding:0 24px}
.main{background:#f0f2f5;padding:24px}
</style>
