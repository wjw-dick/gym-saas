<template>
  <div class="page">
    <van-nav-bar title="优惠券" left-arrow class="page-nav" @click-left="$router.back()" />

    <van-tabs v-model:active="tab" color="#ff6b35" title-active-color="#ff6b35">
      <van-tab title="可领取" />
      <van-tab title="我的券" />
    </van-tabs>

    <div class="page-pad">
      <template v-if="tab === 0">
        <div v-for="coupon in available" :key="coupon.id" class="coupon-card">
          <div class="coupon-left">
            <div class="coupon-value">
              <template v-if="coupon.couponType === 'FULL_REDUCE'">¥{{ coupon.discountAmount }}</template>
              <template v-else-if="coupon.couponType === 'DISCOUNT'">{{ (Number(coupon.discountRate) * 10).toFixed(1) }}折</template>
              <template v-else>体验</template>
            </div>
            <div class="coupon-threshold">满 {{ coupon.thresholdAmount }} 可用</div>
          </div>
          <div class="coupon-body">
            <b>{{ coupon.name }}</b>
            <div class="muted" style="font-size: 11px; margin-top: 4px">有效期至 {{ coupon.validTo }}</div>
            <div class="muted" style="font-size: 11px">已领 {{ coupon.receivedCount }} / {{ coupon.totalCount }}</div>
          </div>
          <van-button size="mini" type="primary" round @click="receive(coupon)">领取</van-button>
        </div>
        <van-empty v-if="!available.length" description="暂无可领取优惠券" image-size="80" />
      </template>

      <template v-else>
        <div v-for="coupon in mine" :key="coupon.id" class="coupon-card" :class="{ used: coupon.status !== 'UNUSED' }">
          <div class="coupon-left">
            <div class="coupon-value">
              <template v-if="coupon.type === 'FULL_REDUCE'">¥{{ coupon.discount }}</template>
              <template v-else>券</template>
            </div>
            <div class="coupon-threshold">满 {{ coupon.threshold }} 可用</div>
          </div>
          <div class="coupon-body">
            <b>{{ coupon.name }}</b>
            <div class="muted" style="font-size: 11px; margin-top: 4px">有效期至 {{ coupon.validTo }}</div>
          </div>
          <van-tag :type="coupon.status === 'UNUSED' ? 'success' : 'default'" round>
            {{ coupon.status === 'UNUSED' ? '可使用' : coupon.status === 'USED' ? '已使用' : '已过期' }}
          </van-tag>
        </div>
        <van-empty v-if="!mine.length" description="还没有优惠券" image-size="80" />
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { showToast } from 'vant'
import { getCoupons, receiveCoupon } from '../api'

const tab = ref(0)
const available = ref<any[]>([])
const mine = ref<any[]>([])

async function load() {
  const data = await getCoupons()
  available.value = data.available || []
  mine.value = data.mine || []
}

async function receive(coupon: any) {
  await receiveCoupon(coupon.id)
  showToast({ message: '已领取，去下单时使用', position: 'bottom' })
  await load()
}

onMounted(load)
</script>

<style scoped>
.coupon-card {
  display: flex;
  align-items: center;
  gap: 12px;
  background: #fff;
  border-radius: 16px;
  padding: 14px;
  margin-bottom: 10px;
  border: 1px solid #f2f4f7;
}
.coupon-card.used { opacity: .55; }
.coupon-left {
  width: 86px;
  flex: 0 0 86px;
  border-right: 1px dashed #eceff3;
  text-align: center;
  padding-right: 8px;
}
.coupon-value { color: #e4561f; font-size: 22px; font-weight: 800; }
.coupon-threshold { font-size: 11px; color: #9aa3b2; margin-top: 2px; }
.coupon-body { flex: 1; min-width: 0; font-size: 14px; }
</style>
