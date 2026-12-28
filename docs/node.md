---
description: 在 Node.js 服务端配置 Userver 的 @laiqi/uclient SDK，校验用户身份、调用站点接口并处理业务错误。
---

# @laiqi/uclien

首次接入请先 [验证站点凭据](/getting-started)，再按 [服务目录](/services) 选择接口。

Userver 站点 API 的 Node 服务端 SDK，与 Java `uclient-core` 的 `Userver` 门面保持同一套契约：使用站点凭据访问 `/apiw/w/{id}`，返回 `{ code, msg, data, isf }` 结果信封。

- 运行时：Node >= 26（使用原生 `fetch`、`Blob`、`AbortSignal`）
- 包格式：ESM，自带 TypeScript 类型，无运行时依赖
- 站点凭据只配置在服务端，浏览器端使用 [`@laiqi/uclient-js`](https://github.com/LaiQiInfoTech/uclient/blob/main/uclient-js/README.md)

## 安装

包位于 `uclient` 仓库的 `uclient-node` 子目录，通过 pnpm 的 `&path:` 指定。当前通过 GitHub 分发，未发布到 npm registry：

```bash
pnpm add "git+https://github.com/LaiQiInfoTech/uclient.git#<commit>&path:/uclient-node"


`dist/` 不入库，安装时由 `prepack` 构建，使用方需放行构建脚本：

```yaml
# pnpm-workspace.yaml
onlyBuiltDependencies:
  - "@laiqi/uclient"


`<commit>` 填写完整提交 hash，git 依赖不跟随上游分支。工作区内引用可使用：

```json
{ "dependencies": { "@laiqi/uclient": "file:path/to/uclient/uclient-node" } }


## 快速开始

```ts
import { Userver } from '@laiqi/uclient'

const userver = new Userver({
  baseUrl: 'https://userver.example.com',
  website: { id: 1, uuid: 'site-uuid', secret: 'site-secret' },
})

const login = await userver.user.loginByPassword('alice', 'secret')
if (login.isf) throw new Error(login.msg)

const upload = await userver.file.upload(imageBytes, {
  accessId: login.data.user.accessId,
  mimeType: 'image/png',
  originalFilename: 'cat.png',
})
if (upload.isf) throw new Error(upload.msg)

const thread = await userver.thread.create({
  title: 'Hello',
  content: 'First message',
  accessId: login.data.user.accessId,
  status: 'NORMAL',
  idempotencyKey: crypto.randomUUID(),
})
if (thread.isf) throw new Error(thread.msg)

const mail = await userver.mail.send({
  to: ['owner@example.com'],
  subject: 'New message',
  content: '...',
})
if (mail.isf) throw new Error(mail.msg)


## 配置

| 字段 | 是否必填 | 说明 |
| --- | --- | --- |
| `baseUrl` | 是 | Userver 源地址，不带路径、查询或 hash |
| `website.id` | 站点 API 必填 | 站点 ID，用于 `/apiw/w/{id}` |
| `website.uuid` | 站点 API 必填 | 站点 UUID，用于回调校验与令牌受众 |
| `website.secret` | 站点 API 必填 | 站点 API Key，作为 `Authorization: Bearer <key>` 发送 |
| `userTokenSecret` | 本地令牌校验必填 | 站点用户 accessToken 签名密钥 |
| `timeoutMs` | 否 | 单次请求超时，默认 `30000` |
| `fetch` | 否 | 自定义 fetch 实现 |
| `apiwUrl` / `apimUrl` | 否 | 覆盖派生的 API 根地址 |

公开二维码接口只需要 `baseUrl`，不需要站点凭据。

## 结果与错误

资源调用返回 `Result<T>`，传输和业务失败统一通过结果信封返回；无效配置直接抛出异常。

```ts
interface Result<T> {
  code: string
  msg: string
  data: T | null
  isf: boolean
}


- `isf === false` 表示成功，`data` 包含方法返回的数据。
- 业务失败保留 Userver 错误码，`msg` 带操作名前缀，与 Java `IResponse.requireData` 一致。
- `HTTP_ERROR` 覆盖网络、超时与中断失败；`INVALID_RESPONSE` 覆盖非信封响应。
- 失败响应示例：`{ code: 'S9Nm!', msg: '获取用户信息失败：没有权限访问', isf: true }`。

实体对象（`Uthread`、`Uinbox`、`Ufile`、`Uquestion`、`Uarticle`、`Upayment`、`Urefund`、`Umailbox`）在失败时抛出 `UserverError`，保留 `code` 与 `msg`。

## 服务 API

| 资源 | 方法与功能 |
| --- | --- |
| `user` | `getUserInfo`、`listUserInfo`、`authorize`、`login`、`loginByPassword`、`loginByToken`、`loginByWebsiteAccessToken`、`loginByCode`、`loginById`、`loginByWechat`、`loginByQq`、`loginByBasicAuthorization`、`createUser`、`getUserByUsername`、`updateUserRoles` |
| `key` | `list`、`create`、`createUser`、`rotate`、`revoke`：管理站点 API Key |
| `file` | `generateUploadUrl`、`generateWebsiteUploadUrl`、`upload`、`resolve`、`delete`；`file.upload` 申请上传地址、PUT 字节到对象存储并返回 `UserverFileData` |
| `mail` | `send`：发送站点邮件 |
| `mailbox` | `list`、`save`、`delete`、`sync`、`testSmtp`、`testImap`、`listMail`、`getMicrosoftAuthorization`、`startMicrosoftAuthorization`、`completeMicrosoftAuthorization`、`clearMicrosoftAuthorization` |
| `notification` | `send`、`bind`、`disable`、`inbox`、`unread`、`readAll`、`read` |
| `thread` | `getSubscription`、`list`、`listByStatus`、`listMessagesByStatus`、`listSections`、`createSection`、`updateSection`、`create`、`createDirect`、`listDirectInbox`、`markRead`、`close`、`get`、`update`、`listMessages`、`createMessage`、`setLike`、`updateMessageStatus`、`listAiteUsers`、`listDirectMessages`、`markReadThrough` |
| `payment` | `create`、`cancel`、`getResult`、`refund`、`getRefund`、`manualRefund`、`createSystemPayment`、`buildPayUrl` |
| `wallet` | `get`、`listTransactions`、`createUserTransferRequest`、`transferUserRequestIfSufficient`、`createCashout`、`listCashouts` |
| `ai` | `getCredit`、`transfer`、`transferBatch`、`reverseTransfer`、`getPolicy`、`updatePolicy`、`listCreditPlans`、`createCreditOrder`、`payCreditOrder`：站点 AI 算力账户、转移、策略与充值订单；模型生成与用量接口由 Java SDK 和 Userver OpenAI 兼容入口提供 |
| `article` | `list`、`save`、`delete`、`saveCategory`、`deleteCategory`：UUID 访问的 Markdown 文章与递归分类，包含阅读地址、发布状态与可见性 |
| `question` | `create`、`get`、`answer`：创建问题并取得回答链接，读取问题与提交回答 |
| `moderation` | `check`、`push`、`listen`：同步审核、异步提交审核任务、按风险阈值监听审核完成事件 |
| `rss` | `listSources`、`listArticles`、`getArticle` |
| `agent` | `create`、`list`、`authorize`、`revoke`、`authenticate`：为站点用户管理 Agent 身份与授权 |
| `shortLink` | `create`：创建归属站点的短链 |
| `eventLog` / `httpContentLog` / `tracking` | `create` / `create` / `track`：写入事件日志、HTTP 内容日志与行为计数 |
| `callback` | `authenticate`、`handle`；站点事件通过 `userver.on(type, listener)` 注册 |
| `admin` | `saveWebsite`、`getWebsite`、`getStats`：使用平台授权管理站点；使用平台 API Key 创建站点时在 `admin.saveWebsite` 第三个参数传 `creatorAccessId` |

## 二维码

```ts
const publicClient = new Userver({ baseUrl: 'https://userver.example.com' })
const imageUrl = publicClient.qrCodeUrl('Hello', { style: 'a2', background: 'transparent' })
const png = await publicClient.generateQrCode('Hello', { style: 'a1' })


`qrCodeUrl` 返回可用于展示的图片地址；`generateQrCode` 返回 PNG 的 `Uint8Array`，使用配置的 fetch 与超时。两者都要求内容非空；请求失败或返回非 PNG 时抛出异常。

## 校验站点用户令牌

站点后端可以在本地校验 `Access-Authorization` 中的 JWT：

```ts
import { verifyAccessToken, authorizeAccess, userverTokenAudience, Role } from '@laiqi/uclient'

const auth = verifyAccessToken(token, {
  secret: websiteUserTokenSecret,
  audience: userverTokenAudience(websiteUuid),
})

if (authorizeAccess(auth, Role.USER) !== 'PASS') throw new Error('unauthorized')


## 站点业务消息

使用 `userver.on(type, listener)` 注册监听器，返回函数用于取消注册。监听器收到业务对象与事件 ID，处理失败时抛出异常。事件可能重投，处理器应按事件 ID 或业务标识保证幂等。

HTTP 模式将 `POST /userver/callback/{type}` 接到 `userver.callback.handle(type, request)`，使用站点配置的回调路径前缀。适配器接收 Fetch `Request` 并返回 `Response`，分发前校验站点回调凭据。

第一个监听器注册时 SDK 自动建立一条共享 WebSocket，断线自动重连；站点选择 HTTP 回调时连接保持空闲。后台切换投递方式后，服务端对新领取的消息使用新配置，监听器无需重新注册。取消最后一个监听器时 SDK 释放连接。

内容审核监听：

```ts
const stop = userver.moderation.listen('MEDIUM', {
  onViolation(event, item) {
    console.log('violation', event.businessId, item)
  },
  onPass(event, item) {},
  onFailure(event, item) {},
})


## 开发

```bash
pnpm typecheck
pnpm tes
pnpm build
pnpm verify


测试启动本地真实 HTTP 服务，校验每个接口的方法、路径、查询参数与请求体，以及文件上传、结果语义和令牌校验。
