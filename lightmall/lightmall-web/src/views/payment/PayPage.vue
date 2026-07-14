<template>
  <div class="pay-page">
    <h2>支付订单</h2>
    <el-card shadow="never" class="pay-card" v-if="orderInfo">
      <div class="order-amount">
        <span>应付金额</span>
        <span class="amount">¥{{ ((orderInfo.payAmount || 0) / 100).toFixed(2) }}</span>
      </div>
      <el-divider />
      <div class="pay-methods">
        <el-radio-group v-model="payMethod">
          <el-radio-button :value="1" size="large">微信支付</el-radio-button>
          <el-radio-button :value="2" size="large">支付宝</el-radio-button>
        </el-radio-group>
      </div>
      <el-button type="danger" size="large" :loading="paying" class="pay-btn" @click="doPay">
        确认支付 ¥{{ ((orderInfo.payAmount || 0) / 100).toFixed(2) }}
      </el-button>
      <p class="hint">倒计时: {{ formatTime(countdown) }} 后订单自动取消</p>
    </el-card>
    <el-empty v-else description="订单加载失败" />
  </div>
</template>

<script setup lang="ts">
import { watch, ref, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '@/utils/http'

const route = useRoute()
const router = useRouter()
const paying = ref(false)
const payMethod = ref(1)
const orderInfo = ref<any>(null)
const countdown = ref(1800)
let timer: any

// 启动倒计时定时器,先清理旧定时器避免重复
function startTimer() {
  clearInterval(timer)
  timer = setInterval(() => {
    countdown.value--
    if (countdown.value <= 0) {
      clearInterval(timer)
      ElMessage.warning('订单已过期')
      router.push('/order')
    }
  }, 1000)
}

// 格式化倒计时为 mm:ss
function formatTime(s: number) {
  const m = Math.floor(s / 60)
  const sec = s % 60
  return `${String(m).padStart(2, '0')}:${String(sec).padStart(2, '0')}`
}

onMounted(async () => {
  try {
    const res = await http.get(`/order/${route.params.orderNo}`)
    orderInfo.value = res.data
    // 仅待支付订单(status===0)启动倒计时,加载失败不启动
    if (orderInfo.value?.status === 0) startTimer()
  } catch {}
})

onUnmounted(() => clearInterval(timer))

async function doPay() {
  paying.value = true
  try {
    const r = await http.post('/payment/create', { orderNo: orderInfo.value?.orderNo || route.params.orderNo, payMethod: payMethod.value })
    const paymentNo = r.data.paymentNo
    await http.get(`/payment/mock/pay?paymentNo=${paymentNo}`)
    ElMessage.success('支付成功')
    router.push('/order')
  } catch {} finally { paying.value = false }
}

// 重新加载数据当路由参数变化时
watch(() => route.params.orderNo, async (newVal) => {
  if (newVal) {
    // 切换订单时先清理旧定时器,再按状态决定是否重启
    clearInterval(timer)
    try {
      const res = await http.get(`/order/${newVal}`)
      orderInfo.value = res.data
      countdown.value = 1800
      if (orderInfo.value?.status === 0) startTimer()
    } catch { ElMessage.error('加载订单失败') }
  }
})
</script>

<style scoped lang="scss">
.pay-page { max-width:600px; margin:0 auto; background:#fff; border-radius:8px; padding:32px; box-shadow:var(--shadow); h2{ margin-bottom:20px; } }
.order-amount { display:flex; justify-content:center; align-items:baseline; gap:16px; font-size:18px; .amount{ color:#f5222d; font-size:36px; font-weight:700; } }
.pay-methods { display:flex; justify-content:center; margin:20px 0; }
.pay-btn { width:100%; margin-top:20px; }
.hint { text-align:center; margin-top:16px; color:#8c8c8c; font-size:13px; }
</style>
