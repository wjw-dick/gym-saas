<template>
  <div class="rich-editor">
    <Toolbar :editor="editorRef" :default-config="toolbarConfig" mode="default" class="rich-toolbar" />
    <Editor v-model="valueHtml" :default-config="editorConfig" mode="default" class="rich-body" @on-created="handleCreated" />
  </div>
</template>

<script setup lang="ts">
import '@wangeditor/editor/dist/css/style.css'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import { onBeforeUnmount, ref, shallowRef, watch } from 'vue'

const props = defineProps<{ modelValue?: string }>()
const emit = defineEmits<{ (e: 'update:modelValue', value: string): void }>()

const editorRef = shallowRef<any>()
const valueHtml = ref(props.modelValue || '')
const toolbarConfig = {
  excludeKeys: ['group-video', 'fullScreen']
}
const editorConfig = {
  placeholder: '请输入正文内容，支持标题、列表、图片与链接…',
  MENU_CONF: {
    uploadImage: {
      base64LimitSize: 2 * 1024 * 1024
    }
  }
}

watch(() => props.modelValue, (value) => {
  if (value !== valueHtml.value) {
    valueHtml.value = value || ''
  }
})
watch(valueHtml, (value) => emit('update:modelValue', value))

function handleCreated(editor: any) {
  editorRef.value = editor
}

onBeforeUnmount(() => {
  editorRef.value?.destroy()
})
</script>

<style scoped>
.rich-editor {
  width: 100%;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  overflow: hidden;
  z-index: 100;
}
.rich-toolbar {
  border-bottom: 1px solid #eef0f3;
}
.rich-body {
  height: 320px;
  overflow-y: hidden;
}
</style>
