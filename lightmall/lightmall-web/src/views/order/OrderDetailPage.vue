<template>
  <div class="order-detail">
    <h2>订单详情</h2>
    <el-card shadow="never" v-if="order" v-loading="loading">
      <div class="order-header">
        <span>订单号: {{ order.orderNo }}</span>
        <el-tag>{{ ORDER_STATUS_TEXT[order.status] || order.statusText || '未知' }}</el-tag>
      </div>
      <el-divider />
      <div v-for="item in (order.items || [])" :key="item.id" class="item-row">
        <img :src="item.skuImage || 'data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22200%22 height=%22200%22%3E%3Crect fill=%22%23f0f0f0%22 width=%22200%22 height=%22200%22/%3E%3Ctext x=%2250%25%22 y=%2250%25%22 dy=%22.3em%22 fill=%22%23bfbfbf%22 text-anchor=%22middle%22%3ENoImg%3C/text%3E%3C/svg%3E'" width="80" height="80" />
        <div class="item-info">
          <p>{{ item.spuName }}</p>
          <p class="spec">{{ item.skuSpec }}</p>
        </div>
        <div class="item-price">¥{{ ((item.unitPrice || 0) / 100).toFixed(2) }} x {{ item.quantity }}</div>
      </div>
      <el-divider />
      <div class="amount-summary">
        <div>商品总额: ¥{{ ((order.totalAmount || 0) / 100).toFixed(2) }}</div>
        <div>运费: ¥{{ ((order.freightAmount || 0) / 100).toFixed(2) }}</div>
        <div class="total">实付: ¥{{ ((order.payAmount || 0) / 100).toFixed(2) }}</div>
      </div>
    </el-card>
    <el-empty v-else description="订单不存在" />
  </div>
</template>

<script setup lang="ts">
import { watch, ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '@/utils/http'

const route = useRoute()
const loading = ref(true)
const order = ref<any>(null)
// 前端订单状态映射,避免依赖后端 statusText 字段
const ORDER_STATUS_TEXT: Record<number, string> = { 0: '待支付', 1: '待发货', 2: '待收货', 3: '已完成', 4: '已关闭', 5: '售后中' }

onMounted(async () => {
  try {
    const res = await http.get(`/order/${route.params.orderNo}`)
    order.value = res.data
  } catch {} finally { loading.value = false }
})

// 重新加载数据当路由参数变化时
watch(() => route.params.orderNo, async (newVal) => {
  if (newVal) {
    // 切换订单时先清空旧数据,避免展示上一个订单的信息
    order.value = null
    loading.value = true
    try {
      const res = await http.get(`/order/${newVal}`)
      order.value = res.data
    } catch { ElMessage.error('加载订单失败') } finally { loading.value = false }
  }
})
</script>

<style scoped lang="scss">
.order-detail { background:#fff; border-radius:8px; padding:24px; box-shadow:var(--shadow); h2{ margin-bottom:20px; } }
.order-header { display:flex; justify-content:space-between; align-items:center; }
.item-row { display:flex; align-items:center; gap:12px; padding:8px 0; img{ border-radius:6px; } .item-info{ flex:1; .spec{ color:#8c8c8c; font-size:12px; } } .item-price{ color:#f5222d; font-weight:500; } }
.amount-summary { text-align:right; div{ margin-bottom:4px; } .total{ font-size:18px; font-weight:700; color:#f5222d; } }
</style>
