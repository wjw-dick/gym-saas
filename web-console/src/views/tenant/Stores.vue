<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">门店与员工</h1>
        <p class="page-sub">门店是租户内组织节点；店长默认仅见本店数据，管理员可见全租户。</p>
      </div>
      <div style="display: flex; gap: 10px">
        <el-button :icon="Plus" @click="openAccount()">新增员工</el-button>
        <el-button type="primary" :icon="Plus" @click="openStore()">新增门店</el-button>
      </div>
    </div>

    <el-tabs v-model="tab" class="card" style="padding: 8px 18px 18px">
      <el-tab-pane label="门店" name="stores">
        <el-table :data="stores" v-loading="loading" stripe style="margin-top: 14px">
          <el-table-column prop="name" label="门店名称" min-width="170" />
          <el-table-column prop="code" label="编码" width="110">
            <template #default="{ row }"><span class="mono">{{ row.code }}</span></template>
          </el-table-column>
          <el-table-column prop="address" label="地址" min-width="220" />
          <el-table-column prop="businessHours" label="营业时间" width="140" />
          <el-table-column prop="phone" label="电话" width="140" />
          <el-table-column label="状态" width="90">
            <template #default="{ row }"><span class="pill green">{{ row.status === 'ENABLED' ? '营业中' : '停用' }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="150" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openStore(row)">编辑</el-button>
              <el-button link type="danger" @click="removeStore(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="员工账号" name="accounts">
        <div class="filter-bar" style="margin-top: 14px">
          <el-input v-model="accountKeyword" placeholder="姓名 / 登录名" clearable style="width: 220px" @keyup.enter="loadAccounts" />
          <el-button :icon="Search" @click="loadAccounts">查询</el-button>
        </div>
        <el-table :data="accounts" v-loading="loading" stripe>
          <el-table-column prop="loginName" label="登录名" width="150">
            <template #default="{ row }"><span class="mono">{{ row.loginName }}</span></template>
          </el-table-column>
          <el-table-column prop="name" label="姓名" width="120" />
          <el-table-column prop="phone" label="手机号" width="150" />
          <el-table-column label="角色" width="130">
            <template #default="{ row }"><el-tag effect="plain">{{ roleText(row.roleCode) }}</el-tag></template>
          </el-table-column>
          <el-table-column label="所属门店" width="160">
            <template #default="{ row }">{{ storeName(row.storeId) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <span class="pill" :class="row.status === 'ENABLED' ? 'green' : 'red'">{{ row.status === 'ENABLED' ? '启用' : '停用' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="190" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openAccount(row)">编辑</el-button>
              <el-button link type="primary" @click="toggleAccountRow(row)">{{ row.status === 'ENABLED' ? '停用' : '启用' }}</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div style="display: flex; justify-content: flex-end; margin-top: 14px">
          <el-pagination background layout="total, prev, pager, next" :total="accountTotal" :page-size="50"
            :current-page="accountPage" @current-change="(p: number) => { accountPage = p; loadAccounts() }" />
        </div>
      </el-tab-pane>

      <el-tab-pane label="角色与数据权限" name="roles">
        <div class="filter-bar" style="margin-top: 14px">
          <span class="muted" style="font-size: 12px">数据范围：本人 / 本店 / 全租户。角色与菜单、权限点三联动。</span>
          <div class="grow"></div>
          <el-button size="small" :icon="Plus" @click="openRole">新增角色</el-button>
        </div>
        <el-table :data="roles" v-loading="loading" stripe>
          <el-table-column prop="name" label="角色" width="160" />
          <el-table-column prop="code" label="编码" width="120">
            <template #default="{ row }"><span class="mono">{{ row.code }}</span></template>
          </el-table-column>
          <el-table-column label="数据范围" width="120">
            <template #default="{ row }">{{ scopeText(row.dataScope) }}</template>
          </el-table-column>
          <el-table-column prop="permissions" label="权限点" min-width="300" />
          <el-table-column label="状态" width="90">
            <template #default="{ row }"><span class="pill green">{{ row.status === 'ENABLED' ? '启用' : '停用' }}</span></template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="storeVisible" :title="storeForm.id ? '编辑门店' : '新增门店'" width="620px">
      <el-form label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="门店名称"><el-input v-model="storeForm.name" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="门店编码"><el-input v-model="storeForm.code" placeholder="如 WEST" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="地址"><el-input v-model="storeForm.address" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="联系电话"><el-input v-model="storeForm.phone" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="营业时间"><el-input v-model="storeForm.businessHours" placeholder="06:00-23:00" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="经度"><el-input-number v-model="storeForm.longitude" :precision="6" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="纬度"><el-input-number v-model="storeForm.latitude" :precision="6" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="设施标签"><el-input v-model="storeForm.facilities" placeholder="淋浴,储物柜,停车场" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="storeVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitStore">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="accountVisible" :title="accountForm.account.id ? '编辑员工' : '新增员工'" width="560px">
      <el-form label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="登录名"><el-input v-model="accountForm.account.loginName" :disabled="!!accountForm.account.id" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="姓名"><el-input v-model="accountForm.account.name" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="手机号"><el-input v-model="accountForm.account.phone" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="角色">
            <el-select v-model="accountForm.account.roleCode" style="width: 100%">
              <el-option label="租户管理员" value="ADMIN" /><el-option label="店长" value="MANAGER" />
              <el-option label="前台/会籍" value="STAFF" /><el-option label="财务" value="FINANCE" /><el-option label="教练" value="COACH" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="所属门店">
            <el-select v-model="accountForm.account.storeId" clearable style="width: 100%">
              <el-option v-for="s in stores" :key="s.id" :label="s.name" :value="s.id" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="密码">
            <el-input v-model="accountForm.password" show-password :placeholder="accountForm.account.id ? '留空不修改' : '默认 123456'" />
          </el-form-item></el-col>
        </el-row>
        <el-alert type="info" :closable="false" show-icon title="账号席位受套餐配额约束；停用后下一登录周期内失效。" />
      </el-form>
      <template #footer>
        <el-button @click="accountVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitAccount">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="roleVisible" title="新增角色" width="520px">
      <el-form label-width="100px">
        <el-form-item label="角色名称"><el-input v-model="roleForm.name" /></el-form-item>
        <el-form-item label="角色编码"><el-input v-model="roleForm.code" placeholder="大写英文，如 RECEPTION" /></el-form-item>
        <el-form-item label="数据范围">
          <el-select v-model="roleForm.dataScope" style="width: 100%">
            <el-option label="本人" value="SELF" /><el-option label="本店" value="STORE" /><el-option label="全租户" value="ALL" />
          </el-select>
        </el-form-item>
        <el-form-item label="权限点"><el-input v-model="roleForm.permissions" type="textarea" :rows="3" placeholder="逗号分隔，如 dashboard,member,order" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roleVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitRole">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import {
  deleteStore, getAccounts, getRoles, getStores, saveAccount, saveRole, saveStore, toggleAccount
} from '../../api'

const tab = ref('stores')
const stores = ref<any[]>([])
const accounts = ref<any[]>([])
const roles = ref<any[]>([])
const accountTotal = ref(0)
const accountPage = ref(1)
const accountKeyword = ref('')
const loading = ref(false)
const saving = ref(false)

const storeVisible = ref(false)
const storeForm = reactive<any>({})
const accountVisible = ref(false)
const accountForm = reactive<any>({ account: {}, password: '' })
const roleVisible = ref(false)
const roleForm = reactive<any>({ dataScope: 'STORE' })

function storeName(id: number) {
  return stores.value.find(s => s.id === id)?.name || '全租户'
}
function roleText(code: string) {
  return ({ ADMIN: '租户管理员', MANAGER: '店长', STAFF: '前台/会籍', FINANCE: '财务', COACH: '教练' } as any)[code] || code
}
function scopeText(scope: string) {
  return ({ SELF: '本人', STORE: '本店', ALL: '全租户' } as any)[scope] || scope
}

async function loadStores() {
  stores.value = await getStores()
}

async function loadAccounts() {
  loading.value = true
  try {
    const data = await getAccounts({ page: accountPage.value, size: 50, keyword: accountKeyword.value })
    accounts.value = data.records || []
    accountTotal.value = data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadRoles() {
  roles.value = await getRoles()
}

function openStore(row?: any) {
  Object.assign(storeForm, row || {
    name: '', code: '', address: '', phone: '', businessHours: '06:00-23:00',
    longitude: 120.12, latitude: 30.27, facilities: '淋浴,储物柜,停车场', status: 'ENABLED', sort: 0
  })
  storeVisible.value = true
}

async function submitStore() {
  if (!storeForm.name || !storeForm.code) { ElMessage.warning('请填写门店名称与编码'); return }
  saving.value = true
  try {
    await saveStore(storeForm)
    ElMessage.success('门店已保存')
    storeVisible.value = false
    await loadStores()
  } finally {
    saving.value = false
  }
}

async function removeStore(row: any) {
  await ElMessageBox.confirm(`删除门店「${row.name}」？门店下仍有员工时不可删除。`, '删除门店', { type: 'warning' })
  await deleteStore(row.id)
  ElMessage.success('已删除')
  await loadStores()
}

function openAccount(row?: any) {
  accountForm.account = row ? { ...row } : { roleCode: 'STAFF', storeId: stores.value[0]?.id, status: 'ENABLED' }
  accountForm.password = ''
  accountVisible.value = true
}

async function submitAccount() {
  if (!accountForm.account.loginName || !accountForm.account.name) {
    ElMessage.warning('请填写登录名与姓名')
    return
  }
  saving.value = true
  try {
    await saveAccount(accountForm)
    ElMessage.success('员工账号已保存')
    accountVisible.value = false
    await loadAccounts()
  } finally {
    saving.value = false
  }
}

async function toggleAccountRow(row: any) {
  const target = row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
  await ElMessageBox.confirm(`${target === 'DISABLED' ? '停用' : '启用'}账号「${row.loginName}」？`, '账号状态')
  await toggleAccount(row.id, target)
  ElMessage.success('状态已更新')
  await loadAccounts()
}

function openRole() {
  Object.assign(roleForm, { name: '', code: '', dataScope: 'STORE', permissions: 'dashboard,member,booking' })
  roleVisible.value = true
}

async function submitRole() {
  if (!roleForm.name || !roleForm.code) { ElMessage.warning('请填写角色名称与编码'); return }
  saving.value = true
  try {
    await saveRole(roleForm)
    ElMessage.success('角色已保存')
    roleVisible.value = false
    await loadRoles()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  await loadStores()
  await Promise.all([loadAccounts(), loadRoles()])
})
</script>
