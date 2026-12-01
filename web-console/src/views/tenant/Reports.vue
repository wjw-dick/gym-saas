<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">统计报表</h1>
        <p class="page-sub">经营日报、门店对比、课程到课与会员活跃；口径统一，页面展示口径说明。</p>
      </div>
      <div style="display: flex; gap: 10px">
        <el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期"
          end-placeholder="结束日期" style="width: 260px" @change="load" />
        <el-button :icon="Refresh" @click="load">刷新</el-button>
      </div>
    </div>

    <div class="stat-grid">
      <div class="stat-card"><div class="stat-label">区间实收</div><div class="stat-value">¥{{ Number(overview.revenue || 0).toLocaleString('zh-CN') }}</div><div class="stat-foot">已支付订单实付合计</div></div>
      <div class="stat-card"><div class="stat-label">订单数</div><div class="stat-value">{{ overview.orderCount || 0 }}</div><div class="stat-foot">已支付订单</div></div>
      <div class="stat-card"><div class="stat-label">新增会员</div><div class="stat-value">{{ overview.newMembers || 0 }}</div><div class="stat-foot">区间内建档会员</div></div>
      <div class="stat-card"><div class="stat-label">预约 / 签到</div><div class="stat-value">{{ overview.bookingCount || 0 }} / {{ overview.checkedInCount || 0 }}</div><div class="stat-foot">退款 ¥{{ overview.refundAmount || 0 }}</div></div>
    </div>

    <div class="card card-pad" style="margin-top: 16px">
      <div style="display: flex; justify-content: space-between; align-items: center">
        <b>收入与订单趋势</b>
        <span class="muted" style="font-size: 12px">口径：支付成功订单，按支付时间归集</span>
      </div>
      <div ref="chartRef" class="chart-box" style="height: 320px"></div>
    </div>

    <div class="split-grid" style="margin-top: 16px">
      <div class="card card-pad">
        <b>门店对比</b>
        <el-table :data="storeRows" size="small" style="margin-top: 10px">
          <el-table-column prop="storeName" label="门店" min-width="150" />
          <el-table-column label="实收" width="120">
            <template #default="{ row }">¥{{ row.revenue }}</template>
          </el-table-column>
          <el-table-column prop="orderCount" label="订单" width="80" />
          <el-table-column prop="memberCount" label="会员" width="80" />
        </el-table>
      </div>
      <div class="card card-pad">
        <b>会员与教练评价</b>
        <el-descriptions :column="1" border size="small" style="margin-top: 10px">
          <el-descriptions-item label="会员总数">{{ memberSummary.total || 0 }}</el-descriptions-item>
          <el-descriptions-item label="区间新增">{{ memberSummary.newMembers || 0 }}</el-descriptions-item>
          <el-descriptions-item label="区间活跃（有支付）">{{ memberSummary.activeMembers || 0 }}</el-descriptions-item>
        </el-descriptions>
        <div v-if="(memberSummary.coachEvaluations || []).length" style="margin-top: 12px">
          <div v-for="item in memberSummary.coachEvaluations" :key="item.coachId" class="eval-row">
            <span>教练 #{{ item.coachId }}</span>
            <span>{{ item.avgScore }} 分 · {{ item.evaluations }} 条</span>
          </div>
        </div>
      </div>
    </div>

    <div class="card table-card" style="margin-top: 16px">
      <div class="toolbar"><b>课程到课明细</b><span class="muted" style="font-size: 12px">到课率 = 签到数 / 有效预约数</span></div>
      <el-table :data="courseRows" size="small" stripe>
        <el-table-column prop="title" label="课程" min-width="160" />
        <el-table-column label="上课时间" width="160">
          <template #default="{ row }">{{ (row.startTime || '').replace('T', ' ').slice(0, 16) }}</template>
        </el-table-column>
        <el-table-column prop="quota" label="名额" width="80" />
        <el-table-column prop="booked" label="预约" width="80" />
        <el-table-column prop="checkedIn" label="签到" width="80" />
        <el-table-column prop="cancelled" label="取消" width="80" />
        <el-table-column prop="noShow" label="爽约" width="80" />
        <el-table-column label="到课率" width="100">
          <template #default="{ row }">{{ row.attendanceRate }}%</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { Refresh } from '@element-plus/icons-vue'
import { getCourseReport, getMemberReport, getReportOverview, getStoreReport } from '../../api'
import { addDays, localDate } from '../../utils/date'

const range = ref<[string, string]>([addDays(-29), localDate()])
const overview = ref<any>({})
const storeRows = ref<any[]>([])
const courseRows = ref<any[]>([])
const memberSummary = ref<any>({})
const chartRef = ref<HTMLElement>()
let chart: echarts.ECharts | null = null

async function load() {
  const params = { start: range.value?.[0], end: range.value?.[1] }
  const [o, s, c, m] = await Promise.all([
    getReportOverview(params), getStoreReport(params), getCourseReport(params), getMemberReport(params)
  ])
  overview.value = o
  storeRows.value = s
  courseRows.value = c
  memberSummary.value = m
  await nextTick()
  render()
}

function render() {
  if (!chartRef.value) return
  if (!chart) chart = echarts.init(chartRef.value)
  const daily = overview.value.daily || []
  chart.setOption({
    grid: { left: 54, right: 50, top: 36, bottom: 30 },
    tooltip: { trigger: 'axis' },
    legend: { data: ['实收金额', '订单数'], right: 10, top: 0, textStyle: { color: '#6b7686' } },
    xAxis: {
      type: 'category', data: daily.map((d: any) => d.date),
      axisLine: { lineStyle: { color: '#e3e7ec' } }, axisLabel: { color: '#7a8698' }
    },
    yAxis: [
      { type: 'value', name: '金额', splitLine: { lineStyle: { color: '#f2f4f7' } }, axisLabel: { color: '#7a8698' } },
      { type: 'value', name: '订单', splitLine: { show: false }, axisLabel: { color: '#7a8698' } }
    ],
    series: [
      {
        name: '实收金额', type: 'line', smooth: true, symbolSize: 6,
        lineStyle: { width: 3, color: '#ff6b35' }, itemStyle: { color: '#ff6b35' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(255,107,53,0.24)' }, { offset: 1, color: 'rgba(255,107,53,0.02)' }
          ])
        },
        data: daily.map((d: any) => d.revenue)
      },
      {
        name: '订单数', type: 'bar', yAxisIndex: 1, barWidth: 12,
        itemStyle: { color: '#1a73e8', borderRadius: [5, 5, 0, 0] },
        data: daily.map((d: any) => d.orders)
      }
    ]
  })
}

onMounted(load)
</script>

<style scoped>
.eval-row {
  display: flex;
  justify-content: space-between;
  padding: 8px 2px;
  border-bottom: 1px dashed #eef0f3;
  font-size: 13px;
}
</style>
