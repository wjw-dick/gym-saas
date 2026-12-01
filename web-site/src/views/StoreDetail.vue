<template>
  <div v-if="data">
    <section class="hero" :style="{ backgroundImage: `url(${cover})`, minHeight: '62vh' }">
      <div class="container" style="padding-bottom:40px">
        <div class="hero-tag"><span></span>CLUB · {{ data.store.code }}</div>
        <h1 class="display" style="font-size:clamp(44px,6vw,92px)">{{ data.store.name }}</h1>
        <div class="hero-bottom" style="margin-top:20px">
          <p class="hero-copy">{{ data.store.address }}<br />{{ data.store.businessHours }} · {{ data.store.phone }}</p>
          <router-link to="/contact" class="btn light">预约到店</router-link>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="about-grid">
          <div>
            <span class="eyebrow">Facilities</span>
            <h2 class="display" style="font-size:clamp(34px,4vw,58px); margin:14px 0 20px">设施与服务</h2>
            <div style="display:flex; flex-wrap:wrap; gap:8px">
              <span v-for="f in facilities" :key="f" class="tag orange">{{ f }}</span>
            </div>
            <div class="about-numbers">
              <div><b>{{ data.coaches?.length || 0 }}</b><span>Coaches</span></div>
              <div><b>{{ data.courses?.length || 0 }}</b><span>Classes</span></div>
              <div><b>{{ data.store.businessHours }}</b><span>Open</span></div>
            </div>
          </div>
          <div class="about-image">
            <img :src="cover" :alt="data.store.name" />
          </div>
        </div>
      </div>
    </section>

    <section v-if="data.coaches?.length" class="section" style="background:#fff">
      <div class="container">
        <span class="eyebrow">Coaches</span>
        <h2 class="display section-title" style="font-size:clamp(34px,4vw,58px)">本店教练</h2>
        <div class="coach-grid" style="margin-top:32px">
          <div v-for="(coach, index) in data.coaches" :key="coach.id" class="coach-card">
            <img :src="coachImage(coach, index)" :alt="coach.name" />
            <div class="overlay">
              <h3>{{ coach.name }}</h3>
              <p>{{ coach.specialties }}</p>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <span class="eyebrow">Classes</span>
        <h2 class="display section-title" style="font-size:clamp(34px,4vw,58px)">可上课程</h2>
        <div class="course-list" style="margin-top:28px">
          <div v-for="(course, index) in data.courses" :key="course.id" class="course-row">
            <span class="no">0{{ index + 1 }}</span>
            <h3>{{ course.name }}</h3>
            <span class="meta">{{ course.duration }} 分钟</span>
            <span class="meta">消耗 {{ course.consumeTimes }} 次</span>
            <span class="action"><span class="tag">{{ course.courseType === 'PT' ? '私教' : '团课' }}</span></span>
          </div>
        </div>
      </div>
    </section>

    <section class="cta-band" :style="{ backgroundImage: `url(${cover})` }">
      <div class="container">
        <div>
          <span class="eyebrow" style="color:rgba(255,255,255,.5)">Visit</span>
          <h2 class="display" style="font-size:clamp(36px,5vw,64px)">来店里<br />练一节。</h2>
          <p>留下联系方式，顾问会为你安排免费体验与体测。</p>
        </div>
        <LeadForm :source="`STORE_${data.store.id}`" />
      </div>
    </section>
  </div>
  <div v-else class="section container" style="min-height:50vh">
    <p class="muted">加载门店信息…</p>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import LeadForm from '../components/LeadForm.vue'
import { siteStore } from '../api'
import { coachImage, siteState, storeImage } from '../store/site'

const route = useRoute()
const data = ref<any>(null)

const facilities = computed(() => String(data.value?.store?.facilities || '').split(',').filter(Boolean))
const cover = computed(() => data.value ? storeImage(data.value.store, Number(route.params.id) % 3) : '')

async function load() {
  const id = Number(route.params.id)
  if (!id) return
  data.value = await siteStore(siteState.tenantCode, id)
  document.title = `${data.value.store.name} · 力刻健身`
}

watch(() => route.params.id, load)
onMounted(load)
</script>
