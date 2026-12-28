import { defineConfig } from 'vitepress'
import { serviceGroups } from './services.mts'

export default defineConfig({
  lang: 'zh-CN',
  title: 'uclient',
  description: 'Userver 面向接入站点的多运行时官方 SDK',
  base: '/uclient/',
  lastUpdated: true,
  cleanUrls: false,
  head: [
    ['meta', { name: 'theme-color', content: '#3451b2' }],
    ['meta', { property: 'og:type', content: 'website' }],
    ['meta', { property: 'og:site_name', content: 'uclient' }],
  ],
  themeConfig: {
    sidebarMenuLabel: '目录',
    returnToTopLabel: '返回顶部',
    darkModeSwitchLabel: '外观',
    lastUpdated: { text: '最近更新' },
    nav: [
      { text: '指南', link: '/getting-started' },
      { text: '服务目录', link: '/services' },
      { text: 'Node SDK', link: '/node' },
      { text: '浏览器 SDK', link: '/browser' },
      {
        text: 'GitHub',
        link: 'https://github.com/LaiQiInfoTech/uclient',
      },
    ],
    sidebar: [
      {
        text: '开始使用',
        items: [
          { text: '介绍', link: '/' },
          { text: '快速开始', link: '/getting-started' },
        ],
      },
      {
        text: 'SDK',
        items: [
          { text: 'Node 服务端', link: '/node' },
          { text: '浏览器与 UniApp', link: '/browser' },
        ],
      },
      {
        text: '服务',
        items: [{ text: '全部服务', link: '/services' }],
      },
      ...serviceGroups.map(group => ({
        text: group.text,
        collapsed: true,
        items: group.items.map(item => ({ text: item.text, link: '/services/' + item.key })),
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
