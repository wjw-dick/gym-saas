<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">运营概览</h1>
        <p class="page-sub">租户规模、套餐用量与账单回款，一屏掌握平台经营健康度。</p>
      </div>
      <el-button :icon="Refresh" @click="load">刷新数据</el-button>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-label">租户总数</div>
        <div class="stat-value">{{ data.tenantTotal || 0 }}</div>
        <div class="stat-foot">正常 {{ data.normal || 0 }} · 试用 {{ data.trial || 0 }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">30 天内到期</div>
        <div class="stat-value">{{ data.expiring || 0 }}</div>
        <div class="stat-foot">到期前 3 天自动提醒</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">待收账单</div>
        <div class="stat-value">¥{{ format(data.unpaidAmount) }}</div>
        <div class="stat-foot">本月账单 {{ data.monthBills || 0 }} 张</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">API 调用量</div>
        <div class="stat-value">{{ numberFormat(data.apiUsed) }}</div>
        <div class="stat-foot">短信 {{ numberFormat(data.smsUsed) }} 条</div>
      </div>
    </div>

    <div class="split-grid" style="margin-top: 16px">
      <div class="card card-pad">
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px">
          <b>租户状态分布</b>
          <span class="muted" style="font-size: 12px">实时数据</span>
        </div>
        <div ref="chartRef" class="chart-box"></div>
      </div>
      <div class="card card-pad">
        <div style="margin-bottom: 12px"><b>本月新签租户</b></div>
        <el-table :data="recent" size="small" v-loading="loading">
          <el-table-column prop="tenantName" label="租户" min-width="150" />
          <el-table-column prop="tenantCode" label="编码" width="110" />
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <span class="pill" :class="statusClass(row.status)">{{ statusText(row.status) }}</span>
            </template>
          </el-table-column>
        </el-table>
        <div style="margin-top: 14px; color: #8a94a3; font-size: 12px">
          平台端仅展示汇总，不接触租户会员明细与附件。
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, nextTick } from 'vue'
import * as echarts from 'echarts'
import { Refresh } from '@element-plus/icons-vue'
import { getPlatformDashboard, getTenants } from '../../api'

const data = ref<any>({})
const recent = ref<any[]>([])
const loading = ref(false)
const chartRef = ref<HTMLElement>()
let chart: echarts.ECharts | null = null

function format(value: any) {
  return Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
}
function numberFormat(value: any) {
  return Number(value || 0).toLocaleString('zh-CN')
}
function statusText(status: string) {
  return ({ TRIAL: '试用', NORMAL: '正常', CREDIT_HOLD: '欠费限写', DISABLED: '停用', ARCHIVED: '已归档' } as any)[status] || status
}
function statusClass(status: string) {
  return ({ TRIAL: 'blue', NORMAL: 'green', CREDIT_HOLD: 'orange', DISABLED: 'red', ARCHIVED: '' } as any)[status] || ''
}

async function load() {
  loading.value = true
  try {
    data.value = await getPlatformDashboard()
    const page = await getTenants({ page: 1, size: 5 })
    recent.value = page.records || []
    await nextTick()
    renderChart()
  } finally {
    loading.value = false
  }
}

function renderChart() {
  if (!chartRef.value) return
  if (!chart) chart = echarts.init(chartRef.value)
  chart.setOption({
    grid: { left: 40, right: 20, top: 30, bottom: 30 },
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: ['租户数', '正常', '试用', '到期预警', '待收账单(张)'],
      axisLine: { lineStyle: { color: '#dfe4ea' } },
      axisLabel: { color: '#7a8698' }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#f0f2f5' } },
      axisLabel: { color: '#7a8698' }
    },
    series: [{
      type: 'bar',
      barWidth: 36,
      itemStyle: {
        borderRadius: [8, 8, 0, 0],
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#ff8a5c' },
          { offset: 1, color: '#ff6b35' }
        ])
      },
      data: [
        Number(data.value.tenantTotal || 0),
        Number(data.value.normal || 0),
        Number(data.value.trial || 0),
        Number(data.value.expiring || 0),
        Number(data.value.monthBills || 0)
      ]
    }]
  })
}

onMounted(load)
</script>
