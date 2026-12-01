<template>
  <div class="page">
    <div class="hero">
      <div class="hero-top">
        <div>
          <div class="hero-hello">今天也要动起来</div>
          <div class="hero-name">{{ data.member?.name || '会员' }}</div>
        </div>
        <div class="hero-bell" @click="$router.push('/messages')">
          <van-icon name="bell" size="19" />
          <span v-if="data.unreadMessages" class="dot"></span>
        </div>
      </div>
      <div class="hero-summary">
        <div class="hero-stat">
          <b>{{ data.cardCount || 0 }}</b>
          <span>我的会员卡</span>
        </div>
        <div class="hero-stat">
          <b>{{ data.todaySchedules?.length || 0 }}</b>
          <span>今日可约课程</span>
        </div>
        <div class="hero-stat">
          <b>{{ data.unreadMessages || 0 }}</b>
          <span>未读消息</span>
        </div>
      </div>
    </div>

    <div class="quick-grid">
      <div v-for="item in quickActions" :key="item.title" class="quick-item" @click="$router.push(item.path)">
        <div class="quick-icon"><van-icon :name="item.icon" /></div>
        <span>{{ item.title }}</span>
      </div>
    </div>

    <div v-if="data.banners?.length" class="section" style="padding-top: 14px">
      <van-swipe class="banner" :autoplay="4000" indicator-color="#ff6b35">
        <van-swipe-item v-for="banner in data.banners" :key="banner.id" @click="openBanner(banner)">
          <img :src="banner.image" :alt="banner.title" />
          <div class="mask">
            <b style="font-size: 18px">{{ banner.title }}</b>
            <span style="font-size: 12px; opacity: .75; margin-top: 6px">力刻健身 · 春季训练计划</span>
          </div>
        </van-swipe-item>
      </van-swipe>
    </div>

    <div class="section">
      <div class="section-head">
        <span class="section-title">今日课表</span>
        <span class="section-more" @click="$router.push('/schedule')">全部课表 ›</span>
      </div>
      <ClassCard v-for="item in data.todaySchedules" :key="item.id" :item="item"
        :booking="bookingMap[item.id]" @action="handleBook" />
      <van-empty v-if="!data.todaySchedules?.length" description="今天暂无课程，去场地练一会儿吧" image-size="80" />
    </div>

    <div class="section">
      <div class="section-head">
        <span class="section-title">我的训练</span>
        <span class="section-more" @click="$router.push('/orders')">订单 ›</span>
      </div>
      <div class="order-card" v-for="booking in upcoming" :key="booking.bookingId">
        <div class="order-top">
          <div>
            <div class="order-title">{{ booking.title }}</div>
            <div class="order-no">{{ dateText(booking.startTime) }} · {{ booking.storeName }}</div>
          </div>
          <span class="mini-tag" :class="statusClass(booking.status)">{{ statusText(booking.status) }}</span>
        </div>
      </div>
      <van-empty v-if="!upcoming.length" description="还没有预约记录" image-size="80" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import ClassCard from '../components/ClassCard.vue'
import { book, getHome, getMyBookings } from '../api'
import { dateText } from '../utils/date'

const router = useRouter()
const data = ref<any>({})
const bookings = ref<any[]>([])
const bookingMap = reactive<Record<number, any>>({})

const quickActions = [
  { title: '约团课', icon: 'calendar-o', path: '/schedule' },
  { title: '约场地', icon: 'shop-o', path: '/venue' },
  { title: '签到码', icon: 'qr', path: '/checkin' },
  { title: '卡包', icon: 'credit-pay', path: '/cards' },
  { title: '优惠券', icon: 'coupon-o', path: '/coupons' },
  { title: '体测', icon: 'chart-trending-o', path: '/body-tests' },
  { title: '订单', icon: 'orders-o', path: '/orders' },
  { title: '消息', icon: 'chat-o', path: '/messages' }
]

const upcoming = computed(() => bookings.value
  .filter(b => ['BOOKED', 'CONFIRMED', 'CHECKIN', 'WAITLIST', 'CHECKED_IN'].includes(b.status))
  .slice(0, 3))

function statusText(status: string) {
  return ({ BOOKED: '已预约', CONFIRMED: '已确认', WAITLIST: '候补中', CHECKED_IN: '已签到', CANCELLED: '已取消' } as any)[status] || status
}
function statusClass(status: string) {
  return ({ BOOKED: 'green', WAITLIST: 'orange', CHECKED_IN: 'blue', CANCELLED: 'gray' } as any)[status] || 'gray'
}

async function load() {
  data.value = await getHome()
  bookings.value = await getMyBookings()
  Object.keys(bookingMap).forEach(key => delete bookingMap[Number(key)])
  bookings.value.forEach(booking => {
    if (!['CANCELLED'].includes(booking.status)) {
      bookingMap[booking.id] = booking
    }
  })
}

async function handleBook(item: any) {
  if (['BOOKED', 'CONFIRMED', 'CHECKED_IN', 'WAITLIST'].includes(bookingMap[item.id]?.status)) {
    router.push('/schedule')
    return
  }
  const isWaitlist = item.remainQuota <= 0
  try {
    await showConfirmDialog({
      title: isWaitlist ? '加入候补' : '确认预约',
      message: `${item.title}\n${dateText(item.startTime)} · ${item.coachName}\n${isWaitlist ? '当前满员，将进入候补队列' : '预约后请按时到店签到'}`,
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

function openBanner(banner: any) {
  if (banner.link && banner.link.startsWith('/')) {
    router.push(banner.link.replace('/pages/course/index', '/schedule'))
  }
}

onMounted(load)
</script>
