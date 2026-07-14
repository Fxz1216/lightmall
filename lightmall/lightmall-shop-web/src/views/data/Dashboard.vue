<template>
  <div class="dashboard">
    <h3>数据看板</h3>
    <el-row :gutter="16">
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="今日订单" :value="stats.todayOrders" />
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="今日营收" :value="stats.todayRevenue" :precision="2">
            <template #prefix>¥</template>
          </el-statistic>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="商品总数" :value="stats.totalProducts" />
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="总销量" :value="stats.totalSales" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { reactive, onMounted } from 'vue'
import http from '@/utils/http'

const stats = reactive({ todayOrders: 0, todayRevenue: 0, totalProducts: 0, totalSales: 0 })

// 格式化本地日期为 YYYY-MM-DD HH:mm:ss,避免 toISOString() 转成 UTC 导致时区错乱
function formatLocalDateTime(d: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

onMounted(async () => {
  const today = new Date()
  today.setHours(0, 0, 0, 0) // 本地今日 0 点
  const todayStr = formatLocalDateTime(today)

  // 商品统计(总数 + 第一页销量汇总)与订单统计互不依赖,用 Promise.allSettled 并行拉取
  const [productsRes, ordersRes] = await Promise.allSettled([
    http.get('/admin/product/list', { params: { page: 1, size: 100 } }),
    // 注意:后端 /shop/order/list 仅返回当前登录用户的订单(无店铺全局视图),
    // 且 OrderQueryDTO 不支持 startDate 过滤,size 上限 100(@Max)。
    http.get('/shop/order/list', { params: { page: 1, size: 100, startDate: todayStr } }),
  ])

  if (productsRes.status === 'fulfilled') {
    // 后端 PageQuery.size 上限 100(@Max),无法一次拉全量商品聚合销量。
    // 这里取第一页(最多 100 条)汇总,总销量为近似值。需精确统计需后端提供聚合接口。
    stats.totalProducts = productsRes.value.data?.total || 0
    const products = productsRes.value.data?.records || []
    stats.totalSales = products.reduce((sum: number, item: any) => sum + (item.totalSales || 0), 0)
  }
  // rejected 时 http 拦截器已统一弹错,此处不再重复提示

  if (ordersRes.status === 'fulfilled') {
    const orders = ordersRes.value.data?.records || []
    // 按 createTime 过滤今日订单(本地时区)
    const todayOrders = orders.filter((order: any) => new Date(order.createTime) >= today)
    stats.todayOrders = todayOrders.length
    stats.todayRevenue = todayOrders.reduce((sum: number, order: any) => sum + (order.payAmount || 0), 0) / 100
  }
})
</script>

<style scoped>
.dashboard {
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
