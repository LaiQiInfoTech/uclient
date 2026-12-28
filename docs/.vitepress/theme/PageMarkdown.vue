<script setup lang="ts">
import { computed, ref } from 'vue'
import { useData, withBase } from 'vitepress'

const { page, frontmatter } = useData()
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
    <nav v-if="frontmatter.breadcrumbs?.length" aria-label="面包屑">
      <template v-for="(item, i) in frontmatter.breadcrumbs" :key="item.href">
        <span v-if="i" aria-hidden="true">/</span>
        <span v-if="i === frontmatter.breadcrumbs.length - 1" aria-current="page">{{ item.name }}</span>
        <a v-else :href="withBase(item.href)">{{ item.name }}</a>
      </template>
    </nav>
    <span role="status">{{ message }}</span>
    <button type="button" @click="copy">复制 Markdown</button>
    <a :href="path" target="_blank" rel="noopener">查看原文 ↗</a>
  </div>
</template>

<style scoped>
.markdown-actions { display: flex; align-items: baseline; justify-content: flex-end; gap: 4px 16px; flex-wrap: wrap; margin-bottom: 16px; color: var(--vp-c-text-2); font-size: 13px; }
button, a { padding-block: 4px; }
nav { display: flex; gap: 8px; margin-right: auto; align-items: center; flex-wrap: wrap; }
nav [aria-hidden] { color: var(--vp-c-text-3); }
button:hover, a:hover, [role="status"] { color: var(--vp-c-brand-1); }
@media (max-width: 640px) {
  nav { flex-basis: 100%; }
}
</style>
