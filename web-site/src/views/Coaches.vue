<template>
  <div>
    <section class="page-hero">
      <div class="container">
        <span class="eyebrow">Coaches</span>
        <h1 class="display">专业的人，<br />带你走远。</h1>
        <p>持证教练团队，覆盖减脂、体态、力量、搏击与瑜伽。先体测，再定计划。</p>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="coach-grid">
          <div v-for="(coach, index) in coaches" :key="coach.id" class="coach-card">
            <img :src="coachImage(coach, index)" :alt="coach.name" />
            <div class="overlay">
              <h3>{{ coach.name }}</h3>
              <p>{{ coach.specialties }}</p>
              <p style="margin-top:8px; color:rgba(255,255,255,.5)">{{ coach.certificates }}</p>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="section" style="background:#fff">
      <div class="container">
        <div class="section-head">
          <div>
            <span class="eyebrow">Coaching</span>
            <h2 class="display section-title" style="font-size:clamp(34px,4vw,58px)">私教能做什么。</h2>
          </div>
          <p class="section-desc">不是陪你练，而是帮你建立可执行的训练与恢复节奏。</p>
        </div>
        <div class="store-grid">
          <div class="store-card"><div class="body">
            <h3>体测与目标拆解</h3>
            <p>体脂、围度、力量基线，先测量再定计划，每月复测。</p>
          </div></div>
          <div class="store-card"><div class="body">
            <h3>动作与安全</h3>
            <p>深蹲、硬拉、推举的动作模式纠正，降低受伤风险。</p>
          </div></div>
          <div class="store-card"><div class="body">
            <h3>饮食与恢复</h3>
            <p>按训练量给饮食建议，安排休息日与有氧配比。</p>
          </div></div>
        </div>
        <div style="text-align:center; margin-top:36px">
          <router-link to="/contact" class="btn">预约私教体验</router-link>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { coachImage, siteState } from '../store/site'

const coaches = computed(() => siteState.home?.coaches || [])
</script>
