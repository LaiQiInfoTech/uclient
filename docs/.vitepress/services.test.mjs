import { test } from 'node:test'
import { strict as assert } from 'node:assert'
import { readFileSync } from 'node:fs'
import { serviceGroups } from './services.mts'

const pages = serviceGroups.flatMap(group => group.items)

test('独立域名从根目录加载文档脚本和样式', () => {
  const home = readFileSync(new URL('./dist/index.html', import.meta.url), 'utf8')
  assert.ok(home.includes('src="/assets/'))
  assert.ok(home.includes('href="/assets/'))
  assert.ok(home.includes('href="/getting-started.html"'))
})

test('服务目录中的每个入口都有独立页面和标题', () => {
  const index = readFileSync(new URL('./dist/services.html', import.meta.url), 'utf8')
  assert.equal(new Set(pages.map(page => page.key)).size, pages.length)
  for (const { key } of pages) {
    assert.ok(index.includes('href="/services/' + key + '.html"'), key)
    const page = readFileSync(new URL('./dist/services/' + key + '.html', import.meta.url), 'utf8')
    assert.match(page, /<h1[^>]*>[^<]+/)
  }
})

test('控制台深链接可定位到功能章节', () => {
  for (const [key, sections] of Object.entries({
    ai: ['text', 'image', 'video', 'speech', 'search', 'usage', 'credit'],
    payment: ['order', 'wallet', 'cashout'],
  })) {
    const html = readFileSync(new URL('./dist/services/' + key + '.html', import.meta.url), 'utf8')
    for (const section of sections) assert.ok(html.includes('id="' + section + '"'), key + '#' + section)
  }
})
