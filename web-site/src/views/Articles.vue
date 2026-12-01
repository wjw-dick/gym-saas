<template>
  <div>
    <section class="page-hero">
      <div class="container">
        <span class="eyebrow">Journal</span>
        <h1 class="display">训练手记。</h1>
        <p>训练方法、营养建议与会员故事。把训练写进日常。</p>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="filter-row">
          <button :class="{ active: !categoryId }" @click="selectCategory(undefined)">全部</button>
          <button v-for="category in categories" :key="category.id"
            :class="{ active: categoryId === category.id }" @click="selectCategory(category.id)">
            {{ category.name }}
          </button>
        </div>

        <div class="article-grid">
          <router-link v-for="article in articles" :key="article.id" :to="`/articles/${article.id}`" class="article-card">
            <div class="cover">
              <img :src="article.cover || fallback" :alt="article.title" />
            </div>
            <div class="body">
              <span class="date">{{ (article.publishedAt || '').slice(0, 10) }}</span>
              <h3>{{ content(article, 'title') }}</h3>
              <p>{{ article.summary }}</p>
            </div>
          </router-link>
        </div>
        <div v-if="!articles.length" style="text-align:center; padding:60px 0; color:var(--muted)">暂无文章</div>
        <div v-if="articles.length < total" style="text-align:center; margin-top:34px">
          <button class="btn ghost" :disabled="loading" @click="loadMore">{{ loading ? '加载中…' : '加载更多' }}</button>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { siteArticles } from '../api'
import { content, siteState } from '../store/site'

const articles = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const categoryId = ref<number>()
const categories = computed(() => siteState.home?.articleCategories || [])
const fallback = 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=minimal%20fitness%20journal%20flat%20lay%20with%20dumbbell%2C%20towel%20and%20notebook%20on%20dark%20surface%2C%20editorial%20photography&image_size=landscape_4_3'

async function load(reset = false) {
  loading.value = true
  try {
    if (reset) { page.value = 1; articles.value = [] }
    const data = await siteArticles(siteState.tenantCode, { page: page.value, size: 9, categoryId: categoryId.value })
    articles.value = reset ? data.records : articles.value.concat(data.records)
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function loadMore() {
  page.value++
  load()
}

function selectCategory(id?: number) {
  categoryId.value = id
  load(true)
}

onMounted(() => load(true))
</script>
