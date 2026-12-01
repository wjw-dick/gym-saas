<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">账单与计费</h1>
        <p class="page-sub">按席位 + 存储 + 短信 + API 生成账期账单，金额可复算，明细落 items_json。</p>
      </div>
      <el-button type="primary" :icon="Money" :loading="generating" @click="generate">生成本月账单</el-button>
    </div>

    <div class="card table-card">
      <div class="toolbar">
        <div class="filter-bar" style="margin: 0">
          <el-date-picker v-model="period" type="month" value-format="YYYY-MM" placeholder="选择账期" style="width: 160px" @change="load" />
          <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px" @change="load">
            <el-option label="未支付" value="UNPAID" />
            <el-option label="已支付" value="PAID" />
          </el-select>
          <el-button :icon="Search" @click="load">查询</el-button>
        </div>
        <span class="muted" style="font-size: 12px">共 {{ total }} 张 · 合计 ¥{{ sumAmount }}</span>
      </div>

      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="billNo" label="账单号" width="170">
          <template #default="{ row }"><span class="mono">{{ row.billNo }}</span></template>
        </el-table-column>
        <el-table-column label="租户" min-width="160">
          <template #default="{ row }">{{ tenantName(row.tenantId) }}</template>
        </el-table-column>
        <el-table-column prop="period" label="账期" width="100" />
        <el-table-column label="金额" width="130">
          <template #default="{ row }"><b>¥{{ Number(row.amount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</b></template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 'PAID' ? 'green' : 'orange'">{{ row.status === 'PAID' ? '已支付' : '未支付' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="支付时间" width="170">
          <template #default="{ row }">{{ (row.paidAt || '-').replace('T', ' ').slice(0, 19) }}</template>
        </el-table-column>
        <el-table-column label="明细" min-width="240">
          <template #default="{ row }">
            <el-popover placement="left" :width="360" trigger="click">
              <template #reference><el-button link type="primary">查看明细</el-button></template>
              <div v-for="item in parseItems(row.itemsJson)" :key="item.name" style="display: flex; justify-content: space-between; padding: 4px 0">
                <span>{{ item.name }}</span><b>¥{{ item.amount }}</b>
              </div>
            </el-popover>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status !== 'PAID'" link type="primary" @click="markPaid(row)">标记已付</el-button>
            <span v-else class="muted">已完成</span>
          </template>
        </el-table-column>
      </el-table>

      <div style="display: flex; justify-content: flex-end; margin-top: 14px">
        <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="size"
          :current-page="page" @current-change="(p: number) => { page = p; load() }" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Money, Search } from '@element-plus/icons-vue'
import { generateBills, getBills, getTenants, markBillPaid } from '../../api'
import { localMonth } from '../../utils/date'

const rows = ref<any[]>([])
const tenants = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const loading = ref(false)
const generating = ref(false)
const period = ref(localMonth())
const status = ref('')

const sumAmount = computed(() => rows.value.reduce((sum, row) => sum + Number(row.amount || 0), 0)
  .toLocaleString('zh-CN', { minimumFractionDigits: 2 }))

function tenantName(id: number) {
  return tenants.value.find(t => t.id === id)?.tenantName || `租户 ${id}`
}
function parseItems(json: string) {
  try { return JSON.parse(json || '[]') } catch { return [] }
}

async function load() {
  loading.value = true
  try {
    const data = await getBills({ page: page.value, size: size.value, period: period.value, status: status.value })
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

async function generate() {
  await ElMessageBox.confirm(`按 ${period.value} 生成所有在用租户的账单？已存在的账期不会重复生成。`, '生成账单')
  generating.value = true
  try {
    const result = await generateBills(period.value)
    ElMessage.success(`已生成 ${result.created} 张账单`)
    await load()
  } finally {
    generating.value = false
  }
}

async function markPaid(row: any) {
  await ElMessageBox.confirm(`确认账单 ${row.billNo} 已收款 ¥${row.amount}？`, '标记已付')
  await markBillPaid(row.id)
  ElMessage.success('已标记为已支付')
  await load()
}

onMounted(async () => {
  const list = await getTenants({ page: 1, size: 100 })
  tenants.value = list.records || []
  await load()
})
</script>
