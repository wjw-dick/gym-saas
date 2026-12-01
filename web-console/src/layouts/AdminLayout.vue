<template>
  <el-container class="shell">
    <el-aside width="232px">
      <div class="sidebar">
        <div class="logo">
          <span class="mark">力</span>
          <span>力刻健身 SaaS</span>
        </div>
        <el-menu :default-active="route.path" router>
          <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </el-menu-item>
        </el-menu>
        <div class="sidebar-foot">
          <div>{{ user?.tenantName || '健身品牌租户' }}</div>
          <div>租户编码：{{ user?.tenantCode }}</div>
          <div style="margin-top: 6px">v1.0 · 多租户版</div>
        </div>
      </div>
    </el-aside>
    <el-container>
      <el-header class="header" height="64px">
        <div class="left">
          <span class="tenant">{{ user?.tenantName || '租户后台' }}</span>
          <span class="crumb">/ {{ route.meta.title }}</span>
        </div>
        <div class="right">
          <el-tag type="success" effect="plain" size="small">营业中</el-tag>
          <el-dropdown @command="onCommand">
            <div style="display: flex; align-items: center; gap: 8px; cursor: pointer">
              <div class="avatar">{{ (user?.name || 'A').slice(0, 1) }}</div>
              <span>{{ user?.name }}</span>
              <el-icon><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      <el-main style="padding: 0; min-height: calc(100vh - 64px)">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { getUser, logout } from '../utils/auth'

const route = useRoute()
const router = useRouter()
const user = getUser('tenant')

const menus = [
  { path: '/tenant/dashboard', title: '工作台', icon: 'Odometer' },
  { path: '/tenant/members', title: '会员管理', icon: 'User' },
  { path: '/tenant/schedules', title: '课程与约课', icon: 'Calendar' },
  { path: '/tenant/orders', title: '订单与退款', icon: 'Tickets' },
  { path: '/tenant/venues', title: '场地预约', icon: 'Grid' },
  { path: '/tenant/stores', title: '门店与员工', icon: 'OfficeBuilding' },
  { path: '/tenant/equipment', title: '门店设备', icon: 'Tools' },
  { path: '/tenant/marketing', title: '营销与渠道', icon: 'Present' },
  { path: '/tenant/supply', title: '供应商', icon: 'Van' },
  { path: '/tenant/cms', title: 'CMS 官网', icon: 'Document' },
  { path: '/tenant/wechat', title: '公众号运营', icon: 'ChatDotRound' },
  { path: '/tenant/reports', title: '统计报表', icon: 'DataLine' },
  { path: '/tenant/system', title: '系统配置', icon: 'Setting' }
]

function onCommand(command: string) {
  if (command === 'logout') {
    logout('tenant')
    router.push('/tenant/login')
  }
}
</script>

<style scoped>
.shell { min-height: 100vh; }
</style>
