<template>
  <div class="page">
    <div style="padding: 18px 16px 6px">
      <div class="flex-between">
        <span style="font-size: 22px; font-weight: 800; letter-spacing: -0.5px">约课</span>
        <span class="muted" style="font-size: 12px">{{ selectedStoreName }}</span>
      </div>
      <div class="muted" style="font-size: 12px; margin-top: 4px">团课、私教与候补；开课前 2 小时可取消。</div>
    </div>

    <div style="display: flex; gap: 8px; overflow-x: auto; padding: 12px 16px 4px">
      <div v-for="day in days" :key="day.value" class="day-chip" :class="{ active: day.value === selectedDate }"
        @click="selectDate(day.value)">
        <span>{{ day.week }}</span>
        <b>{{ day.label }}</b>
      </div>
    </div>

    <div style="display: flex; gap: 8px; overflow-x: auto; padding: 8px 16px 2px">
      <span class="mini-tag" :class="{ orange: !selectedStoreId }" @click="selectStore(null)">全部门店</span>
      <span v-for="store in stores" :key="store.id" class="mini-tag"
        :class="{ orange: selectedStoreId === store.id }" @click="selectStore(store.id)">{{ store.name }}</span>
    </div>

    <van-tabs v-model:active="tab" color="#ff6b35" title-active-color="#ff6b35" style="margin-top: 8px">
      <van-tab title="课表">
        <div class="section" style="padding-top: 12px">
          <ClassCard v-for="item in schedules" :key="item.id" :item="item"
            :booking="bookingMap[item.id]" @action="handleBook" />
          <van-empty v-if="!schedules.length" description="当天暂无课程" image-size="80" />
        </div>
      </van-tab>
      <van-tab title="我的预约">
        <div class="section" style="padding-top: 12px">
          <div class="order-card" v-for="item in myBookings" :key="item.bookingId">
            <div class="order-top">
              <div>
                <div class="order-title">{{ item.title }}</div>
                <div class="order-no">{{ dateText(item.startTime) }} · {{ item.coachName }} · {{ item.storeName }}</div>
              </div>
              <span class="mini-tag" :class="statusClass(item.status)">{{ statusText(item.status) }}</span>
            </div>
            <div class="order-foot">
              <span class="muted" style="font-size: 12px">
                {{ item.status === 'WAITLIST' ? `候补第 ${item.waitlistNo || '-'} 位` : `签到码 ${item.qrCode || '-'}` }}
              </span>
              <div>
                <van-button v-if="['BOOKED', 'CONFIRMED'].includes(item.status)" size="mini" plain
                  style="margin-right: 8px" @click="$router.push('/checkin')">签到码</van-button>
                <van-button v-if="['BOOKED', 'CONFIRMED', 'WAITLIST'].includes(item.status)" size="mini"
                  type="danger" plain @click="cancel(item)">取消预约</van-button>
              </div>
            </div>
          </div>
          <van-empty v-if="!myBookings.length" description="暂无预约" image-size="80" />
        </div>
      </van-tab>
    </van-tabs>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { showConfirmDialog, showToast } from 'vant'
import ClassCard from '../components/ClassCard.vue'
import { book, cancelBooking, getHome, getMyBookings, getSchedules } from '../api'
import { addDays, dateText, localDate, weekdayLabel } from '../utils/date'

const tab = ref(0)
const schedules = ref<any[]>([])
const myBookings = ref<any[]>([])
const bookingMap = reactive<Record<number, any>>({})
const stores = ref<any[]>([])
const selectedStoreId = ref<number | null>(null)
const selectedDate = ref(localDate())

const days = computed(() => Array.from({ length: 7 }).map((_, index) => {
  const date = addDays(index)
  return {
    value: localDate(date),
    label: index === 0 ? '今天' : index === 1 ? '明天' : localDate(date).slice(5),
    week: index < 2 ? weekdayLabel(date) : weekdayLabel(date)
  }
}))

const selectedStoreName = computed(() =>
  stores.value.find(s => s.id === selectedStoreId.value)?.name || '全部门店')

function statusText(status: string) {
  return ({ BOOKED: '已预约', CONFIRMED: '已确认', WAITLIST: '候补中', CHECKED_IN: '已签到', CANCELLED: '已取消', NO_SHOW: '爽约' } as any)[status] || status
}
function statusClass(status: string) {
  return ({ BOOKED: 'green', CONFIRMED: 'blue', WAITLIST: 'orange', CHECKED_IN: 'blue', CANCELLED: 'gray', NO_SHOW: 'red' } as any)[status] || 'gray'
}

async function load() {
  const data = await getSchedules({ date: selectedDate.value, storeId: selectedStoreId.value || undefined })
  schedules.value = data.list || []
  myBookings.value = await getMyBookings()
  Object.keys(bookingMap).forEach(key => delete bookingMap[Number(key)])
  myBookings.value.forEach(booking => {
    if (booking.status !== 'CANCELLED') bookingMap[booking.id] = booking
  })
}

function selectDate(value: string) {
  selectedDate.value = value
  load()
}

function selectStore(id: number | null) {
  selectedStoreId.value = id
  load()
}

async function handleBook(item: any) {
  if (['BOOKED', 'CONFIRMED', 'CHECKED_IN', 'WAITLIST'].includes(bookingMap[item.id]?.status)) {
    tab.value = 1
    return
  }
  const isWaitlist = item.remainQuota <= 0
  try {
    await showConfirmDialog({
      title: isWaitlist ? '加入候补' : '确认预约',
      message: `${item.title}\n${dateText(item.startTime)} · ${item.coachName}\n${isWaitlist ? '满员时进入候补，有空位优先补位' : '开课前 2 小时可取消'}`,
      confirmButtonText: isWaitlist ? '加入候补' : '确认预约',
      cancelButtonText: '再看看'
    })
  } catch {
    return
  }
  const result = await book(item.id)
  showToast({
    message: result.status === 'WAITLIST' ? `已进入候补，第 ${result.waitlistNo} 位` : '预约成功',
    position: 'bottom'
  })
  await load()
}

async function cancel(item: any) {
  try {
    await showConfirmDialog({
      title: '取消预约',
      message: `确认取消「${item.title}」？开课前 2 小时内取消会计入爽约。`,
      confirmButtonText: '确认取消',
      cancelButtonText: '再想想'
    })
  } catch {
    return
  }
  await cancelBooking(item.bookingId, '会员主动取消')
  showToast({ message: '已取消', position: 'bottom' })
  await load()
}

onMounted(async () => {
  const home = await getHome()
  stores.value = home.stores || []
  await load()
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
.day-chip span {
  display: block;
  font-size: 11px;
}
.day-chip b {
  display: block;
  font-size: 13px;
  margin-top: 2px;
}
.day-chip.active {
  background: #ff6b35;
  border-color: #ff6b35;
  color: #fff;
}
</style>
