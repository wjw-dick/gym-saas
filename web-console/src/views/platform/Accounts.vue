<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">平台账号</h1>
        <p class="page-sub">平台超管 / 运营 / 财务 / 审计四角色；与租户账号物理分离。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增账号</el-button>
    </div>

    <div class="card table-card">
      <div class="toolbar">
        <span class="muted" style="font-size: 12px">仅平台超管可维护平台账号</span>
        <span class="muted" style="font-size: 12px">共 {{ total }} 个账号</span>
      </div>
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="loginName" label="登录名" width="150">
          <template #default="{ row }"><span class="mono">{{ row.loginName }}</span></template>
        </el-table-column>
        <el-table-column prop="name" label="姓名" min-width="120" />
        <el-table-column label="角色" width="140">
          <template #default="{ row }">
            <el-tag effect="plain">{{ roleText(row.roleCode) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 'ENABLED' ? 'green' : 'red'">{{ row.status === 'ENABLED' ? '启用' : '停用' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="最近登录" width="180">
          <template #default="{ row }">{{ (row.lastLoginAt || '-').replace('T', ' ').slice(0, 19) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="toggle(row)">{{ row.status === 'ENABLED' ? '停用' : '启用' }}</el-button>
            <el-button link type="primary" @click="reset(row)">重置密码</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div style="display: flex; justify-content: flex-end; margin-top: 14px">
        <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="20"
          :current-page="page" @current-change="(p: number) => { page = p; load() }" />
      </div>
    </div>

    <el-dialog v-model="visible" title="新增平台账号" width="520px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="登录名" required><el-input v-model="form.loginName" /></el-form-item>
        <el-form-item label="姓名" required><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.roleCode" style="width: 100%">
            <el-option label="平台超管" value="PLATFORM_SUPER" />
            <el-option label="平台运营" value="PLATFORM_OPS" />
            <el-option label="平台财务" value="PLATFORM_FINANCE" />
            <el-option label="平台审计" value="PLATFORM_AUDIT" />
          </el-select>
        </el-form-item>
        <el-form-item label="初始密码"><el-input v-model="form.password" show-password /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { createPlatformAccount, getPlatformAccounts, resetPlatformPassword, togglePlatformAccount } from '../../api'

const rows = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const saving = ref(false)
const visible = ref(false)
const form = reactive<any>({ loginName: '', name: '', roleCode: 'PLATFORM_OPS', password: 'Admin@123' })

function roleText(code: string) {
  return ({ PLATFORM_SUPER: '平台超管', PLATFORM_OPS: '平台运营', PLATFORM_FINANCE: '平台财务', PLATFORM_AUDIT: '平台审计' } as any)[code] || code
}

async function load() {
  loading.value = true
  try {
    const data = await getPlatformAccounts({ page: page.value, size: 20 })
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, { loginName: '', name: '', roleCode: 'PLATFORM_OPS', password: 'Admin@123' })
  visible.value = true
}

async function submit() {
  if (!form.loginName || !form.name) { ElMessage.warning('请填写登录名与姓名'); return }
  saving.value = true
  try {
    await createPlatformAccount(form)
    ElMessage.success('账号已创建')
    visible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggle(row: any) {
  const target = row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
  await ElMessageBox.confirm(`${target === 'DISABLED' ? '停用' : '启用'}账号「${row.loginName}」？`, '账号状态')
  await togglePlatformAccount(row.id, target)
  ElMessage.success('状态已更新')
  await load()
}

async function reset(row: any) {
  const { value } = await ElMessageBox.prompt(`为「${row.loginName}」设置新密码`, '重置密码', {
    inputPattern: /^.{6,32}$/, inputErrorMessage: '密码长度需为 6-32 位'
  })
  await resetPlatformPassword(row.id, value)
  ElMessage.success('密码已重置')
}

onMounted(load)
</script>
