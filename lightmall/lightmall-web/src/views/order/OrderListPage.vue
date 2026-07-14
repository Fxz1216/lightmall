<template>
  <div class="order-page">
    <h2>我的订单</h2>
    <el-tabs v-model="status" @tab-change="handleTabChange">
      <el-tab-pane label="全部" name="" />
      <el-tab-pane label="待支付" name="0" />
      <el-tab-pane label="待发货" name="1" />
      <el-tab-pane label="待收货" name="2" />
      <el-tab-pane label="已完成" name="3" />
    </el-tabs>
    <div v-if="orders.length" v-loading="loading">
      <div v-for="o in orders" :key="o.orderNo" class="order-card">
        <div class="order-header">
          <span>订单号: {{ o.orderNo }}</span>
          <span class="order-status">{{ ORDER_STATUS_TEXT[o.status] || o.statusText || '未知' }}</span>
        </div>
        <div v-for="item in (o.items || [])" :key="item.id" class="order-item">
          <img :src="item.skuImage || 'data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22200%22 height=%22200%22%3E%3Crect fill=%22%23f0f0f0%22 width=%22200%22 height=%22200%22/%3E%3Ctext x=%2250%25%22 y=%2250%25%22 dy=%22.3em%22 fill=%22%23bfbfbf%22 text-anchor=%22middle%22%3ENoImg%3C/text%3E%3C/svg%3E'" width="60" height="60" />
          <div class="item-detail">
            <p>{{ item.spuName }}</p>
            <p class="spec">{{ item.skuSpec }}</p>
          </div>
          <div class="item-price">¥{{ ((item.unitPrice || 0) / 100).toFixed(2) }} x {{ item.quantity }}</div>
        </div>
        <div class="order-footer">
          <span>合计: <strong>¥{{ ((o.payAmount || 0) / 100).toFixed(2) }}</strong></span>
          <div>
            <el-button v-if="o.status === 0" type="primary" size="small" @click="$router.push(`/pay/${o.orderNo}`)">去支付</el-button>
            <el-button v-if="o.status === 0" size="small" @click="cancelOrder(o)">取消</el-button>
            <el-button v-if="o.status === 2" type="success" size="small" @click="confirmReceive(o)">确认收货</el-button>
            <el-button size="small" @click="$router.push(`/order/${o.orderNo}`)">详情</el-button>
          </div>
        </div>
      </div>
      <el-pagination v-if="total > 10" background layout="prev, pager, next" :total="total" :page-size="10" :current-page="page" @current-change="pageChange" />
    </div>
    <el-empty v-else description="暂无订单" />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '@/utils/http'

const loading = ref(false)
const status = ref('')
const orders = ref<any[]>([])
const total = ref(0)
const page = ref(1)
// 前端订单状态映射,避免依赖后端 statusText 字段
const ORDER_STATUS_TEXT: Record<number, string> = { 0: '待支付', 1: '待发货', 2: '待收货', 3: '已完成', 4: '已关闭', 5: '售后中' }

onMounted(() => fetchOrders())
async function fetchOrders() {
  loading.value = true
  try {
    const res = await http.get('/order/list', { params: { status: status.value || null, page: page.value, size: 10 } })
    orders.value = res.data?.records || []; total.value = res.data?.total || 0
  } catch {} finally { loading.value = false }
}
// 切换 Tab 时重置分页到第 1 页,避免停留在不存在的页码
function handleTabChange() {
  page.value = 1
  fetchOrders()
}
function pageChange(p: number) { page.value = p; fetchOrders() }
async function cancelOrder(o: any) {
  try {
    await ElMessageBox.confirm('确定取消该订单?', '提示', { type: 'warning' })
    await http.put(`/order/${o.orderNo}/cancel`)
    ElMessage.success('已取消'); fetchOrders()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error('操作失败')
  }
}
async function confirmReceive(o: any) {
  try {
    await ElMessageBox.confirm('确定已收到商品?', '提示', { type: 'info' })
    await http.put(`/order/${o.orderNo}/confirm`)
    ElMessage.success('已确认收货'); fetchOrders()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error('操作失败')
  }
}
</script>

<style scoped lang="scss">
.order-page { background:#fff; border-radius:8px; padding:24px; box-shadow:var(--shadow); h2{ margin-bottom:16px; } }
.order-card { border:1px solid #f0f0f0; border-radius:8px; margin-bottom:16px; padding:16px; }
.order-header { display:flex; justify-content:space-between; border-bottom:1px solid #f0f0f0; padding-bottom:12px; margin-bottom:12px; }
.order-status { color:var(--primary); font-weight:500; }
.order-item { display:flex; align-items:center; gap:12px; padding:8px 0; img{ border-radius:6px; } .item-detail{ flex:1; .spec{ color:#8c8c8c; font-size:12px; } } .item-price{ color:#f5222d; font-weight:500; } }
.order-footer { display:flex; justify-content:space-between; align-items:center; border-top:1px solid #f0f0f0; padding-top:12px; margin-top:12px; }
</style>
