# @laiqi/uclient-js

浏览器与 UniApp 使用同一个包入口。运行环境适配见 [src/runtime.js](src/runtime.js)，公开类型以 [src/auth.d.ts](src/auth.d.ts) 为准。

## 安装

```bash
pnpm add "git+ssh://git@github.com:LaiQiInfoTech/uclient.git#<commit>&path:/uclient-js"
```

`main` 与各子路径直接指向 `src`，安装后无需构建。`<commit>` 填完整 hash。工作区内引用使用 `file:` 路径，见 [mfirco](../../mfirco/package.json)。

```ts
import { connectUserverAuth } from '@laiqi/uclient-js'

const client = await connectUserverAuth({
  site: 'nfirco',
  appBasePath: '/m',
  baseUrl: 'https://next.firco.cn',
  loginPage: '/page/account/login',
  afterLogin: '/m/#/?view=me',
})

const response = await client.auth.fetch('/api/wallet')
const wallet = await response.json()
```

浏览器同源接入可省略 `baseUrl`；UniApp 需提供后端绝对地址及本地登录页路径。密码登录使用 `auth.signIn`，页面订阅 `auth.on('change', listener)` 获取登录状态；订阅返回的函数用于取消监听。

跨端请求使用 `UserverResponse` 契约。浏览器响应可提供流式 `body`，UniApp 请求响应不保证流式读取能力。浏览器通知与设备指纹能力由对应模块管理，微信小程序不使用浏览器原生推送绑定。

接入示例见 [Mfirco 客户端](../../mfirco/src/client.ts)。构建和校验命令见 [package.json](package.json)，运行时、认证与通知测试位于 [tests](tests)。

文章阅读使用 `auth.buildArticleLink(uuid)` 生成地址，或 `await auth.openArticle(uuid)` 携带已有登录会话打开阅读页。类型与令牌存储约定见 [auth](src/auth.js) 和 [类型定义](src/auth.d.ts)。

## 公开二维码

通过 `createUserverQrCode` 访问公开二维码接口。默认绘制不透明背景的 A2 二维码，支持用 `style` 和 `background` 切换样式和背景。

```ts
import { createUserverQrCode } from '@laiqi/uclient-js'

const qr = createUserverQrCode({ baseUrl: 'https://next.firco.cn' })
const imageUrl = qr.qrCodeUrl('https://next.firco.cn/')
const png = await qr.generateQrCode('https://next.firco.cn/', { background: 'transparent' })
```

`qrCodeUrl` 返回可用于图片组件的绝对地址。`generateQrCode` 在浏览器和 UniApp 都返回 PNG 的 `ArrayBuffer`，支持传入 `AbortSignal`。浏览器同源请求可省略 `baseUrl`，UniApp 需提供服务端绝对地址。

使用传统 auth.js 脚本时，通过 `window.createUserverQrCode` 创建客户端。二维码请求使用浏览器原生 fetch，省略凭据。
