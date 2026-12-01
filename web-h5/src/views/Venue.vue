<template>
  <div class="page">
    <van-nav-bar title="场地预约" left-arrow class="page-nav" @click-left="$router.back()" />

    <div style="padding: 14px 16px 0">
      <div style="display: flex; gap: 8px; overflow-x: auto; padding-bottom: 4px">
        <span v-for="venue in venues" :key="venue.id" class="mini-tag"
          :class="{ orange: selectedVenueId === venue.id }" @click="selectVenue(venue.id)">
          {{ venue.name }}
        </span>
      </div>
      <div class="muted" style="font-size: 12px; margin-top: 8px">
        {{ currentVenue?.description }} · {{ currentVenue?.openTime }}-{{ currentVenue?.closeTime }}
      </div>
    </div>

    <div style="display: flex; gap: 8px; overflow-x: auto; padding: 12px 16px 4px">
      <div v-for="day in days" :key="day.value" class="day-chip" :class="{ active: day.value === selectedDate }"
        @click="selectDate(day.value)">
        <span>{{ day.week }}</span>
        <b>{{ day.label }}</b>
      </div>
    </div>

    <div class="page-pad">
      <div class="slot-grid">
        <div v-for="slot in slots" :key="slot.id" class="slot"
          :class="{ busy: slot.status !== 'FREE', active: selected.includes(slot.id) }"
          @click="toggleSlot(slot)">
          <b>{{ slot.startTime }}</b>
          <span>¥{{ slot.price }}</span>
        </div>
      </div>
      <van-empty v-if="!slots.length" description="请选择场地与日期" image-size="80" />
    </div>

    <div class="bottom-bar">
      <div>
        <div style="font-size: 12px" class="muted">已选 {{ selected.length }} 个时段</div>
        <div style="font-size: 19px; font-weight: 800">¥{{ total }}</div>
      </div>
      <van-button type="primary" round :disabled="!selected.length" :loading="submitting" @click="submit">立即预约</van-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { showToast } from 'vant'
import { bookVenue, getVenues, getVenueSlots } from '../api'
import { addDays, localDate, weekdayLabel } from '../utils/date'
import { payOrder } from '../utils/pay'

const venues = ref<any[]>([])
const slots = ref<any[]>([])
const selected = ref<number[]>([])
const selectedVenueId = ref<number>()
const selectedDate = ref(localDate())
const submitting = ref(false)

const days = computed(() => Array.from({ length: 7 }).map((_, index) => {
  const date = addDays(index)
  return {
    value: localDate(date),
    label: index === 0 ? '今天' : index === 1 ? '明天' : localDate(date).slice(5),
    week: weekdayLabel(date)
  }
}))
const currentVenue = computed(() => venues.value.find(v => v.id === selectedVenueId.value))
const total = computed(() => slots.value.filter(s => selected.value.includes(s.id))
  .reduce((sum, slot) => sum + Number(slot.price), 0).toFixed(2))

async function loadSlots() {
  selected.value = []
  if (!selectedVenueId.value) return
  slots.value = await getVenueSlots(selectedVenueId.value, selectedDate.value)
}

function selectVenue(id: number) {
  selectedVenueId.value = id
  loadSlots()
}
function selectDate(value: string) {
  selectedDate.value = value
  loadSlots()
}
function toggleSlot(slot: any) {
  if (slot.status !== 'FREE') return
  const index = selected.value.indexOf(slot.id)
  if (index >= 0) selected.value.splice(index, 1)
  else selected.value.push(slot.id)
}

async function submit() {
  if (!selectedVenueId.value) return
  submitting.value = true
  try {
    const result = await bookVenue(selectedVenueId.value, selected.value)
    const paid = await payOrder({ id: result.orderId, payAmount: result.amount, title: currentVenue.value?.name })
    if (paid) {
      showToast({ message: '场地预约成功', position: 'bottom' })
      await loadSlots()
    }
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  venues.value = await getVenues()
  if (venues.value.length) {
    selectedVenueId.value = venues.value[0].id
    await loadSlots()
  }
})
</script>

<style scoped>
.day-chip {
  flex: 0 0 58px;
  border-radius: 14px;
  border: 1px solid #eceff3;
  background: #fff;
  padding: 8px 4px;
  text-align: center;
  color: #6b7686;
}
.day-chip span { display: block; font-size: 11px; }
.day-chip b { display: block; font-size: 13px; margin-top: 2px; }
.day-chip.active { background: #ff6b35; border-color: #ff6b35; color: #fff; }
</style>
