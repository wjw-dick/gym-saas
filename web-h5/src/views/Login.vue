<template>
  <div class="login-page">
    <div class="login-logo">力</div>
    <h1 class="login-title">今天，也要<br />好好训练</h1>
    <p class="login-sub">登录会员中心，查课表、约团课、看卡账与签到码。</p>

    <div class="login-form">
      <van-cell-group inset :border="false">
        <van-field v-model="form.tenantCode" label="品牌编码" placeholder="demo" clearable />
        <van-field v-model="form.phone" label="手机号" type="tel" maxlength="11" placeholder="请输入手机号" clearable />
        <van-field v-model="form.code" label="验证码" maxlength="6" placeholder="演示环境 123456">
          <template #button>
            <van-button size="small" type="primary" plain :loading="sending" @click="sendCode">获取验证码</van-button>
          </template>
        </van-field>
        <van-field v-model="form.name" label="昵称" placeholder="选填，首次登录自动建档" />
      </van-cell-group>
      <div style="padding: 16px 4px 4px">
        <van-button type="primary" block round :loading="loading" @click="submit">进入会员中心</van-button>
      </div>
    </div>

    <div class="login-demo">
      演示账号：品牌 demo，手机号 13800000001，验证码 123456。<br />
      首次用其他手机号登录会自动创建会员档案，但需要先开卡才能约课。
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import { login, sendSmsCode } from '../api'
import { setSession } from '../utils/session'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const sending = ref(false)
const form = reactive({ tenantCode: 'demo', phone: '13800000001', code: '123456', name: '' })

async function sendCode() {
  if (!form.phone || form.phone.length !== 11) {
    showToast('请输入 11 位手机号')
    return
  }
  sending.value = true
  try {
    const result = await sendSmsCode(form.phone)
    showToast({ message: `演示验证码：${result.code}`, position: 'bottom' })
    form.code = result.code
  } finally {
    sending.value = false
  }
}

async function submit() {
  if (!form.tenantCode || !form.phone || !form.code) {
    showToast('请填写品牌编码、手机号与验证码')
    return
  }
  loading.value = true
  try {
    const data = await login(form)
    setSession(data)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/home'
    router.replace(redirect)
  } finally {
    loading.value = false
  }
}
</script>
