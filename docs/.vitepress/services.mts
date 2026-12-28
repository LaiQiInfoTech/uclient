export const guideGroups = [
  {
    text: '开始使用',
    items: [
      { key: 'index', text: '介绍', task: '了解 Userver、站点和 uclient SDK' },
      { key: 'getting-started', text: '快速开始', task: '申请站点、创建密钥并验证第一个请求' },
      { key: 'agents', text: 'Agent 与 MCP', task: '使用文档索引，连接站点 MCP 并验证权限' },
    ],
  },
  {
    text: 'SDK',
    items: [
      { key: 'node', text: 'Node 服务端', task: '安装和配置 Node SDK' },
      { key: 'browser', text: '浏览器与 UniApp', task: '接入登录态和用户会话' },
    ],
  },
  {
    text: '服务',
    items: [{ key: 'services', text: '服务目录', task: '按用途查找接入文档' }],
  },
]

export const serviceGroups = [
  {
    text: '站点与身份',
    items: [
      { key: 'apikey', text: '站点 API Key', task: '创建、轮换和撤销服务端密钥' },
      { key: 'user', text: '团队与成员', task: '邀请协作者并管理站点权限' },
      { key: 'identity', text: '身份认证', task: '登录、读取用户和校验身份' },
      { key: 'agent', text: '用户向 Agent 授权', task: '让应用以用户授予的权限访问站点' },
      { key: 'admin', text: '站点管理', task: '使用平台凭据创建站点和读取统计' },
    ],
  },
  {
    text: 'AI 与媒体',
    items: [
      { key: 'ai', text: 'AI 网关', task: '调用语言大模型、图片生成、视频、语音与联网搜索' },
      { key: 'audio-transcription', text: '音频转文本', task: '从录音获取文字和字幕' },
      { key: 'video-transcription', text: '视频转文本', task: '提取视频中的语音和时间轴' },
      { key: 'third-party-video-download', text: '平台媒体下载', task: '解析分享链接并下载媒体文件' },
      { key: 'file', text: '文件', task: '上传文件并按用户解析附件' },
    ],
  },
  {
    text: '内容与检索',
    items: [
      { key: 'article', text: '文章', task: '建立分类、保存草稿和发布文章' },
      { key: 'question', text: '问答', task: '生成回答链接并读取答复' },
      { key: 'moderation', text: '内容审核', task: '审核文字或图片，接收异步结果' },
      { key: 'rss', text: 'RSS', task: '查询订阅源、文章摘要与正文' },
      { key: 'gnews', text: '新闻搜索', task: '按关键词查找新闻报道' },
      { key: 'x-posts', text: 'X 公开帖文', task: '读取公开账户的帖文' },
    ],
  },
  {
    text: '消息与通信',
    items: [
      { key: 'notification', text: '通知中心', task: '发送通知并管理接收设备' },
      { key: 'thread', text: '讨论与私聊', task: '管理板块、主题和私聊消息' },
      { key: 'mailbox', text: '邮件与邮箱', task: '发送邮件、连接邮箱并收取消息' },
      { key: 'phone', text: '手机号与短信', task: '接入设备，查询收到的短信' },
      { key: 'forward', text: '转发', task: '核对转发规则和投递结果' },
      { key: 'callback', text: '回调与实时事件', task: '接收 HTTP 回调或 WebSocket 推送' },
    ],
  },
  {
    text: '交易与运营',
    items: [
      { key: 'payment', text: '支付和钱包', task: '创建订单、退款、查询钱包和提现' },
      { key: 'counter', text: '计数器', task: '上报行为并查看计数' },
      { key: 'event-log', text: '事件日志', task: '记录业务事件和 HTTP 请求' },
      { key: 'short-link', text: '短链', task: '将长地址转换为短链接' },
      { key: 'qrcode', text: '二维码', task: '生成二维码地址或 PNG 图片' },
    ],
  },
  {
    text: '连接与代理',
    items: [
      { key: 'ws-proxy', text: 'WS 上游代理', task: '查看并排查上游代理连接' },
      { key: 'ws-relay', text: 'WS 连接中继', task: '检查中继连接和状态' },
    ],
  },
]

export const docGroups = [
  ...guideGroups,
  ...serviceGroups.map(group => ({
    ...group,
    collapsed: true,
    items: group.items.map(item => ({ ...item, key: 'services/' + item.key })),
  })),
]
