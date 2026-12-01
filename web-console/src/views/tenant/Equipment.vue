<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">门店设备</h1>
        <p class="page-sub">器械台账、日/周/月巡检任务与报修工单闭环；逾期巡检在店长工作台标红。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openEquipment()">新增器械</el-button>
    </div>

    <el-tabs v-model="tab" class="card" style="padding: 8px 18px 18px">
      <el-tab-pane label="器械台账" name="equipment">
        <div class="filter-bar" style="margin-top: 14px">
          <el-input v-model="keyword" placeholder="器械名称" clearable style="width: 220px" @keyup.enter="loadEquipment" />
          <el-button :icon="Search" @click="loadEquipment">查询</el-button>
        </div>
        <el-table :data="equipment" v-loading="loading" stripe>
          <el-table-column prop="name" label="器械名称" min-width="150" />
          <el-table-column prop="brand" label="品牌" width="150" />
          <el-table-column prop="quantity" label="数量" width="90" />
          <el-table-column prop="location" label="位置" width="140" />
          <el-table-column label="门店" width="150">
            <template #default="{ row }">{{ storeName(row.storeId) }}</template>
          </el-table-column>
          <el-table-column label="保修至" width="120">
            <template #default="{ row }">{{ row.warrantyUntil || '-' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <span class="pill" :class="row.status === 'NORMAL' ? 'green' : 'red'">{{ row.status === 'NORMAL' ? '正常' : '维修中' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEquipment(row)">编辑</el-button>
              <el-button link type="danger" @click="removeEquipment(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="巡检任务" name="tasks">
        <div class="filter-bar" style="margin-top: 14px">
          <el-select v-model="taskStatus" placeholder="全部状态" clearable style="width: 140px" @change="loadTasks">
            <el-option label="待巡检" value="PENDING" /><el-option label="已完成" value="DONE" />
          </el-select>
          <el-checkbox v-model="overdueOnly" @change="loadTasks">只看逾期</el-checkbox>
          <el-button :icon="Search" @click="loadTasks">查询</el-button>
          <div class="grow"></div>
          <el-button type="primary" :icon="Plus" @click="generate">生成今日任务</el-button>
        </div>
        <el-table :data="tasks" v-loading="loading" stripe>
          <el-table-column prop="dueDate" label="计划日期" width="120" />
          <el-table-column label="门店" width="170">
            <template #default="{ row }">{{ storeName(row.storeId) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <span class="pill" :class="taskClass(row)">{{ taskText(row) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="inspectorName" label="巡检人" width="120" />
          <el-table-column prop="remark" label="备注" min-width="180" />
          <el-table-column label="完成时间" width="160">
            <template #default="{ row }">{{ (row.doneAt || '-').replace('T', ' ').slice(0, 16) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="110" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 'PENDING'" link type="primary" @click="openFinish(row)">完成巡检</el-button>
              <span v-else class="muted">已完成</span>
            </template>
          </el-table-column>
        </el-table>
        <div style="display: flex; justify-content: flex-end; margin-top: 14px">
          <el-pagination background layout="total, prev, pager, next" :total="taskTotal" :page-size="20"
            :current-page="taskPage" @current-change="(p: number) => { taskPage = p; loadTasks() }" />
        </div>
      </el-tab-pane>

      <el-tab-pane label="报修工单" name="repairs">
        <div class="filter-bar" style="margin-top: 14px">
          <el-select v-model="repairStatus" placeholder="全部状态" clearable style="width: 150px" @change="loadRepairs">
            <el-option label="待派单" value="SUBMITTED" /><el-option label="维修中" value="REPAIRING" />
            <el-option label="待验收" value="DONE" /><el-option label="已验收" value="ACCEPTED" />
          </el-select>
          <el-button :icon="Search" @click="loadRepairs">查询</el-button>
          <div class="grow"></div>
          <el-button type="primary" :icon="Plus" @click="openRepair">提交报修</el-button>
        </div>
        <el-table :data="repairs" v-loading="loading" stripe>
          <el-table-column prop="title" label="工单标题" min-width="180" />
          <el-table-column label="门店" width="160">
            <template #default="{ row }">{{ storeName(row.storeId) }}</template>
          </el-table-column>
          <el-table-column prop="description" label="描述" min-width="220" />
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <span class="pill" :class="repairClass(row.status)">{{ repairText(row.status) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="assigneeName" label="处理人" width="110" />
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 'SUBMITTED'" link type="primary" @click="changeRepair(row, 'REPAIRING', '维修班组')">派单</el-button>
              <el-button v-if="row.status === 'REPAIRING'" link type="primary" @click="changeRepair(row, 'DONE', row.assigneeName)">维修完成</el-button>
              <el-button v-if="row.status === 'DONE'" link type="success" @click="changeRepair(row, 'ACCEPTED', row.assigneeName)">验收</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="巡检计划" name="plans">
        <div class="filter-bar" style="margin-top: 14px">
          <span class="muted" style="font-size: 12px">按日 / 周 / 月自动生成任务；下次生成日期可手工调整。</span>
          <div class="grow"></div>
          <el-button size="small" :icon="Plus" @click="openPlan">新增计划</el-button>
        </div>
        <el-table :data="plans" v-loading="loading" stripe>
          <el-table-column prop="name" label="计划名称" min-width="180" />
          <el-table-column label="门店" width="170">
            <template #default="{ row }">{{ storeName(row.storeId) }}</template>
          </el-table-column>
          <el-table-column label="周期" width="110">
            <template #default="{ row }">{{ cycleText(row.cycleType) }}</template>
          </el-table-column>
          <el-table-column prop="nextDate" label="下次生成" width="130" />
          <el-table-column prop="equipmentIds" label="器械 ID" width="150" />
          <el-table-column label="状态" width="90">
            <template #default="{ row }"><span class="pill green">{{ row.status === 'ENABLED' ? '启用' : '停用' }}</span></template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="equipmentVisible" :title="equipmentForm.id ? '编辑器械' : '新增器械'" width="600px">
      <el-form label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="器械名称"><el-input v-model="equipmentForm.name" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="品牌"><el-input v-model="equipmentForm.brand" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="门店">
            <el-select v-model="equipmentForm.storeId" style="width: 100%">
              <el-option v-for="s in stores" :key="s.id" :label="s.name" :value="s.id" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="数量"><el-input-number v-model="equipmentForm.quantity" :min="1" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="位置"><el-input v-model="equipmentForm.location" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="保修至">
            <el-date-picker v-model="equipmentForm.warrantyUntil" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注"><el-input v-model="equipmentForm.remark" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="equipmentVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitEquipment">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="finishVisible" title="完成巡检" width="480px">
      <el-form label-width="90px">
        <el-form-item label="现场照片"><el-input v-model="finishForm.photos" placeholder="上传后的图片 URL，多张逗号分隔" /></el-form-item>
        <el-form-item label="巡检备注"><el-input v-model="finishForm.remark" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="finishVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitFinish">确认完成</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="repairVisible" title="提交报修" width="520px">
      <el-form label-width="90px">
        <el-form-item label="工单标题"><el-input v-model="repairForm.title" /></el-form-item>
        <el-form-item label="门店">
          <el-select v-model="repairForm.storeId" style="width: 100%">
            <el-option v-for="s in stores" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="关联器械">
          <el-select v-model="repairForm.equipmentId" clearable style="width: 100%">
            <el-option v-for="e in equipment" :key="e.id" :label="e.name" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="故障描述"><el-input v-model="repairForm.description" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="repairVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitRepair">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="planVisible" title="新增巡检计划" width="520px">
      <el-form label-width="100px">
        <el-form-item label="计划名称"><el-input v-model="planForm.name" /></el-form-item>
        <el-form-item label="门店">
          <el-select v-model="planForm.storeId" style="width: 100%">
            <el-option v-for="s in stores" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="周期">
          <el-select v-model="planForm.cycleType" style="width: 100%">
            <el-option label="每日" value="DAY" /><el-option label="每周" value="WEEK" /><el-option label="每月" value="MONTH" />
          </el-select>
        </el-form-item>
        <el-form-item label="首次日期">
          <el-date-picker v-model="planForm.nextDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="器械 ID"><el-input v-model="planForm.equipmentIds" placeholder="逗号分隔，如 1,2,3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="planVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitPlan">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import {
  createRepair, deleteEquipment, finishInspectionTask, generateInspectionTasks, getEquipment,
  getInspectionPlans, getInspectionTasks, getRepairs, getStores, saveEquipment, saveInspectionPlan,
  updateRepairStatus
} from '../../api'
import { localDate } from '../../utils/date'

const tab = ref('equipment')
const stores = ref<any[]>([])
const equipment = ref<any[]>([])
const plans = ref<any[]>([])
const tasks = ref<any[]>([])
const repairs = ref<any[]>([])
const taskTotal = ref(0)
const taskPage = ref(1)
const keyword = ref('')
const taskStatus = ref('')
const overdueOnly = ref(false)
const repairStatus = ref('')
const loading = ref(false)
const saving = ref(false)

const equipmentVisible = ref(false)
const equipmentForm = reactive<any>({})
const finishVisible = ref(false)
const finishForm = reactive<any>({ taskId: 0, photos: '', remark: '' })
const repairVisible = ref(false)
const repairForm = reactive<any>({})
const planVisible = ref(false)
const planForm = reactive<any>({ cycleType: 'DAY' })

function storeName(id: number) {
  return stores.value.find(s => s.id === id)?.name || '-'
}
function cycleText(type: string) {
  return ({ DAY: '每日', WEEK: '每周', MONTH: '每月' } as any)[type] || type
}
function taskText(row: any) {
  if (row.status === 'DONE') return '已完成'
  return row.dueDate < localDate() ? '已逾期' : '待巡检'
}
function taskClass(row: any) {
  if (row.status === 'DONE') return 'green'
  return row.dueDate < localDate() ? 'red' : 'orange'
}
function repairText(status: string) {
  return ({ SUBMITTED: '待派单', REPAIRING: '维修中', DONE: '待验收', ACCEPTED: '已验收' } as any)[status] || status
}
function repairClass(status: string) {
  return ({ SUBMITTED: 'orange', REPAIRING: 'blue', DONE: 'green', ACCEPTED: '' } as any)[status] || ''
}

async function loadEquipment() {
  loading.value = true
  try {
    const data = await getEquipment({ page: 1, size: 100, keyword: keyword.value })
    equipment.value = data.records || []
  } finally {
    loading.value = false
  }
}

async function loadTasks() {
  loading.value = true
  try {
    const data = await getInspectionTasks({ page: taskPage.value, size: 20, status: taskStatus.value, overdue: overdueOnly.value || undefined })
    tasks.value = data.records || []
    taskTotal.value = data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadRepairs() {
  loading.value = true
  try {
    const data = await getRepairs({ page: 1, size: 100, status: repairStatus.value })
    repairs.value = data.records || []
  } finally {
    loading.value = false
  }
}

async function loadPlans() {
  plans.value = await getInspectionPlans()
}

function openEquipment(row?: any) {
  Object.assign(equipmentForm, row || {
    name: '', brand: '', storeId: stores.value[0]?.id, quantity: 1, location: '', status: 'NORMAL', remark: ''
  })
  equipmentVisible.value = true
}

async function submitEquipment() {
  if (!equipmentForm.name) { ElMessage.warning('请填写器械名称'); return }
  saving.value = true
  try {
    await saveEquipment(equipmentForm)
    ElMessage.success('器械已保存')
    equipmentVisible.value = false
    await loadEquipment()
  } finally {
    saving.value = false
  }
}

async function removeEquipment(row: any) {
  await ElMessageBox.confirm(`删除器械「${row.name}」？`, '删除器械', { type: 'warning' })
  await deleteEquipment(row.id)
  ElMessage.success('已删除')
  await loadEquipment()
}

async function generate() {
  const result = await generateInspectionTasks()
  ElMessage.success(`已生成 ${result.created} 个巡检任务`)
  await loadTasks()
}

function openFinish(row: any) {
  Object.assign(finishForm, { taskId: row.id, photos: '', remark: '' })
  finishVisible.value = true
}

async function submitFinish() {
  saving.value = true
  try {
    await finishInspectionTask(finishForm.taskId, { photos: finishForm.photos, remark: finishForm.remark })
    ElMessage.success('巡检已完成')
    finishVisible.value = false
    await loadTasks()
  } finally {
    saving.value = false
  }
}

function openRepair() {
  Object.assign(repairForm, { title: '', storeId: stores.value[0]?.id, equipmentId: undefined, description: '', status: 'SUBMITTED' })
  repairVisible.value = true
}

async function submitRepair() {
  if (!repairForm.title) { ElMessage.warning('请填写工单标题'); return }
  saving.value = true
  try {
    await createRepair(repairForm)
    ElMessage.success('报修已提交')
    repairVisible.value = false
    await Promise.all([loadRepairs(), loadEquipment()])
  } finally {
    saving.value = false
  }
}

async function changeRepair(row: any, status: string, assigneeName: string) {
  await updateRepairStatus(row.id, { status, assigneeName })
  ElMessage.success('工单状态已更新')
  await Promise.all([loadRepairs(), loadEquipment()])
}

function openPlan() {
  Object.assign(planForm, { name: '', storeId: stores.value[0]?.id, cycleType: 'DAY', nextDate: localDate(), equipmentIds: '' })
  planVisible.value = true
}

async function submitPlan() {
  if (!planForm.name) { ElMessage.warning('请填写计划名称'); return }
  saving.value = true
  try {
    await saveInspectionPlan(planForm)
    ElMessage.success('巡检计划已保存')
    planVisible.value = false
    await loadPlans()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  stores.value = await getStores()
  await Promise.all([loadEquipment(), loadTasks(), loadRepairs(), loadPlans()])
})
</script>
