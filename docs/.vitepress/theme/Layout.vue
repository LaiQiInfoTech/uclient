<script setup lang="ts">
import { useData } from 'vitepress'
import DefaultTheme from 'vitepress/theme'
import ServiceDirectory from '../ServiceDirectory.vue'
import PageMarkdown from './PageMarkdown.vue'

const { page, frontmatter } = useData()
const { Layout } = DefaultTheme
</script>

<template>
  <Layout>
    <template #page-top>
      <PageMarkdown :key="page.relativePath" />
    </template>
    <template #page-bottom>
      <ServiceDirectory v-if="frontmatter.pageClass === 'directory-page'" :key="page.relativePath" />
    </template>
    <template #doc-before>
      <PageMarkdown :key="page.relativePath" />
    </template>
  </Layout>
</template>

<style>
.directory-page .VPPage { max-width: 1152px; margin: 0 auto; padding: 32px 28px 56px; }
.directory-page .VPPage h1 { font-size: clamp(30px, 4vw, 42px); line-height: 1.25; font-weight: 700; letter-spacing: -.02em; }
.directory-page .VPPage .header-anchor { display: none; }
.directory-page .VPPage p { margin-top: 12px; max-width: 825px; color: var(--vp-c-text-2); font-size: 16px; line-height: 1.75; }
.directory-page .VPPage h1 + p { font-size: 18px; color: var(--vp-c-text-1); }
.directory-page .VPPage p a { color: var(--vp-c-brand-1); font-weight: 500; }
.directory-page .VPPage p a:hover { text-decoration: underline; }
.vp-doc .language-text pre code { white-space: pre-wrap; overflow-wrap: anywhere; }
.directory-page .VPPage ul { display: flex; flex-wrap: wrap; gap: 10px; margin: 22px 0 36px; }
.directory-page .VPPage li a { display: inline-flex; padding: 9px 18px; border-radius: 24px; font-size: 14px; font-weight: 600; background: var(--vp-c-bg-soft); }
.directory-page .VPPage li a:hover { background: var(--vp-c-brand-soft); }
.directory-page .VPPage li:first-child a { color: var(--vp-button-brand-text); background: var(--vp-button-brand-bg); }
.directory-page .VPPage li:first-child a:hover { background: var(--vp-button-brand-hover-bg); }
.directory-page .VPPage ul + h2 { font-size: 24px; line-height: 1.4; font-weight: 600; }
@media (max-width: 540px) {
  .directory-page .VPPage { padding: 22px 20px 38px; }
  .directory-page .VPPage ul { gap: 8px; margin: 20px 0 28px; }
  .directory-page .VPPage li a { padding: 8px 12px; }
}
</style>
