import { defineConfig } from 'vitepress'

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
    nav: [
      { text: '指南', link: '/getting-started' },
      { text: '服务示例', link: '/services' },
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
        text: '参考',
        items: [
          { text: '服务示例', link: '/services' },
        ],
      },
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
    },
    footer: {
      message: '基于 MIT License 发布',
      copyright: 'Copyright © 2026 LaiQiInfoTech',
    },
  },
})
