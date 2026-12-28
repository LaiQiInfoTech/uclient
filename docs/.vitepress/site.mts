import type { HeadConfig, PageData } from 'vitepress'

export const origin = 'https://docs.userver.laiqi.club'
export const siteTitle = 'Userver 开发文档'
export const language = 'zh-CN'

export function canonical(file: string) {
  return origin + '/' + (file === 'index.md' ? '' : file.replace(/\.md$/, '.html'))
}

export function describePage(page: PageData) {
  if (page.isNotFound) return
  const { relativePath: file, title, description, lastUpdated, frontmatter } = page
  page.description = description || 'Userver 开发文档提供站点服务的接入、鉴权和可验证示例。'
  const url = canonical(file)
  const home = file === 'index.md'
  const article = !home && file !== 'services.md'
  const breadcrumbs = home ? [] : [
    { name: '文档首页', href: '/' },
    ...file.startsWith('services/') ? [{ name: '服务目录', href: '/services.html' }] : [],
    { name: title, href: url.slice(origin.length) },
  ]
  const site = { '@type': 'WebSite', name: siteTitle, url: origin + '/' }
  const entity = {
    ...home ? site : {
      '@type': article ? 'TechArticle' : 'CollectionPage',
      name: title,
      isPartOf: site,
      ...(article && { headline: title, mainEntityOfPage: url }),
    },
    url,
    description,
    inLanguage: language,
    ...(lastUpdated && { dateModified: new Date(lastUpdated).toISOString() }),
  }
  const graph = {
    '@context': 'https://schema.org',
    '@graph': [
      entity,
      ...home ? [] : [{
        '@type': 'BreadcrumbList',
        itemListElement: breadcrumbs.map(({ name, href }, index) => ({
          '@type': 'ListItem', position: index + 1, name, item: origin + href,
        })),
      }],
    ],
  }
  const head: HeadConfig[] = [
    ['link', { rel: 'canonical', href: url }],
    ['link', { rel: 'alternate', type: 'text/markdown', href: '/' + file }],
    ['meta', { property: 'og:type', content: article ? 'article' : 'website' }],
    ['meta', { property: 'og:title', content: home ? siteTitle : title + ' | ' + siteTitle }],
    ['meta', { property: 'og:description', content: description }],
    ['meta', { property: 'og:url', content: url }],
    ['script', { type: 'application/ld+json' }, JSON.stringify(graph).replaceAll('<', '\\u003c')],
  ]
  frontmatter.breadcrumbs = breadcrumbs
  frontmatter.head = [...frontmatter.head ?? [], ...head]
}
