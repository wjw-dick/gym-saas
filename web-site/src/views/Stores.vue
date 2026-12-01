<template>
  <div>
    <section class="page-hero">
      <div class="container">
        <span class="eyebrow">Clubs</span>
        <h1 class="display">找到<br />你的主场。</h1>
        <p>三家门店，同城通练。器械、团操房、私教区与恒温泳池，按你的生活半径选择。</p>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="store-grid">
          <router-link v-for="(store, index) in stores" :key="store.id" :to="`/stores/${store.id}`" class="store-card">
            <div class="thumb">
              <img :src="storeImage(store, index)" :alt="store.name" />
              <span class="index">0{{ index + 1 }}</span>
            </div>
            <div class="body">
              <h3>{{ store.name }}</h3>
              <p>{{ store.address }}</p>
              <div style="margin-top:10px">
                <span v-for="f in facilities(store)" :key="f" class="tag">{{ f }}</span>
              </div>
              <div class="store-meta">
                <span>{{ store.businessHours }}</span>
                <span>查看详情 →</span>
              </div>
            </div>
          </router-link>
        </div>
      </div>
    </section>

    <section class="section" style="background:#fff">
      <div class="container cta-band" style="padding:0; background:none">
        <div>
          <span class="eyebrow">Visit</span>
          <h2 class="display" style="color:var(--ink); font-size:clamp(36px,4vw,64px)">不知道选哪家？<br />来一次体测。</h2>
          <p style="color:var(--muted)">会籍顾问会根据你的通勤、训练目标与时间，推荐合适的门店和卡种。</p>
        </div>
        <LeadForm source="STORES" />
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import LeadForm from '../components/LeadForm.vue'
import { siteState, storeImage } from '../store/site'

const stores = computed(() => siteState.home?.stores || [])

function facilities(store: any) {
  return String(store.facilities || '').split(',').filter(Boolean).slice(0, 4)
}
</script>
