<template>
  <div class="page">
    <h3>数据大盘</h3>
    <el-row :gutter="16">
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="今日订单" :value="stats.todayOrders" />
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="今日营收" :value="stats.todayRevenue" :precision="2"><template #prefix>¥</template></el-statistic>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="用户总数" :value="stats.totalUsers" />
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="商品总数" :value="stats.totalProducts" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import http from '@/utils/http'

const stats = reactive({ todayOrders: 0, todayRevenue: 0, totalUsers: 0, totalProducts: 0 })

// 格式化本地日期为 YYYY-MM-DD HH:mm:ss,避免 toISOString() 转成 UTC 导致时区错乱
function formatLocalDateTime(d: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

onMounted(async () => {
  const today = new Date()
  today.setHours(0, 0, 0, 0) // 本地今日 0 点
  const todayStr = formatLocalDateTime(today)

  // 三个统计请求互不依赖,用 Promise.allSettled 并行拉取,互不影响
  const [usersRes, productsRes, ordersRes] = await Promise.allSettled([
    http.get('/admin/users', { params: { page: 1, size: 1 } }),
    // 后端商品管理为 /admin/product/list,返回 PageResult(total 在其中)
    http.get('/admin/product/list', { params: { page: 1, size: 1 } }),
    // 后端已新增 /order/admin/list(管理员全局订单列表),size 上限 100(@Max)。
    http.get('/order/admin/list', { params: { page: 1, size: 100, startDate: todayStr } }),
  ])

  if (usersRes.status === 'fulfilled') {
    stats.totalUsers = usersRes.value.data?.total || 0
  } else {
    ElMessage.error('获取用户统计失败')
  }

  if (productsRes.status === 'fulfilled') {
    stats.totalProducts = productsRes.value.data?.total || 0
  } else {
    ElMessage.error('获取商品统计失败')
  }

  if (ordersRes.status === 'fulfilled') {
    const orders = ordersRes.value.data?.records || []
    // 按 createTime 过滤今日订单(本地时区)
    const todayOrders = orders.filter((order: any) => new Date(order.createTime) >= today)
    stats.todayOrders = todayOrders.length
    stats.todayRevenue = todayOrders.reduce((sum: number, order: any) => sum + (order.payAmount || 0), 0) / 100
  } else {
    ElMessage.error('获取订单统计失败')
  }
})
</script>

<style scoped>
.page {
  background: #fff;
  border-radius: 8px;
  padding: 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, .08);
}
h3 {
  font-size: 20px;
  margin-bottom: 20px;
}
</style>
