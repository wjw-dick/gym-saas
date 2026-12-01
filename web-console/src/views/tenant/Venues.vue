<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">场地预约</h1>
        <p class="page-sub">羽毛球、篮球、泳池与团操房按时段售卖；未支付 15 分钟自动释放。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openVenue()">新增场地</el-button>
    </div>

    <div class="stat-grid" style="margin-bottom: 16px">
      <div class="stat-card"><div class="stat-label">今日时段总数</div><div class="stat-value">{{ stats.totalSlots || 0 }}</div></div>
      <div class="stat-card"><div class="stat-label">已预约时段</div><div class="stat-value">{{ stats.bookedSlots || 0 }}</div></div>
      <div class="stat-card"><div class="stat-label">使用率</div><div class="stat-value">{{ stats.usageRate || 0 }}<span style="font-size: 14px">%</span></div></div>
      <div class="stat-card"><div class="stat-label">今日场地收入</div><div class="stat-value">¥{{ stats.revenue || 0 }}</div></div>
    </div>

    <div class="card table-card">
      <div class="toolbar">
        <div class="filter-bar" style="margin: 0">
          <el-select v-model="selectedVenueId" placeholder="选择场地" style="width: 200px" @change="loadSlots">
            <el-option v-for="v in venues" :key="v.id" :label="v.name" :value="v.id" />
          </el-select>
          <el-date-picker v-model="date" type="date" value-format="YYYY-MM-DD" style="width: 160px" @change="loadSlots" />
        </div>
        <span class="muted" style="font-size: 12px">点击空闲时段可连续多选</span>
      </div>

      <div style="display: grid; grid-template-columns: repeat(auto-fill, minmax(140px, 1fr)); gap: 10px; padding: 6px 4px 16px">
        <div v-for="slot in slots" :key="slot.id"
          :class="['slot', slot.status === 'FREE' ? 'free' : 'busy', selectedSlots.includes(slot.id) ? 'selected' : '']"
          @click="toggleSlot(slot)">
          <div style="font-weight: 700">{{ slot.startTime }} - {{ slot.endTime }}</div>
          <div style="font-size: 12px; margin-top: 4px">¥{{ slot.price }}</div>
          <div style="font-size: 11px; margin-top: 2px; opacity: .7">{{ slot.status === 'FREE' ? '空闲' : slot.status === 'HELD' ? '锁定中' : '已预约' }}</div>
        </div>
        <el-empty v-if="slots.length === 0" description="请选择场地与日期" :image-size="90" />
      </div>

      <div style="display: flex; align-items: center; justify-content: space-between; border-top: 1px solid #f0f2f5; padding-top: 14px">
        <div class="muted">已选 {{ selectedSlots.length }} 个时段，合计 ¥{{ selectedAmount }}（支付后锁定）</div>
        <el-button type="primary" :disabled="selectedSlots.length === 0" @click="openBook">为会员预约</el-button>
      </div>
    </div>

    <div class="card table-card" style="margin-top: 16px">
      <div class="toolbar"><b>场地档案</b></div>
      <el-table :data="venues" stripe>
        <el-table-column prop="name" label="场地" min-width="150" />
        <el-table-column label="类型" width="110">
          <template #default="{ row }">{{ venueTypeText(row.venueType) }}</template>
        </el-table-column>
        <el-table-column label="营业时段" width="150">
          <template #default="{ row }">{{ row.openTime }} - {{ row.closeTime }}</template>
        </el-table-column>
        <el-table-column label="高峰/平峰价" width="170">
          <template #default="{ row }">¥{{ row.peakPrice }} / ¥{{ row.offpeakPrice }}</template>
        </el-table-column>
        <el-table-column label="门店" width="160">
          <template #default="{ row }">{{ storeName(row.storeId) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="90">
          <template #default="{ row }"><el-button link type="primary" @click="openVenue(row)">编辑</el-button></template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="venueVisible" :title="venueForm.id ? '编辑场地' : '新增场地'" width="560px">
      <el-form label-width="100px">
        <el-form-item label="场地名称"><el-input v-model="venueForm.name" /></el-form-item>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="门店">
            <el-select v-model="venueForm.storeId" style="width: 100%">
              <el-option v-for="s in stores" :key="s.id" :label="s.name" :value="s.id" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="类型">
            <el-select v-model="venueForm.venueType" style="width: 100%">
              <el-option label="羽毛球" value="BADMINTON" /><el-option label="篮球" value="BASKETBALL" />
              <el-option label="泳池" value="SWIMMING" /><el-option label="团操房" value="STUDIO" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="高峰价"><el-input-number v-model="venueForm.peakPrice" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="平峰价"><el-input-number v-model="venueForm.offpeakPrice" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="开放时间"><el-input v-model="venueForm.openTime" placeholder="08:00" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="关闭时间"><el-input v-model="venueForm.closeTime" placeholder="22:00" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="说明"><el-input v-model="venueForm.description" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="venueVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitVenue">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="bookVisible" title="为会员预约场地" width="460px">
      <el-form label-width="100px">
        <el-form-item label="会员">
          <el-select v-model="bookForm.memberId" filterable style="width: 100%" placeholder="选择会员">
            <el-option v-for="m in members" :key="m.id" :label="`${m.name} · ${m.phoneMask}`" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="已选时段">{{ selectedSlots.length }} 个</el-form-item>
        <el-form-item label="应付金额">¥{{ selectedAmount }}</el-form-item>
        <el-alert type="info" :closable="false" show-icon title="创建待支付订单并锁定时段 15 分钟，前台收款后正式生效。" />
      </el-form>
      <template #footer>
        <el-button @click="bookVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitBook">创建订单</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import {
  bookVenue, getMembers, getStores, getVenueSlots, getVenues, getVenueStats, payOrder, saveVenue
} from '../../api'
import { localDate } from '../../utils/date'

const venues = ref<any[]>([])
const stores = ref<any[]>([])
const members = ref<any[]>([])
const slots = ref<any[]>([])
const selectedSlots = ref<number[]>([])
const selectedVenueId = ref<number>()
const date = ref(localDate())
const stats = ref<any>({})
const saving = ref(false)
const venueVisible = ref(false)
const venueForm = reactive<any>({})
const bookVisible = ref(false)
const bookForm = reactive<any>({ memberId: undefined })

const selectedAmount = computed(() => slots.value
  .filter(s => selectedSlots.value.includes(s.id))
  .reduce((sum, s) => sum + Number(s.price), 0)
  .toFixed(2))

function storeName(id: number) {
  return stores.value.find(s => s.id === id)?.name || '-'
}
function venueTypeText(type: string) {
  return ({ BADMINTON: '羽毛球', BASKETBALL: '篮球', SWIMMING: '泳池', STUDIO: '团操房' } as any)[type] || type
}

async function loadVenues() {
  venues.value = await getVenues()
  if (!selectedVenueId.value && venues.value.length) selectedVenueId.value = venues.value[0].id
  await loadSlots()
  stats.value = await getVenueStats(date.value)
}

async function loadSlots() {
  selectedSlots.value = []
  if (!selectedVenueId.value) return
  slots.value = await getVenueSlots(selectedVenueId.value, date.value)
}

function toggleSlot(slot: any) {
  if (slot.status !== 'FREE') return
  const index = selectedSlots.value.indexOf(slot.id)
  if (index >= 0) selectedSlots.value.splice(index, 1)
  else selectedSlots.value.push(slot.id)
}

function openVenue(row?: any) {
  Object.assign(venueForm, row || {
    name: '', storeId: stores.value[0]?.id, venueType: 'BADMINTON', peakPrice: 120, offpeakPrice: 80,
    openTime: '08:00', closeTime: '22:00', description: '', status: 'ENABLED'
  })
  venueVisible.value = true
}

async function submitVenue() {
  if (!venueForm.name) { ElMessage.warning('请填写场地名称'); return }
  saving.value = true
  try {
    await saveVenue(venueForm)
    ElMessage.success('场地已保存')
    venueVisible.value = false
    await loadVenues()
  } finally {
    saving.value = false
  }
}

function openBook() {
  bookForm.memberId = members.value[0]?.id
  bookVisible.value = true
}

async function submitBook() {
  if (!bookForm.memberId) { ElMessage.warning('请选择会员'); return }
  saving.value = true
  try {
    const result = await bookVenue(selectedVenueId.value!, { memberId: bookForm.memberId, slotIds: selectedSlots.value })
    await payOrder(result.orderId, 'OFFLINE')
    ElMessage.success('预约成功并已收款')
    bookVisible.value = false
    await loadVenues()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  stores.value = await getStores()
  const data = await getMembers({ page: 1, size: 200 })
  members.value = data.records || []
  await loadVenues()
})
</script>

<style scoped>
.slot {
  border: 1px solid #e9edf2;
  border-radius: 12px;
  padding: 12px;
  cursor: pointer;
  transition: all .15s ease;
  background: #fff;
}
.slot.free:hover { border-color: #ffb08a; transform: translateY(-1px); }
.slot.busy { background: #f5f6f8; color: #a2aab6; cursor: not-allowed; }
.slot.selected { border-color: #ff6b35; background: #fff3ec; color: #c2410c; box-shadow: 0 4px 12px rgba(255, 107, 53, .16); }
</style>
