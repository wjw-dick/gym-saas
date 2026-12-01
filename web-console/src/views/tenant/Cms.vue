<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">CMS 与官网</h1>
        <p class="page-sub">栏目、文章、Banner 与留资线索；内容多语言字段与 SEO 元信息随文章保存。</p>
      </div>
      <div style="display: flex; gap: 10px">
        <el-button :icon="Plus" @click="openBanner">新增 Banner</el-button>
        <el-button type="primary" :icon="Plus" @click="openArticle()">写文章</el-button>
      </div>
    </div>

    <el-tabs v-model="tab" class="card" style="padding: 8px 18px 18px">
      <el-tab-pane label="文章" name="articles">
        <div class="filter-bar" style="margin-top: 14px">
          <el-input v-model="articleKeyword" placeholder="标题关键词" clearable style="width: 220px" @keyup.enter="loadArticles" />
          <el-select v-model="articleStatus" placeholder="全部状态" clearable style="width: 140px" @change="loadArticles">
            <el-option label="已发布" value="PUBLISHED" /><el-option label="草稿" value="DRAFT" />
          </el-select>
          <el-button :icon="Search" @click="loadArticles">查询</el-button>
        </div>
        <el-table :data="articles" v-loading="loading" stripe>
          <el-table-column prop="title" label="标题" min-width="240" />
          <el-table-column prop="summary" label="摘要" min-width="240" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <span class="pill" :class="row.status === 'PUBLISHED' ? 'green' : ''">{{ row.status === 'PUBLISHED' ? '已发布' : '草稿' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="发布时间" width="170">
            <template #default="{ row }">{{ (row.publishedAt || '-').replace('T', ' ').slice(0, 16) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openArticle(row)">编辑</el-button>
              <el-button v-if="row.status !== 'PUBLISHED'" link type="success" @click="publish(row)">发布</el-button>
              <el-button link type="danger" @click="removeArticle(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div style="display: flex; justify-content: flex-end; margin-top: 14px">
          <el-pagination background layout="total, prev, pager, next" :total="articleTotal" :page-size="20"
            :current-page="articlePage" @current-change="(p: number) => { articlePage = p; loadArticles() }" />
        </div>
      </el-tab-pane>

      <el-tab-pane label="Banner" name="banners">
        <el-table :data="banners" v-loading="loading" stripe style="margin-top: 14px">
          <el-table-column label="图片" width="160">
            <template #default="{ row }">
              <el-image :src="row.image" style="width: 120px; height: 60px; border-radius: 8px" fit="cover" />
            </template>
          </el-table-column>
          <el-table-column prop="title" label="标题" min-width="180" />
          <el-table-column prop="link" label="跳转链接" min-width="200" />
          <el-table-column prop="sort" label="排序" width="80" />
          <el-table-column label="操作" width="110">
            <template #default="{ row }">
              <el-button link type="danger" @click="removeBanner(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="留资线索" name="leads">
        <div class="filter-bar" style="margin-top: 14px">
          <el-select v-model="leadStatus" placeholder="全部状态" clearable style="width: 150px" @change="loadLeads">
            <el-option label="待跟进" value="NEW" /><el-option label="跟进中" value="FOLLOWING" /><el-option label="已成交" value="DONE" />
          </el-select>
          <el-button :icon="Search" @click="loadLeads">查询</el-button>
        </div>
        <el-table :data="leads" v-loading="loading" stripe>
          <el-table-column prop="name" label="姓名" width="120" />
          <el-table-column prop="phone" label="电话" width="150" />
          <el-table-column prop="source" label="来源" width="120" />
          <el-table-column prop="remark" label="留言" min-width="240" />
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <span class="pill" :class="row.status === 'DONE' ? 'green' : row.status === 'FOLLOWING' ? 'blue' : 'orange'">
                {{ row.status === 'DONE' ? '已成交' : row.status === 'FOLLOWING' ? '跟进中' : '待跟进' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="assigneeName" label="跟进人" width="120" />
          <el-table-column label="操作" width="150" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="follow(row)">标记跟进</el-button>
              <el-button link type="success" @click="done(row)">成交</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="articleVisible" :title="articleForm.id ? '编辑文章' : '写文章'" width="760px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="标题"><el-input v-model="articleForm.title" /></el-form-item>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="栏目">
            <el-select v-model="articleForm.categoryId" style="width: 100%" clearable>
              <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="封面图 URL"><el-input v-model="articleForm.cover" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="摘要"><el-input v-model="articleForm.summary" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="正文">
          <RichEditor v-model="articleForm.content" />
        </el-form-item>
        <el-form-item label="SEO 标题"><el-input v-model="articleForm.seoTitle" /></el-form-item>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="关键词"><el-input v-model="articleForm.seoKeywords" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="描述"><el-input v-model="articleForm.seoDescription" /></el-form-item></el-col>
        </el-row>
        <el-alert type="info" :closable="false" show-icon title="正文支持 HTML；发布后官网 /site/{租户编码}/home 将展示。" />
      </el-form>
      <template #footer>
        <el-button @click="articleVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitArticle">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="bannerVisible" title="新增 Banner" width="520px">
      <el-form label-width="90px">
        <el-form-item label="标题"><el-input v-model="bannerForm.title" /></el-form-item>
        <el-form-item label="图片 URL"><el-input v-model="bannerForm.image" /></el-form-item>
        <el-form-item label="跳转链接"><el-input v-model="bannerForm.link" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="bannerForm.sort" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="bannerVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitBanner">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import {
  deleteArticle, deleteBanner, getArticles, getBanners, getCategories, getLeads, publishArticle,
  saveArticle, saveBanner, updateLead
} from '../../api'
import RichEditor from '../../components/RichEditor.vue'

const tab = ref('articles')
const articles = ref<any[]>([])
const articleTotal = ref(0)
const articlePage = ref(1)
const articleKeyword = ref('')
const articleStatus = ref('')
const banners = ref<any[]>([])
const leads = ref<any[]>([])
const leadStatus = ref('')
const categories = ref<any[]>([])
const loading = ref(false)
const saving = ref(false)
const articleVisible = ref(false)
const bannerVisible = ref(false)
const articleForm = reactive<any>({})
const bannerForm = reactive<any>({})

async function loadArticles() {
  loading.value = true
  try {
    const data = await getArticles({ page: articlePage.value, size: 20, keyword: articleKeyword.value, status: articleStatus.value })
    articles.value = data.records || []
    articleTotal.value = data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadBanners() {
  banners.value = await getBanners()
}

async function loadLeads() {
  loading.value = true
  try {
    const data = await getLeads({ page: 1, size: 100, status: leadStatus.value })
    leads.value = data.records || []
  } finally {
    loading.value = false
  }
}

function openArticle(row?: any) {
  Object.assign(articleForm, row || {
    title: '', categoryId: categories.value[0]?.id, summary: '', content: '', cover: '',
    seoTitle: '', seoKeywords: '', seoDescription: '', status: 'DRAFT'
  })
  articleVisible.value = true
}

async function submitArticle() {
  if (!articleForm.title) { ElMessage.warning('请填写文章标题'); return }
  saving.value = true
  try {
    await saveArticle(articleForm)
    ElMessage.success('文章已保存')
    articleVisible.value = false
    await loadArticles()
  } finally {
    saving.value = false
  }
}

async function publish(row: any) {
  await publishArticle(row.id)
  ElMessage.success('已发布')
  await loadArticles()
}

async function removeArticle(row: any) {
  await ElMessageBox.confirm(`删除文章「${row.title}」？`, '删除文章', { type: 'warning' })
  await deleteArticle(row.id)
  ElMessage.success('已删除')
  await loadArticles()
}

function openBanner() {
  Object.assign(bannerForm, { title: '', image: '', link: '', sort: 1, status: 'ENABLED' })
  bannerVisible.value = true
}

async function submitBanner() {
  if (!bannerForm.image) { ElMessage.warning('请填写图片 URL'); return }
  saving.value = true
  try {
    await saveBanner(bannerForm)
    ElMessage.success('Banner 已保存')
    bannerVisible.value = false
    await loadBanners()
  } finally {
    saving.value = false
  }
}

async function removeBanner(row: any) {
  await ElMessageBox.confirm('删除该 Banner？', '删除确认', { type: 'warning' })
  await deleteBanner(row.id)
  ElMessage.success('已删除')
  await loadBanners()
}

async function follow(row: any) {
  await updateLead(row.id, { status: 'FOLLOWING', assigneeName: '当前账号' })
  ElMessage.success('已标记跟进')
  await loadLeads()
}

async function done(row: any) {
  await updateLead(row.id, { status: 'DONE', assigneeName: '当前账号' })
  ElMessage.success('已标记成交')
  await loadLeads()
}

onMounted(async () => {
  categories.value = await getCategories()
  await Promise.all([loadArticles(), loadBanners(), loadLeads()])
})
</script>
