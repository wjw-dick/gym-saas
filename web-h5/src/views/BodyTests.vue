<template>
  <div class="page">
    <van-nav-bar title="体测记录" left-arrow class="page-nav" @click-left="$router.back()" />

    <div class="page-pad">
      <div v-for="test in tests" :key="test.id" class="order-card">
        <div class="order-top">
          <div>
            <div class="order-title">{{ test.testDate }} 体测</div>
            <div class="order-no">{{ test.remark || '教练录入' }}</div>
          </div>
          <span class="mini-tag blue" v-if="bmi(test)">BMI {{ bmi(test) }}</span>
        </div>
        <div style="display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; margin-top: 12px">
          <div class="metric"><b>{{ test.weight || '-' }}</b><span>体重 kg</span></div>
          <div class="metric"><b>{{ test.bodyFat || '-' }}</b><span>体脂 %</span></div>
          <div class="metric"><b>{{ test.muscle || '-' }}</b><span>肌肉 kg</span></div>
          <div class="metric"><b>{{ test.waist || '-' }}</b><span>腰围 cm</span></div>
          <div class="metric"><b>{{ test.hip || '-' }}</b><span>臀围 cm</span></div>
          <div class="metric"><b>{{ test.height || '-' }}</b><span>身高 cm</span></div>
        </div>
      </div>
      <van-empty v-if="!tests.length" description="暂无体测记录，可联系教练录入" image-size="80" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getBodyTests } from '../api'

const tests = ref<any[]>([])

function bmi(test: any) {
  const height = Number(test.height)
  const weight = Number(test.weight)
  if (!height || !weight) return ''
  return (weight / ((height / 100) * (height / 100))).toFixed(1)
}

onMounted(async () => {
  tests.value = await getBodyTests()
})
</script>

<style scoped>
.metric {
  background: #f8f9fb;
  border-radius: 12px;
  padding: 10px;
  text-align: center;
}
.metric b { display: block; font-size: 16px; }
.metric span { font-size: 11px; color: #9aa3b2; }
</style>
