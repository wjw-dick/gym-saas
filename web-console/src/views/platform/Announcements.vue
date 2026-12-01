<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">平台公告</h1>
        <p class="page-sub">定向推送、发布与已读统计；公告仅平台端维护。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新建公告</el-button>
    </div>

    <div class="card table-card">
      <div class="toolbar">
        <div class="filter-bar" style="margin: 0">
          <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px" @change="load">
            <el-option label="草稿" value="DRAFT" />
            <el-option label="已发布" value="PUBLISHED" />
          </el-select>
          <el-button :icon="Search" @click="load">查询</el-button>
        </div>
        <span class="muted" style="font-size: 12px">共 {{ total }} 条</span>
      </div>

      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="title" label="标题" min-width="240" />
        <el-table-column label="推送范围" width="120">
          <template #default="{ row }">{{ row.targetType === 'ALL' ? '全部租户' : '指定租户' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 'PUBLISHED' ? 'green' : ''">{{ row.status === 'PUBLISHED' ? '已发布' : '草稿' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" width="170">
          <template #default="{ row }">{{ (row.publishedAt || '-').replace('T', ' ').slice(0, 19) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status !== 'PUBLISHED'" link type="primary" @click="publish(row)">发布</el-button>
            <el-button link type="primary" @click="stats(row)">已读统计</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div style="display: flex; justify-content: flex-end; margin-top: 14px">
        <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="20"
          :current-page="page" @current-change="(p: number) => { page = p; load() }" />
      </div>
    </div>

    <el-dialog v-model="visible" title="新建公告" width="640px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="标题" required><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="推送范围">
          <el-radio-group v-model="form.targetType">
            <el-radio value="ALL">全部租户</el-radio>
            <el-radio value="SELECTED">指定租户</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="form.content" type="textarea" :rows="6" placeholder="支持纯文本；发布后租户端可见" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存草稿</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="statsVisible" title="公告已读统计" width="380px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="公告">{{ current?.title }}</el-descriptions-item>
        <el-descriptions-item label="已读租户">{{ statsData.readCount }}</el-descriptions-item>
        <el-descriptions-item label="租户总数">{{ statsData.tenantCount }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { getAnnouncementReadStats, getAnnouncements, publishAnnouncement, saveAnnouncement } from '../../api'

const rows = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const saving = ref(false)
const status = ref('')
const visible = ref(false)
const statsVisible = ref(false)
const current = ref<any>(null)
const statsData = ref<any>({})
const form = reactive<any>({ title: '', content: '', targetType: 'ALL' })

async function load() {
  loading.value = true
  try {
    const data = await getAnnouncements({ page: page.value, size: 20, status: status.value })
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, { title: '', content: '', targetType: 'ALL' })
  visible.value = true
}

async function submit() {
  if (!form.title) { ElMessage.warning('请填写公告标题'); return }
  saving.value = true
  try {
    await saveAnnouncement(form)
    ElMessage.success('已保存草稿')
    visible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function publish(row: any) {
  await ElMessageBox.confirm(`发布公告「${row.title}」？发布后租户端可见。`, '发布公告')
  await publishAnnouncement(row.id)
  ElMessage.success('已发布')
  await load()
}

async function stats(row: any) {
  current.value = row
  statsData.value = await getAnnouncementReadStats(row.id)
  statsVisible.value = true
}

onMounted(load)
</script>
