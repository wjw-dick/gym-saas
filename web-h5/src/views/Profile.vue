<template>
  <div class="page">
    <div class="profile-head">
      <div style="display: flex; align-items: center; gap: 14px">
        <div class="avatar-lg">{{ (profile.name || '会').slice(0, 1) }}</div>
        <div>
          <div style="font-size: 20px; font-weight: 800">{{ profile.name || '会员' }}</div>
          <div style="font-size: 12px; color: rgba(255,255,255,.62); margin-top: 4px">
            {{ profile.memberNo }} · {{ profile.phoneMask }}
          </div>
        </div>
      </div>
    </div>

    <div class="profile-stats">
      <div class="item" @click="$router.push('/cards')">
        <b>{{ cards.length }}</b><span>会员卡</span>
      </div>
      <div class="item" @click="$router.push('/schedule')">
        <b>{{ bookings.length }}</b><span>预约</span>
      </div>
      <div class="item" @click="$router.push('/coupons')">
        <b>{{ couponCount }}</b><span>优惠券</span>
      </div>
    </div>

    <div class="section" style="padding-top: 18px">
      <van-cell-group inset :border="false" style="border-radius: 16px; overflow: hidden">
        <van-cell title="我的签到码" icon="qr" is-link @click="$router.push('/checkin')" />
        <van-cell title="优惠券" icon="coupon-o" is-link @click="$router.push('/coupons')" />
        <van-cell title="消息中心" icon="chat-o" is-link @click="$router.push('/messages')" />
        <van-cell title="体测记录" icon="chart-trending-o" is-link @click="$router.push('/body-tests')" />
        <van-cell title="场地预约" icon="shop-o" is-link @click="$router.push('/venue')" />
        <van-cell title="编辑资料" icon="edit" is-link @click="openEdit" />
      </van-cell-group>
    </div>

    <div class="section">
      <van-cell-group inset :border="false" style="border-radius: 16px; overflow: hidden">
        <van-cell title="品牌" :value="tenantName" />
        <van-cell title="会员号" :value="profile.memberNo" />
        <van-cell title="紧急联系人" :value="profile.emergencyContact || '-'" />
      </van-cell-group>
    </div>

    <div class="section" style="margin-top: 18px">
      <van-button block round plain type="danger" @click="logout">退出登录</van-button>
    </div>

    <van-popup v-model:show="editVisible" position="bottom" round>
      <div style="padding: 20px 16px 28px">
        <div class="flex-between" style="margin-bottom: 14px">
          <b style="font-size: 17px">编辑资料</b>
          <van-icon name="cross" @click="editVisible = false" />
        </div>
        <van-cell-group inset>
          <van-field v-model="editForm.name" label="昵称" />
          <van-field v-model="editForm.emergencyContact" label="紧急联系人" />
          <van-field v-model="editForm.emergencyPhone" label="紧急电话" />
        </van-cell-group>
        <div style="margin-top: 16px">
          <van-button type="primary" block round :loading="saving" @click="saveProfile">保存</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { getCards, getCoupons, getMyBookings, getProfile, updateProfile } from '../api'
import { clearSession, getMember } from '../utils/session'

const router = useRouter()
const profile = ref<any>({})
const cards = ref<any[]>([])
const bookings = ref<any[]>([])
const couponCount = ref(0)
const tenantName = ref(getMember()?.tenantName || '力刻健身')
const editVisible = ref(false)
const saving = ref(false)
const editForm = reactive({ name: '', emergencyContact: '', emergencyPhone: '' })

async function load() {
  profile.value = await getProfile()
  cards.value = await getCards()
  bookings.value = (await getMyBookings()).filter(b => b.status !== 'CANCELLED')
  const coupons = await getCoupons()
  couponCount.value = (coupons.mine || []).filter((c: any) => c.status === 'UNUSED').length
}

function openEdit() {
  editForm.name = profile.value.name || ''
  editForm.emergencyContact = profile.value.emergencyContact || ''
  editForm.emergencyPhone = profile.value.emergencyPhone || ''
  editVisible.value = true
}

async function saveProfile() {
  saving.value = true
  try {
    profile.value = await updateProfile(editForm)
    editVisible.value = false
    showToast({ message: '资料已更新', position: 'bottom' })
  } finally {
    saving.value = false
  }
}

function logout() {
  clearSession()
  router.replace('/login')
}

onMounted(load)
</script>
