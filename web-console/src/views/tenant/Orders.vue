<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">订单与退款</h1>
        <p class="page-sub">开卡、续卡、课时包、场地与商品订单；退款原路退回并留退款单。</p>
      </div>
      <div style="display: flex; gap: 10px">
        <el-tag type="info" effect="plain">退款阈值 {{ refundThreshold }} 元</el-tag>
      </div>
    </div>

    <el-tabs v-model="tab" class="card" style="padding: 8px 18px 18px">
      <el-tab-pane label="订单" name="orders">
        <div class="filter-bar" style="margin-top: 14px">
          <el-input v-model="query.keyword" placeholder="订单号" clearable style="width: 220px" @keyup.enter="loadOrders" />
          <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px" @change="loadOrders">
            <el-option label="待支付" value="PENDING" /><el-option label="支付中" value="PAYING" />
            <el-option label="已支付" value="PAID" />
            <el-option label="部分退款" value="PARTIAL_REFUND" /><el-option label="已退款" value="REFUNDED" /><el-option label="已关闭" value="CLOSED" />
          </el-select>
          <el-select v-model="query.bizType" placeholder="全部业务" clearable style="width: 140px" @change="loadOrders">
            <el-option label="开卡" value="CARD" /><el-option label="课时包" value="PT" />
            <el-option label="充值" value="RECHARGE" /><el-option label="场地" value="VENUE" />
          </el-select>
          <el-button :icon="Search" @click="loadOrders">查询</el-button>
        </div>

        <el-table :data="orders" v-loading="loading" stripe>
          <el-table-column prop="orderNo" label="订单号" width="190">
            <template #default="{ row }"><span class="mono">{{ row.orderNo }}</span></template>
          </el-table-column>
          <el-table-column label="会员" width="110">
            <template #default="{ row }">{{ memberName(row.memberId) }}</template>
          </el-table-column>
          <el-table-column prop="title" label="业务" min-width="150" />
          <el-table-column label="应付" width="110">
            <template #default="{ row }">¥{{ row.payAmount }}</template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <span class="pill" :class="orderStatusClass(row.status)">{{ orderStatusText(row.status) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="payChannel" label="支付方式" width="110" />
          <el-table-column label="支付时间" width="160">
            <template #default="{ row }">{{ (row.paidAt || '-').replace('T', ' ').slice(0, 16) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 'PENDING'" link type="primary" @click="pay(row)">收款</el-button>
              <el-button v-if="['PAID', 'PARTIAL_REFUND'].includes(row.status)" link type="warning" @click="openRefund(row)">退款</el-button>
              <el-button v-if="row.status === 'PENDING'" link type="danger" @click="close(row)">关闭</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div style="display: flex; justify-content: flex-end; margin-top: 14px">
          <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="20"
            :current-page="query.page" @current-change="(p: number) => { query.page = p; loadOrders() }" />
        </div>
      </el-tab-pane>

      <el-tab-pane label="退款审批" name="refunds">
        <div class="filter-bar" style="margin-top: 14px">
          <el-select v-model="refundStatus" placeholder="全部状态" clearable style="width: 150px" @change="loadRefunds">
            <el-option label="待审批" value="PENDING" /><el-option label="退款中" value="PROCESSING" />
            <el-option label="已通过" value="SUCCESS" /><el-option label="已驳回" value="REJECTED" /><el-option label="退款失败" value="FAILED" />
          </el-select>
          <el-button :icon="Search" @click="loadRefunds">查询</el-button>
        </div>
        <el-table :data="refunds" v-loading="loading" stripe>
          <el-table-column prop="refundNo" label="退款单号" width="190">
            <template #default="{ row }"><span class="mono">{{ row.refundNo }}</span></template>
          </el-table-column>
          <el-table-column label="会员" width="110">
            <template #default="{ row }">{{ memberName(row.memberId) }}</template>
          </el-table-column>
          <el-table-column label="退款金额" width="120">
            <template #default="{ row }">¥{{ row.amount }}</template>
          </el-table-column>
          <el-table-column prop="reason" label="原因" min-width="180" />
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <span class="pill" :class="refundClass(row.status)">
                {{ refundText(row.status) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="approverName" label="审批人" width="110" />
          <el-table-column label="申请时间" width="160">
            <template #default="{ row }">{{ (row.createdAt || '').replace('T', ' ').slice(0, 16) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="180" fixed="right">
            <template #default="{ row }">
              <template v-if="row.status === 'PENDING'">
                <el-button link type="success" @click="approve(row, true)">通过</el-button>
                <el-button link type="danger" @click="approve(row, false)">驳回</el-button>
              </template>
              <span v-else class="muted">已处理</span>
            </template>
          </el-table-column>
        </el-table>
        <div style="display: flex; justify-content: flex-end; margin-top: 14px">
          <el-pagination background layout="total, prev, pager, next" :total="refundTotal" :page-size="20"
            :current-page="refundPage" @current-change="(p: number) => { refundPage = p; loadRefunds() }" />
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="refundVisible" title="发起退款" width="480px">
      <el-form label-width="100px">
        <el-form-item label="订单">{{ refundForm.orderNo }}</el-form-item>
        <el-form-item label="实付金额">¥{{ refundForm.payAmount }}</el-form-item>
        <el-form-item label="退款金额" required>
          <el-input-number v-model="refundForm.amount" :min="0.01" :max="Number(refundForm.payAmount)" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="退款原因"><el-input v-model="refundForm.reason" type="textarea" :rows="2" /></el-form-item>
        <el-alert v-if="refundForm.amount > refundThreshold" type="warning" :closable="false" show-icon
          :title="`超过 ${refundThreshold} 元阈值，将进入待审批状态`" />
        <el-alert v-else type="info" :closable="false" show-icon title="未超过阈值，提交后自动通过并原路退回。" />
      </el-form>
      <template #footer>
        <el-button @click="refundVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitRefund">提交退款</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import {
  applyRefund, approveRefund, closeOrder, getMembers, getOrders, getParams, getRefunds, payOrder
} from '../../api'

const tab = ref('orders')
const orders = ref<any[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, status: '', bizType: '', keyword: '' })
const refunds = ref<any[]>([])
const refundTotal = ref(0)
const refundPage = ref(1)
const refundStatus = ref('')
const members = ref<any[]>([])
const loading = ref(false)
const saving = ref(false)
const refundThreshold = ref(500)
const refundVisible = ref(false)
const refundForm = reactive<any>({ orderId: 0, orderNo: '', payAmount: 0, amount: 0, reason: '' })

function memberName(id: number) {
  return members.value.find(m => m.id === id)?.name || `会员 ${id}`
}
function orderStatusText(status: string) {
  return ({ PENDING: '待支付', PAYING: '支付中', PAID: '已支付', PARTIAL_REFUND: '部分退款', REFUNDED: '已退款', CLOSED: '已关闭' } as any)[status] || status
}
function orderStatusClass(status: string) {
  return ({ PENDING: 'orange', PAYING: 'orange', PAID: 'green', PARTIAL_REFUND: 'blue', REFUNDED: 'red', CLOSED: '' } as any)[status] || ''
}
function refundText(status: string) {
  return ({ PENDING: '待审批', PROCESSING: '退款中', SUCCESS: '已通过', REJECTED: '已驳回', FAILED: '退款失败' } as any)[status] || status
}
function refundClass(status: string) {
  return ({ PENDING: 'orange', PROCESSING: 'blue', SUCCESS: 'green', REJECTED: 'red', FAILED: 'red' } as any)[status] || ''
}

async function loadOrders() {
  loading.value = true
  try {
    const data = await getOrders(query)
    orders.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadRefunds() {
  loading.value = true
  try {
    const data = await getRefunds({ page: refundPage.value, size: 20, status: refundStatus.value })
    refunds.value = data.records || []
    refundTotal.value = data.total || 0
  } finally {
    loading.value = false
  }
}

async function pay(row: any) {
  await ElMessageBox.confirm(`确认已收到「${row.title}」款项 ¥${row.payAmount}？`, '前台收款')
  await payOrder(row.id)
  ElMessage.success('已确认收款')
  await loadOrders()
}

async function close(row: any) {
  await ElMessageBox.confirm(`关闭订单 ${row.orderNo}？`, '关闭订单', { type: 'warning' })
  await closeOrder(row.id)
  ElMessage.success('订单已关闭')
  await loadOrders()
}

function openRefund(row: any) {
  Object.assign(refundForm, {
    orderId: row.id, orderNo: row.orderNo, payAmount: row.payAmount, amount: Number(row.payAmount), reason: ''
  })
  refundVisible.value = true
}

async function submitRefund() {
  saving.value = true
  try {
    const result = await applyRefund(refundForm.orderId, { amount: refundForm.amount, reason: refundForm.reason })
    ElMessage.success(result.status === 'SUCCESS' ? '退款已原路退回' : '已提交审批')
    refundVisible.value = false
    await Promise.all([loadOrders(), loadRefunds()])
  } finally {
    saving.value = false
  }
}

async function approve(row: any, approved: boolean) {
  let remark = ''
  if (!approved) {
    const { value } = await ElMessageBox.prompt('请填写驳回原因', '驳回退款')
    remark = value
  }
  await approveRefund(row.id, { approved, remark })
  ElMessage.success(approved ? '已通过并退款' : '已驳回')
  await Promise.all([loadOrders(), loadRefunds()])
}

onMounted(async () => {
  const [memberData, params] = await Promise.all([getMembers({ page: 1, size: 200 }), getParams()])
  members.value = memberData.records || []
  const threshold = params.find((p: any) => p.paramKey === 'refundThreshold')
  if (threshold) refundThreshold.value = Number(threshold.paramValue)
  await Promise.all([loadOrders(), loadRefunds()])
})
</script>
