import { defineConfig } from 'vitepress'
import { docGroups } from './services.mts'
import { agentFiles, agentFilesDev } from './agent-files.mts'
import { describePage, language, origin, siteTitle } from './site.mts'

export default defineConfig({
  lang: language,
  title: siteTitle,
  description: '了解 Userver 站点服务，使用 HTTP、uclient SDK 或 MCP 接入身份认证、支付、AI 等功能。',
  buildEnd: agentFiles,
  vite: agentFilesDev,
  sitemap: { hostname: origin },
  transformPageData: describePage,
  transformHead({ pageData }) {
    if (pageData.isNotFound) return [['meta', { name: 'robots', content: 'noindex' }]]
  },
  lastUpdated: true,
  cleanUrls: false,
  markdown: {
    anchor: {
      slugify: (text) => ({
        '验证连接': 'connection',
        '语言大模型': 'text',
        '图片生成': 'image',
        '视频生成': 'video',
        '语音与音色': 'speech',
        '联网搜索': 'search',
        '任务状态与结果文件': 'tasks',
        '用量与调用记录': 'usage',
        '算力与流水': 'credit',
        '失败排查': 'troubleshooting',
        '支付订单': 'order',
        '钱包': 'wallet',
        '提现': 'cashout',
      }[text] ?? text.trim().toLowerCase().replace(/\s+/g, '-')),
    },
  },
  head: [
    ['link', { rel: 'describedby', href: '/llms.txt' }],
    ['meta', { name: 'theme-color', content: '#3451b2' }],
    ['meta', { property: 'og:site_name', content: siteTitle }],
    ['meta', { property: 'og:locale', content: 'zh_CN' }],
    ['meta', { name: 'twitter:card', content: 'summary' }],
  ],
  themeConfig: {
    sidebarMenuLabel: '目录',
    returnToTopLabel: '返回顶部',
    darkModeSwitchLabel: '外观',
    lastUpdated: { text: '最近更新' },
    nav: [
      { text: '快速开始', link: '/getting-started' },
      { text: 'Agent 与 MCP', link: '/agents' },
      { text: '服务目录', link: '/services' },
      {
        text: '控制台',
        link: 'https://next.firco.cn/app/userver/console/website',
      },
    ],
    sidebar: [
      ...docGroups.map(group => ({
        text: group.text,
        collapsed: 'collapsed' in group ? group.collapsed : undefined,
        items: group.items.map(item => ({ text: item.text, link: item.key === 'index' ? '/' : '/' + item.key })),
      })),
      {
        text: '项目',
        items: [
          { text: '贡献指南', link: 'https://github.com/LaiQiInfoTech/uclient/blob/main/CONTRIBUTING.md' },
          { text: '安全策略', link: 'https://github.com/LaiQiInfoTech/uclient/blob/main/SECURITY.md' },
          { text: 'MIT License', link: 'https://github.com/LaiQiInfoTech/uclient/blob/main/LICENSE' },
        ],
      },
    ],
    socialLinks: [
      { icon: 'github', link: 'https://github.com/LaiQiInfoTech/uclient' },
    ],
    editLink: {
      pattern: 'https://github.com/LaiQiInfoTech/uclient/edit/main/docs/:path',
      text: '在 GitHub 编辑此页',
    },
    docFooter: {
      prev: '上一页',
      next: '下一页',
    },
    outline: {
      label: '本页目录',
      level: [2, 3],
    },
    search: {
      provider: 'local',
      options: {
        translations: {
          button: { buttonText: '搜索文档', buttonAriaLabel: '搜索文档' },
          modal: {
            noResultsText: '未找到相关文档',
            resetButtonTitle: '清空搜索',
            footer: { selectText: '选择', navigateText: '切换', closeText: '关闭' },
          },
        },
      },
    },
    footer: {
      message: '基于 MIT License 发布',
      copyright: 'Copyright © 2026 LaiQiInfoTech',
    },
  },
})
