<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">课程与约课</h1>
        <p class="page-sub">周模板排课、发布、候补、扫码核销与到课率统计；名额扣减走 Redis + 数据库唯一约束。</p>
      </div>
      <div style="display: flex; gap: 10px">
        <el-button :icon="Plus" @click="openCourse()">新增课程</el-button>
        <el-button type="primary" :icon="Plus" @click="openSchedule()">新增排课</el-button>
      </div>
    </div>

    <div class="stat-grid" style="margin-bottom: 16px">
      <div class="stat-card"><div class="stat-label">今日有效预约</div><div class="stat-value">{{ attendance.booked || 0 }}</div></div>
      <div class="stat-card"><div class="stat-label">已签到</div><div class="stat-value">{{ attendance.checkedIn || 0 }}</div></div>
      <div class="stat-card"><div class="stat-label">取消 / 爽约</div><div class="stat-value">{{ attendance.cancelled || 0 }} / {{ attendance.noShow || 0 }}</div></div>
      <div class="stat-card"><div class="stat-label">到课率</div><div class="stat-value">{{ attendance.attendanceRate || 0 }}<span style="font-size: 14px">%</span></div></div>
    </div>

    <el-tabs v-model="tab" class="card" style="padding: 8px 18px 18px">
      <el-tab-pane label="课表" name="schedule">
        <div class="filter-bar" style="margin-top: 14px">
          <el-date-picker v-model="filters.date" type="date" value-format="YYYY-MM-DD" style="width: 160px" @change="loadSchedules" />
          <el-select v-model="filters.storeId" placeholder="全部门店" clearable style="width: 170px" @change="loadSchedules">
            <el-option v-for="s in stores" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
          <el-select v-model="filters.status" placeholder="全部状态" clearable style="width: 140px" @change="loadSchedules">
            <el-option label="已发布" value="PUBLISHED" /><el-option label="草稿" value="DRAFT" /><el-option label="已停课" value="CANCELLED" />
          </el-select>
          <el-button :icon="Search" @click="loadSchedules">查询</el-button>
        </div>
        <el-table :data="schedules" v-loading="loading" stripe>
          <el-table-column label="时间" width="190">
            <template #default="{ row }">
              <div>{{ (row.startTime || '').slice(0, 10) }}</div>
              <div class="muted">{{ (row.startTime || '').slice(11, 16) }} - {{ (row.endTime || '').slice(11, 16) }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="title" label="课程" min-width="140" />
          <el-table-column label="教练" width="100">
            <template #default="{ row }">{{ coachName(row.coachId) }}</template>
          </el-table-column>
          <el-table-column label="门店" width="150">
            <template #default="{ row }">{{ storeName(row.storeId) }}</template>
          </el-table-column>
          <el-table-column label="名额" width="110">
            <template #default="{ row }">
              <span :style="{ color: row.bookedCount >= row.quota ? '#d93025' : '#0f9d58' }">{{ row.bookedCount }} / {{ row.quota }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="room" label="教室" width="110" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <span class="pill" :class="scheduleStatusClass(row.status)">{{ scheduleStatusText(row.status) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="240" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 'DRAFT'" link type="primary" @click="publish(row)">发布</el-button>
              <el-button link type="primary" @click="viewBookings(row)">名单</el-button>
              <el-button v-if="row.status === 'PUBLISHED'" link type="warning" @click="stop(row)">停课</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div style="display: flex; justify-content: flex-end; margin-top: 14px">
          <el-pagination background layout="total, prev, pager, next" :total="scheduleTotal" :page-size="20"
            :current-page="schedulePage" @current-change="(p: number) => { schedulePage = p; loadSchedules() }" />
        </div>
      </el-tab-pane>

      <el-tab-pane label="预约记录" name="bookings">
        <div class="filter-bar" style="margin-top: 14px">
          <el-date-picker v-model="bookingFilters.date" type="date" value-format="YYYY-MM-DD" style="width: 160px" @change="loadBookings" />
          <el-select v-model="bookingFilters.status" placeholder="全部状态" clearable style="width: 150px" @change="loadBookings">
            <el-option label="已预约" value="BOOKED" /><el-option label="候补" value="WAITLIST" />
            <el-option label="已签到" value="CHECKED_IN" /><el-option label="已取消" value="CANCELLED" /><el-option label="爽约" value="NO_SHOW" />
          </el-select>
          <el-button :icon="Search" @click="loadBookings">查询</el-button>
          <el-tag v-if="bookingFilters.scheduleId" closable @close="clearScheduleFilter">
            只看课次 #{{ bookingFilters.scheduleId }}
          </el-tag>
          <div class="grow"></div>
          <el-button :icon="Camera" @click="openCheckin">扫码核销</el-button>
        </div>
        <el-table :data="bookings" v-loading="loading" stripe>
          <el-table-column prop="memberName" label="会员" width="110" />
          <el-table-column prop="phoneMask" label="手机号" width="130" />
          <el-table-column prop="courseTitle" label="课程" min-width="140" />
          <el-table-column label="上课时间" width="160">
            <template #default="{ row }">{{ (row.startTime || '').replace('T', ' ').slice(0, 16) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <span class="pill" :class="bookingStatusClass(row.status)">{{ bookingStatusText(row.status) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="qrCode" label="签到码" width="200">
            <template #default="{ row }"><span class="mono">{{ row.qrCode }}</span></template>
          </el-table-column>
          <el-table-column label="签到时间" width="160">
            <template #default="{ row }">{{ (row.checkedInAt || '-').replace('T', ' ').slice(0, 16) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="190" fixed="right">
            <template #default="{ row }">
              <el-button v-if="['BOOKED', 'CONFIRMED'].includes(row.status)" link type="primary" @click="openCheckin(row)">核销</el-button>
              <el-button v-if="['BOOKED', 'CONFIRMED'].includes(row.status)" link type="warning" @click="manual(row)">补签</el-button>
              <el-button v-if="['BOOKED', 'CONFIRMED'].includes(row.status)" link type="danger" @click="noShow(row)">爽约</el-button>
              <span v-if="row.status === 'CHECKED_IN'" class="muted">已完成</span>
            </template>
          </el-table-column>
        </el-table>
        <div style="display: flex; justify-content: flex-end; margin-top: 14px">
          <el-pagination background layout="total, prev, pager, next" :total="bookingTotal" :page-size="20"
            :current-page="bookingPage" @current-change="(p: number) => { bookingPage = p; loadBookings() }" />
        </div>
      </el-tab-pane>

      <el-tab-pane label="课程档案" name="courses">
        <div class="filter-bar" style="margin-top: 14px">
          <span class="muted" style="font-size: 12px">课程类型：团课 / 私教 / 小班 / 公开课；消耗次数与适用卡种影响自动选卡。</span>
        </div>
        <el-table :data="courses" v-loading="loading" stripe>
          <el-table-column prop="name" label="课程名称" min-width="160" />
          <el-table-column label="类型" width="100">
            <template #default="{ row }">{{ courseTypeText(row.courseType) }}</template>
          </el-table-column>
          <el-table-column label="时长" width="90">
            <template #default="{ row }">{{ row.duration }} 分钟</template>
          </el-table-column>
          <el-table-column label="消耗" width="100">
            <template #default="{ row }">{{ row.consumeTimes }} 次</template>
          </el-table-column>
          <el-table-column prop="applicableCardTypes" label="适用卡种" width="150" />
          <el-table-column prop="description" label="简介" min-width="220" />
          <el-table-column label="状态" width="90">
            <template #default="{ row }"><span class="pill green">{{ row.status === 'ENABLED' ? '启用' : '停用' }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="90" fixed="right">
            <template #default="{ row }"><el-button link type="primary" @click="openCourse(row)">编辑</el-button></template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- 排课 -->
    <el-dialog v-model="scheduleVisible" title="新增排课" width="620px" destroy-on-close>
      <el-form label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="门店">
            <el-select v-model="scheduleForm.storeId" style="width: 100%">
              <el-option v-for="s in stores" :key="s.id" :label="s.name" :value="s.id" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="课程">
            <el-select v-model="scheduleForm.courseId" style="width: 100%" @change="onCourseChange">
              <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="教练">
            <el-select v-model="scheduleForm.coachId" style="width: 100%">
              <el-option v-for="c in coaches" :key="c.id" :label="`${c.name} · ${c.specialties || ''}`" :value="c.id" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="教室">
            <el-input v-model="scheduleForm.room" placeholder="如：团操房 A" />
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="开始时间">
            <el-date-picker v-model="scheduleForm.startTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss"
              style="width: 100%" @change="onStartChange" />
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="结束时间">
            <el-date-picker v-model="scheduleForm.endTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width: 100%" />
          </el-form-item></el-col>
          <el-col :span="8"><el-form-item label="名额"><el-input-number v-model="scheduleForm.quota" :min="1" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="候补上限"><el-input-number v-model="scheduleForm.waitlistLimit" :min="0" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="取消时限(h)"><el-input-number v-model="scheduleForm.cancelHours" :min="0" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="状态">
            <el-radio-group v-model="scheduleForm.status">
              <el-radio value="PUBLISHED">发布（会员可见）</el-radio><el-radio value="DRAFT">草稿</el-radio>
            </el-radio-group>
          </el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="scheduleVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitSchedule">保存排课</el-button>
      </template>
    </el-dialog>

    <!-- 课程 -->
    <el-dialog v-model="courseVisible" :title="courseForm.id ? '编辑课程' : '新增课程'" width="560px" destroy-on-close>
      <el-form label-width="100px">
        <el-form-item label="课程名称"><el-input v-model="courseForm.name" /></el-form-item>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="课程类型">
            <el-select v-model="courseForm.courseType" style="width: 100%">
              <el-option label="团课" value="GROUP" /><el-option label="私教" value="PT" />
              <el-option label="小班" value="SMALL" /><el-option label="公开课" value="PUBLIC" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="时长(分钟)"><el-input-number v-model="courseForm.duration" :min="15" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="消耗次数"><el-input-number v-model="courseForm.consumeTimes" :min="1" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="适用卡种"><el-input v-model="courseForm.applicableCardTypes" placeholder="GROUP,PT" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="课程简介"><el-input v-model="courseForm.description" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="courseVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCourse">保存</el-button>
      </template>
    </el-dialog>

    <!-- 核销 -->
    <el-dialog v-model="checkinVisible" title="扫码核销" width="460px">
      <el-form label-width="90px">
        <el-form-item label="签到码">
          <el-input v-model="checkinForm.qrCode" placeholder="扫码或粘贴签到码" :disabled="!!checkinForm.bookingId" />
        </el-form-item>
        <el-form-item label="核销门店">
          <el-select v-model="checkinForm.storeId" style="width: 100%">
            <el-option v-for="s in stores" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-alert type="info" :closable="false" show-icon title="签到校验预约单 + 门店 + 时段窗口；重复签到幂等返回“已签到”。" />
      </el-form>
      <template #footer>
        <el-button @click="checkinVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCheckin">确认核销</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Camera, Plus, Search } from '@element-plus/icons-vue'
import {
  cancelSchedule, checkinBooking, getAttendance, getBookings, getCoaches, getCourses, getSchedules,
  getStores, manualCheckin, markNoShow, publishSchedule, saveCourse, saveSchedule
} from '../../api'
import { localDate, localDateTime } from '../../utils/date'

const tab = ref('schedule')
const stores = ref<any[]>([])
const courses = ref<any[]>([])
const coaches = ref<any[]>([])
const schedules = ref<any[]>([])
const scheduleTotal = ref(0)
const schedulePage = ref(1)
const bookings = ref<any[]>([])
const bookingTotal = ref(0)
const bookingPage = ref(1)
const attendance = ref<any>({})
const loading = ref(false)
const saving = ref(false)

const today = localDate()
const filters = reactive({ date: today, storeId: undefined as number | undefined, status: '' })
const bookingFilters = reactive({ date: today, status: '', scheduleId: null as number | null })

const scheduleVisible = ref(false)
const scheduleForm = reactive<any>({})
const courseVisible = ref(false)
const courseForm = reactive<any>({})
const checkinVisible = ref(false)
const checkinForm = reactive<any>({ qrCode: '', bookingId: null, storeId: undefined })

function storeName(id: number) {
  return stores.value.find(s => s.id === id)?.name || '-'
}
function coachName(id: number) {
  return coaches.value.find(c => c.id === id)?.name || '-'
}
function courseTypeText(type: string) {
  return ({ GROUP: '团课', PT: '私教', SMALL: '小班', PUBLIC: '公开课' } as any)[type] || type
}
function scheduleStatusText(status: string) {
  return ({ PUBLISHED: '已发布', DRAFT: '草稿', CANCELLED: '已停课' } as any)[status] || status
}
function scheduleStatusClass(status: string) {
  return ({ PUBLISHED: 'green', DRAFT: '', CANCELLED: 'red' } as any)[status] || ''
}
function bookingStatusText(status: string) {
  return ({ BOOKED: '已预约', WAITLIST: '候补中', CONFIRMED: '已确认', CHECKED_IN: '已签到', CANCELLED: '已取消', NO_SHOW: '爽约' } as any)[status] || status
}
function bookingStatusClass(status: string) {
  return ({ BOOKED: 'blue', WAITLIST: 'orange', CONFIRMED: 'blue', CHECKED_IN: 'green', CANCELLED: '', NO_SHOW: 'red' } as any)[status] || ''
}

async function loadSchedules() {
  loading.value = true
  try {
    const data = await getSchedules({ page: schedulePage.value, size: 20, date: filters.date, storeId: filters.storeId, status: filters.status })
    schedules.value = data.records || []
    scheduleTotal.value = data.total || 0
    attendance.value = await getAttendance(filters.date)
  } finally {
    loading.value = false
  }
}

async function loadBookings() {
  loading.value = true
  try {
    const data = await getBookings({ page: bookingPage.value, size: 20, date: bookingFilters.date, status: bookingFilters.status, scheduleId: bookingFilters.scheduleId || undefined })
    bookings.value = data.records || []
    bookingTotal.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function openSchedule() {
  const start = new Date(Date.now() + 3600_000)
  Object.assign(scheduleForm, {
    storeId: stores.value[0]?.id, courseId: courses.value[0]?.id, coachId: coaches.value[0]?.id,
    title: courses.value[0]?.name || '', startTime: localDateTime(start), endTime: null, quota: 20,
    waitlistLimit: 10, cancelHours: 2, room: '', status: 'PUBLISHED', waitlistEnabled: 1
  })
  onStartChange()
  scheduleVisible.value = true
}

function onCourseChange() {
  const course = courses.value.find(c => c.id === scheduleForm.courseId)
  scheduleForm.title = course?.name || ''
  onStartChange()
}

function onStartChange() {
  const course = courses.value.find(c => c.id === scheduleForm.courseId)
  if (!scheduleForm.startTime) return
  const start = new Date(scheduleForm.startTime)
  const end = new Date(start.getTime() + (course?.duration || 60) * 60000)
  const p = (n: number) => String(n).padStart(2, '0')
  scheduleForm.endTime = `${end.getFullYear()}-${p(end.getMonth() + 1)}-${p(end.getDate())}T${p(end.getHours())}:${p(end.getMinutes())}:00`
}

async function submitSchedule() {
  if (!scheduleForm.courseId || !scheduleForm.startTime || !scheduleForm.endTime) {
    ElMessage.warning('请选择课程与上课时间')
    return
  }
  saving.value = true
  try {
    await saveSchedule(scheduleForm)
    ElMessage.success('排课已保存')
    scheduleVisible.value = false
    await loadSchedules()
  } finally {
    saving.value = false
  }
}

async function publish(row: any) {
  await publishSchedule(row.id)
  ElMessage.success('已发布，会员端可见')
  await loadSchedules()
}

async function stop(row: any) {
  const { value } = await ElMessageBox.prompt('请填写停课原因，已约会员将收到通知', '停课', {
    inputPattern: /^.{2,}$/, inputErrorMessage: '请填写停课原因'
  })
  await cancelSchedule(row.id, value)
  ElMessage.success('已停课并通知会员')
  await loadSchedules()
}

function viewBookings(row: any) {
  tab.value = 'bookings'
  bookingFilters.date = (row.startTime || '').slice(0, 10)
  bookingFilters.scheduleId = row.id
  bookingPage.value = 1
  loadBookings()
}

function clearScheduleFilter() {
  bookingFilters.scheduleId = null
  loadBookings()
}

function openCourse(row?: any) {
  Object.assign(courseForm, row || { name: '', courseType: 'GROUP', duration: 60, consumeTimes: 1, applicableCardTypes: 'GROUP', description: '', status: 'ENABLED' })
  courseVisible.value = true
}

async function submitCourse() {
  if (!courseForm.name) { ElMessage.warning('请填写课程名称'); return }
  saving.value = true
  try {
    await saveCourse(courseForm)
    ElMessage.success('课程已保存')
    courseVisible.value = false
    courses.value = await getCourses()
  } finally {
    saving.value = false
  }
}

function openCheckin(row?: any) {
  checkinForm.qrCode = row?.qrCode || ''
  checkinForm.bookingId = row?.id || null
  checkinForm.storeId = stores.value[0]?.id
  checkinVisible.value = true
}

async function submitCheckin() {
  if (!checkinForm.qrCode && !checkinForm.bookingId) { ElMessage.warning('请输入签到码'); return }
  saving.value = true
  try {
    const result = await checkinBooking(checkinForm)
    ElMessage.success(result.message || '核销成功')
    checkinVisible.value = false
    await loadBookings()
    await loadSchedules()
  } finally {
    saving.value = false
  }
}

async function manual(row: any) {
  const { value } = await ElMessageBox.prompt('前台补签需填写理由', '补签', {
    inputPattern: /^.{2,}$/, inputErrorMessage: '请填写补签理由'
  })
  await manualCheckin(row.id, value)
  ElMessage.success('已补签')
  await loadBookings()
  await loadSchedules()
}

async function noShow(row: any) {
  await ElMessageBox.confirm(`标记「${row.memberName}」为爽约？达到阈值将限制预约。`, '爽约判定', { type: 'warning' })
  await markNoShow(row.id)
  ElMessage.success('已标记爽约')
  await loadBookings()
}

onMounted(async () => {
  stores.value = await getStores()
  courses.value = await getCourses()
  coaches.value = await getCoaches()
  await loadSchedules()
  await loadBookings()
})
</script>
