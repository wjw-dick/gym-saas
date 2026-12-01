<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">系统配置</h1>
        <p class="page-sub">约课/取消/爽约/退款阈值、公众号与小程序凭证唯一入口、开放应用与审计。</p>
      </div>
    </div>

    <el-tabs v-model="tab" class="card" style="padding: 8px 18px 18px">
      <el-tab-pane label="全局参数" name="params">
        <div class="card card-pad" style="margin-top: 14px">
          <el-form label-width="160px" style="max-width: 720px">
            <el-form-item v-for="p in params" :key="p.paramKey" :label="p.remark || p.paramKey">
              <el-input v-model="p.paramValue" />
              <div class="muted" style="font-size: 12px; margin-top: 4px">{{ p.paramKey }}</div>
            </el-form-item>
          </el-form>
          <el-button type="primary" :loading="saving" @click="submitParams">保存参数</el-button>
          <span class="muted" style="margin-left: 12px; font-size: 12px">保存即时生效；取消/退款/爽约规则用于预约与退款校验。</span>
        </div>
      </el-tab-pane>

      <el-tab-pane label="公众号与小程序凭证" name="wechat">
        <div class="filter-bar" style="margin-top: 14px">
          <span class="muted" style="font-size: 12px">AppID / AppSecret / Token / EncodingAESKey / 服务器 URL 只在本页维护一处。</span>
          <div class="grow"></div>
          <el-button size="small" type="primary" :icon="Plus" @click="openWechat()">新增凭证</el-button>
        </div>
        <el-table :data="wechatAccounts" stripe>
          <el-table-column label="端" width="140">
            <template #default="{ row }">{{ appTypeText(row.appType) }}</template>
          </el-table-column>
          <el-table-column prop="appName" label="名称" min-width="150" />
          <el-table-column prop="appId" label="AppID" min-width="200">
            <template #default="{ row }"><span class="mono">{{ row.appId }}</span></template>
          </el-table-column>
          <el-table-column prop="serverUrl" label="服务器 URL" min-width="220" />
          <el-table-column label="密钥" width="100">
            <template #default="{ row }"><span class="pill" :class="row.secretConfigured ? 'green' : 'red'">{{ row.secretConfigured ? '已配置' : '未配置' }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="90">
            <template #default="{ row }"><el-button link type="primary" @click="openWechat(row)">编辑</el-button></template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="开放应用" name="open">
        <div class="filter-bar" style="margin-top: 14px">
          <span class="muted" style="font-size: 12px">AK/SK + HMAC 签名 + 时间戳 + 随机串 + IP 白名单；签名串：appKey+timestamp+nonce+URI。</span>
          <div class="grow"></div>
          <el-button size="small" type="primary" :icon="Plus" @click="openAppVisible = true">创建应用</el-button>
        </div>
        <el-table :data="openApps" stripe>
          <el-table-column prop="name" label="应用名称" min-width="150" />
          <el-table-column prop="appKey" label="AppKey" min-width="220">
            <template #default="{ row }"><span class="mono">{{ row.appKey }}</span></template>
          </el-table-column>
          <el-table-column prop="ipWhitelist" label="IP 白名单" min-width="180" />
          <el-table-column label="状态" width="90">
            <template #default="{ row }"><span class="pill green">{{ row.status === 'ENABLED' ? '启用' : '停用' }}</span></template>
          </el-table-column>
          <el-table-column label="创建时间" width="170">
            <template #default="{ row }">{{ (row.createdAt || '').replace('T', ' ').slice(0, 16) }}</template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="支付配置" name="pay">
        <div class="filter-bar" style="margin-top: 14px">
          <span class="muted" style="font-size: 12px">
            默认使用平台统一商户；如品牌有独立商户号，可切换为「租户独立」。未配置时真实支付会明确报错。
          </span>
          <div class="grow"></div>
          <el-button size="small" type="primary" :icon="Plus" @click="openPay()">配置微信支付</el-button>
        </div>
        <el-table :data="payConfigs" v-loading="loading" stripe>
          <el-table-column label="渠道" width="120">
            <template #default="{ row }">{{ row.channel === 'WECHAT' ? '微信支付' : row.channel }}</template>
          </el-table-column>
          <el-table-column label="模式" width="120">
            <template #default="{ row }">{{ row.mode === 'SELF' ? '租户独立' : '平台统一' }}</template>
          </el-table-column>
          <el-table-column prop="appId" label="AppID" min-width="180" />
          <el-table-column prop="merchantId" label="商户号" min-width="160" />
          <el-table-column prop="certSerial" label="证书序列号" min-width="160" />
          <el-table-column label="密钥" width="100">
            <template #default="{ row }">
              <span class="pill" :class="row.secretConfigured ? 'green' : 'red'">{{ row.secretConfigured ? '已配置' : '未配置' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <span class="pill" :class="row.status === 'ENABLED' ? 'green' : 'orange'">{{ row.status === 'ENABLED' ? '启用' : '停用' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="90">
            <template #default="{ row }"><el-button link type="primary" @click="openPay(row)">编辑</el-button></template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="操作审计" name="audit">
        <div class="filter-bar" style="margin-top: 14px">
          <el-input v-model="auditAction" placeholder="按动作搜索" clearable style="width: 220px" @keyup.enter="loadAudits" />
          <el-button :icon="Search" @click="loadAudits">查询</el-button>
          <span class="muted" style="font-size: 12px">审计只增不改，留存 ≥6 个月</span>
        </div>
        <el-table :data="audits" v-loading="loading" stripe>
          <el-table-column prop="action" label="动作" width="160" />
          <el-table-column prop="accountName" label="操作人" width="120" />
          <el-table-column prop="target" label="目标" min-width="240" />
          <el-table-column prop="ip" label="IP" width="130" />
          <el-table-column label="时间" width="170">
            <template #default="{ row }">{{ (row.createdAt || '').replace('T', ' ').slice(0, 19) }}</template>
          </el-table-column>
        </el-table>
        <div style="display: flex; justify-content: flex-end; margin-top: 14px">
          <el-pagination background layout="total, prev, pager, next" :total="auditTotal" :page-size="20"
            :current-page="auditPage" @current-change="(p: number) => { auditPage = p; loadAudits() }" />
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="payVisible" title="租户支付配置" width="560px">
      <el-form label-width="120px">
        <el-form-item label="支付渠道">
          <el-select v-model="payForm.channel" style="width: 100%" :disabled="!!payForm.id">
            <el-option label="微信支付" value="WECHAT" />
          </el-select>
        </el-form-item>
        <el-form-item label="商户模式">
          <el-radio-group v-model="payForm.mode">
            <el-radio value="PLATFORM">平台统一</el-radio>
            <el-radio value="SELF">租户独立</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="AppID"><el-input v-model="payForm.appId" /></el-form-item>
        <el-form-item label="商户号"><el-input v-model="payForm.merchantId" /></el-form-item>
        <el-form-item label="证书序列号"><el-input v-model="payForm.certSerial" /></el-form-item>
        <el-form-item label="API v3 密钥"><el-input v-model="payForm.apiV3Key" show-password placeholder="留空表示不修改" /></el-form-item>
        <el-form-item label="API 私钥"><el-input v-model="payForm.apiKey" type="textarea" :rows="3" placeholder="留空表示不修改，加密存储" /></el-form-item>
        <el-form-item label="回调地址"><el-input v-model="payForm.notifyUrl" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="payForm.status" style="width: 100%">
            <el-option label="启用" value="ENABLED" /><el-option label="停用" value="DISABLED" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="payVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitPay">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="wechatVisible" :title="wechatForm.id ? '编辑微信凭证' : '新增微信凭证'" width="560px">
      <el-form label-width="120px">
        <el-form-item label="端类型">
          <el-select v-model="wechatForm.appType" style="width: 100%" :disabled="!!wechatForm.id">
            <el-option label="会员端小程序" value="MP_MEMBER" /><el-option label="教练/员工端小程序" value="MP_COACH" />
            <el-option label="供应商端小程序" value="MP_SUPPLIER" /><el-option label="渠道商端小程序" value="MP_CHANNEL" />
            <el-option label="服务号" value="OA" />
          </el-select>
        </el-form-item>
        <el-form-item label="名称"><el-input v-model="wechatForm.appName" /></el-form-item>
        <el-form-item label="AppID"><el-input v-model="wechatForm.appId" /></el-form-item>
        <el-form-item label="AppSecret"><el-input v-model="wechatForm.appSecret" show-password placeholder="留空表示不修改" /></el-form-item>
        <el-form-item label="服务器 URL"><el-input v-model="wechatForm.serverUrl" /></el-form-item>
        <el-form-item label="Token"><el-input v-model="wechatForm.token" show-password placeholder="留空表示不修改" /></el-form-item>
        <el-form-item label="EncodingAESKey"><el-input v-model="wechatForm.aesKey" show-password placeholder="留空表示不修改" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="wechatVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitWechat">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="openAppVisible" title="创建开放应用" width="480px">
      <el-form label-width="100px">
        <el-form-item label="应用名称"><el-input v-model="openAppForm.name" /></el-form-item>
        <el-form-item label="IP 白名单"><el-input v-model="openAppForm.ipWhitelist" placeholder="逗号分隔，留空不限制" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="openAppVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitOpenApp">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="secretVisible" title="应用创建成功" width="520px">
      <el-alert type="warning" :closable="false" show-icon title="AppSecret 仅显示一次，请立即保存。" />
      <el-descriptions :column="1" border style="margin-top: 12px">
        <el-descriptions-item label="AppKey"><span class="mono">{{ createdApp.appKey }}</span></el-descriptions-item>
        <el-descriptions-item label="AppSecret"><span class="mono">{{ createdApp.appSecret }}</span></el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import {
  createOpenApp, getAudits, getOpenApps, getParams, getTenantPayConfigs, getWechatAccounts,
  saveParams, saveTenantPayConfig, saveWechatAccount
} from '../../api'

const tab = ref('params')
const params = ref<any[]>([])
const wechatAccounts = ref<any[]>([])
const openApps = ref<any[]>([])
const audits = ref<any[]>([])
const payConfigs = ref<any[]>([])
const payVisible = ref(false)
const payForm = reactive<any>({ channel: 'WECHAT', mode: 'PLATFORM', status: 'DISABLED' })
const auditTotal = ref(0)
const auditPage = ref(1)
const auditAction = ref('')
const loading = ref(false)
const saving = ref(false)
const wechatVisible = ref(false)
const wechatForm = reactive<any>({})
const openAppVisible = ref(false)
const openAppForm = reactive<any>({ name: '', ipWhitelist: '127.0.0.1' })
const secretVisible = ref(false)
const createdApp = ref<any>({})

function appTypeText(type: string) {
  return ({ MP_MEMBER: '会员端小程序', MP_COACH: '教练/员工端', MP_SUPPLIER: '供应商端', MP_CHANNEL: '渠道商端', OA: '服务号' } as any)[type] || type
}

async function loadWechat() {
  wechatAccounts.value = await getWechatAccounts()
}
async function loadOpenApps() {
  openApps.value = await getOpenApps()
}
async function loadAudits() {
  loading.value = true
  try {
    const data = await getAudits({ page: auditPage.value, size: 20, action: auditAction.value })
    audits.value = data.records || []
    auditTotal.value = data.total || 0
  } finally {
    loading.value = false
  }
}

async function submitParams() {
  saving.value = true
  try {
    const map: Record<string, string> = {}
    params.value.forEach(p => { map[p.paramKey] = p.paramValue })
    await saveParams(map)
    ElMessage.success('参数已保存并生效')
  } finally {
    saving.value = false
  }
}

function openWechat(row?: any) {
  Object.assign(wechatForm, row || { appType: 'MP_MEMBER', appName: '', appId: '', appSecret: '', serverUrl: '', token: '', aesKey: '', status: 'ENABLED' })
  wechatForm.appSecret = ''
  wechatForm.token = ''
  wechatForm.aesKey = ''
  wechatVisible.value = true
}

async function submitWechat() {
  if (!wechatForm.appId) { ElMessage.warning('请填写 AppID'); return }
  saving.value = true
  try {
    await saveWechatAccount(wechatForm)
    ElMessage.success('凭证已加密保存')
    wechatVisible.value = false
    await loadWechat()
  } finally {
    saving.value = false
  }
}

async function submitOpenApp() {
  if (!openAppForm.name) { ElMessage.warning('请填写应用名称'); return }
  saving.value = true
  try {
    createdApp.value = await createOpenApp(openAppForm)
    openAppVisible.value = false
    secretVisible.value = true
    await loadOpenApps()
  } finally {
    saving.value = false
  }
}

function openPay(row?: any) {
  Object.assign(payForm, row || {
    channel: 'WECHAT', mode: 'PLATFORM', appId: '', merchantId: '', certSerial: '',
    apiKey: '', apiV3Key: '', notifyUrl: '', status: 'DISABLED'
  })
  payForm.apiKey = ''
  payForm.apiV3Key = ''
  payVisible.value = true
}

async function submitPay() {
  if (payForm.mode === 'SELF' && (!payForm.appId || !payForm.merchantId)) {
    ElMessage.warning('租户独立模式需填写 AppID 与商户号')
    return
  }
  saving.value = true
  try {
    await saveTenantPayConfig(payForm)
    ElMessage.success('支付配置已加密保存')
    payVisible.value = false
    payConfigs.value = await getTenantPayConfigs()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  params.value = await getParams()
  await Promise.all([loadWechat(), loadOpenApps(), loadAudits(),
    (async () => { payConfigs.value = await getTenantPayConfigs() })()])
})
</script>
