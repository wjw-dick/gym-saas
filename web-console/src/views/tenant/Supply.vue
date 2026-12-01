<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">供应商</h1>
        <p class="page-sub">采购 → 供货 → 发货 → 签收 → 对账 → 结算；差异项必须人工确认后才可结算。</p>
      </div>
      <div style="display: flex; gap: 10px">
        <el-button :icon="Plus" @click="openSupply">新建供货单</el-button>
        <el-button type="primary" :icon="Plus" @click="openSupplier">新增供应商</el-button>
      </div>
    </div>

    <el-tabs v-model="tab" class="card" style="padding: 8px 18px 18px">
      <el-tab-pane label="供应商档案" name="suppliers">
        <el-table :data="suppliers" v-loading="loading" stripe style="margin-top: 14px">
          <el-table-column prop="name" label="供应商" min-width="180" />
          <el-table-column prop="contact" label="联系人" width="120" />
          <el-table-column prop="phone" label="电话" width="150" />
          <el-table-column label="账期" width="100">
            <template #default="{ row }">{{ row.accountTerm }} 天</template>
          </el-table-column>
          <el-table-column prop="settleType" label="结算方式" width="120" />
          <el-table-column label="评级" width="90">
            <template #default="{ row }">{{ row.rating }}</template>
          </el-table-column>
          <el-table-column prop="qualification" label="资质" min-width="200" />
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="供货单" name="supply">
        <el-table :data="supplyOrders" v-loading="loading" stripe style="margin-top: 14px">
          <el-table-column prop="orderNo" label="供货单号" width="190">
            <template #default="{ row }"><span class="mono">{{ row.orderNo }}</span></template>
          </el-table-column>
          <el-table-column label="供应商" min-width="170">
            <template #default="{ row }">{{ supplierName(row.supplierId) }}</template>
          </el-table-column>
          <el-table-column label="金额" width="120">
            <template #default="{ row }">¥{{ row.amount }}</template>
          </el-table-column>
          <el-table-column label="状态" width="120">
            <template #default="{ row }">
              <span class="pill" :class="supplyClass(row.status)">{{ supplyText(row.status) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="260" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 'PENDING'" link type="primary" @click="advance(row, 'CONFIRMED')">确认</el-button>
              <el-button v-if="row.status === 'CONFIRMED'" link type="primary" @click="advance(row, 'SHIPPED')">发货</el-button>
              <el-button v-if="row.status === 'SHIPPED'" link type="primary" @click="advance(row, 'RECEIVED')">签收</el-button>
              <el-button v-if="row.status === 'RECEIVED'" link type="success" @click="advance(row, 'RECONCILED')">对账</el-button>
              <span v-if="row.status === 'RECONCILED'" class="muted">已完成</span>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="采购单" name="purchases">
        <div class="filter-bar" style="margin-top: 14px">
          <span class="muted" style="font-size: 12px">采购单为供货单上游单据，可按供应商对账。</span>
          <div class="grow"></div>
          <el-button size="small" :icon="Plus" @click="openPurchase">新建采购单</el-button>
        </div>
        <el-table :data="purchases" v-loading="loading" stripe>
          <el-table-column prop="orderNo" label="采购单号" width="190">
            <template #default="{ row }"><span class="mono">{{ row.orderNo }}</span></template>
          </el-table-column>
          <el-table-column label="供应商" min-width="180">
            <template #default="{ row }">{{ supplierName(row.supplierId) }}</template>
          </el-table-column>
          <el-table-column label="金额" width="130">
            <template #default="{ row }">¥{{ row.amount }}</template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="120" />
          <el-table-column label="创建时间" width="180">
            <template #default="{ row }">{{ (row.createdAt || '').replace('T', ' ').slice(0, 16) }}</template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="对账单" name="statements">
        <div class="filter-bar" style="margin-top: 14px">
          <el-select v-model="statementSupplierId" placeholder="选择供应商" style="width: 220px">
            <el-option v-for="s in suppliers" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
          <el-button :icon="Plus" @click="generateStatement">生成对账单</el-button>
        </div>
        <el-table :data="statements" v-loading="loading" stripe>
          <el-table-column label="供应商" min-width="180">
            <template #default="{ row }">{{ supplierName(row.supplierId) }}</template>
          </el-table-column>
          <el-table-column prop="period" label="账期" width="110" />
          <el-table-column label="系统金额" width="130">
            <template #default="{ row }">¥{{ row.systemAmount }}</template>
          </el-table-column>
          <el-table-column label="供应商金额" width="130">
            <template #default="{ row }">¥{{ row.supplierAmount }}</template>
          </el-table-column>
          <el-table-column label="差异" width="110">
            <template #default="{ row }">
              <span :style="{ color: Number(row.diffAmount) === 0 ? '#0f9d58' : '#d93025' }">¥{{ row.diffAmount }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <span class="pill" :class="row.status === 'PAID' ? 'green' : row.status === 'CONFIRMED' ? 'blue' : 'orange'">{{ statementStatusText(row.status) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="付款信息" width="170">
            <template #default="{ row }">
              <span v-if="row.status === 'PAID'" class="muted">{{ row.paymentNo }}<br />{{ row.paidAt }}</span>
              <span v-else class="muted">-</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 'PENDING'" link type="primary" @click="openConfirm(row)">确认</el-button>
              <el-button v-else-if="row.status === 'CONFIRMED'" link type="success" @click="openPay(row)">付款</el-button>
              <span v-else class="muted">已完成</span>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="supplierVisible" title="新增供应商" width="560px">
      <el-form label-width="100px">
        <el-form-item label="供应商名称"><el-input v-model="supplierForm.name" /></el-form-item>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="联系人"><el-input v-model="supplierForm.contact" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="电话"><el-input v-model="supplierForm.phone" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="账期(天)"><el-input-number v-model="supplierForm.accountTerm" :min="0" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="结算方式">
            <el-select v-model="supplierForm.settleType" style="width: 100%">
              <el-option label="月结" value="MONTHLY" /><el-option label="现结" value="CASH" /><el-option label="季结" value="QUARTERLY" />
            </el-select>
          </el-form-item></el-col>
        </el-row>
        <el-form-item label="资质"><el-input v-model="supplierForm.qualification" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="supplierVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitSupplier">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="supplyVisible" title="新建供货单" width="460px">
      <el-form label-width="90px">
        <el-form-item label="供应商">
          <el-select v-model="supplyForm.supplierId" style="width: 100%">
            <el-option v-for="s in suppliers" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="金额"><el-input-number v-model="supplyForm.amount" :min="0" :precision="2" style="width: 100%" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="supplyForm.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="supplyVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitSupply">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="purchaseVisible" title="新建采购单" width="460px">
      <el-form label-width="90px">
        <el-form-item label="供应商">
          <el-select v-model="purchaseForm.supplierId" style="width: 100%">
            <el-option v-for="s in suppliers" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="金额"><el-input-number v-model="purchaseForm.amount" :min="0" :precision="2" style="width: 100%" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="purchaseVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitPurchase">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="confirmVisible" title="确认对账单" width="460px">
      <el-form label-width="100px">
        <el-form-item label="系统金额">¥{{ confirmForm.systemAmount }}</el-form-item>
        <el-form-item label="供应商金额"><el-input-number v-model="confirmForm.supplierAmount" :min="0" :precision="2" style="width: 100%" /></el-form-item>
        <el-form-item label="差异说明"><el-input v-model="confirmForm.remark" type="textarea" :rows="2" placeholder="存在差异时必须填写" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="confirmVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitConfirm">确认对账</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="payVisible" title="供应商对账付款" width="460px">
      <el-form label-width="100px">
        <el-form-item label="账期">{{ payForm.period }}</el-form-item>
        <el-form-item label="应付金额">¥{{ payForm.supplierAmount }}</el-form-item>
        <el-form-item label="实付金额"><el-input-number v-model="payForm.amount" :min="0.01" :precision="2" style="width: 100%" /></el-form-item>
        <el-form-item label="付款备注"><el-input v-model="payForm.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="payVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitPay">确认付款</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import {
  confirmSupplierStatement, generateSupplierStatement, getPurchaseOrders, getSupplierStatements,
  getSuppliers, getSupplyOrders, paySupplierStatement, savePurchaseOrder, saveSupplier, saveSupplyOrder,
  updateSupplyStatus
} from '../../api'
import { localMonth } from '../../utils/date'

const tab = ref('suppliers')
const suppliers = ref<any[]>([])
const supplyOrders = ref<any[]>([])
const purchases = ref<any[]>([])
const statements = ref<any[]>([])
const loading = ref(false)
const saving = ref(false)
const supplierVisible = ref(false)
const supplyVisible = ref(false)
const purchaseVisible = ref(false)
const confirmVisible = ref(false)
const payVisible = ref(false)
const statementSupplierId = ref<number>()
const supplierForm = reactive<any>({ accountTerm: 30, settleType: 'MONTHLY' })
const supplyForm = reactive<any>({})
const purchaseForm = reactive<any>({})
const confirmForm = reactive<any>({ id: 0, systemAmount: 0, supplierAmount: 0, remark: '' })
const payForm = reactive<any>({ id: 0, period: '', supplierAmount: 0, amount: 0, remark: '' })

function statementStatusText(status: string) {
  return ({ PENDING: '待确认', CONFIRMED: '已确认', PAID: '已付款' } as any)[status] || status
}

function supplierName(id: number) {
  return suppliers.value.find(s => s.id === id)?.name || `供应商 ${id}`
}
function supplyText(status: string) {
  return ({ PENDING: '待确认', CONFIRMED: '已确认', SHIPPED: '已发货', RECEIVED: '已签收', RECONCILED: '已对账' } as any)[status] || status
}
function supplyClass(status: string) {
  return ({ PENDING: 'orange', CONFIRMED: 'blue', SHIPPED: 'blue', RECEIVED: 'green', RECONCILED: 'green' } as any)[status] || ''
}

async function loadSuppliers() {
  const data = await getSuppliers({ page: 1, size: 100 })
  suppliers.value = data.records || []
}

async function loadSupplyOrders() {
  loading.value = true
  try {
    const data = await getSupplyOrders({ page: 1, size: 100 })
    supplyOrders.value = data.records || []
  } finally {
    loading.value = false
  }
}

async function loadPurchases() {
  purchases.value = await getPurchaseOrders()
}

async function loadStatements() {
  statements.value = await getSupplierStatements({})
}

function openSupplier() {
  Object.assign(supplierForm, { name: '', contact: '', phone: '', accountTerm: 30, settleType: 'MONTHLY', qualification: '', rating: 5 })
  supplierVisible.value = true
}

async function submitSupplier() {
  if (!supplierForm.name) { ElMessage.warning('请填写供应商名称'); return }
  saving.value = true
  try {
    await saveSupplier(supplierForm)
    ElMessage.success('供应商已保存')
    supplierVisible.value = false
    await loadSuppliers()
  } finally {
    saving.value = false
  }
}

function openSupply() {
  Object.assign(supplyForm, { supplierId: suppliers.value[0]?.id, amount: 0, remark: '', status: 'PENDING' })
  supplyVisible.value = true
}

async function submitSupply() {
  saving.value = true
  try {
    await saveSupplyOrder(supplyForm)
    ElMessage.success('供货单已创建')
    supplyVisible.value = false
    await loadSupplyOrders()
  } finally {
    saving.value = false
  }
}

function openPurchase() {
  Object.assign(purchaseForm, { supplierId: suppliers.value[0]?.id, amount: 0, status: 'CREATED' })
  purchaseVisible.value = true
}

async function submitPurchase() {
  saving.value = true
  try {
    await savePurchaseOrder(purchaseForm)
    ElMessage.success('采购单已创建')
    purchaseVisible.value = false
    await loadPurchases()
  } finally {
    saving.value = false
  }
}

async function advance(row: any, status: string) {
  await updateSupplyStatus(row.id, status)
  ElMessage.success('状态已更新')
  await loadSupplyOrders()
}

async function generateStatement() {
  if (!statementSupplierId.value) { ElMessage.warning('请选择供应商'); return }
  const period = localMonth()
  await generateSupplierStatement({ supplierId: statementSupplierId.value, period })
  ElMessage.success('对账单已生成')
  await loadStatements()
}

function openConfirm(row: any) {
  Object.assign(confirmForm, { id: row.id, systemAmount: row.systemAmount, supplierAmount: row.supplierAmount, remark: '' })
  confirmVisible.value = true
}

async function submitConfirm() {
  saving.value = true
  try {
    await confirmSupplierStatement(confirmForm.id, {
      supplierAmount: confirmForm.supplierAmount, remark: confirmForm.remark
    })
    ElMessage.success('对账单已确认')
    confirmVisible.value = false
    await loadStatements()
  } finally {
    saving.value = false
  }
}

function openPay(row: any) {
  Object.assign(payForm, {
    id: row.id,
    period: row.period,
    supplierAmount: row.supplierAmount,
    amount: Number(row.supplierAmount),
    remark: ''
  })
  payVisible.value = true
}

async function submitPay() {
  saving.value = true
  try {
    await paySupplierStatement(payForm.id, { amount: payForm.amount, remark: payForm.remark })
    ElMessage.success('付款已登记，供应商端可见')
    payVisible.value = false
    await loadStatements()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  await loadSuppliers()
  await Promise.all([loadSupplyOrders(), loadPurchases(), loadStatements()])
})
</script>
