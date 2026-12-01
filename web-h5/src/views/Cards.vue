<template>
  <div class="page">
    <div style="padding: 18px 16px 4px" class="flex-between">
      <div>
        <div style="font-size: 22px; font-weight: 800; letter-spacing: -0.5px">卡包</div>
        <div class="muted" style="font-size: 12px; margin-top: 4px">余额、次数与课时，每笔变动都有流水。</div>
      </div>
      <van-button size="small" type="primary" round @click="openPurchase">购卡</van-button>
    </div>

    <div class="card-list">
      <div v-for="card in cards" :key="card.id" class="member-card" :class="cardClass(card.cardType)"
        @click="openFlows(card)">
        <div class="flex-between">
          <span class="badge">{{ typeText(card.cardType) }}</span>
          <span class="badge">{{ statusText(card.status) }}</span>
        </div>
        <h3>{{ cardName(card) }}</h3>
        <div v-if="card.cardType === 'CASH'" class="num">¥{{ card.balance }}</div>
        <div v-else-if="card.cardType === 'TIMES'" class="num">{{ card.remainTimes }}<span style="font-size: 14px"> / {{ card.totalTimes }} 次</span></div>
        <div v-else-if="card.cardType === 'PT'" class="num">{{ card.remainLessons }}<span style="font-size: 14px"> / {{ card.totalLessons }} 节</span></div>
        <div v-else class="num" style="font-size: 22px">有效期至 {{ card.expireDate }}</div>
        <div class="foot">
          <span>{{ card.cardNo }}</span>
          <span>到期 {{ card.expireDate }}</span>
        </div>
      </div>
      <van-empty v-if="!cards.length" description="还没有会员卡，去购卡开始训练" image-size="86">
        <van-button type="primary" round size="small" @click="openPurchase">购买会员卡</van-button>
      </van-empty>
    </div>

    <van-popup v-model:show="purchaseVisible" position="bottom" round :style="{ maxHeight: '76%' }">
      <div style="padding: 18px 16px 26px">
        <div class="flex-between" style="margin-bottom: 12px">
          <b style="font-size: 17px">选择卡种</b>
          <van-icon name="cross" @click="purchaseVisible = false" />
        </div>
        <div v-for="type in cardTypes" :key="type.id" class="order-card" @click="buy(type)">
          <div class="order-top">
            <div>
              <div class="order-title">{{ type.name }}</div>
              <div class="order-no">{{ type.description }}</div>
            </div>
            <div style="text-align: right">
              <div class="order-amount">¥{{ type.price }}</div>
              <div class="muted" style="font-size: 11px">{{ benefitText(type) }}</div>
            </div>
          </div>
        </div>
      </div>
    </van-popup>

    <van-popup v-model:show="flowVisible" position="bottom" round :style="{ height: '70%' }">
      <div style="padding: 18px 16px">
        <div class="flex-between" style="margin-bottom: 12px">
          <b style="font-size: 17px">卡流水</b>
          <van-icon name="cross" @click="flowVisible = false" />
        </div>
        <div v-for="flow in flows" :key="flow.id" class="order-card">
          <div class="order-top">
            <div>
              <div class="order-title" style="font-size: 14px">{{ flowText(flow.bizType) }}</div>
              <div class="order-no">{{ dateText(flow.createdAt) }} · {{ flow.bizNo || '-' }}</div>
            </div>
            <div style="text-align: right">
              <div v-if="Number(flow.changeAmount) !== 0" style="font-weight: 700">¥{{ flow.changeAmount }}</div>
              <div v-if="flow.changeTimes !== 0" style="font-weight: 700">{{ flow.changeTimes }} 次</div>
              <div v-if="flow.changeLessons !== 0" style="font-weight: 700">{{ flow.changeLessons }} 节</div>
              <div class="muted" style="font-size: 11px">余 {{ flow.afterTimes }} 次 / {{ flow.afterLessons }} 节</div>
            </div>
          </div>
          <div class="muted" style="font-size: 11px; margin-top: 6px">{{ flow.remark }}</div>
        </div>
        <van-empty v-if="!flows.length" description="暂无流水" image-size="70" />
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { showToast } from 'vant'
import { createCardOrder, getCardFlows, getCardTypes, getCards } from '../api'
import { dateText } from '../utils/date'
import { payOrder } from '../utils/pay'

const cards = ref<any[]>([])
const cardTypes = ref<any[]>([])
const flows = ref<any[]>([])
const purchaseVisible = ref(false)
const flowVisible = ref(false)

function cardClass(type: string) {
  return ({ TIMES: 'times', PT: 'pt', CASH: 'cash', PERIOD: 'period' } as any)[type] || ''
}
function typeText(type: string) {
  return ({ TIMES: '次卡', PT: '私教课时包', CASH: '储值卡', PERIOD: '期限卡' } as any)[type] || type
}
function statusText(status: string) {
  return ({ ACTIVE: '生效中', FROZEN: '已冻结', EXPIRED: '已过期', REFUNDED: '已退卡' } as any)[status] || status
}
function cardName(card: any) {
  return cardTypes.value.find(t => t.id === card.cardTypeId)?.name || typeText(card.cardType)
}
function benefitText(type: any) {
  if (type.cardType === 'TIMES') return `${type.totalTimes} 次`
  if (type.cardType === 'PT') return `${type.lessonCount} 节私教`
  if (type.cardType === 'CASH') return `储值 ¥${type.initAmount}`
  return `有效 ${type.validDays} 天`
}
function flowText(type: string) {
  return ({
    ISSUE: '开卡', RECHARGE: '充值', CONSUME_TIMES: '团课消耗', CONSUME_LESSON: '私教消耗',
    CONSUME_PERIOD: '期限卡核销', PT_RECHARGE: '购买课时', FREEZE: '冻结', UNFREEZE: '解冻', REFUND: '退款回冲'
  } as any)[type] || type
}

async function load() {
  cards.value = await getCards()
  cardTypes.value = await getCardTypes()
}

function openPurchase() {
  purchaseVisible.value = true
}

async function buy(type: any) {
  purchaseVisible.value = false
  const order = await createCardOrder(type.id)
  const paid = await payOrder({ id: order.id, payAmount: order.payAmount, title: type.name })
  if (paid) {
    await load()
    showToast({ message: '购卡成功，已加入卡包', position: 'bottom' })
  }
}

async function openFlows(card: any) {
  flows.value = await getCardFlows(card.id)
  flowVisible.value = true
}

onMounted(load)
</script>
