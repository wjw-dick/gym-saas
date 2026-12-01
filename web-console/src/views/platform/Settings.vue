<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">审计与初始化模板</h1>
        <p class="page-sub">平台操作只增不改；租户开通模板决定默认角色、菜单、参数与卡种模板。</p>
      </div>
    </div>

    <el-tabs v-model="tab" class="card" style="padding: 8px 18px 18px">
      <el-tab-pane label="平台审计" name="audit">
        <div class="filter-bar" style="margin-top: 14px">
          <el-input v-model="auditQuery.action" placeholder="按动作搜索" clearable style="width: 200px" @keyup.enter="loadAudits" />
          <el-input v-model="auditQuery.operator" placeholder="操作人" clearable style="width: 160px" @keyup.enter="loadAudits" />
          <el-button :icon="Search" @click="loadAudits">查询</el-button>
        </div>
        <el-table :data="audits" v-loading="loadingAudit" stripe>
          <el-table-column prop="action" label="动作" width="150" />
          <el-table-column prop="operatorName" label="操作人" width="120" />
          <el-table-column prop="operatorType" label="端" width="100" />
          <el-table-column prop="target" label="目标" min-width="220" />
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

      <el-tab-pane label="支付配置" name="pay">
        <div class="filter-bar" style="margin-top: 14px">
          <span class="muted" style="font-size: 12px">
            平台统一商户号作为默认通道；租户可在租户后台切换为独立商户号。未配置时真实支付会明确拒绝，不会降级为已支付。
          </span>
          <div class="grow"></div>
          <el-button size="small" type="primary" :icon="Plus" @click="openPay()">配置支付渠道</el-button>
        </div>
        <el-table :data="payConfigs" v-loading="loadingAudit" stripe>
          <el-table-column label="渠道" width="120">
            <template #default="{ row }">{{ row.channel === 'WECHAT' ? '微信支付' : row.channel }}</template>
          </el-table-column>
          <el-table-column prop="mode" label="模式" width="120" />
          <el-table-column prop="appId" label="AppID" min-width="180" />
          <el-table-column prop="merchantId" label="商户号" min-width="160" />
          <el-table-column prop="notifyUrl" label="回调地址" min-width="240" />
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

      <el-tab-pane label="初始化模板" name="template">
        <div v-for="tpl in templates" :key="tpl.id" class="card card-pad" style="margin-top: 14px">
          <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px">
            <b>{{ tpl.templateName }}</b>
            <el-button size="small" type="primary" @click="editTemplate(tpl)">编辑模板</el-button>
          </div>
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="默认角色">{{ tpl.rolesJson }}</el-descriptions-item>
            <el-descriptions-item label="默认菜单">{{ tpl.menusJson }}</el-descriptions-item>
            <el-descriptions-item label="默认参数">{{ tpl.paramsJson }}</el-descriptions-item>
          </el-descriptions>
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="payVisible" title="平台支付配置" width="560px">
      <el-form label-width="120px">
        <el-form-item label="支付渠道">
          <el-select v-model="payForm.channel" style="width: 100%" :disabled="!!payForm.id">
            <el-option label="微信支付" value="WECHAT" /><el-option label="支付宝" value="ALIPAY" />
          </el-select>
        </el-form-item>
        <el-form-item label="模式">
          <el-select v-model="payForm.mode" style="width: 100%">
            <el-option label="平台统一商户" value="PLATFORM" /><el-option label="服务商模式" value="PARTNER" />
          </el-select>
        </el-form-item>
        <el-form-item label="AppID"><el-input v-model="payForm.appId" /></el-form-item>
        <el-form-item label="商户号"><el-input v-model="payForm.merchantId" /></el-form-item>
        <el-form-item label="API v3 密钥"><el-input v-model="payForm.apiV3Key" show-password placeholder="留空表示不修改" /></el-form-item>
        <el-form-item label="API 私钥"><el-input v-model="payForm.apiKey" type="textarea" :rows="3" placeholder="留空表示不修改，加密存储" /></el-form-item>
        <el-form-item label="回调地址"><el-input v-model="payForm.notifyUrl" placeholder="https://your-domain/api/pay/notify/wechat/{tenantCode}" /></el-form-item>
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

    <el-dialog v-model="visible" title="编辑初始化模板" width="720px" destroy-on-close>
      <el-form label-width="100px">
        <el-form-item label="模板名称"><el-input v-model="form.templateName" /></el-form-item>
        <el-form-item label="角色 JSON"><el-input v-model="form.rolesJson" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="菜单 JSON"><el-input v-model="form.menusJson" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="参数 JSON"><el-input v-model="form.paramsJson" type="textarea" :rows="4" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { getPlatformAudits, getPlatformPayConfigs, getTemplates, savePlatformPayConfig, saveTemplate } from '../../api'

const tab = ref('audit')
const audits = ref<any[]>([])
const auditTotal = ref(0)
const auditPage = ref(1)
const loadingAudit = ref(false)
const auditQuery = reactive({ action: '', operator: '' })
const templates = ref<any[]>([])
const payConfigs = ref<any[]>([])
const payVisible = ref(false)
const payForm = reactive<any>({ channel: 'WECHAT', mode: 'PLATFORM', status: 'DISABLED' })
const visible = ref(false)
const saving = ref(false)
const form = reactive<any>({})

async function loadAudits() {
  loadingAudit.value = true
  try {
    const data = await getPlatformAudits({ page: auditPage.value, size: 20, ...auditQuery })
    audits.value = data.records || []
    auditTotal.value = data.total || 0
  } finally {
    loadingAudit.value = false
  }
}

function editTemplate(tpl: any) {
  Object.assign(form, tpl)
  visible.value = true
}

async function save() {
  saving.value = true
  try {
    await saveTemplate(form.id, form)
    ElMessage.success('模板已保存')
    visible.value = false
    templates.value = await getTemplates()
  } finally {
    saving.value = false
  }
}

function openPay(row?: any) {
  Object.assign(payForm, row || {
    channel: 'WECHAT', mode: 'PLATFORM', appId: '', merchantId: '', apiKey: '', apiV3Key: '',
    notifyUrl: 'https://your-domain/api/pay/notify/wechat/{tenantCode}', status: 'DISABLED'
  })
  payForm.apiKey = ''
  payForm.apiV3Key = ''
  payVisible.value = true
}

async function submitPay() {
  if (!payForm.appId || !payForm.merchantId) {
    ElMessage.warning('请填写 AppID 与商户号')
    return
  }
  saving.value = true
  try {
    await savePlatformPayConfig(payForm)
    ElMessage.success('支付配置已加密保存')
    payVisible.value = false
    payConfigs.value = await getPlatformPayConfigs()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  await Promise.all([
    loadAudits(),
    (async () => { templates.value = await getTemplates() })(),
    (async () => { payConfigs.value = await getPlatformPayConfigs() })()
  ])
})
</script>
