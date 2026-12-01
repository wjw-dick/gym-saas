<template>
  <el-container class="shell">
    <el-aside width="232px">
      <div class="sidebar">
        <div class="logo">
          <span class="mark">运</span>
          <span>GYMSAAS 运营</span>
        </div>
        <el-menu :default-active="route.path" router>
          <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </el-menu-item>
        </el-menu>
        <div class="sidebar-foot">
          <div>平台运营中心</div>
          <div>租户隔离 · 配额计费</div>
          <div style="margin-top: 6px">v1.0</div>
        </div>
      </div>
    </el-aside>
    <el-container>
      <el-header class="header" height="64px">
        <div class="left">
          <span class="tenant">健身房运动 SaaS 平台</span>
          <span class="crumb">/ {{ route.meta.title }}</span>
        </div>
        <div class="right">
          <el-dropdown @command="onCommand">
            <div style="display: flex; align-items: center; gap: 8px; cursor: pointer">
              <div class="avatar">{{ (user?.name || 'P').slice(0, 1) }}</div>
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
const user = getUser('platform')

const menus = [
  { path: '/platform/dashboard', title: '运营概览', icon: 'DataBoard' },
  { path: '/platform/tenants', title: '租户管理', icon: 'OfficeBuilding' },
  { path: '/platform/plans', title: '套餐与配额', icon: 'Goods' },
  { path: '/platform/bills', title: '账单与计费', icon: 'Money' },
  { path: '/platform/announcements', title: '平台公告', icon: 'Bell' },
  { path: '/platform/accounts', title: '平台账号', icon: 'Avatar' },
  { path: '/platform/settings', title: '审计与模板', icon: 'Finished' }
]

function onCommand(command: string) {
  if (command === 'logout') {
    logout('platform')
    router.push('/platform/login')
  }
}
</script>

<style scoped>
.shell { min-height: 100vh; }
</style>
