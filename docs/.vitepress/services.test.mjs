import { test } from 'node:test'
import { strict as assert } from 'node:assert'
import { readFileSync } from 'node:fs'
import { serviceGroups } from './services.mts'

const pages = serviceGroups.flatMap(group => group.items)
const site = 'https://docs.userver.laiqi.club'
const consoleUrl = 'https://next.firco.cn/app/userver'
const read = path => readFileSync(new URL('./dist/' + path, import.meta.url), 'utf8')

test('介绍、快速开始和 Agent 指南提供真实的站点入口', () => {
  const intro = read('index.html')
  assert.ok(intro.includes('Userver 是什么'))
  assert.ok(intro.includes('Userver 是'))
  assert.ok(intro.includes('href="/agents.html"'))
  assert.ok(intro.includes('href="' + consoleUrl + '/console/website"'))
  const start = read('getting-started.html')
  for (const route of ['/console/website', '/pricing', '/console/website/new', '/console/subscription']) {
    assert.ok(start.includes('href="' + consoleUrl + route + '"'), route)
  }
  const agents = read('agents.html')
  for (const term of ['userver_site_overview', 'userver_site_records', 'Streamable HTTP', '/apiw/mcp', 'bearer_token_env_var', '/llms.txt', '/llms-full.txt']) {
    assert.ok(agents.includes(term), term)
  }
})

test('Agent 索引与全文覆盖入门指南、SDK 和全部服务的 Markdown', () => {
  const index = read('llms.txt')
  const full = read('llms-full.txt')
  assert.ok(index.startsWith('# Userver\n\n> Userver 是'))
  const paths = ['index', 'agents', 'getting-started', 'services', 'node', 'browser', ...pages.map(p => 'services/' + p.key)]
  for (const path of paths) {
    const href = site + '/' + path + '.md'
    assert.ok(index.includes('](' + href + ')'), path)
    const md = read(path + '.md')
    assert.ok(md.startsWith('# '), path)
    assert.ok(!/^:::|^<script|^<ServiceDirectory|\]\(\/|^#{1,6} .*\{#/m.test(md), path)
    assert.ok(full.includes(md.trim()), path)
    const html = read(path + '.html')
    assert.ok(html.includes('rel="alternate" type="text/markdown" href="/' + path + '.md"'), path)
    assert.ok(html.includes('rel="describedby" href="/llms.txt"'), path)
  }
  assert.ok(read('services.md').includes(site + '/services/ai.md'))
  assert.ok(read('getting-started.md').includes(site + '/services/apikey.html#create'))
  assert.ok(read('services/ai.md').includes(site + '/services/ai.html#connection'))
  assert.ok(read('agents.md').includes('userver_site_overview'))
})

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
