<script setup lang="ts">
import { computed, ref } from 'vue'
import { useData, withBase } from 'vitepress'

const { page } = useData()
const path = computed(() => withBase('/' + page.value.relativePath))
const message = ref('')

async function copy() {
  try {
    const response = await fetch(path.value)
    if (!response.ok) throw new Error('Markdown HTTP ' + response.status)
    const source = await response.text()
    if (!source.startsWith('# ')) throw new Error('Unexpected Markdown response')
    await navigator.clipboard.writeText(source)
    message.value = '已复制'
  } catch (error) {
    console.error(error)
    message.value = '请打开 Markdown 手动复制'
  }
}
</script>

<template>
  <div class="markdown-actions">
    <span role="status">{{ message }}</span>
    <button type="button" @click="copy">复制 Markdown</button>
    <a :href="path" target="_blank" rel="noopener">查看原文 ↗</a>
  </div>
</template>

<style scoped>
.markdown-actions { display: flex; align-items: baseline; justify-content: flex-end; gap: 4px 16px; flex-wrap: wrap; margin-bottom: 16px; color: var(--vp-c-text-2); font-size: 13px; }
button, a { padding-block: 4px; }
button:hover, a:hover, span { color: var(--vp-c-brand-1); }
</style>
