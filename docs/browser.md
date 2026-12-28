---
description: 在浏览器和 UniApp 中接入 Userver 用户登录，用 @laiqi/uclient-js 管理站点会话、刷新令牌和发送带身份的请求。
---

# @laiqi/uclient-js

从 [身份认证](/services/identity) 了解服务端如何读取站点用户，其他功能见 [服务目录](/services)。

Userver 浏览器与 UniApp SDK。面向站点用户会话，不持有站点 API Key：负责登录态、带身份的站点请求、文章阅读、设备身份、通知设备绑定、行为追踪、实时主题与问答二维码。运行环境适配见 [src/runtime.js](https://github.com/LaiQiInfoTech/uclient/blob/main/uclient-js/src/runtime.js)，公开类型以 [src/auth.d.ts](https://github.com/LaiQiInfoTech/uclient/blob/main/uclient-js/src/auth.d.ts) 为准。

## 安装

包位于 `uclient` 仓库的 `uclient-js` 子目录，通过 pnpm 的 `&path:` 指定。当前通过 GitHub 分发，未发布到 npm registry：

```bash
pnpm add "git+https://github.com/LaiQiInfoTech/uclient.git#<commit>&path:/uclient-js"


`<commit>` 填写完整提交 hash。`main` 与各子路径直接指向 `src`，安装后无需构建。工作区内引用可使用 `file:` 路径。

## 快速开始

网站服务端需要按站点提供一个 bootstrap 接口，SDK 默认请求 `/api/{site}/userver/auth-bootstrap`，返回 `websiteId`、`userverOrigin`、`trackPath` 与 `notificationDevicePath`；可通过 `bootstrapPath` 覆盖默认路径。Java Spring 的 `uclient-spring` 自动提供该路由，Node 服务端可按相同结构提供。脚本标签模式下使用 `data-bootstrap-path` 配置自定义路径。

```ts
import { connectUserverAuth } from '@laiqi/uclient-js'

const client = await connectUserverAuth({
  site: 'demo',
  appBasePath: '/m',
  baseUrl: 'https://userver.example.com',
  loginPage: '/page/account/login',
  afterLogin: '/m/#/?view=me',
})

const response = await client.auth.fetch('/api/wallet')
const wallet = await response.json()


浏览器同源接入可省略 `baseUrl`；UniApp 需要提供后端绝对地址及本地登录页路径。`client.auth.fetch` 为同源请求附加站点用户令牌与设备标识，跨域请求保持原样。

## 认证与登录态

| 方法 | 说明 |
| --- | --- |
| `auth.login(options?)` | 跳转或打开 Userver 登录页；移动壳中自动改用壳内登录 |
| `auth.loginInShell(options?)` | 在安卓或桌面壳内完成登录并回传 |
| `auth.signIn(credentials)` | 密码登录或微信小程序登录，成功后写入令牌与用户信息 |
| `auth.refresh()` | 使用当前站点 accessToken 刷新用户信息 |
| `auth.logout(options?)` | 先停用当前设备绑定，再清理登录态并跳转 |
| `auth.fetch(input, init?)` | 为同源请求附加令牌与 `userver-device-id`，登录失效时触发重新登录 |
| `auth.createWebSession()` | 将浏览器已有登录态交接给 Userver 域，用于保护文章与站点会话 |
| `auth.createLoginSession(codeChallenge?)` / `auth.consumeLoginSession(sessionId, codeVerifier?)` | 创建与消费登录会话，供壳与跨端登录使用 |
| `auth.buildLoginLink` / `buildAccountLink` / `buildWalletLink` | 生成登录、账户与钱包地址 |
| `auth.buildArticleLink(uuid)` / `auth.openArticle(uuid)` | 生成文章阅读地址；`openArticle` 携带登录会话打开保护文章 |
| `auth.getAccessToken()` / `auth.getUserInfo()` / `auth.getState()` / `auth.checkTokenStatus()` | 读取当前令牌、用户摘要与登录状态 |
| `auth.on(type, listener)` / `auth.off(type, listener)` | 订阅 `change` 登录状态变化或 `event` SDK 事件；`on` 返回取消订阅函数 |
| `auth.dispose()` | 释放存储监听、通知绑定与事件监听器 |

登录态按站点隔离：

- accessToken 保存于 `userver:{websiteId}:access_token
- 用户摘要保存于 `userver:{websiteId}:info
- Userver 自己的令牌只在 Userver 域保存和使用，不发送到网站域

`connectUserverAuth` 还返回 `track(key)` 行为追踪方法与 bootstrap 配置。可选配置包括 `afterLogout`、`bootstrapPath`、`tokenHeader`、`expirationWindow`、`webShellBrowserLogin`、`notificationApplication`、`notificationChannels`、`fetch` 与 `checkResponse`。回调地址中的 `access_token`、`user_info` 与 `redirect` 参数会在处理后从地址栏移除。脚本标签模式支持 `data-userver-site`、`data-app-base-path`、`data-after-login`、`data-bootstrap-path` 与 `data-auth-required`。

## 文章阅读

`auth.buildArticleLink(uuid)` 返回阅读地址；`await auth.openArticle(uuid)` 将已有网站登录态通过一次性会话交接给 Userver，再打开文章，导航地址不携带 accessToken。Userver 域 Token 不会发送到网站域。

## 设备身份

`getUserverDeviceId()` 与 `getUserverDeviceIdentity()` 返回基于 FingerprintJS 的设备身份，并缓存在 `userver:device-identity`。`auth.fetch` 自动附加 `userver-device-id`，服务端用于设备识别与通知投递。

## 通知设备绑定

`connectUserverAuth` 在提供 `notificationApplication` 与 `notificationChannels` 时自动创建通知设备绑定：

- 登录后同步安卓壳的通知状态与设备标识
- 退出登录先停用当前设备绑定，停用失败时保留登录状态供重试
- 绑定不主动请求系统权限；登录凭证只发送到本站 SDK 接口，收件人由服务端认证确定
- 微信小程序不使用浏览器原生推送绑定

也可以直接使用 `createUserverNotificationBinding(config)` 获取 `sync()`、`detach()` 与 `dispose()`。

## 行为追踪

```ts
const client = await connectUserverAuth({ /* ... */ })
await client.track('page.home.view')


也可单独创建 `createUserverTracker({ trackPath, baseUrl?, transport?, fetch? })`。行为键为稳定的小写点分名称，由站点 bootstrap 返回的 `trackPath` 转发到 Userver 计数器。

## 实时主题与 Agen

`UserverThreadClient` 为 Agent 提供带断线重连、游标持久化与过载保护的只读事件监听：

```ts
import { UserverThreadClient } from '@laiqi/uclient-js/thread'

const client = UserverThreadClient.forAgent({
  baseUrl: 'https://userver.example.com',
  websiteId: 1,
  secret: siteSecret,
  subscriptionUrl: 'https://site.example.com/api/demo/userver/agent/thread-subscription',
  threadUuid: null,
})

await client.listen({
  checkpoint: () => ({
    load: () => savedCursor,
    save: cursor => saveCursor(cursor),
  }),
  receive: async event => {
    await handleEvent(event)
  },
  signal: abortController.signal,
})


省略 `threadUuid` 接收站点全部可访问主题，填写 UUID 只接收指定主题。`onConnected` 在连接建立后调用，`onError` 接收异常；事件按 `cursor` 去重并从上次游标续传。类型契约见 [thread.d.ts](https://github.com/LaiQiInfoTech/uclient/blob/main/uclient-js/src/thread.d.ts)。

`UserverAgentClient` 从 `@laiqi/uclient-js/agent` 导入，提供 `me()`、`threads()`、`thread()`、`messages()`、`message()` 与 `events()`，使用站点凭据读取 Agent 可访问的主题、消息与事件。

## 公开二维码

通过 `createUserverQrCode` 访问公开二维码接口。默认绘制不透明背景的 A2 二维码，支持用 `style` 和 `background` 切换样式和背景。

```ts
import { createUserverQrCode } from '@laiqi/uclient-js'

const qr = createUserverQrCode({ baseUrl: 'https://userver.example.com' })
const imageUrl = qr.qrCodeUrl('https://userver.example.com/')
const png = await qr.generateQrCode('https://userver.example.com/', { background: 'transparent' })


`qrCodeUrl` 返回可用于图片组件的绝对地址；`generateQrCode` 在浏览器和 UniApp 都返回 PNG 的 `ArrayBuffer`，支持传入 `AbortSignal`。浏览器同源请求可省略 `baseUrl`，UniApp 需提供服务端绝对地址。使用传统 auth.js 脚本时可通过 `window.createUserverQrCode` 创建客户端；二维码请求使用浏览器原生 fetch，省略凭据。

## 开发

```bash
pnpm type-check
pnpm tes
pnpm build
pnpm verify


测试覆盖运行时适配、认证、令牌存储、通知绑定、主题重连与二维码。
