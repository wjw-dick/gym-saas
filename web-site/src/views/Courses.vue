<template>
  <div>
    <section class="page-hero">
      <div class="container">
        <span class="eyebrow">Classes</span>
        <h1 class="display">课程<br />体系。</h1>
        <p>从燃脂、力量到瑜伽与私教。按目标选课，按卡种核销，每节课都有记录。</p>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="filter-row">
          <button :class="{ active: filter === '' }" @click="filter = ''">全部</button>
          <button v-for="type in types" :key="type.value" :class="{ active: filter === type.value }"
            @click="filter = type.value">{{ type.label }}</button>
        </div>
        <div class="course-list">
          <div v-for="(course, index) in filtered" :key="course.id" class="course-row">
            <span class="no">0{{ index + 1 }}</span>
            <div>
              <h3>{{ course.name }}</h3>
              <div style="margin-top:8px">
                <span class="tag orange">{{ courseType(course.courseType) }}</span>
                <span class="tag">{{ course.difficulty === 'EASY' ? '入门' : '进阶' }}</span>
              </div>
            </div>
            <span class="meta">{{ course.duration }} 分钟</span>
            <span class="meta">消耗 {{ course.consumeTimes }} 次</span>
            <router-link to="/contact" class="action btn ghost small">预约</router-link>
          </div>
        </div>
      </div>
    </section>

    <section class="section" style="background:#fff">
      <div class="container">
        <div class="about-grid">
          <div>
            <span class="eyebrow">How it works</span>
            <h2 class="display" style="font-size:clamp(34px,4vw,58px); margin:14px 0 22px">怎么约，<br />怎么练。</h2>
            <p style="color:var(--muted); line-height:2">
              1. 选卡：期限卡、次卡或私教课时包。<br />
              2. 约课：会员中心选日期与课程，满员可候补。<br />
              3. 签到：到店出示签到码，核销后自动扣次。<br />
              4. 评价：课后可评价教练，数据进入教练绩效。
            </p>
            <router-link to="/contact" class="btn" style="margin-top:20px">预约体验</router-link>
          </div>
          <div class="about-image">
            <img :src="image" alt="团课训练" />
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { siteState } from '../store/site'

const filter = ref('')
const courses = computed(() => siteState.home?.courses || [])
const types = [
  { value: 'GROUP', label: '团课' },
  { value: 'PT', label: '私教' },
  { value: 'SMALL', label: '小班' },
  { value: 'PUBLIC', label: '公开课' }
]
const filtered = computed(() => filter.value ? courses.value.filter(c => c.courseType === filter.value) : courses.value)
const image = 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=group%20fitness%20class%20in%20a%20dark%20studio%2C%20people%20doing%20functional%20training%2C%20orange%20accent%20lighting%2C%20cinematic%20editorial%20photography&image_size=portrait_4_3'

function courseType(type: string) {
  return ({ GROUP: '团课', PT: '私教', SMALL: '小班', PUBLIC: '公开课' } as any)[type] || type
}
</script>
