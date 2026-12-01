<template>
  <header class="site-header">
    <div class="container inner">
      <router-link to="/" class="logo">
        <span>LIKEFIT</span><span class="dot"></span><small>力刻健身</small>
      </router-link>
      <nav class="nav">
        <router-link v-for="item in navs" :key="item.path" :to="item.path"
          :class="{ active: isActive(item.path) }">{{ t(item.key) }}</router-link>
      </nav>
      <div class="header-actions">
        <div class="lang-switch">
          <button :class="{ active: siteState.lang === 'zh' }" @click="setLang('zh')">中</button>
          <button :class="{ active: siteState.lang === 'en' }" @click="setLang('en')">EN</button>
        </div>
        <router-link to="/contact" class="btn small">{{ t('nav.contact') }}</router-link>
        <button class="menu-toggle" @click="menuOpen = !menuOpen" aria-label="menu">☰</button>
      </div>
    </div>
    <div class="mobile-nav" :class="{ open: menuOpen }">
      <router-link v-for="item in navs" :key="item.path" :to="item.path" @click="menuOpen = false">
        {{ t(item.key) }}
      </router-link>
      <router-link to="/contact" @click="menuOpen = false">{{ t('nav.contact') }}</router-link>
    </div>
  </header>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { setLang, siteState, t } from '../store/site'

const route = useRoute()
const menuOpen = ref(false)

const navs = [
  { path: '/', key: 'nav.home' },
  { path: '/stores', key: 'nav.stores' },
  { path: '/courses', key: 'nav.courses' },
  { path: '/coaches', key: 'nav.coaches' },
  { path: '/pricing', key: 'nav.pricing' },
  { path: '/articles', key: 'nav.articles' },
  { path: '/about', key: 'nav.about' }
]

function isActive(path: string) {
  if (path === '/') return route.path === '/'
  return route.path.startsWith(path)
}

watch(() => route.fullPath, () => { menuOpen.value = false })
</script>
