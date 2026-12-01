<template>
  <div>
    <section class="page-hero">
      <div class="container">
        <span class="eyebrow">Book a visit</span>
        <h1 class="display">先来<br />练一节。</h1>
        <p>免费体验一次团课或私教，含体测与训练建议。留下联系方式，顾问会在营业时间内联系你。</p>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="about-grid">
          <LeadForm source="CONTACT" />
          <div>
            <span class="eyebrow">Contact</span>
            <h2 class="display" style="font-size:clamp(34px,4vw,58px); margin:14px 0 22px">找到我们。</h2>
            <div v-for="store in stores" :key="store.id" style="padding:16px 0; border-bottom:1px solid var(--line)">
              <b style="font-size:17px">{{ store.name }}</b>
              <p style="color:var(--muted); margin:6px 0 0; font-size:13px; line-height:1.8">
                {{ store.address }}<br />{{ store.businessHours }} · {{ store.phone }}
              </p>
            </div>
            <div style="margin-top:22px; color:var(--muted); font-size:13px; line-height:2">
              品牌合作 / 企业团建：bd@likefit.demo<br />
              客服时间：09:00–21:00<br />
              地址：杭州市西湖区文三路 100 号力刻健身
            </div>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import LeadForm from '../components/LeadForm.vue'
import { siteState } from '../store/site'

const stores = computed(() => siteState.home?.stores || [])
</script>
