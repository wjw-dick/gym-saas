<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">租户管理</h1>
        <p class="page-sub">开通、续期、停用与归档；租户 = 品牌，门店 = 租户内组织节点。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">开通租户</el-button>
    </div>

    <div class="card table-card">
      <div class="toolbar">
        <div class="filter-bar" style="margin: 0">
          <el-input v-model="query.keyword" placeholder="搜索编码 / 名称" clearable style="width: 220px" @keyup.enter="load" />
          <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 150px" @change="load">
            <el-option label="试用" value="TRIAL" />
            <el-option label="正常" value="NORMAL" />
            <el-option label="欠费限写" value="CREDIT_HOLD" />
            <el-option label="停用" value="DISABLED" />
            <el-option label="已归档" value="ARCHIVED" />
          </el-select>
          <el-button :icon="Search" @click="load">查询</el-button>
        </div>
        <span class="muted" style="font-size: 12px">共 {{ total }} 个租户</span>
      </div>

      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="tenantCode" label="租户编码" width="130">
          <template #default="{ row }"><span class="mono">{{ row.tenantCode }}</span></template>
        </el-table-column>
        <el-table-column prop="tenantName" label="租户名称" min-width="180" />
        <el-table-column label="套餐" width="110">
          <template #default="{ row }">{{ planName(row.planId) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <span class="pill" :class="statusClass(row.status)">{{ statusText(row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="到期时间" width="170">
          <template #default="{ row }">{{ formatTime(row.expireAt) }}</template>
        </el-table-column>
        <el-table-column label="席位" width="90">
          <template #default="{ row }">{{ row.seatQuota }}</template>
        </el-table-column>
        <el-table-column label="门店配额" width="100">
          <template #default="{ row }">{{ row.storeQuota }}</template>
        </el-table-column>
        <el-table-column label="存储配额" width="100">
          <template #default="{ row }">{{ row.storageQuota }} GB</template>
        </el-table-column>
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openRenew(row)">续期</el-button>
            <el-button link type="primary" @click="toggle(row)">{{ row.status === 'DISABLED' ? '启用' : '停用' }}</el-button>
            <el-button link type="danger" @click="archive(row)">归档</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div style="display: flex; justify-content: flex-end; margin-top: 14px">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :total="total"
          :page-size="query.size"
          :current-page="query.page"
          @current-change="(p: number) => { query.page = p; load() }"
        />
      </div>
    </div>

    <el-dialog v-model="createVisible" title="开通租户" width="720px" destroy-on-close>
      <el-steps :active="step" simple style="margin-bottom: 22px">
        <el-step title="品牌信息" />
        <el-step title="管理员账号" />
        <el-step title="套餐与配额" />
        <el-step title="确认开通" />
      </el-steps>

      <div v-if="step === 0">
        <el-form label-width="110px">
          <el-form-item label="租户编码" required>
            <el-input v-model="form.tenantCode" placeholder="小写字母、数字，如 qingniao" />
          </el-form-item>
          <el-form-item label="品牌名称" required>
            <el-input v-model="form.tenantName" placeholder="如：孔雀鸟健身" />
          </el-form-item>
          <el-form-item label="联系人">
            <el-input v-model="form.contact" />
          </el-form-item>
          <el-form-item label="联系电话">
            <el-input v-model="form.phone" />
          </el-form-item>
          <el-form-item label="行业">
            <el-input v-model="form.industry" />
          </el-form-item>
        </el-form>
      </div>

      <div v-else-if="step === 1">
        <el-form label-width="110px">
          <el-form-item label="登录账号" required>
            <el-input v-model="form.adminLoginName" placeholder="默认 admin" />
          </el-form-item>
          <el-form-item label="初始密码" required>
            <el-input v-model="form.adminPassword" placeholder="默认 Admin@123" show-password />
          </el-form-item>
          <el-form-item label="管理员姓名">
            <el-input v-model="form.adminName" placeholder="默认租户管理员" />
          </el-form-item>
          <el-alert type="info" :closable="false" show-icon
            title="开通即初始化角色、菜单、参数与总店模板，租户可立即登录使用。" />
        </el-form>
      </div>

      <div v-else-if="step === 2">
        <el-form label-width="110px">
          <el-form-item label="套餐" required>
            <el-select v-model="form.planId" style="width: 100%">
              <el-option v-for="p in plans" :key="p.id" :label="`${p.planName} · ¥${p.price}/月`" :value="p.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="总店名称">
            <el-input v-model="form.storeName" placeholder="默认：品牌名称·总店" />
          </el-form-item>
          <el-form-item label="试用期">
            <el-tag>14 天</el-tag>
            <span class="muted" style="margin-left: 10px; font-size: 12px">试用期内全功能，到期前 3 天提醒</span>
          </el-form-item>
        </el-form>
      </div>

      <div v-else>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="租户编码">{{ form.tenantCode }}</el-descriptions-item>
          <el-descriptions-item label="品牌名称">{{ form.tenantName }}</el-descriptions-item>
          <el-descriptions-item label="套餐">{{ planName(form.planId) }}</el-descriptions-item>
          <el-descriptions-item label="管理员">{{ form.adminLoginName }} / {{ form.adminName || '租户管理员' }}</el-descriptions-item>
          <el-descriptions-item label="初始密码">{{ form.adminPassword }}</el-descriptions-item>
          <el-descriptions-item label="总店">{{ form.storeName || form.tenantName + '·总店' }}</el-descriptions-item>
        </el-descriptions>
        <el-alert style="margin-top: 14px" type="warning" :closable="false" show-icon
          title="开通后将自动创建角色、PC 菜单、全局参数与总店，账号可立即登录。" />
      </div>

      <template #footer>
        <el-button v-if="step > 0" @click="step--">上一步</el-button>
        <el-button v-if="step < 3" type="primary" @click="nextStep">下一步</el-button>
        <el-button v-else type="primary" :loading="saving" @click="submitCreate">确认开通</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="renewVisible" title="租户续期" width="420px">
      <el-form label-width="90px">
        <el-form-item label="续期时长">
          <el-radio-group v-model="renewMonths">
            <el-radio-button :value="1">1 个月</el-radio-button>
            <el-radio-button :value="6">6 个月</el-radio-button>
            <el-radio-button :value="12">12 个月</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="当前到期">
          <span>{{ formatTime(current?.expireAt) }}</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="renewVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitRenew">确认续期</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { createTenant, deleteTenant, getPlans, getTenants, renewTenant, updateTenantStatus } from '../../api'

const rows = ref<any[]>([])
const plans = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const createVisible = ref(false)
const renewVisible = ref(false)
const renewMonths = ref(12)
const current = ref<any>(null)
const step = ref(0)
const query = reactive({ page: 1, size: 20, keyword: '', status: '' })
const form = reactive<any>({
  tenantCode: '', tenantName: '', contact: '', phone: '', industry: '健身',
  adminLoginName: 'admin', adminPassword: 'Admin@123', adminName: '租户管理员',
  planId: 2, storeName: ''
})

function statusText(status: string) {
  return ({ TRIAL: '试用', NORMAL: '正常', CREDIT_HOLD: '欠费限写', DISABLED: '停用', ARCHIVED: '已归档' } as any)[status] || status
}
function statusClass(status: string) {
  return ({ TRIAL: 'blue', NORMAL: 'green', CREDIT_HOLD: 'orange', DISABLED: 'red' } as any)[status] || ''
}
function planName(planId: number) {
  return plans.value.find(p => p.id === planId)?.planName || '-'
}
function formatTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 10) : '-'
}

async function load() {
  loading.value = true
  try {
    const data = await getTenants(query)
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function openCreate() {
  step.value = 0
  Object.assign(form, {
    tenantCode: '', tenantName: '', contact: '', phone: '', industry: '健身',
    adminLoginName: 'admin', adminPassword: 'Admin@123', adminName: '租户管理员',
    planId: plans.value[1]?.id || plans.value[0]?.id || 1, storeName: ''
  })
  createVisible.value = true
}

function nextStep() {
  if (step.value === 0 && (!form.tenantCode || !form.tenantName)) {
    ElMessage.warning('请填写租户编码与品牌名称')
    return
  }
  if (step.value === 1 && (!form.adminLoginName || !form.adminPassword)) {
    ElMessage.warning('请填写管理员账号与密码')
    return
  }
  step.value++
}

async function submitCreate() {
  saving.value = true
  try {
    await createTenant(form)
    ElMessage.success('租户已开通，可立即登录')
    createVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

function openRenew(row: any) {
  current.value = row
  renewMonths.value = 12
  renewVisible.value = true
}

async function submitRenew() {
  saving.value = true
  try {
    await renewTenant(current.value.id, renewMonths.value)
    ElMessage.success('续期成功')
    renewVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggle(row: any) {
  const target = row.status === 'DISABLED' ? 'NORMAL' : 'DISABLED'
  await ElMessageBox.confirm(
    target === 'DISABLED' ? `停用后「${row.tenantName}」将无法登录，确定继续？` : `确定恢复「${row.tenantName}」？`,
    '租户状态变更', { type: 'warning' }
  )
  await updateTenantStatus(row.id, target)
  ElMessage.success('状态已更新')
  await load()
}

async function archive(row: any) {
  await ElMessageBox.confirm(`归档「${row.tenantName}」？归档后仅管理员可导出，30 天内可恢复。`, '危险操作', {
    type: 'error', confirmButtonText: '确认归档', confirmButtonClass: 'el-button--danger'
  })
  await deleteTenant(row.id)
  ElMessage.success('已归档')
  await load()
}

onMounted(async () => {
  plans.value = await getPlans()
  await load()
})
</script>
