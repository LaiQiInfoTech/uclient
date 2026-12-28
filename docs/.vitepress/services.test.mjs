import { test } from 'node:test'
import { strict as assert } from 'node:assert'
import { readFileSync } from 'node:fs'
import { docGroups, serviceGroups } from './services.mts'

const pages = serviceGroups.flatMap(group => group.items)
const paths = docGroups.flatMap(group => group.items.map(page => page.key))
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

test('站点地图、规范链接与 Markdown 的引用地址一致，错误页不参与索引', () => {
  const urls = paths.map(path => site + '/' + (path === 'index' ? '' : path + '.html'))
  const sitemap = [...read('sitemap.xml').matchAll(/<loc>([^<]+)<\/loc>/g)].map(match => match[1])
  assert.deepEqual(sitemap.sort(), [...urls].sort())
  assert.ok(read('robots.txt').includes('User-agent: *\nAllow: /\n\nSitemap: ' + site + '/sitemap.xml'))
  for (const [index, path] of paths.entries()) {
    const head = read(path + '.html').split('</head>')[0]
    assert.equal(head.match(/rel="canonical"/g)?.length, 1, path)
    assert.ok(head.includes('rel="canonical" href="' + urls[index] + '"'), path)
    assert.ok(read(path + '.md').includes('](' + urls[index] + ')'), path)
  }
  const missing = read('404.html').split('</head>')[0]
  assert.ok(missing.includes('name="robots" content="noindex"'))
  assert.ok(!missing.includes('rel="canonical"'))
})

test('每页有独立标题和摘要，分享预览、结构化数据与可见导航对应', () => {
  const summaries = new Set()
  const titles = new Set()
  for (const path of paths) {
    const html = read(path + '.html')
    const head = html.split('</head>')[0]
    const description = head.match(/name="description" content="([^"]+)"/)?.[1]
    const title = head.match(/<title>([^<]+)<\/title>/)?.[1]
    assert.ok(description?.includes('Userver') && description.length > 24, path)
    assert.ok(title?.includes('Userver'), path)
    summaries.add(description)
    titles.add(title)
    const graph = JSON.parse(head.match(/<script type="application\/ld\+json">([^<]+)<\/script>/)?.[1] ?? '{}')
    const [entity, breadcrumbs] = graph['@graph']
    assert.equal(graph['@context'], 'https://schema.org')
    assert.equal(entity['@type'], path === 'index' ? 'WebSite' : path === 'services' ? 'CollectionPage' : 'TechArticle')
    assert.equal(entity.description, description)
    assert.equal(entity.inLanguage, 'zh-CN')
    assert.ok(head.includes('property="og:description" content="' + description + '"'), path)
    assert.ok(head.includes('property="og:url" content="' + entity.url + '"'), path)
    assert.ok(head.includes('rel="canonical" href="' + entity.url + '"'), path)
    if (path !== 'index') {
      assert.ok(html.includes('aria-label="面包屑"'), path)
      assert.equal(breadcrumbs['@type'], 'BreadcrumbList')
      const items = breadcrumbs.itemListElement
      assert.equal(items.at(-1).item, entity.url)
      assert.equal(items[0].item, site + '/')
      if (path.startsWith('services/')) assert.equal(items[1].item, site + '/services.html')
    }
  }
  assert.equal(summaries.size, paths.length)
  assert.equal(titles.size, paths.length)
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
