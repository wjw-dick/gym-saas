<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">工作台</h1>
        <p class="page-sub">今天的客流、收入、约课与待办，按门店实时汇总。</p>
      </div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-label">今日新增会员</div>
        <div class="stat-value">{{ data.newMembers || 0 }}</div>
        <div class="stat-foot">开卡即建档案与流水</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">今日预约</div>
        <div class="stat-value">{{ data.todayBookings || 0 }}</div>
        <div class="stat-foot">已签到 {{ data.todayCheckins || 0 }} 人次</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">今日实收</div>
        <div class="stat-value">¥{{ Number(data.todayRevenue || 0).toLocaleString('zh-CN') }}</div>
        <div class="stat-foot">支付成功订单合计</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">今日课次</div>
        <div class="stat-value">{{ data.todaySchedules || 0 }}</div>
        <div class="stat-foot">已发布课表</div>
      </div>
    </div>

    <div class="split-grid" style="margin-top: 16px">
      <div class="card card-pad">
        <div style="display: flex; justify-content: space-between; align-items: center">
          <b>近 7 日经营趋势</b>
          <div style="display: flex; gap: 14px; font-size: 12px" class="muted">
            <span><i style="display:inline-block;width:8px;height:8px;border-radius:50%;background:#ff6b35;margin-right:5px"></i>实收金额</span>
            <span><i style="display:inline-block;width:8px;height:8px;border-radius:50%;background:#1a73e8;margin-right:5px"></i>预约单量</span>
          </div>
        </div>
        <div ref="chartRef" class="chart-box" style="height: 320px; margin-top: 8px"></div>
      </div>

      <div class="card card-pad">
        <div style="margin-bottom: 14px"><b>待办与异常</b></div>
        <div class="todo" @click="$router.push('/tenant/orders')">
          <div><span class="pill orange">退款</span><span style="margin-left: 10px">待审批退款</span></div>
          <b>{{ data.pendingRefunds || 0 }}</b>
        </div>
        <div class="todo" @click="$router.push('/tenant/equipment')">
          <div><span class="pill red">巡检</span><span style="margin-left: 10px">逾期未巡检</span></div>
          <b>{{ data.overdueInspections || 0 }}</b>
        </div>
        <div class="todo" @click="$router.push('/tenant/equipment')">
          <div><span class="pill blue">报修</span><span style="margin-left: 10px">待处理报修</span></div>
          <b>{{ data.pendingRepairs || 0 }}</b>
        </div>
        <el-divider style="margin: 16px 0" />
        <div style="font-size: 12px; color: #8a94a3; line-height: 1.9">
          · 退款金额超过阈值需财务二次审批<br />
          · 器械巡检逾期会在本卡片标红<br />
          · 营业时段 06:00–23:00 可用性 ≥ 99.5%
        </div>
      </div>
    </div>

    <div class="card card-pad" style="margin-top: 16px">
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px">
        <b>快捷入口</b>
        <span class="muted" style="font-size: 12px">高频操作一步直达</span>
      </div>
      <div style="display: flex; flex-wrap: wrap; gap: 10px">
        <el-button @click="$router.push('/tenant/members')">会员开卡</el-button>
        <el-button @click="$router.push('/tenant/schedules')">排课与签到</el-button>
        <el-button @click="$router.push('/tenant/orders')">订单退款</el-button>
        <el-button @click="$router.push('/tenant/venues')">场地预约</el-button>
        <el-button @click="$router.push('/tenant/reports')">经营报表</el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { Refresh } from '@element-plus/icons-vue'
import { getTenantDashboard } from '../../api'

const data = ref<any>({})
const chartRef = ref<HTMLElement>()
let chart: echarts.ECharts | null = null

async function load() {
  data.value = await getTenantDashboard()
  await nextTick()
  render()
}

function render() {
  if (!chartRef.value) return
  if (!chart) chart = echarts.init(chartRef.value)
  const trend = data.value.trend || []
  chart.setOption({
    grid: { left: 50, right: 44, top: 30, bottom: 30 },
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: trend.map((item: any) => item.date),
      axisLine: { lineStyle: { color: '#e3e7ec' } },
      axisLabel: { color: '#7a8698' }
    },
    yAxis: [
      { type: 'value', name: '金额', splitLine: { lineStyle: { color: '#f2f4f7' } }, axisLabel: { color: '#7a8698' } },
      { type: 'value', name: '预约', splitLine: { show: false }, axisLabel: { color: '#7a8698' } }
    ],
    series: [
      {
        name: '实收金额', type: 'line', smooth: true, symbolSize: 7,
        lineStyle: { width: 3, color: '#ff6b35' },
        itemStyle: { color: '#ff6b35' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(255,107,53,0.25)' },
            { offset: 1, color: 'rgba(255,107,53,0.02)' }
          ])
        },
        data: trend.map((item: any) => item.revenue)
      },
      {
        name: '预约单量', type: 'bar', yAxisIndex: 1, barWidth: 14,
        itemStyle: { color: '#1a73e8', borderRadius: [6, 6, 0, 0] },
        data: trend.map((item: any) => item.bookings)
      }
    ]
  })
}

onMounted(load)
</script>

<style scoped>
.todo {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 4px;
  border-bottom: 1px dashed #eef0f3;
  cursor: pointer;
}
.todo:hover { background: #fafbfc; }
.todo b { font-size: 20px; }
</style>
