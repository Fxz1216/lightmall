<template>
  <div class="detail-page" v-loading="loading">
    <el-row :gutter="32" v-if="detail">
      <!-- 左:商品图片 -->
      <el-col :span="10">
        <div class="main-image">
          <img :src="detail.mainImage" :alt="detail.name" />
        </div>
      </el-col>

      <!-- 右:商品信息 -->
      <el-col :span="14">
        <h1 class="name">{{ detail.name }}</h1>
        <p class="subtitle">{{ detail.subtitle }}</p>

        <!-- 价格 -->
        <div class="price-box">
          <span class="price-label">售价</span>
          <span class="price-value">¥{{ displayPrice }}</span>
          <span class="price-original" v-if="selectedSku?.marketPrice">¥{{ (selectedSku.marketPrice / 100).toFixed(2) }}</span>
        </div>

        <!-- 规格选择 -->
        <div v-for="spec in detail.specs" :key="spec.name" class="spec-group">
          <span class="spec-label">{{ spec.name }}</span>
          <div class="spec-values">
            <span v-for="(v, i) in spec.values" :key="i" class="spec-item"
              :class="{ active: selectedSpecs[spec.name] === v }"
              @click="selectSpec(spec.name, v)">{{ v }}</span>
          </div>
        </div>

        <!-- 库存/销量 -->
        <div class="meta-box">
          <span>库存: {{ selectedSku?.stock || 0 }} 件</span>
          <span>销量: {{ detail.totalSales }}+</span>
          <span>评分: <el-rate :model-value="detail.avgRating" disabled text-color="#faad14" /> {{ detail.avgRating }}</span>
        </div>

        <!-- 数量 + 按钮 -->
        <div class="action-box">
          <el-input-number v-model="quantity" :min="1" :max="selectedSku?.stock ?? 1" size="large" />
          <el-button type="primary" size="large" :loading="addingCart" @click="addToCart">
            <el-icon><ShoppingCart /></el-icon> 加入购物车
          </el-button>
          <el-button type="danger" size="large" :loading="buying" @click="buyNow">
            <el-icon><Lightning /></el-icon> 立即购买
          </el-button>
        </div>
      </el-col>
    </el-row>
    <el-empty v-else-if="!loading" description="商品不存在" />
  </div>
</template>

<script setup lang="ts">
import { watch, ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '@/utils/http'
import { useCartStore } from '@/stores/cart'

const route = useRoute()
const router = useRouter()
const cartStore = useCartStore()
const loading = ref(true)
const detail = ref<any>(null)
const quantity = ref(1)
const addingCart = ref(false)
const buying = ref(false)
const selectedSpecs = reactive<Record<string, string>>({})

const selectedSku = computed(() => {
  if (!detail.value?.skus) return null
  return detail.value.skus.find((s: any) => {
    const values = s.specValues || {}
    return Object.keys(selectedSpecs).every(k => values[k] === selectedSpecs[k])
  })
})

// 展示价格:优先选中 SKU 价格,回退到 SPU 最低价;均为 0 时显示 0.00 而非 '--'
const displayPrice = computed(() => {
  const price = selectedSku.value?.price ?? detail.value?.minPrice
  return typeof price === 'number' ? (price / 100).toFixed(2) : '--'
})

onMounted(async () => {
  try {
    const res = await http.get(`/product/detail/${route.params.id}`)
    detail.value = res.data
  } catch {} finally { loading.value = false }
})

function selectSpec(name: string, value: string) {
  selectedSpecs[name] = value
}

async function addToCart() {
  if (!selectedSku.value || !selectedSku.value.stock) { ElMessage.warning('请选择完整规格'); return }
  addingCart.value = true
  try {
    await cartStore.addToCart(selectedSku.value.id, quantity.value)
    ElMessage.success('已加入购物车')
  } catch {} finally { addingCart.value = false }
}

async function buyNow() {
  if (!selectedSku.value || !selectedSku.value.stock) { ElMessage.warning('请选择完整规格'); return }
  buying.value = true
  try {
    // /cart/add 返回购物车项 ID,直接带 cartIds 跳转结算
    const cartId = await cartStore.addToCart(selectedSku.value.id, quantity.value)
    router.push(`/checkout?cartIds=${cartId}`)
  } catch {} finally { buying.value = false }
}

// 重新加载数据当路由参数变化时
watch(() => route.params.id, async (newVal) => {
  if (newVal) {
    // 切换商品时先清空旧数据,避免展示上一个商品的信息
    detail.value = null
    loading.value = true
    try {
      const res = await http.get(`/product/detail/${newVal}`)
      detail.value = res.data
      // 重置规格选择
      Object.keys(selectedSpecs).forEach(k => delete selectedSpecs[k])
      quantity.value = 1
    } catch { ElMessage.error('加载商品详情失败') } finally { loading.value = false }
  }
})
</script>

<style scoped lang="scss">
.detail-page {
  background: #fff; border-radius: 8px; padding: 32px; box-shadow: var(--shadow);
}
.main-image {
  width: 100%; padding-top: 100%; position: relative; background: #fafafa; border-radius: 8px; overflow: hidden;
  img { position: absolute; top: 0; left: 0; width: 100%; height: 100%; object-fit: cover; }
}
.name { font-size: 24px; font-weight: 600; margin-bottom: 8px; }
.subtitle { font-size: 14px; color: #8c8c8c; margin-bottom: 20px; }
.price-box {
  background: #fff2f0; border-radius: 8px; padding: 16px 20px; margin-bottom: 20px; display: flex; align-items: baseline; gap: 12px;
  .price-label { color: #8c8c8c; font-size: 14px; }
  .price-value { color: #f5222d; font-size: 32px; font-weight: 700; }
  .price-original { color: #bfbfbf; font-size: 16px; text-decoration: line-through; }
}
.spec-group {
  display: flex; align-items: flex-start; margin-bottom: 16px;
  .spec-label { width: 60px; color: #8c8c8c; padding-top: 6px; }
  .spec-values { display: flex; flex-wrap: wrap; gap: 8px; }
  .spec-item {
    padding: 6px 16px; border: 1px solid #d9d9d9; border-radius: 4px; cursor: pointer; font-size: 14px;
    transition: all .2s;
    &:hover { border-color: var(--primary); color: var(--primary); }
    &.active { border-color: var(--primary); color: var(--primary); background: #e6f7ff; }
  }
}
.meta-box {
  display: flex; gap: 24px; margin: 20px 0; color: #595959; font-size: 14px;
}
.action-box {
  display: flex; gap: 16px; align-items: center; margin-top: 24px;
}
</style>
