<template>
  <div class="page">
    <div style="padding: 18px 16px 4px">
      <div style="font-size: 22px; font-weight: 800; letter-spacing: -0.5px">订单</div>
      <div class="muted" style="font-size: 12px; margin-top: 4px">支付、退款与订单状态，全部可追溯。</div>
    </div>

    <van-tabs v-model:active="tab" color="#ff6b35" title-active-color="#ff6b35">
      <van-tab title="全部" />
      <van-tab title="待支付" />
      <van-tab title="已支付" />
      <van-tab title="退款" />
    </van-tabs>

    <div class="section" style="padding-top: 12px">
      <div v-for="order in filtered" :key="order.id" class="order-card">
        <div class="order-top">
          <div>
            <div class="order-title">{{ order.title }}</div>
            <div class="order-no">{{ order.orderNo }}</div>
          </div>
          <div style="text-align: right">
            <div class="order-amount">¥{{ order.payAmount }}</div>
            <span class="mini-tag" :class="statusClass(order.status)">{{ statusText(order.status) }}</span>
          </div>
        </div>
        <div class="order-foot">
          <span class="muted" style="font-size: 12px">{{ dateText(order.createdAt) }} · {{ channelText(order.payChannel) }}</span>
          <div>
            <van-button v-if="['PENDING', 'PAYING'].includes(order.status)" size="mini" type="primary" round
              @click="pay(order)">去支付</van-button>
            <van-button v-if="['PAID', 'PARTIAL_REFUND'].includes(order.status)" size="mini" plain round
              @click="openRefund(order)">申请退款</van-button>
            <span v-if="order.status === 'PAID'" class="mini-tag green" style="margin-left: 8px">已支付</span>
          </div>
        </div>
      </div>
      <van-empty v-if="!filtered.length" description="暂无订单" image-size="80" />
    </div>

    <van-popup v-model:show="refundVisible" position="bottom" round>
      <div style="padding: 20px 16px 28px">
        <div class="flex-between" style="margin-bottom: 14px">
          <b style="font-size: 17px">申请退款</b>
          <van-icon name="cross" @click="refundVisible = false" />
        </div>
        <van-cell-group inset>
          <van-field v-model="refundForm.amount" label="退款金额" type="number" />
          <van-field v-model="refundForm.reason" label="退款原因" type="textarea" rows="2" autosize />
        </van-cell-group>
        <div class="muted" style="font-size: 12px; padding: 10px 6px">
          超过 500 元需门店财务审批；退款原路退回，到账时间以支付渠道为准。
        </div>
        <van-button type="primary" block round :loading="refunding" @click="submitRefund">提交退款</van-button>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { showToast } from 'vant'
import { getOrders, refundOrder } from '../api'
import { dateText } from '../utils/date'
import { payOrder } from '../utils/pay'

const tab = ref(0)
const orders = ref<any[]>([])
const refundVisible = ref(false)
const refunding = ref(false)
const refundForm = reactive<any>({ orderId: 0, amount: 0, reason: '' })

const filtered = computed(() => {
  const list = orders.value
  if (tab.value === 1) return list.filter(o => ['PENDING', 'PAYING'].includes(o.status))
  if (tab.value === 2) return list.filter(o => ['PAID'].includes(o.status))
  if (tab.value === 3) return list.filter(o => ['PARTIAL_REFUND', 'REFUNDED'].includes(o.status))
  return list
})

function statusText(status: string) {
  return ({
    PENDING: '待支付', PAYING: '支付中', PAID: '已支付', PARTIAL_REFUND: '部分退款',
    REFUNDED: '已退款', CLOSED: '已关闭'
  } as any)[status] || status
}
function statusClass(status: string) {
  return ({
    PENDING: 'orange', PAYING: 'orange', PAID: 'green', PARTIAL_REFUND: 'blue',
    REFUNDED: 'gray', CLOSED: 'gray'
  } as any)[status] || 'gray'
}
function channelText(channel: string) {
  return ({ WECHAT: '微信支付', WECHAT_MOCK: '演示支付', OFFLINE: '门店收款', MOCK: '演示支付' } as any)[channel] || '未支付'
}

async function load() {
  orders.value = await getOrders()
}

async function pay(order: any) {
  const paid = await payOrder(order)
  if (paid) await load()
}

function openRefund(order: any) {
  refundForm.orderId = order.id
  refundForm.amount = Number(order.payAmount)
  refundForm.reason = ''
  refundVisible.value = true
}

async function submitRefund() {
  if (!refundForm.amount || Number(refundForm.amount) <= 0) {
    showToast('请输入退款金额')
    return
  }
  refunding.value = true
  try {
    const refund = await refundOrder(refundForm.orderId, Number(refundForm.amount), refundForm.reason)
    refundVisible.value = false
    showToast({
      message: refund.status === 'SUCCESS' ? '退款已原路退回' : '已提交，等待财务审批',
      position: 'bottom'
    })
    await load()
  } finally {
    refunding.value = false
  }
}

onMounted(load)
</script>
