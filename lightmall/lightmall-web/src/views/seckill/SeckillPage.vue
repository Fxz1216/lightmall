<template>
  <div class="seckill-page">
    <h2>⚡ 限时秒杀</h2>
    <el-empty v-if="!sessions.length" description="暂无秒杀活动" />
    <div v-for="s in sessions" :key="s.id" class="session-block" v-loading="loading">
      <div class="session-header">
        <h3>{{ s.name }}</h3>
        <el-tag :type="Number(s.status) === 1 ? 'danger' : 'info'">
          {{ s.statusText }} {{ s.remainSeconds > 0 ? formatTime(s.remainSeconds) : '' }}
        </el-tag>
      </div>
      <el-row :gutter="12" v-if="s.products">
        <el-col v-for="p in s.products" :key="p.id" :xs="12" :sm="8" :md="6" :xl="4">
          <div class="seckill-card" :class="{ disabled: p.remainingStock <= 0 }" @click="goDetail(s.id, p.id)">
            <div class="seckill-img">
              <img :src="p.skuImage || defaultImg" alt="秒杀商品" />
              <div class="stock-badge" v-if="p.remainingStock > 0">仅剩 {{ p.remainingStock }} 件</div>
              <div class="stock-badge sold-out" v-else>已售罄</div>
            </div>
            <div class="seckill-info">
              <p class="spu-name">{{ p.spuName || '秒杀商品' }}</p>
              <div class="seckill-price">
                <span class="price">¥{{ (p.seckillPrice / 100).toFixed(0) }}</span>
                <span class="origin-price" v-if="p.originalPrice">¥{{ (p.originalPrice / 100).toFixed(0) }}</span>
                <span class="limit">限购{{ p.limitPerUser }}件</span>
              </div>
              <el-progress :percentage="p.seckillStock ? Math.round((1 - p.remainingStock / p.seckillStock) * 100) : 0" :stroke-width="8" :color="'#f5222d'" />
            </div>
          </div>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import http from '@/utils/http'

const router = useRouter()
const loading = ref(true)
const sessions = ref<any[]>([])
let tickTimer: any
const defaultImg = 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=product%20placeholder%20minimal&image_size=square'

onMounted(async () => {
  try {
    const r1 = await http.get('/seckill/sessions')
    const ss = r1.data || []
    // 并行请求所有 session 的商品列表,保持结果与 session 顺序对应
    const results = await Promise.all(ss.map((s: any) => http.get(`/seckill/products/${s.id}`).then((r: any) => r.data || []).catch(() => [])))
    ss.forEach((s: any, i: number) => { s.products = results[i] })
    sessions.value = ss
  } catch {} finally { loading.value = false }
  // 每秒递减各 session 的 remainSeconds,<=0 停止递减
  tickTimer = setInterval(() => {
    sessions.value.forEach((s: any) => {
      if (s.remainSeconds > 0) s.remainSeconds--
    })
  }, 1000)
})

onUnmounted(() => clearInterval(tickTimer))

function formatTime(s: number) {
  const m = Math.floor(s / 60), sec = s % 60
  return `${String(m).padStart(2, '0')}:${String(sec).padStart(2, '0')}`
}
function goDetail(sid: number, pid: number) {
  router.push(`/seckill/${sid}?spid=${pid}`)
}
</script>

<style scoped lang="scss">
.seckill-page { background:#fff; border-radius:8px; padding:24px; box-shadow:var(--shadow); h2{ margin-bottom:20px; color:#f5222d; } }
.session-block { margin-bottom:32px; .session-header { display:flex; align-items:center; gap:16px; margin-bottom:16px; h3{ font-size:20px; } } }
.seckill-card { border:1px solid #f0f0f0; border-radius:8px; overflow:hidden; cursor:pointer; margin-bottom:12px; transition:transform .2s; &:hover{ transform:translateY(-2px); } &.disabled{ opacity:.6; cursor:not-allowed; } }
.seckill-img { position:relative; width:100%; padding-top:100%; background:#fafafa; img{ position:absolute; top:0; left:0; width:100%; height:100%; object-fit:cover; } .stock-badge{ position:absolute; bottom:0; left:0; right:0; padding:6px; background:#ff4d4f; color:#fff; font-size:12px; text-align:center; &.sold-out{ background:#8c8c8c; } } }
.seckill-info { padding:12px; .spu-name{ font-size:14px; color:#262626; line-height:1.4; margin-bottom:8px; overflow:hidden; text-overflow:ellipsis; display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical; min-height:40px; } .seckill-price{ display:flex; align-items:center; gap:6px; margin-bottom:8px; .price{ color:#f5222d; font-size:22px; font-weight:700; } .origin-price{ color:#bfbfbf; font-size:13px; text-decoration:line-through; } .limit{ color:#8c8c8c; font-size:12px; margin-left:auto; } } }
</style>
