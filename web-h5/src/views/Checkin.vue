<template>
  <div class="page">
    <van-nav-bar title="签到码" left-arrow class="page-nav" @click-left="$router.back()" />

    <template v-if="active">
      <div class="qr-box">
        <div class="muted" style="font-size: 12px">到店后出示此码，由前台/教练扫码核销</div>
        <img v-if="qrImage" :src="qrImage" alt="签到二维码" />
        <div class="qr-code-text">{{ active.qrCode }}</div>
        <div style="margin-top: 16px; font-size: 17px; font-weight: 700">{{ active.title }}</div>
        <div class="muted" style="font-size: 13px; margin-top: 6px">
          {{ dateText(active.startTime) }} · {{ active.coachName }}<br />{{ active.storeName }} · {{ active.room }}
        </div>
        <van-tag type="success" style="margin-top: 12px" round>已预约 · 待签到</van-tag>
      </div>

      <div class="page-pad" style="padding-top: 0">
        <div class="order-card">
          <div class="muted" style="font-size: 12px; line-height: 1.9">
            · 签到窗口：开课前 30 分钟至课程结束<br />
            · 必须到预约门店签到，跨店会被拦截<br />
            · 同一预约重复扫码只记一次，不重复扣课时
          </div>
        </div>
      </div>
    </template>

    <van-empty v-else description="暂无待签到的预约" image-size="90">
      <van-button type="primary" round size="small" @click="$router.push('/schedule')">去约课</van-button>
    </van-empty>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import QRCode from 'qrcode'
import { getMyBookings } from '../api'
import { dateText } from '../utils/date'

const bookings = ref<any[]>([])
const qrImage = ref('')

const active = computed(() => bookings.value.find(b => ['BOOKED', 'CONFIRMED'].includes(b.status)))

async function load() {
  bookings.value = await getMyBookings()
  if (active.value) {
    qrImage.value = await QRCode.toDataURL(active.value.qrCode, {
      width: 440,
      margin: 1,
      color: { dark: '#151b26', light: '#ffffff' }
    })
  }
}

onMounted(load)
</script>
