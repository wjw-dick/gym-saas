<template>
  <div>
    <section class="page-hero">
      <div class="container">
        <span class="eyebrow">Membership</span>
        <h1 class="display">选一张卡，<br />开始训练。</h1>
        <p>所有卡种支持门店通练；私教课时包按节核销，过期前 7 天提醒。</p>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="pricing-grid">
          <div v-for="(type, index) in cardTypes" :key="type.id" class="price-card"
            :class="{ featured: index === 1 }">
            <span class="type">{{ cardTypeText(type.cardType) }}</span>
            <h3>{{ type.name }}</h3>
            <div class="price">¥{{ type.price }}<small> / 张</small></div>
            <ul>
              <li v-if="type.cardType === 'TIMES'">{{ type.totalTimes }} 次团课</li>
              <li v-else-if="type.cardType === 'PT'">{{ type.lessonCount }} 节私教</li>
              <li v-else-if="type.cardType === 'CASH'">储值 ¥{{ type.initAmount }}</li>
              <li v-else>有效期 {{ type.validDays }} 天</li>
              <li>适用：{{ type.courseScope }}</li>
              <li>{{ type.storeScope }}</li>
              <li>开卡即生成卡账与流水</li>
            </ul>
            <router-link to="/contact" class="btn small" :class="index === 1 ? '' : 'ghost'">咨询办理</router-link>
          </div>
        </div>
        <p class="muted" style="font-size:12px; margin-top:22px">
          * 价格为演示门店挂价，实际以门店公示为准；退款规则见《会员协议》。
        </p>
      </div>
    </section>

    <section class="section" style="background:#fff">
      <div class="container">
        <div class="about-grid">
          <div>
            <span class="eyebrow">FAQ</span>
            <h2 class="display" style="font-size:clamp(34px,4vw,58px); margin:14px 0 24px">常见问题。</h2>
            <div style="border-top:1px solid var(--line)">
              <div v-for="item in faqs" :key="item.q" style="padding:18px 0; border-bottom:1px solid var(--line)">
                <b style="font-size:15px">{{ item.q }}</b>
                <p style="color:var(--muted); font-size:13px; line-height:1.8; margin:8px 0 0">{{ item.a }}</p>
              </div>
            </div>
          </div>
          <LeadForm source="PRICING" />
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import LeadForm from '../components/LeadForm.vue'
import { siteState } from '../store/site'

const cardTypes = computed(() => siteState.home?.cardTypes || [])
const faqs = [
  { q: '卡可以停吗？', a: '可以。会员卡支持冻结，冻结期间不计有效期，解冻后有效期顺延。' },
  { q: '可以退款吗？', a: '未使用的卡可按剩余权益申请退款；超过审批阈值需财务复核。' },
  { q: '团课需要提前约吗？', a: '需要。开课前可在会员中心预约，满员可进入候补，有空位自动补位。' },
  { q: '私教课怎么扣？', a: '按签到核销扣课时，同一预约重复签到只扣一次。' }
]

function cardTypeText(type: string) {
  return ({ PERIOD: '期限卡', TIMES: '次卡', CASH: '储值卡', PT: '私教课时包' } as any)[type] || type
}
</script>
