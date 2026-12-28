<script setup lang="ts">
import { computed, ref } from 'vue'
import { withBase } from 'vitepress'
import { serviceGroups } from './services.mts'

defineProps<{ home?: boolean }>()
const search = ref('')
const groups = computed(() => {
  const term = search.value.trim().toLowerCase()
  return serviceGroups.map(group => ({
    text: group.text,
    items: group.items.filter(item =>
      [group.text, item.key, item.text, item.task].some(value => value.toLowerCase().includes(term))
    )
  })).filter(group => group.items.length)
})
</script>

<template>
  <div class="directory">
    <header>
      <div>
        <span>USERVER / 开发文档</span>
        <h1>{{ home ? '站点接入指南' : '服务目录' }}</h1>
      </div>
      <nav aria-label="接入指南">
        <a :href="withBase('/getting-started.html')">快速开始 →</a>
        <a :href="withBase('/services/apikey.html')">API Key</a>
        <a :href="withBase('/services/ai.html')">AI 网关</a>
      </nav>
    </header>
    <form role="search" @submit.prevent>
      <label for="find-service">查找服务</label>
      <input id="find-service" v-model="search" type="search" placeholder="输入服务名或用途，如短信、退款" />
      <span role="status">{{ groups.reduce((count, group) => count + group.items.length, 0) }} 项服务</span>
    </form>
    <section v-for="group of groups" :key="group.text">
      <h2>{{ group.text }}</h2>
      <div class="service-grid">
        <a v-for="item of group.items" :key="item.key" :href="withBase('/services/' + item.key + '.html')">
          <strong>{{ item.text }}<span aria-hidden="true">→</span></strong>
          <span>{{ item.task }}</span>
        </a>
      </div>
    </section>
    <p v-if="!groups.length">没有匹配的服务。<button type="button" @click="search = ''">查看全部服务</button></p>
  </div>
</template>

<style scoped>
.directory { max-width: 1152px; text-align: left; margin: 0 auto; padding: 48px 24px; }
header { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 24px; margin-bottom: 36px; }
header span { font-weight: 600; font-size: 13px; letter-spacing: .1em; color: var(--vp-c-brand-1); }
h1 { font-size: clamp(32px, 4vw, 44px); font-weight: 700; line-height: 1.3; margin-top: 6px; }
nav { display: flex; flex-wrap: wrap; gap: 8px; }
nav a { font-size: 14px; border-radius: 24px; padding: 8px 16px; font-weight: 600; }
nav a:first-child { background: var(--vp-button-brand-bg); color: var(--vp-button-brand-text); }
nav a:first-child:hover { background: var(--vp-button-brand-hover-bg); }
form { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; }
label { font-weight: 600; }
input { flex: 1; min-width: min(100%, 260px); padding: 10px 14px; font-size: 15px; background: var(--vp-c-bg-soft); border-radius: 8px; }
input:focus-visible { outline: 2px solid var(--vp-c-brand-1); }
form span, a > span { font-size: 14px; line-height: 1.5; color: var(--vp-c-text-2); }
h2 { margin: 32px 0 12px; font-size: 18px; font-weight: 600; }
.service-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 288px), 1fr)); gap: 12px; }
a { display: grid; gap: 5px; align-content: start; padding: 16px 18px; color: var(--vp-c-text-1); text-decoration: none; border-radius: 10px; background: var(--vp-c-bg-soft); }
a:hover, a:focus-visible { background: var(--vp-c-brand-soft); }
strong { display: flex; justify-content: space-between; font-weight: 600; }
strong span, button { color: var(--vp-c-brand-1); }
p { padding: 32px 0; }
@media (max-width: 540px) {
  .directory { padding: 28px 20px; }
  form span { margin-left: auto; }
  input { order: 1; flex-basis: 100%; }
  nav a { padding: 8px 12px; }
}
</style>
