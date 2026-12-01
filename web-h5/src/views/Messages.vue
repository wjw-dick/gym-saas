<template>
  <div class="page">
    <van-nav-bar title="消息中心" left-arrow class="page-nav" @click-left="$router.back()" />

    <div class="page-pad">
      <div v-for="message in messages" :key="message.id" class="order-card" @click="open(message)">
        <div class="order-top">
          <div style="display: flex; align-items: center; gap: 8px">
            <span v-if="!message.readFlag" style="width: 7px; height: 7px; border-radius: 50%; background: #ff6b35"></span>
            <b style="font-size: 15px">{{ message.title }}</b>
          </div>
          <span class="muted" style="font-size: 11px">{{ dateText(message.createdAt) }}</span>
        </div>
        <div class="muted" style="font-size: 13px; margin-top: 8px; line-height: 1.7">
          {{ expandedId === message.id ? message.content : preview(message.content) }}
        </div>
      </div>
      <van-empty v-if="!messages.length" description="暂无消息" image-size="80" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getMessages, readMessage } from '../api'
import { dateText } from '../utils/date'

const messages = ref<any[]>([])
const expandedId = ref<number | null>(null)

function preview(content: string) {
  if (!content) return ''
  return content.length > 42 ? content.slice(0, 42) + '…' : content
}

async function load() {
  messages.value = await getMessages()
}

async function open(message: any) {
  expandedId.value = expandedId.value === message.id ? null : message.id
  if (!message.readFlag) {
    await readMessage(message.id)
    message.readFlag = 1
  }
}

onMounted(load)
</script>
