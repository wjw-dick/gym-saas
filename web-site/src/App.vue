<template>
  <SiteHeader />
  <main>
    <div v-if="siteState.loading && !siteState.home" class="loading-screen">
      <div class="loading-mark">LIKEFIT</div>
      <p>正在加载品牌内容…</p>
    </div>
    <div v-else-if="siteState.error && !siteState.home" class="loading-screen">
      <b>官网内容加载失败</b>
      <p>{{ siteState.error }}</p>
      <button class="btn ghost small" @click="retry">重新加载</button>
    </div>
    <router-view v-else />
  </main>
  <SiteFooter />
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import SiteHeader from './components/SiteHeader.vue'
import SiteFooter from './components/SiteFooter.vue'
import { loadHome, siteState } from './store/site'

async function retry() {
  try { await loadHome(true) } catch { /* 已在状态中提示 */ }
}

onMounted(retry)
</script>

<style scoped>
.loading-screen {
  min-height: 60vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 14px;
  color: var(--muted);
}
.loading-mark {
  font-family: "Arial Black", Impact, sans-serif;
  font-size: 40px;
  letter-spacing: -0.06em;
  color: var(--ink);
}
</style>
