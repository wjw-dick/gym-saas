<template>
  <div v-if="siteState.home">
    <section class="hero" :style="{ backgroundImage: `url(${heroImage})` }">
      <div class="container">
        <div class="hero-tag"><span></span>{{ t('hero.tag') }}</div>
        <h1 class="display">
          训练，<br />是唯一的<em>答案</em>。
        </h1>
        <div class="hero-bottom">
          <div>
            <p class="hero-copy">{{ t('hero.copy') }}</p>
            <div style="display:flex; gap:12px; margin-top: 26px">
              <router-link to="/contact" class="btn light">{{ t('hero.cta') }}</router-link>
              <router-link to="/courses" class="btn ghost" style="border-color:rgba(255,255,255,.35); color:#fff">
                {{ t('hero.cta2') }}
              </router-link>
            </div>
          </div>
          <div class="hero-stats">
            <div><b>{{ home.stores?.length || 0 }}</b><span>{{ t('stat.clubs') }}</span></div>
            <div><b>2,000+</b><span>{{ t('stat.members') }}</span></div>
            <div><b>60+</b><span>{{ t('stat.classes') }}</span></div>
          </div>
        </div>
      </div>
    </section>

    <div class="marquee">
      <div class="marquee-track">
        <span v-for="n in 2" :key="n">
          Strength <i>◆</i> Endurance <i>◆</i> Discipline <i>◆</i> Community <i>◆</i>
          Strength <i>◆</i> Endurance <i>◆</i> Discipline <i>◆</i> Community <i>◆</i>
        </span>
      </div>
    </div>

    <section class="section">
      <div class="container about-grid">
        <div class="about-image">
          <img :src="aboutImage" alt="力刻健身训练细节" />
        </div>
        <div class="about-copy">
          <span class="eyebrow">{{ t('about.eyebrow') }}</span>
          <h2 class="display" v-html="t('about.title')"></h2>
          <p>{{ t('about.copy') }}</p>
          <div class="about-numbers">
            <div><b>2018</b><span>Founded</span></div>
            <div><b>3</b><span>Clubs</span></div>
            <div><b>18</b><span>Coaches</span></div>
          </div>
        </div>
      </div>
    </section>

    <section class="section" style="background:#fff">
      <div class="container">
        <div class="section-head">
          <div>
            <span class="eyebrow">{{ t('stores.eyebrow') }}</span>
            <h2 class="display section-title" v-html="t('stores.title')"></h2>
          </div>
          <router-link to="/stores" class="btn ghost small">{{ t('common.viewAll') }}</router-link>
        </div>
        <div class="store-grid">
          <router-link v-for="(store, index) in home.stores" :key="store.id" :to="`/stores/${store.id}`" class="store-card">
            <div class="thumb">
              <img :src="storeImage(store, index)" :alt="store.name" />
              <span class="index">0{{ index + 1 }}</span>
            </div>
            <div class="body">
              <h3>{{ store.name }}</h3>
              <p>{{ store.address }}</p>
              <div class="store-meta">
                <span>{{ store.businessHours }}</span>
                <span>{{ store.phone }}</span>
              </div>
            </div>
          </router-link>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="section-head">
          <div>
            <span class="eyebrow">{{ t('courses.eyebrow') }}</span>
            <h2 class="display section-title" v-html="t('courses.title')"></h2>
          </div>
          <router-link to="/courses" class="btn ghost small">{{ t('common.viewAll') }}</router-link>
        </div>
        <div class="course-list">
          <router-link v-for="(course, index) in home.courses?.slice(0, 4)" :key="course.id" to="/courses" class="course-row">
            <span class="no">0{{ index + 1 }}</span>
            <h3>{{ course.name }}</h3>
            <span class="meta">{{ courseType(course.courseType) }} · {{ course.duration }} 分钟</span>
            <span class="meta">消耗 {{ course.consumeTimes }} 次</span>
            <span class="action"><span class="tag orange">查看</span></span>
          </router-link>
        </div>
      </div>
    </section>

    <section class="section" style="background:#fff">
      <div class="container">
        <div class="section-head">
          <div>
            <span class="eyebrow">{{ t('coaches.eyebrow') }}</span>
            <h2 class="display section-title" v-html="t('coaches.title')"></h2>
          </div>
          <router-link to="/coaches" class="btn ghost small">{{ t('common.viewAll') }}</router-link>
        </div>
        <div class="coach-grid">
          <router-link v-for="(coach, index) in home.coaches?.slice(0, 3)" :key="coach.id" to="/coaches" class="coach-card">
            <img :src="coachImage(coach, index)" :alt="coach.name" />
            <div class="overlay">
              <h3>{{ coach.name }}</h3>
              <p>{{ coach.specialties }}</p>
            </div>
          </router-link>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="section-head">
          <div>
            <span class="eyebrow">{{ t('pricing.eyebrow') }}</span>
            <h2 class="display section-title" v-html="t('pricing.title')"></h2>
          </div>
          <router-link to="/pricing" class="btn ghost small">{{ t('common.viewAll') }}</router-link>
        </div>
        <div class="pricing-grid">
          <div v-for="(type, index) in home.cardTypes?.slice(0, 4)" :key="type.id"
            class="price-card" :class="{ featured: index === 1 }">
            <span class="type">{{ cardTypeText(type.cardType) }}</span>
            <h3>{{ type.name }}</h3>
            <div class="price">¥{{ type.price }}<small> 起</small></div>
            <ul>
              <li v-if="type.cardType === 'TIMES'">{{ type.totalTimes }} 次团课</li>
              <li v-else-if="type.cardType === 'PT'">{{ type.lessonCount }} 节私教</li>
              <li v-else-if="type.cardType === 'CASH'">储值 ¥{{ type.initAmount }}</li>
              <li v-else>有效期 {{ type.validDays }} 天</li>
              <li>适用：{{ type.courseScope }}</li>
              <li>{{ type.storeScope }}</li>
            </ul>
            <router-link to="/contact" class="btn small" :class="index === 1 ? '' : 'ghost'">{{ t('common.book') }}</router-link>
          </div>
        </div>
      </div>
    </section>

    <section class="section" style="background:#fff">
      <div class="container">
        <div class="section-head">
          <div>
            <span class="eyebrow">{{ t('articles.eyebrow') }}</span>
            <h2 class="display section-title" v-html="t('articles.title')"></h2>
          </div>
          <router-link to="/articles" class="btn ghost small">{{ t('common.viewAll') }}</router-link>
        </div>
        <div class="article-grid">
          <router-link v-for="article in home.articles?.slice(0, 3)" :key="article.id"
            :to="`/articles/${article.id}`" class="article-card">
            <div class="cover">
              <img :src="article.cover || articleFallback" :alt="content(article, 'title')" />
            </div>
            <div class="body">
              <span class="date">{{ (article.publishedAt || '').slice(0, 10) }}</span>
              <h3>{{ content(article, 'title') }}</h3>
              <p>{{ article.summary }}</p>
            </div>
          </router-link>
        </div>
      </div>
    </section>

    <section class="cta-band" :style="{ backgroundImage: `url(${ctaImage})` }">
      <div class="container">
        <div>
          <span class="eyebrow" style="color:rgba(255,255,255,.5)">{{ t('nav.contact') }}</span>
          <h2 class="display" v-html="t('cta.title')"></h2>
          <p>{{ t('cta.copy') }}</p>
        </div>
        <LeadForm source="HOME_CTA" />
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import LeadForm from '../components/LeadForm.vue'
import { content, coachImage, siteState, storeImage, t } from '../store/site'

const home = computed(() => siteState.home || {})
const heroImage = 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=cinematic%20wide%20shot%20of%20a%20premium%20dark%20gym%20interior%2C%20athlete%20training%20with%20battle%20ropes%2C%20orange%20rim%20light%2C%20dramatic%20high%20contrast%2C%20editorial%20photography&image_size=landscape_16_9'
const aboutImage = 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=close%20up%20of%20barbell%20and%20weights%20with%20chalk%20dust%20in%20a%20dark%20premium%20gym%2C%20warm%20orange%20lighting%2C%20editorial%20still%20life&image_size=portrait_4_3'
const ctaImage = 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=group%20fitness%20class%20in%20a%20dark%20studio%20with%20orange%20lighting%2C%20people%20training%20with%20kettlebells%2C%20energetic%20cinematic%20photography&image_size=landscape_16_9'
const articleFallback = 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=minimal%20fitness%20journal%20flat%20lay%20with%20dumbbell%2C%20towel%20and%20notebook%20on%20dark%20surface%2C%20editorial%20photography&image_size=landscape_4_3'

function courseType(type: string) {
  return ({ GROUP: '团课', PT: '私教', SMALL: '小班', PUBLIC: '公开课' } as any)[type] || type
}
function cardTypeText(type: string) {
  return ({ PERIOD: '期限卡', TIMES: '次卡', CASH: '储值卡', PT: '私教课时包' } as any)[type] || type
}
</script>
