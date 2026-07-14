<template>
  <div class="seckill-detail">
    <h2>⚡ 秒杀抢购</h2>
    <el-card shadow="never" v-if="product">
      <div class="price-box">
        <span class="label">秒杀价</span>
        <span class="price">¥{{ (product.seckillPrice / 100).toFixed(0) }}</span>
      </div>
      <p>剩余库存: <strong>{{ product.remainingStock }}</strong> 件</p>
      <el-input-number v-model="quantity" :min="1" :max="product.limitPerUser || 1" size="large" />
      <el-button type="danger" size="large" :loading="rushing" :disabled="!product.remainingStock"
        class="rush-btn" @click="rush">
        {{ product.remainingStock ? '立即抢购' : '已售罄' }}
      </el-button>
      <div v-if="result" class="rush-result">
        <el-alert :title="result.message" :type="['WAIT_PAY','SUCCESS'].includes(result.status) ? 'success' : 'warning'" show-icon />
        <div v-if="result.orderNo" class="order-link">
          <el-button type="primary" @click="goPay(result.orderNo)">去支付</el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { watch, ref, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '@/utils/http'

const route = useRoute()
const router = useRouter()
const product = ref<any>(null)
const quantity = ref(1)
const rushing = ref(false)
const result = ref<any>(null)
// 秒杀结果轮询定时器,需在组件卸载或重新抢购时清理,避免内存泄漏与重复请求
let pollTimer: ReturnType<typeof setInterval> | null = null

function clearPollTimer() {
  if (pollTimer !== null) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

onMounted(async () => {
  const spid = route.query.spid
  if (spid) {
    try {
      // Get product info from session's products
      const r = await http.get(`/seckill/products/${route.params.id}`)
      const list = r.data || []
      const found = list.find((p: any) => p.id === Number(spid))
      if (!found) {
        ElMessage.error('秒杀商品不存在')
        router.replace('/seckill')
        return
      }
      product.value = found
    } catch {}
  }
})

// 组件卸载时清理轮询,防止定时器泄漏
onUnmounted(clearPollTimer)

async function rush() {
  if (!product.value) return
  rushing.value = true
  // 重新抢购前清理上一次的轮询
  clearPollTimer()
  try {
    // 1. Get path key
    const r1 = await http.get(`/seckill/path/${product.value.id}`)
    const pathKey = r1.data?.pathKey || r1.data?.path || ''

    // 2. Execute seckill
    const r2 = await http.post('/seckill/execute', {
      seckillId: product.value.id,
      pathKey,
      quantity: quantity.value,
    })
    result.value = r2.data
    if (r2.data?.status === 'WAIT_PAY') {
      ElMessage.success('抢购成功!')
    }
    // Poll result
    if (r2.data?.orderNo) {
      let tries = 0
      pollTimer = setInterval(async () => {
        tries++
        try {
          const r = await http.get(`/seckill/result/${r2.data.orderNo}`)
          result.value = r.data
          if (r.data?.status !== 'WAITING' || tries > 10) clearPollTimer()
          if (r.data?.status === 'SUCCESS') {
            ElMessage.success('订单已生成,请尽快支付')
            clearPollTimer()
          }
        } catch {
          clearPollTimer()
        }
      }, 2000)
    }
  } catch {} finally { rushing.value = false }
}

function goPay(orderNo: string) { router.push(`/pay/${orderNo}`) }

// 重新加载数据当路由参数变化时
watch(() => route.params.id, async (newVal) => {
  if (newVal) {
    clearPollTimer()
    // 切换商品时先清空旧数据,避免展示上一个商品的信息
    product.value = null
    result.value = null
    quantity.value = 1
    const spid = route.query.spid
    if (spid) {
      try {
        const r = await http.get(`/seckill/products/${newVal}`)
        const list = r.data || []
        const found = list.find((p: any) => p.id === Number(spid))
        if (!found) {
          ElMessage.error('秒杀商品不存在')
          router.replace('/seckill')
          return
        }
        product.value = found
      } catch { ElMessage.error('加载秒杀商品失败') }
    }
  }
})
</script>

<style scoped lang="scss">
.seckill-detail { max-width:500px; margin:0 auto; h2{ color:#f5222d; margin-bottom:20px; } }
.price-box { display:flex; align-items:baseline; gap:12px; margin-bottom:16px; .label{ font-size:16px; } .price{ color:#f5222d; font-size:40px; font-weight:700; } }
.rush-btn { width:100%; margin-top:20px; }
.rush-result { margin-top:20px; .order-link { margin-top:12px; text-align:center; } }
</style>
