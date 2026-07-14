<template>
  <div class="cart-page">
    <h2>购物车</h2>
    <div v-if="cartItems.length" v-loading="loading">
      <el-table ref="tableRef" :data="cartItems" row-key="id" style="width:100%" @selection-change="handleSelect">
        <el-table-column type="selection" width="55" />
        <el-table-column label="商品" min-width="300">
          <template #default="{ row }">
            <div class="cart-item-info">
              <img :src="row.skuImage || 'data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22200%22 height=%22200%22%3E%3Crect fill=%22%23f0f0f0%22 width=%22200%22 height=%22200%22/%3E%3Ctext x=%2250%25%22 y=%2250%25%22 dy=%22.3em%22 fill=%22%23bfbfbf%22 text-anchor=%22middle%22%3ENoImg%3C/text%3E%3C/svg%3E'" width="80" height="80" />
              <div>
                <p class="cart-item-name">{{ row.spuName || '商品' }}</p>
                <p class="cart-item-spec">{{ row.skuSpec || '' }}</p>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="单价" width="120">
          <template #default="{ row }">¥{{ ((row.price || 0) / 100).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="数量" width="140">
          <template #default="{ row }">
            <el-input-number v-model="row.quantity" :min="1" :max="99" size="small" @change="updateQty(row)" />
          </template>
        </el-table-column>
        <el-table-column label="小计" width="120">
          <template #default="{ row }">¥{{ (((row.price || 0) * row.quantity) / 100).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button type="danger" link @click="removeItem(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="cart-footer">
        <div class="total-info">
          已选 <strong>{{ selectedCount }}</strong> 件,
          合计: <span class="total-price">¥{{ (totalAmount / 100).toFixed(2) }}</span>
        </div>
        <el-button type="danger" size="large" :disabled="!selectedCount" @click="goCheckout">
          去结算 ({{ selectedCount }})
        </el-button>
      </div>
    </div>
    <el-empty v-else description="购物车空空如也">
      <el-button type="primary" @click="$router.push('/search')">去逛逛</el-button>
    </el-empty>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import http from '@/utils/http'
import { ElMessage } from 'element-plus'
import { useCartStore } from '@/stores/cart'

const router = useRouter()
const cartStore = useCartStore()
const loading = ref(true)
const cartItems = ref<any[]>([])
const selectedItems = ref<any[]>([])
const tableRef = ref<any>(null)
// 是否已完成首次回显;未完成时忽略 selection-change 事件,避免初始化期间清空 selected
let inited = false

const selectedCount = computed(() => selectedItems.value.reduce((s, i) => s + (i.quantity || 0), 0))
const totalAmount = computed(() => selectedItems.value.reduce((s, i) => s + (i.price || 0) * (i.quantity || 0), 0))

onMounted(fetchCart)
async function fetchCart() {
  loading.value = true
  try {
    const res = await http.get('/cart/list')
    cartItems.value = res.data?.items || []
    // 回显后端返回的选中状态( selected === 1 ),再放开 handleSelect 同步逻辑
    await nextTick()
    cartItems.value.forEach((item: any) => {
      if (item.selected === 1) tableRef.value?.toggleRowSelection(item, true)
    })
    inited = true
    // 初始化完成后,根据后端 selected 字段同步 selectedItems,
    // 因为 toggleRowSelection 触发的 selection-change 被 inited 标志忽略了
    selectedItems.value = cartItems.value.filter((item: any) => item.selected === 1)
  } catch {} finally { loading.value = false }
}

function handleSelect(rows: any[]) {
  // 首次回显期间触发的 selection-change 直接忽略,避免清空后端 selected 状态
  if (!inited) return
  selectedItems.value = rows
  // 同步选中状态到后端
  const selectedIds = new Set(rows.map((r: any) => r.id))
  cartItems.value.forEach((item: any) => {
    const newSelected = selectedIds.has(item.id) ? 1 : 0
    if (item.selected !== newSelected) {
      item.selected = newSelected
      http.put(`/cart/${item.id}`, { quantity: item.quantity, selected: newSelected }).catch(() => {})
    }
  })
}
function updateQty(row: any) {
  // 更新前记录旧值,失败时回滚数量,避免界面与后端不一致
  const old = row.quantity
  http.put(`/cart/${row.id}`, { quantity: row.quantity, selected: row.selected ?? 0 }).catch(() => {
    row.quantity = old
  })
}
async function removeItem(row: any) {
  try {
    await http.delete(`/cart/${row.id}`)
    cartItems.value = cartItems.value.filter((i: any) => i.id !== row.id)
    // 删除后刷新购物车数量角标
    await cartStore.fetchCount()
    ElMessage.success('已删除')
  } catch {}
}
function goCheckout() {
  if (selectedItems.value.length === 0) { ElMessage.warning('请选择商品'); return }
  const ids = selectedItems.value.map((i: any) => i.id).join(',')
  router.push(`/checkout?cartIds=${ids}`)
}
</script>

<style scoped lang="scss">
.cart-page {
  background: #fff; border-radius: 8px; padding: 24px; box-shadow: var(--shadow);
  h2 { margin-bottom: 20px; }
}
.cart-item-info { display: flex; gap: 12px; align-items: center;
  img { border-radius: 6px; object-fit: cover; }
  .cart-item-name { font-weight: 500; }
  .cart-item-spec { color: #8c8c8c; font-size: 12px; }
}
.cart-footer {
  display: flex; justify-content: flex-end; align-items: center; gap: 24px; margin-top: 24px; padding-top: 20px; border-top: 1px solid #f0f0f0;
  .total-info { font-size: 16px; }
  .total-price { color: #f5222d; font-size: 24px; font-weight: 700; margin-left: 8px; }
}
</style>
