<template>
  <div class="login-page">
    <div class="login-panel">
      <div class="login-brand">
        <span class="mark">力</span>
        <span>力刻健身 · 租户后台</span>
      </div>
      <h1 class="login-title">让每一节课<br />都有据可查</h1>
      <p class="login-sub">会员、卡账、排课、约课、签到与门店经营，一套系统跑通。</p>
      <el-form :model="form" label-position="top" size="large" @submit.prevent="submit">
        <el-form-item label="租户编码">
          <el-input v-model="form.tenantCode" placeholder="请输入租户编码，如 demo" />
        </el-form-item>
        <el-form-item label="登录账号">
          <el-input v-model="form.loginName" placeholder="请输入登录账号" />
        </el-form-item>
        <el-form-item label="登录密码">
          <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" @keyup.enter="submit" />
        </el-form-item>
        <el-button type="primary" size="large" style="width: 100%; margin-top: 6px" :loading="loading" @click="submit">
          登录租户后台
        </el-button>
      </el-form>
      <div class="login-demo">
        演示账号：租户编码 <b>demo</b> · 账号 <b>admin</b> · 密码 <b>Admin@123</b><br />
        会员端：手机号 <b>13800000001</b> · 验证码 <b>123456</b>
      </div>
      <div style="margin-top: 18px; font-size: 12px; color: #8a94a3">
        平台运营同事请前往 <a href="/platform/login" style="color: #e4561f">平台运营端</a>
      </div>
    </div>
    <div class="login-visual" :style="{ backgroundImage: `url(${bg})` }">
      <div class="quote">
        <h2>把约课、卡账与教练绩效<br />放进同一条主线</h2>
        <p>开卡 → 约课/约场地 → 到店签到 → 消耗课时 → 评价 → 绩效结算。门店与品牌数据各就各位，账实一致。</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { tenantLogin } from '../../api'
import { setLogin } from '../../utils/auth'

const router = useRouter()
const loading = ref(false)
const form = reactive({ tenantCode: 'demo', loginName: 'admin', password: 'Admin@123' })
const bg = 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=modern%20premium%20gym%20interior%20with%20dark%20tones%2C%20warm%20accent%20lighting%2C%20athletic%20training%20equipment%2C%20architectural%20photography&image_size=portrait_4_3'

async function submit() {
  if (!form.tenantCode || !form.loginName || !form.password) {
    ElMessage.warning('请填写租户编码、账号与密码')
    return
  }
  loading.value = true
  try {
    const data = await tenantLogin(form)
    setLogin('tenant', data)
    ElMessage.success(`欢迎回来，${data.user.name}`)
    router.push('/tenant/dashboard')
  } finally {
    loading.value = false
  }
}
</script>
