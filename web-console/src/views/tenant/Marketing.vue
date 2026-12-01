<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">营销与渠道</h1>
        <p class="page-sub">满减/折扣/体验券、渠道层级佣金与额度；报单审核通过才计入可提现。</p>
      </div>
      <div style="display: flex; gap: 10px">
        <el-button :icon="Plus" @click="openChannel">新增渠道商</el-button>
        <el-button type="primary" :icon="Plus" @click="openCoupon">新增优惠券</el-button>
      </div>
    </div>

    <el-tabs v-model="tab" class="card" style="padding: 8px 18px 18px">
      <el-tab-pane label="优惠券" name="coupons">
        <el-table :data="coupons" v-loading="loading" stripe style="margin-top: 14px">
          <el-table-column prop="name" label="券名称" min-width="150" />
          <el-table-column label="类型" width="110">
            <template #default="{ row }">{{ couponTypeText(row.couponType) }}</template>
          </el-table-column>
          <el-table-column label="门槛 / 优惠" width="160">
            <template #default="{ row }">
              <span v-if="row.couponType === 'FULL_REDUCE'">满 {{ row.thresholdAmount }} 减 {{ row.discountAmount }}</span>
              <span v-else-if="row.couponType === 'DISCOUNT'">折扣率 {{ row.discountRate }}</span>
              <span v-else>体验券</span>
            </template>
          </el-table-column>
          <el-table-column label="已领 / 总量" width="120">
            <template #default="{ row }">{{ row.receivedCount }} / {{ row.totalCount }}</template>
          </el-table-column>
          <el-table-column prop="validTo" label="有效期至" width="120" />
          <el-table-column label="状态" width="90">
            <template #default="{ row }"><span class="pill green">{{ row.status === 'ENABLED' ? '启用' : '停用' }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="150" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openIssue(row)">发放</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="渠道商" name="channels">
        <el-table :data="channels" v-loading="loading" stripe style="margin-top: 14px">
          <el-table-column prop="name" label="渠道商" min-width="160" />
          <el-table-column label="上级渠道" width="160">
            <template #default="{ row }">{{ row.parentId ? channelName(row.parentId) : '—' }}</template>
          </el-table-column>
          <el-table-column prop="contact" label="联系人" width="110" />
          <el-table-column label="层级" width="90">
            <template #default="{ row }">L{{ row.level }}</template>
          </el-table-column>
          <el-table-column label="佣金比例" width="110">
            <template #default="{ row }">{{ row.commissionRate }}%</template>
          </el-table-column>
          <el-table-column label="授信 / 已用" width="180">
            <template #default="{ row }">¥{{ row.creditLimit }} / ¥{{ row.creditUsed }}</template>
          </el-table-column>
          <el-table-column prop="promoCode" label="推广码" width="130">
            <template #default="{ row }"><span class="mono">{{ row.promoCode }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="140">
            <template #default="{ row }"><el-button link type="primary" @click="openSummary(row)">额度与佣金</el-button></template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="渠道报单" name="reports">
        <div class="filter-bar" style="margin-top: 14px">
          <el-select v-model="reportStatus" placeholder="全部状态" clearable style="width: 140px" @change="loadReports">
            <el-option label="待审核" value="SUBMITTED" /><el-option label="已通过" value="APPROVED" /><el-option label="已驳回" value="REJECTED" />
          </el-select>
          <el-button :icon="Search" @click="loadReports">查询</el-button>
        </div>
        <el-table :data="reports" v-loading="loading" stripe>
          <el-table-column prop="reportNo" label="报单号" width="180">
            <template #default="{ row }"><span class="mono">{{ row.reportNo }}</span></template>
          </el-table-column>
          <el-table-column label="渠道商" width="160">
            <template #default="{ row }">{{ channelName(row.channelId) }}</template>
          </el-table-column>
          <el-table-column prop="customerName" label="客户" width="120" />
          <el-table-column label="金额" width="110">
            <template #default="{ row }">¥{{ row.amount }}</template>
          </el-table-column>
          <el-table-column label="佣金" width="110">
            <template #default="{ row }">¥{{ row.commissionAmount }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <span class="pill" :class="row.status === 'APPROVED' ? 'green' : row.status === 'REJECTED' ? 'red' : 'orange'">
                {{ row.status === 'APPROVED' ? '已通过' : row.status === 'REJECTED' ? '已驳回' : '待审核' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="{ row }">
              <template v-if="row.status === 'SUBMITTED'">
                <el-button link type="success" @click="approveReport(row, true)">通过</el-button>
                <el-button link type="danger" @click="approveReport(row, false)">驳回</el-button>
              </template>
              <span v-else class="muted">已处理</span>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="提现审核" name="withdrawals">
        <el-table :data="withdrawals" v-loading="loading" stripe style="margin-top: 14px">
          <el-table-column prop="withdrawNo" label="提现单号" width="180">
            <template #default="{ row }"><span class="mono">{{ row.withdrawNo }}</span></template>
          </el-table-column>
          <el-table-column label="渠道商" width="170">
            <template #default="{ row }">{{ channelName(row.channelId) }}</template>
          </el-table-column>
          <el-table-column label="金额" width="120">
            <template #default="{ row }">¥{{ row.amount }}</template>
          </el-table-column>
          <el-table-column label="收款账户" min-width="200">
            <template #default="{ row }">{{ row.accountName || '-' }} · {{ row.bankName || '-' }} · {{ row.accountNo || '-' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <span class="pill" :class="row.status === 'PAID' ? 'green' : row.status === 'REJECTED' ? 'red' : 'orange'">
                {{ row.status === 'PAID' ? '已打款' : row.status === 'REJECTED' ? '已驳回' : '待审核' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="申请时间" width="170">
            <template #default="{ row }">{{ (row.createdAt || '').replace('T', ' ').slice(0, 16) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="150" fixed="right">
            <template #default="{ row }">
              <template v-if="row.status === 'PENDING'">
                <el-button link type="success" @click="reviewWithdrawal(row, true)">打款</el-button>
                <el-button link type="danger" @click="reviewWithdrawal(row, false)">驳回</el-button>
              </template>
              <span v-else class="muted">已处理</span>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="佣金流水" name="commissions">
        <el-table :data="commissions" v-loading="loading" stripe style="margin-top: 14px">
          <el-table-column label="渠道商" width="180">
            <template #default="{ row }">{{ channelName(row.channelId) }}</template>
          </el-table-column>
          <el-table-column label="报单 ID" width="120">
            <template #default="{ row }">#{{ row.reportId }}</template>
          </el-table-column>
          <el-table-column label="佣金金额" width="130">
            <template #default="{ row }">¥{{ row.amount }}</template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template #default="{ row }"><span class="pill green">{{ row.status === 'AVAILABLE' ? '可提现' : row.status }}</span></template>
          </el-table-column>
          <el-table-column label="时间" width="180">
            <template #default="{ row }">{{ (row.createdAt || '').replace('T', ' ').slice(0, 16) }}</template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="couponVisible" title="新增优惠券" width="520px">
      <el-form label-width="100px">
        <el-form-item label="券名称"><el-input v-model="couponForm.name" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="couponForm.couponType" style="width: 100%">
            <el-option label="满减券" value="FULL_REDUCE" /><el-option label="折扣券" value="DISCOUNT" /><el-option label="体验券" value="EXPERIENCE" />
          </el-select>
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="门槛金额"><el-input-number v-model="couponForm.thresholdAmount" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="优惠金额"><el-input-number v-model="couponForm.discountAmount" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="折扣率"><el-input-number v-model="couponForm.discountRate" :min="0" :max="1" :step="0.05" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="发放总量"><el-input-number v-model="couponForm.totalCount" :min="1" style="width: 100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="有效期">
          <el-date-picker v-model="couponForm.validTo" type="date" value-format="YYYY-MM-DD" style="width: 100%" placeholder="截止日期" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="couponVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCoupon">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="issueVisible" title="发放优惠券" width="460px">
      <el-form label-width="90px">
        <el-form-item label="优惠券">{{ currentCoupon?.name }}</el-form-item>
        <el-form-item label="选择会员">
          <el-select v-model="issueMemberId" filterable style="width: 100%" placeholder="选择会员">
            <el-option v-for="m in members" :key="m.id" :label="`${m.name} · ${m.phoneMask}`" :value="m.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="issueVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitIssue">确认发放</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="channelVisible" title="新增渠道商" width="560px">
      <el-form label-width="100px">
        <el-form-item label="渠道商名称"><el-input v-model="channelForm.name" /></el-form-item>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="联系人"><el-input v-model="channelForm.contact" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="联系电话"><el-input v-model="channelForm.phone" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="佣金比例(%)"><el-input-number v-model="channelForm.commissionRate" :min="0" :max="100" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="授信额度"><el-input-number v-model="channelForm.creditLimit" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="上级渠道">
            <el-select v-model="channelForm.parentId" clearable style="width: 100%" placeholder="无（一级渠道）">
              <el-option v-for="c in channels.filter(c => c.level === 1)" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="24"><el-form-item label="归属门店">
            <el-select v-model="channelForm.storeId" clearable style="width: 100%">
              <el-option v-for="s in stores" :key="s.id" :label="s.name" :value="s.id" />
            </el-select>
          </el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="channelVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitChannel">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="summaryVisible" title="渠道额度与佣金" width="420px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="授信额度">¥{{ summary.creditLimit }}</el-descriptions-item>
        <el-descriptions-item label="已占用">¥{{ summary.creditUsed }}</el-descriptions-item>
        <el-descriptions-item label="剩余额度">¥{{ summary.creditRemain }}</el-descriptions-item>
        <el-descriptions-item label="可提现佣金">¥{{ summary.commissionAvailable }}</el-descriptions-item>
        <el-descriptions-item label="累计佣金">¥{{ summary.commissionTotal }}</el-descriptions-item>
        <el-descriptions-item label="已提现">¥{{ summary.commissionWithdrawn || 0 }}</el-descriptions-item>
        <el-descriptions-item label="提现审核中">¥{{ summary.withdrawPending || 0 }}</el-descriptions-item>
        <el-descriptions-item label="推广码">{{ summary.promoCode }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import {
  approveChannelReport, getChannels, getChannelReports, getChannelSummary, getChannelWithdrawals, getCommissions,
  getCoupons, getMembers, getStores, receiveCouponForMember, reviewChannelWithdrawal, saveChannel, saveCoupon
} from '../../api'
import { addDays } from '../../utils/date'

const tab = ref('coupons')
const coupons = ref<any[]>([])
const channels = ref<any[]>([])
const reports = ref<any[]>([])
const commissions = ref<any[]>([])
const withdrawals = ref<any[]>([])
const members = ref<any[]>([])
const stores = ref<any[]>([])
const loading = ref(false)
const saving = ref(false)
const reportStatus = ref('')
const couponVisible = ref(false)
const couponForm = reactive<any>({ couponType: 'FULL_REDUCE', totalCount: 100 })
const issueVisible = ref(false)
const currentCoupon = ref<any>(null)
const issueMemberId = ref<number>()
const channelVisible = ref(false)
const channelForm = reactive<any>({ commissionRate: 8, creditLimit: 50000 })
const summaryVisible = ref(false)
const summary = ref<any>({})

function couponTypeText(type: string) {
  return ({ FULL_REDUCE: '满减券', DISCOUNT: '折扣券', EXPERIENCE: '体验券' } as any)[type] || type
}
function channelName(id: number) {
  return channels.value.find(c => c.id === id)?.name || `渠道 ${id}`
}

async function loadCoupons() {
  loading.value = true
  try {
    const data = await getCoupons({ page: 1, size: 100 })
    coupons.value = data.records || []
  } finally {
    loading.value = false
  }
}

async function loadReports() {
  loading.value = true
  try {
    const data = await getChannelReports({ page: 1, size: 100, status: reportStatus.value })
    reports.value = data.records || []
  } finally {
    loading.value = false
  }
}

async function loadChannels() {
  channels.value = await getChannels()
}

async function loadCommissions() {
  commissions.value = await getCommissions()
}

async function loadWithdrawals() {
  withdrawals.value = await getChannelWithdrawals({})
}

function openCoupon() {
  Object.assign(couponForm, {
    name: '', couponType: 'FULL_REDUCE', thresholdAmount: 1000, discountAmount: 100,
    discountRate: 0.9, totalCount: 100, validTo: addDays(90),
    status: 'ENABLED'
  })
  couponVisible.value = true
}

async function submitCoupon() {
  if (!couponForm.name) { ElMessage.warning('请填写券名称'); return }
  saving.value = true
  try {
    await saveCoupon(couponForm)
    ElMessage.success('优惠券已保存')
    couponVisible.value = false
    await loadCoupons()
  } finally {
    saving.value = false
  }
}

function openIssue(row: any) {
  currentCoupon.value = row
  issueMemberId.value = members.value[0]?.id
  issueVisible.value = true
}

async function submitIssue() {
  saving.value = true
  try {
    await receiveCouponForMember(currentCoupon.value.id, issueMemberId.value!)
    ElMessage.success('已发放到会员卡券')
    issueVisible.value = false
    await loadCoupons()
  } finally {
    saving.value = false
  }
}

function openChannel() {
  Object.assign(channelForm, { name: '', contact: '', phone: '', commissionRate: 8, creditLimit: 50000, storeId: stores.value[0]?.id, parentId: 0 })
  channelVisible.value = true
}

async function submitChannel() {
  if (!channelForm.name) { ElMessage.warning('请填写渠道商名称'); return }
  saving.value = true
  try {
    await saveChannel(channelForm)
    ElMessage.success('渠道商已保存')
    channelVisible.value = false
    await loadChannels()
  } finally {
    saving.value = false
  }
}

async function openSummary(row: any) {
  summary.value = await getChannelSummary(row.id)
  summaryVisible.value = true
}

async function approveReport(row: any, approved: boolean) {
  let remark = ''
  if (!approved) {
    const { value } = await ElMessageBox.prompt('请填写驳回原因', '驳回报单')
    remark = value
  }
  await approveChannelReport(row.id, { approved, remark })
  ElMessage.success(approved ? '已通过，佣金计入可提现' : '已驳回')
  await Promise.all([loadReports(), loadCommissions()])
}

async function reviewWithdrawal(row: any, approved: boolean) {
  let remark = ''
  if (approved) {
    await ElMessageBox.confirm(`确认向「${channelName(row.channelId)}」打款 ¥${row.amount}？`, '提现审核', { type: 'warning' })
  } else {
    const { value } = await ElMessageBox.prompt('请填写驳回原因', '驳回提现')
    remark = value
  }
  await reviewChannelWithdrawal(row.id, { approved, remark })
  ElMessage.success(approved ? '已标记打款' : '已驳回')
  await Promise.all([loadWithdrawals(), loadChannels()])
}

onMounted(async () => {
  stores.value = await getStores()
  const memberData = await getMembers({ page: 1, size: 200 })
  members.value = memberData.records || []
  await Promise.all([loadCoupons(), loadChannels(), loadReports(), loadCommissions(), loadWithdrawals()])
})
</script>
