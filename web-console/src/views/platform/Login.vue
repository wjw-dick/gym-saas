<template>
  <div class="login-page">
    <div class="login-panel">
      <div class="login-brand">
        <span class="mark">运</span>
        <span>GYMSAAS · 平台运营中心</span>
      </div>
      <h1 class="login-title">租户、套餐、配额<br />一屏掌控</h1>
      <p class="login-sub">平台端只看经营汇总，不接触任何租户会员明细与附件。</p>
      <el-form :model="form" label-position="top" size="large" @submit.prevent="submit">
        <el-form-item label="平台账号">
          <el-input v-model="form.loginName" placeholder="请输入平台账号" />
        </el-form-item>
        <el-form-item label="登录密码">
          <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" @keyup.enter="submit" />
        </el-form-item>
        <el-button type="primary" size="large" style="width: 100%; margin-top: 6px" :loading="loading" @click="submit">
          登录平台运营端
        </el-button>
      </el-form>
      <div class="login-demo">
        演示账号：<b>admin</b> · 密码 <b>Admin@123</b><br />
        平台端与租户端账号、菜单、会话完全分离。
      </div>
      <div style="margin-top: 18px; font-size: 12px; color: #8a94a3">
        健身品牌客户请前往 <a href="/tenant/login" style="color: #e4561f">租户后台</a>
      </div>
    </div>
    <div class="login-visual" :style="{ backgroundImage: `url(${bg})` }">
      <div class="quote">
        <h2>多租户 SaaS<br />一套底座，多个品牌</h2>
        <p>共享库 + tenant_id 行级隔离，平台表物理前缀分离；五态租户生命周期、五类配额与账期账单全部可审计。</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { platformLogin } from '../../api'
import { setLogin } from '../../utils/auth'

const router = useRouter()
const loading = ref(false)
const form = reactive({ loginName: 'admin', password: 'Admin@123' })
const bg = 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=abstract%20dark%20blue%20data%20visualization%20dashboard%20on%20large%20screen%20in%20modern%20office%2C%20cinematic%20lighting%2C%20minimal%20geometric&image_size=portrait_4_3'

async function submit() {
  if (!form.loginName || !form.password) {
    ElMessage.warning('请输入平台账号与密码')
    return
  }
  loading.value = true
  try {
    const data = await platformLogin(form)
    setLogin('platform', data)
    ElMessage.success(`欢迎回来，${data.user.name}`)
    router.push('/platform/dashboard')
  } finally {
    loading.value = false
  }
}
</script>
