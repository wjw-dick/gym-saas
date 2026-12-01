<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">套餐与配额</h1>
        <p class="page-sub">五类配额：账号席位、门店数、存储 GB、短信条数、API 调用量。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openEdit()">新增套餐</el-button>
    </div>

    <div class="stat-grid">
      <div v-for="plan in plans" :key="plan.id" class="stat-card" style="padding: 22px">
        <div style="display: flex; justify-content: space-between; align-items: flex-start">
          <div>
            <div class="stat-label">{{ plan.planName }}</div>
            <div class="stat-value" style="font-size: 24px">¥{{ plan.price }}<span style="font-size: 13px; color: #8a94a3"> /月</span></div>
          </div>
          <el-tag :type="plan.status === 'ENABLED' ? 'success' : 'info'" effect="plain">{{ plan.status === 'ENABLED' ? '启用' : '停用' }}</el-tag>
        </div>
        <el-divider style="margin: 14px 0" />
        <div class="muted" style="line-height: 2; font-size: 13px">
          席位 {{ plan.seatNum }} · 门店 {{ plan.storeNum }}<br />
          存储 {{ plan.storageGb }}GB · 短信 {{ plan.smsNum }} 条<br />
          API {{ Number(plan.apiNum).toLocaleString() }} 次
        </div>
        <div style="margin-top: 14px; display: flex; gap: 8px">
          <el-button size="small" @click="openEdit(plan)">编辑</el-button>
          <el-button size="small" type="danger" plain @click="remove(plan)">删除</el-button>
        </div>
      </div>
    </div>

    <el-dialog v-model="visible" :title="form.id ? '编辑套餐' : '新增套餐'" width="680px" destroy-on-close>
      <el-form label-width="110px">
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="套餐名称" required><el-input v-model="form.planName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="月费(元)" required><el-input-number v-model="form.price" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="账号席位"><el-input-number v-model="form.seatNum" :min="1" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="门店数"><el-input-number v-model="form.storeNum" :min="1" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="存储(GB)"><el-input-number v-model="form.storageGb" :min="1" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="短信(条)"><el-input-number v-model="form.smsNum" :min="0" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="API 次数"><el-input-number v-model="form.apiNum" :min="0" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="状态">
            <el-select v-model="form.status" style="width: 100%">
              <el-option label="启用" value="ENABLED" /><el-option label="停用" value="DISABLED" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="超额席位单价"><el-input-number v-model="form.seatPrice" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="存储单价/GB"><el-input-number v-model="form.storagePrice" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="短信单价"><el-input-number v-model="form.smsPrice" :min="0" :precision="3" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="API 单价"><el-input-number v-model="form.apiPrice" :min="0" :precision="4" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="套餐说明"><el-input v-model="form.description" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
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
import { deletePlan, getPlans, savePlan } from '../../api'

const plans = ref<any[]>([])
const visible = ref(false)
const saving = ref(false)
const form = reactive<any>({ billingCycle: 'MONTH' })

async function load() {
  plans.value = await getPlans()
}

function openEdit(plan?: any) {
  Object.assign(form, plan || {
    planName: '', price: 0, seatNum: 10, storeNum: 1, storageGb: 20, smsNum: 2000, apiNum: 100000,
    seatPrice: 50, storagePrice: 2, smsPrice: 0.05, apiPrice: 0.001, status: 'ENABLED', description: ''
  })
  visible.value = true
}

async function submit() {
  saving.value = true
  try {
    await savePlan(form)
    ElMessage.success('套餐已保存')
    visible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function remove(plan: any) {
  await ElMessageBox.confirm(`删除套餐「${plan.planName}」？已被租户使用的套餐不可删除。`, '删除确认', { type: 'warning' })
  await deletePlan(plan.id)
  ElMessage.success('已删除')
  await load()
}

onMounted(load)
</script>
