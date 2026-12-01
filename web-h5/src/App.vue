<template>
  <router-view />
  <TabBar v-if="route.meta.tab" />
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router'
import TabBar from './components/TabBar.vue'

const route = useRoute()
</script>
