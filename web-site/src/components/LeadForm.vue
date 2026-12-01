<template>
  <div class="lead-form" id="lead">
    <template v-if="!success">
      <h3>{{ t('lead.title') }}</h3>
      <p>{{ t('lead.sub') }}</p>
      <div class="field">
        <label>{{ t('lead.name') }}</label>
        <input v-model="form.name" maxlength="20" placeholder="怎么称呼你" />
      </div>
      <div class="field">
        <label>{{ t('lead.phone') }}</label>
        <input v-model="form.phone" maxlength="11" inputmode="tel" placeholder="11 位手机号" />
      </div>
      <div class="field">
        <label>{{ t('lead.store') }}</label>
        <select v-model="form.storeId">
          <option :value="undefined">不限门店</option>
          <option v-for="store in stores" :key="store.id" :value="store.id">{{ store.name }}</option>
        </select>
      </div>
      <div class="field">
        <label>{{ t('lead.remark') }}</label>
        <textarea v-model="form.remark" rows="3" maxlength="100" placeholder="减脂、体态、力量、瑜伽…"></textarea>
      </div>
      <button class="btn" style="width:100%" :disabled="loading" @click="submit">
        {{ loading ? '提交中…' : t('lead.submit') }}
      </button>
      <p v-if="error" style="color:#d9430d; margin:10px 0 0; font-size:12px">{{ error }}</p>
    </template>
    <div v-else class="lead-success">
      <b>{{ t('lead.success') }}</b>
      <p style="margin:0 0 18px">{{ t('lead.successSub') }}</p>
      <button class="btn ghost small" @click="reset">再约一次</button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { submitLead } from '../api'
import { siteState, t } from '../store/site'

const props = defineProps<{ source?: string }>()
const stores = computed(() => siteState.home?.stores || [])
const form = reactive<any>({ name: '', phone: '', storeId: undefined, remark: '' })
const loading = ref(false)
const success = ref(false)
const error = ref('')

async function submit() {
  error.value = ''
  if (!form.name.trim()) { error.value = '请填写称呼'; return }
  if (!/^1\d{10}$/.test(form.phone)) { error.value = '请填写正确的 11 位手机号'; return }
  loading.value = true
  try {
    await submitLead(siteState.tenantCode, {
      name: form.name.trim(),
      phone: form.phone,
      storeId: form.storeId,
      remark: form.remark,
      source: props.source || 'WEBSITE'
    })
    success.value = true
  } catch (e: any) {
    error.value = e?.message || '提交失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

function reset() {
  success.value = false
  form.name = ''
  form.phone = ''
  form.remark = ''
}
</script>
