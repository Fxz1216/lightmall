<template>
  <div class="search-page">
    <div class="filter-bar">
      <el-row :gutter="16" align="middle">
        <el-col :span="6">
          <el-input v-model="params.keyword" placeholder="搜索商品" clearable @keyup.enter="search" />
        </el-col>
        <el-col :span="4">
          <el-select v-model="params.sortBy" placeholder="排序" clearable @change="search">
            <el-option label="综合" value="" />
            <el-option label="销量优先" value="sales" />
            <el-option label="价格升序" value="price_asc" />
            <el-option label="价格降序" value="price_desc" />
            <el-option label="最新上架" value="newest" />
          </el-select>
        </el-col>
        <el-col :span="4">
          <el-input-number v-model="params.minPrice" :min="0" placeholder="最低价" @change="search" style="width:100%" />
        </el-col>
        <el-col :span="4">
          <el-input-number v-model="params.maxPrice" :min="0" placeholder="最高价" @change="search" style="width:100%" />
        </el-col>
        <el-col :span="4">
          <el-button type="primary" @click="search">搜索</el-button>
        </el-col>
      </el-row>
    </div>

    <el-row :gutter="16" v-loading="loading">
      <el-col v-for="item in products" :key="item.spuId" :xs="12" :sm="8" :md="6" :xl="4">
        <div class="product-card" @click="$router.push(`/product/${item.spuId}`)">
          <div class="card-img"><img :src="item.mainImage" :alt="item.name" loading="lazy" /></div>
          <div class="card-info">
            <p class="card-name">{{ item.name }}</p>
            <p class="card-subtitle">{{ item.subtitle }}</p>
            <div class="card-bottom">
              <span class="card-price">¥{{ ((item.minPrice || 0) / 100).toFixed(0) }}</span>
              <span class="card-sales">{{ item.totalSales }}+ 已售</span>
            </div>
            <div v-if="item.avgRating" class="card-rating">
              <el-rate :model-value="item.avgRating" disabled show-score text-color="#faad14" />
            </div>
          </div>
        </div>
      </el-col>
      <el-col v-if="!products.length && !loading" :span="24">
        <el-empty description="未找到相关商品" />
      </el-col>
    </el-row>

    <div class="pagination" v-if="total > params.size">
      <el-pagination background layout="prev, pager, next" :total="total"
        :page-size="params.size" :current-page="params.page" @current-change="pageChange" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import http from '@/utils/http'

const route = useRoute()
const loading = ref(false)
const products = ref<any[]>([])
const total = ref(0)
const params = reactive<any>({
  keyword: '', categoryId: null, brandId: null, minPrice: null, maxPrice: null,
  sortBy: '', page: 1, size: 20
})

onMounted(() => {
  params.keyword = (route.query.keyword as string) || ''
  params.categoryId = route.query.categoryId ? Number(route.query.categoryId) : null
  search()
})

// 监听路由参数变化(从导航栏切换分类时重新搜索)
watch(() => route.query.categoryId, (newId) => {
  params.categoryId = newId ? Number(newId) : null
  params.page = 1
  search()
})
watch(() => route.query.keyword, (newKw) => {
  params.keyword = (newKw as string) || ''
  params.page = 1
  search()
})

// 过滤空参数,避免把 null/空字符串提交给后端
function buildCleanParams() {
  const clean: any = {}
  Object.entries(params).forEach(([k, v]) => { if (v !== null && v !== '' && v !== undefined) clean[k] = v })
  return clean
}

async function search() {
  loading.value = true; params.page = 1
  try {
    const res = await http.get('/product/search', { params: buildCleanParams() })
    products.value = res.data?.records || []; total.value = res.data?.total || 0
  } catch {} finally { loading.value = false }
}

async function pageChange(p: number) {
  params.page = p;
  loading.value = true
  try {
    const res = await http.get('/product/search', { params: buildCleanParams() })
    products.value = res.data?.records || []
  } catch {} finally { loading.value = false }
}
</script>

<style scoped lang="scss">
.filter-bar { background: #fff; border-radius: 8px; padding: 20px; margin-bottom: 20px; box-shadow: var(--shadow); }
.product-card {
  background: #fff; border-radius: 8px; overflow: hidden; cursor: pointer; margin-bottom: 16px;
  transition: transform .2s; border: 1px solid #f0f0f0;
  &:hover { transform: translateY(-4px); box-shadow: 0 4px 16px rgba(0,0,0,.1); }
  .card-img { width: 100%; padding-top: 100%; position: relative; background: #fafafa;
    img { position: absolute; top: 0; left: 0; width: 100%; height: 100%; object-fit: cover; } }
  .card-info { padding: 12px;
    .card-name { font-size: 14px; font-weight: 500; margin-bottom: 4px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .card-subtitle { font-size: 12px; color: #8c8c8c; margin-bottom: 8px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .card-bottom { display: flex; justify-content: space-between; align-items: center; }
    .card-price { color: #f5222d; font-size: 18px; font-weight: 700; }
    .card-sales { color: #8c8c8c; font-size: 12px; }
  }
}
.pagination { margin-top: 24px; display: flex; justify-content: center; }
</style>
