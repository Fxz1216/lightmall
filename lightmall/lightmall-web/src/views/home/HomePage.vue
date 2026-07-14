<template>
  <div class="home-page">
    <!-- Banner 轮播 -->
    <el-carousel v-if="banners.length" :interval="5000" arrow="always" height="400px" class="banner-carousel">
      <el-carousel-item v-for="b in banners" :key="b.id">
        <div class="banner-item" @click="goProduct(b.linkUrl)">
          <img :src="b.imageUrl" :alt="b.title" />
          <div class="banner-title">{{ b.title }}</div>
        </div>
      </el-carousel-item>
    </el-carousel>

    <!-- 公告 -->
    <div v-if="notices.length" class="notice-bar">
      <el-icon><Bell /></el-icon>
      <el-carousel direction="vertical" height="30px" :autoplay="true" indicator-position="none">
        <el-carousel-item v-for="n in notices" :key="n.id">
          <span class="notice-text">{{ n.title }}: {{ n.content }}</span>
        </el-carousel-item>
      </el-carousel>
    </div>

    <!-- 推荐商品 -->
    <div class="section">
      <div class="section-header">
        <h3>热门推荐</h3>
        <router-link to="/search" class="more">查看更多 →</router-link>
      </div>
      <el-row :gutter="16">
        <el-col v-for="item in products" :key="item.spuId" :xs="12" :sm="8" :md="6" :xl="4">
          <div class="product-card" @click="$router.push(`/product/${item.spuId}`)">
            <div class="card-img">
              <img :src="item.mainImage" :alt="item.name" loading="lazy" />
              <el-tag v-if="item.tags?.includes('新品')" class="tag-new" type="danger" size="small">新品</el-tag>
            </div>
            <div class="card-info">
              <p class="card-name">{{ item.name }}</p>
              <div class="card-bottom">
                <span class="card-price">¥{{ ((item.minPrice || 0) / 100).toFixed(0) }}</span>
                <span class="card-sales">{{ item.totalSales }}+ 已售</span>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
      <el-empty v-if="!products.length" description="暂无推荐商品" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import http from '@/utils/http'

const router = useRouter()
const banners = ref<any[]>([])
const notices = ref<any[]>([])
const products = ref<any[]>([])

onMounted(async () => {
  try { const r = await http.get('/system/banners'); banners.value = r.data || [] } catch {}
  try { const r = await http.get('/system/notices'); notices.value = r.data || [] } catch {}
  try { const r = await http.get('/product/search', { params: { page: 1, size: 12, sortBy: 'sales' } })
        products.value = r.data?.records || [] } catch {}
})

function goProduct(link: string) {
  if (link?.startsWith('/product/')) {
    router.push(link)
  }
}
</script>

<style scoped lang="scss">
.home-page { margin-top: -24px; }
.banner-carousel {
  margin-bottom: 16px; border-radius: 12px; overflow: hidden;
  .banner-item {
    position: relative; cursor: pointer; width: 100%; height: 100%;
    img { width: 100%; height: 100%; object-fit: cover; }
    .banner-title {
      position: absolute; bottom: 40px; left: 60px; color: #fff; font-size: 28px; font-weight: 700;
      text-shadow: 0 2px 8px rgba(0,0,0,.5);
    }
  }
}
.notice-bar {
  display: flex; align-items: center; gap: 8px; background: #fff; border-radius: 8px;
  padding: 12px 20px; margin-bottom: 24px; box-shadow: var(--shadow);
  .notice-text { font-size: 14px; color: #595959; }
}
.section {
  background: #fff; border-radius: 8px; padding: 24px; box-shadow: var(--shadow);
  .section-header {
    display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px;
    h3 { font-size: 20px; font-weight: 600; }
    .more { font-size: 14px; color: var(--primary); }
  }
}
.product-card {
  background: #fff; border-radius: 8px; overflow: hidden; cursor: pointer;
  transition: transform .2s, box-shadow .2s; border: 1px solid #f0f0f0; margin-bottom: 16px;
  &:hover { transform: translateY(-4px); box-shadow: 0 4px 16px rgba(0,0,0,.1); }
  .card-img {
    position: relative; width: 100%; padding-top: 100%; background: #fafafa;
    img { position: absolute; top: 0; left: 0; width: 100%; height: 100%; object-fit: cover; }
    .tag-new { position: absolute; top: 8px; left: 8px; }
  }
  .card-info {
    padding: 12px;
    .card-name { font-size: 14px; color: #262626; margin-bottom: 8px; line-height: 1.4; overflow: hidden; text-overflow: ellipsis; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
    .card-bottom { display: flex; justify-content: space-between; align-items: center; }
    .card-price { color: #f5222d; font-size: 18px; font-weight: 700; }
    .card-sales { color: #8c8c8c; font-size: 12px; }
  }
}
</style>
