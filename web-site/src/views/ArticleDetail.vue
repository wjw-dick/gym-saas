<template>
  <div v-if="data">
    <article class="article-detail">
      <router-link to="/articles" class="eyebrow" style="color:var(--muted)">← 返回训练手记</router-link>
      <h1>{{ data.article.title }}</h1>
      <div class="muted" style="font-size:12px">
        {{ (data.article.publishedAt || '').slice(0, 10) }}
        <span v-if="data.categoryName"> · {{ data.categoryName }}</span>
      </div>
      <div v-if="data.article.cover" class="cover">
        <img :src="data.article.cover" :alt="data.article.title" />
      </div>
      <div class="content" v-html="data.article.content || '<p>正文整理中。</p>'"></div>
    </article>

    <section v-if="data.related?.length" class="section" style="background:#fff">
      <div class="container">
        <span class="eyebrow">Read next</span>
        <h2 class="display section-title" style="font-size:clamp(30px,3.6vw,48px)">继续阅读</h2>
        <div class="article-grid" style="grid-template-columns:repeat(3,1fr); margin-top:30px">
          <router-link v-for="item in data.related" :key="item.id" :to="`/articles/${item.id}`" class="article-card">
            <div class="cover">
              <img :src="item.cover || fallback" :alt="item.title" />
            </div>
            <div class="body">
              <span class="date">{{ (item.publishedAt || '').slice(0, 10) }}</span>
              <h3>{{ item.title }}</h3>
              <p>{{ item.summary }}</p>
            </div>
          </router-link>
        </div>
      </div>
    </section>

    <section class="cta-band" :style="{ backgroundImage: `url(${ctaImage})` }">
      <div class="container">
        <div>
          <span class="eyebrow" style="color:rgba(255,255,255,.5)">Start</span>
          <h2 class="display" style="font-size:clamp(36px,5vw,64px)">看完就练，<br />别等明天。</h2>
          <p>预约一次免费体验，让教练帮你把文章里的方法变成计划。</p>
        </div>
        <LeadForm source="ARTICLE" />
      </div>
    </section>
  </div>
  <div v-else class="article-detail">
    <p class="muted">加载文章…</p>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import LeadForm from '../components/LeadForm.vue'
import { siteArticle } from '../api'
import { siteState } from '../store/site'

const route = useRoute()
const data = ref<any>(null)
const fallback = 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=minimal%20fitness%20journal%20flat%20lay%20with%20dumbbell%2C%20towel%20and%20notebook%20on%20dark%20surface%2C%20editorial%20photography&image_size=landscape_4_3'
const ctaImage = 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=group%20fitness%20class%20in%20a%20dark%20studio%20with%20orange%20lighting%2C%20people%20training%20with%20kettlebells%2C%20energetic%20cinematic%20photography&image_size=landscape_16_9'

async function load() {
  const id = Number(route.params.id)
  if (!id) return
  data.value = await siteArticle(siteState.tenantCode, id)
  document.title = `${data.value.article.title} · 力刻健身`
}

watch(() => route.params.id, load)
onMounted(load)
</script>
