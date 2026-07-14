<template>
  <div class="order-list">
    <h3>订单管理</h3>
    <el-tabs v-model="status" @tab-change="fetch">
      <el-tab-pane label="全部" name="" /><el-tab-pane label="待发货" name="1" /><el-tab-pane label="待收货" name="2" /><el-tab-pane label="已完成" name="3" />
    </el-tabs>
    <el-table :data="orders" border stripe v-loading="loading">
      <el-table-column prop="orderNo" label="订单号" width="180" />
      <el-table-column prop="statusText" label="状态" width="100"><template #default="{row}"><el-tag :type="ORDER_STATUS_TYPE[row.status]">{{ ORDER_STATUS_TEXT[row.status] || row.statusText || '未知' }}</el-tag></template></el-table-column>
      <el-table-column label="金额" width="120"><template #default="{row}">¥{{ ((row.payAmount||0)/100).toFixed(2) }}</template></el-table-column>
      <el-table-column label="时间" width="180"><template #default="{row}">{{ row.createTime }}</template></el-table-column>
      <el-table-column label="操作" width="150">
        <template #default="{row}">
          <el-button v-if="row.status===1" type="primary" size="small" @click="deliver(row)">发货</el-button>
          <span v-else>-</span>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import http from '@/utils/http'
// 订单状态:0-待支付,1-待发货,2-待收货,3-已完成,4-已关闭,5-售后中
const ORDER_STATUS_TEXT: Record<number, string> = { 0: '待支付', 1: '待发货', 2: '待收货', 3: '已完成', 4: '已关闭', 5: '售后中' }
const ORDER_STATUS_TYPE: Record<number, '' | 'warning' | 'success' | 'info' | 'danger'> = { 0: 'info', 1: 'warning', 2: 'success', 3: '', 4: 'info', 5: 'danger' }
const loading=ref(true),orders=ref<any[]>([]),status=ref('')
onMounted(()=>fetch())
async function fetch(){loading.value=true;try{const r=await http.get('/shop/order/list',{params:{status:status.value||null,page:1,size:50}});orders.value=r.data?.records||[]}catch{}finally{loading.value=false}}
async function deliver(row:any){try{await http.put(`/shop/order/${row.orderNo}/deliver`,null,{params:{deliveryCompany:'顺丰速运',deliveryNo:`SF${Date.now()}`}});ElMessage.success('已发货');await fetch()}catch{}}
</script>

<style scoped>
.order-list{background:#fff;border-radius:8px;padding:24px;box-shadow:0 2px 8px rgba(0,0,0,.08);h3{font-size:20px;margin-bottom:16px}}
</style>
