<template>
  <div class="checkout-page">
    <h2>确认订单</h2>
    <el-row :gutter="24" v-loading="loading">
      <el-col :span="16">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>收货地址</span>
              <el-button type="primary" size="small" @click="showAddressDialog">+ 新增地址</el-button>
            </div>
          </template>
          <el-radio-group v-model="addressId" v-if="addresses.length">
            <el-radio v-for="a in addresses" :key="a.id" :value="a.id" border class="address-radio">
              <strong>{{ a.receiverName }}</strong> {{ a.receiverPhone }}<br/>
              <span class="address-detail">{{ a.fullAddress }}</span>
            </el-radio>
          </el-radio-group>
          <el-empty v-else description="暂无收货地址，请先添加" :image-size="60" />
        </el-card>

        <el-card shadow="never" header="商品信息" style="margin-top:16px">
          <el-table :data="items" style="width:100%" show-header>
            <el-table-column label="商品" min-width="250">
              <template #default="{ row }">
                <div class="item-info">
                  <img :src="row.skuImage || 'data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22200%22 height=%22200%22%3E%3Crect fill=%22%23f0f0f0%22 width=%22200%22 height=%22200%22/%3E%3Ctext x=%2250%25%22 y=%2250%25%22 dy=%22.3em%22 fill=%22%23bfbfbf%22 text-anchor=%22middle%22%3ENoImg%3C/text%3E%3C/svg%3E'" width="60" height="60" />
                  <div>
                    <p>{{ row.spuName }}</p>
                    <p class="spec">{{ row.skuSpec }}</p>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="单价" width="100">
              <template #default="{ row }">¥{{ ((row.price || 0) / 100).toFixed(2) }}</template>
            </el-table-column>
            <el-table-column label="数量" width="80">
              <template #default="{ row }">{{ row.quantity }}</template>
            </el-table-column>
            <el-table-column label="小计" width="100">
              <template #default="{ row }">¥{{ ((row.price * row.quantity) / 100).toFixed(2) }}</template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card shadow="never" header="订单金额" class="amount-card">
          <div class="amount-row"><span>商品总额</span><span>¥{{ (totalAmount / 100).toFixed(2) }}</span></div>
          <div class="amount-row"><span>运费</span><span>¥{{ (freightAmount / 100).toFixed(2) }}</span></div>
          <div class="amount-row" v-if="discountAmount"><span>优惠</span><span>-¥{{ (discountAmount / 100).toFixed(2) }}</span></div>
          <el-divider />
          <div class="amount-row total"><span>应付金额</span><span class="pay">¥{{ (payAmount / 100).toFixed(2) }}</span></div>
          <el-button type="danger" size="large" :loading="submitting" style="width:100%;margin-top:20px" @click="submitOrder">
            提交订单
          </el-button>
        </el-card>
      </el-col>
    </el-row>

    <!-- 新增/编辑地址弹窗 -->
    <el-dialog v-model="addressDialog" title="新增收货地址" width="500px" destroy-on-close>
      <el-form :model="addrForm" label-width="80px" ref="addrFormRef">
        <el-form-item label="收货人" required>
          <el-input v-model="addrForm.receiverName" placeholder="请输入收货人姓名" />
        </el-form-item>
        <el-form-item label="手机号" required>
          <el-input v-model="addrForm.receiverPhone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="省市区" required>
          <el-select v-model="addrForm.province" placeholder="省" style="width:30%" @change="addrForm.city='';addrForm.district=''">
            <el-option v-for="p in ['广东省','浙江省','江苏省','湖北省']" :key="p" :value="p" />
          </el-select>
          <el-select v-model="addrForm.city" placeholder="市" style="width:30%;margin-left:8px" @change="addrForm.district = ''">
            <el-option v-for="c in cities" :key="c" :value="c" />
          </el-select>
          <el-select v-model="addrForm.district" placeholder="区" style="width:30%;margin-left:8px">
            <el-option v-for="d in districts" :key="d" :value="d" />
          </el-select>
        </el-form-item>
        <el-form-item label="详细地址" required>
          <el-input v-model="addrForm.detailAddress" type="textarea" :rows="2" placeholder="街道/楼栋/门牌号" />
        </el-form-item>
        <el-form-item label="默认地址">
          <el-switch v-model="addrForm.isDefault" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addressDialog=false">取消</el-button>
        <el-button type="primary" :loading="savingAddr" @click="saveAddress">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '@/utils/http'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const submitting = ref(false)
const addressId = ref<number>(0)
const addresses = ref<any[]>([])
const items = ref<any[]>([])

const addressDialog = ref(false)
const savingAddr = ref(false)
const addrForm = reactive({ receiverName: '', receiverPhone: '', province: '', city: '', district: '', detailAddress: '', isDefault: false })

const cities = computed(() => {
  const m: Record<string, string[]> = { '广东省': ['深圳市','广州市','东莞市'], '浙江省': ['杭州市','宁波市'], '江苏省': ['南京市','苏州市'], '湖北省': ['武汉市','宜昌市'] }
  return m[addrForm.province] || []
})
const districts = computed(() => {
  const m: Record<string, string[]> = { '深圳市': ['南山区','福田区','宝安区'], '广州市': ['天河区','越秀区'], '杭州市': ['西湖区','余杭区'], '南京市': ['鼓楼区','玄武区'], '武汉市': ['洪山区','武昌区'] }
  return m[addrForm.city] || []
})

const checkout = ref<any>({})
const totalAmount = computed(() => checkout.value.totalAmount || 0)
const freightAmount = computed(() => checkout.value.freightAmount ?? 0)
const discountAmount = computed(() => checkout.value.discountAmount ?? 0)
const payAmount = computed(() => checkout.value.payAmount ?? (totalAmount.value - discountAmount.value + freightAmount.value))

onMounted(async () => {
  await fetchAddresses()
  // 解析 cartIds,过滤掉非法值(NaN),避免把 [NaN] 提交给后端
  const cartIds = parseCartIds(route.query.cartIds)
  if (cartIds.length === 0) {
    ElMessage.warning('请先在购物车中选择要结算的商品')
    router.replace('/cart')
    loading.value = false
    return
  }
  try {
    const r = await http.get(`/cart/checkout`, { params: { addressId: addressId.value || 1, cartIds: cartIds.join(',') } })
    checkout.value = r.data || {}
    items.value = r.data?.items || []
  } catch {} finally { loading.value = false }
})

// 安全解析 cartIds 查询参数:仅保留正整数
function parseCartIds(raw: unknown): number[] {
  if (typeof raw !== 'string' || !raw.trim()) return []
  return raw
    .split(',')
    .map(s => Number(s.trim()))
    .filter(n => Number.isInteger(n) && n > 0)
}

async function fetchAddresses() {
  try {
    const r = await http.get('/user/address')
    addresses.value = r.data || []
    if (addresses.value.length) addressId.value = addresses.value[0].id
  } catch {}
}

function showAddressDialog() {
  Object.assign(addrForm, { receiverName: '', receiverPhone: '', province: '', city: '', district: '', detailAddress: '', isDefault: false })
  addressDialog.value = true
}

async function saveAddress() {
  if (!addrForm.receiverName || !addrForm.receiverPhone || !addrForm.province || !addrForm.city || !addrForm.district || !addrForm.detailAddress) {
    ElMessage.warning('请填写完整的地址信息'); return
  }
  if (!/^1[3-9]\d{9}$/.test(addrForm.receiverPhone)) {
    ElMessage.warning('请输入正确的11位手机号'); return
  }
  savingAddr.value = true
  try {
    const r = await http.post('/user/address', {
      receiverName: addrForm.receiverName,
      receiverPhone: addrForm.receiverPhone,
      province: addrForm.province,
      city: addrForm.city,
      district: addrForm.district,
      detailAddress: addrForm.detailAddress,
      isDefault: addrForm.isDefault ? true : false,
    })
    ElMessage.success('地址添加成功')
    addressDialog.value = false
    await fetchAddresses()
    // 后端返回 Result<Map<String, Long>>,key 为 "id";先尝试 r.data.id,再尝试 Map 取值,最后回退到列表末尾
    addressId.value = r.data?.id ?? r.data?.get('id') ?? addresses.value[addresses.value.length - 1]?.id
  } catch {} finally { savingAddr.value = false }
}

async function submitOrder() {
  if (!addressId.value) { ElMessage.warning('请选择收货地址'); return }
  const cartIds = parseCartIds(route.query.cartIds)
  if (cartIds.length === 0) {
    ElMessage.warning('结算商品无效,请返回购物车重新选择')
    router.replace('/cart')
    return
  }
  submitting.value = true
  try {
    const res = await http.post('/order/submit', { addressId: addressId.value, cartIds, buyerRemark: '' })
    ElMessage.success('下单成功')
    router.push(`/pay/${res.data.orderNo}`)
  } catch {} finally { submitting.value = false }
}
</script>

<style scoped lang="scss">
.checkout-page { background:#fff; border-radius:8px; padding:24px; box-shadow:var(--shadow); h2 { margin-bottom:20px; } }
.card-header { display:flex; justify-content:space-between; align-items:center; }
.address-radio { margin-bottom:12px; width:100%; .address-detail{ color:#8c8c8c; font-size:13px; } }
.item-info { display:flex; gap:12px; align-items:center; img{ border-radius:6px; } .spec{ color:#8c8c8c; font-size:12px; } }
.amount-card { .amount-row { display:flex; justify-content:space-between; margin-bottom:8px; }
  .total { font-size:16px; font-weight:600; } .pay { color:#f5222d; font-size:24px; font-weight:700; } }
</style>
