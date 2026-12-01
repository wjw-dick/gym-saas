<template>
  <div class="class-card">
    <div class="class-time">
      <b>{{ hhmm(item.startTime) }}</b>
      <span>{{ item.duration }}min</span>
    </div>
    <div class="class-body">
      <div class="class-title">
        {{ item.title }}
        <span class="mini-tag" :class="item.courseType === 'PT' ? 'blue' : 'orange'">
          {{ item.courseType === 'PT' ? '私教' : '团课' }}
        </span>
      </div>
      <div class="class-meta">{{ item.coachName }} · {{ item.storeName }}</div>
      <div class="class-tags">
        <span class="mini-tag">{{ item.room || '待定' }}</span>
        <span class="mini-tag" :class="item.remainQuota > 0 ? 'green' : 'gray'">余 {{ item.remainQuota }} 位</span>
        <span class="mini-tag">消耗 {{ item.consumeTimes }} 次</span>
      </div>
    </div>
    <div class="class-action">
      <van-button size="small" round :type="actionType" :disabled="actionDisabled" @click="$emit('action', item)">
        {{ actionText }}
      </van-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { hhmm } from '../utils/date'

const props = defineProps<{ item: any; booking?: any }>()
defineEmits<{ (e: 'action', item: any): void }>()

const bookingStatus = computed(() => props.booking?.status || '')

const actionText = computed(() => {
  if (['BOOKED', 'CONFIRMED', 'CHECKED_IN'].includes(bookingStatus.value)) return '已预约'
  if (bookingStatus.value === 'WAITLIST') return '候补中'
  if (props.item.remainQuota > 0) return '预约'
  if (props.item.waitlistEnabled === 1) return '候补'
  return '已满'
})

const actionDisabled = computed(() =>
  ['BOOKED', 'CONFIRMED', 'CHECKED_IN', 'WAITLIST'].includes(bookingStatus.value)
  || (props.item.remainQuota <= 0 && props.item.waitlistEnabled !== 1))

const actionType = computed(() => (actionDisabled.value ? 'default' : 'primary'))
</script>
