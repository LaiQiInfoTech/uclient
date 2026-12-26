# uclient

## Introduction

uclient 是 Userver 面向接入站点的官方 SDK。网站服务端使用站点 API Key 调用 Userver 提供的账户、支付、AI、文件、消息和内容服务；网站浏览器使用站点用户登录态与 accessToken，不持有站点密钥。平台 API Key 与平台私有账户操作不在本仓库范围内。

仓库包含四个运行时包，同一份契约从同一个提交取用：

| 运行时 | 包 | 目录 | 说明 |
| --- | --- | --- | --- |
| Node 服务端 | `@laiqi/uclient` | [uclient-node](uclient-node/README.md) | 使用站点凭据访问 `/apiw/w/{id}`，提供 `Userver` 门面、结果处理、本地令牌校验与站点业务消息 |
| 浏览器与 UniApp | `@laiqi/uclient-js` | [uclient-js](uclient-js/README.md) | 站点用户登录态、带身份请求、文章阅读、设备指纹、通知绑定、行为追踪、实时主题与问答二维码 |
| Java | `cn.firco:uclient-core` | [uclient-core](uclient-core) | DTO、Value Object、HTTP Client、JWT 校验与 `Userver` 门面 |
| Spring | `cn.firco:uclient-spring` | [uclient-spring](uclient-spring) | 自动配置、`@UserverWebsiteUserAccessControl`、站点缓存、回调接收与内容日志过滤 |

四个包处于同一提交中，Node 侧通过 pnpm 的 `&path:` 选择子目录，Java 侧通过 Gradle 复合构建引入源码。Node 包当前通过 GitHub 分发，未发布到 npm registry；Java 与 Spring 模块同样通过源码构建，未发布到 Maven 仓库。Java 模块依赖 [base](https://github.com/LaiQiInfoTech/base) 提供的 `cn.firco:base`，本仓库通过 `base` 子模块引入，构建要求见 [构建](#构建)。

## Getting Started

### 1. 准备站点凭据

1. 登录 Userver 控制台，选择订阅套餐并创建或开通站点。
2. 在站点控制台确认站点已开通所需服务，并创建站点 API Key。
3. 记录站点 ID、站点 UUID 与站点 API Key。站点 API Key 只配置在网站服务端，不写入浏览器代码。
4. 浏览器端通过 uauth 完成站点用户登录，网站服务端校验获得的 accessToken。

### 2. 安装 SDK

#### Node 服务端

```bash
pnpm add "git+https://github.com/LaiQiInfoTech/uclient.git#<commit>&path:/uclient-node"
```

`<commit>` 填写完整提交 hash，git 依赖不跟随上游分支。`dist/` 不入库，安装时通过 `prepack` 构建，使用方需放行构建脚本：

```yaml
# pnpm-workspace.yaml
onlyBuiltDependencies:
  - "@laiqi/uclient"
```

运行时要求 Node >= 26，包为 ESM，自带 TypeScript 类型，无运行时依赖。

#### 浏览器与 UniApp

```bash
pnpm add "git+https://github.com/LaiQiInfoTech/uclient.git#<commit>&path:/uclient-js"
```

各入口直接指向 `src`，安装后无需构建。

#### Java 与 Spring

以子模块或源码目录引入消费项目：

```bash
git submodule add https://github.com/LaiQiInfoTech/uclient.git third_party/uclient
git submodule update --init --recursive
```

```kotlin
// settings.gradle.kts
includeBuild("third_party/uclient")
```

```kotlin
// build.gradle.kts
dependencies {
    implementation("cn.firco:uclient-spring")
}
```

坐标为 `cn.firco:uclient-core` 与 `cn.firco:uclient-spring`，Gradle 用源码构建替换同名模块，消费方无需声明版本。Java 版本与 Spring Boot BOM 见 [gradle.properties](gradle.properties)，需与消费方运行时一致。

### 3. 发起第一个服务端请求

#### Node

```ts
import { Userver } from '@laiqi/uclient'

const userver = new Userver({
  baseUrl: 'https://userver.example.com',
  website: {
    id: 123,
    uuid: process.env.USERVER_WEBSITE_UUID!,
    secret: process.env.USERVER_WEBSITE_SECRET!,
  },
})

const articles = await userver.article.list()
if (articles.isf) throw new Error(articles.msg)
console.log(articles.data)
```

#### Java

```java
var config = UserverConfig.builder()
    .protocol("https")
    .baseUrl("userver.example.com")
    .websiteCredential(new UserverWebsiteCredential(123L, websiteUuid, websiteSecret))
    .userTokenSecret(userTokenSecret)
    .build();
var userver = new Userver(config);

var result = userver.article().list();
if (result.isFailed()) {
    throw new IllegalStateException(result.getMessage());
}
System.out.println(result.getData());
```

#### Spring

```java
@Bean
Userver userver(
        UserverFactory factory,
        @Value("${userver.website.id}") long id,
        @Value("${userver.website.uuid}") String uuid,
        @Value("${userver.website.secret}") String secret,
        @Value("${userver.user-token-secret}") String userTokenSecret) {
    return factory.site(
            "demo",
            "/api/demo/userver",
            "/api/demo/userver/callback",
            new UserverWebsiteCredential(id, uuid, secret),
            userTokenSecret);
}
```

Spring 应用配置：

```yaml
userver:
  base-url: userver.example.com
cache:
  cache-names: userver.user-info, userver.response-attachment
```

### 4. 在浏览器中使用站点登录态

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
```

浏览器端登录态按站点隔离保存，accessToken 只保存在网站域的 `userver:{websiteId}:access_token`。网站服务端可以直接校验 `Access-Authorization` 中的令牌，Node 使用 `verifyAccessToken` 与 `authorizeAccess`，Java 使用 `Userver.authenticate`，Spring 使用 `@UserverWebsiteUserAccessControl`。站点回调与业务事件见 [回调与实时事件](#回调与实时事件)。

## 结果与错误

Node 与 Java 的站点请求统一返回 Userver 结果信封：

```ts
interface Result<T> {
  code: string
  msg: string
  data: T | null
  isf: boolean
}
```

`isf === false` 表示成功；`isf === true` 表示业务或传输失败，并保留 Userver 错误码。Node 的网络、超时和中断错误使用 `HTTP_ERROR`，非信封响应使用 `INVALID_RESPONSE`。Java 操作返回 `Result<T>`，HTTP 层使用 `IResponse<T>` 承接 JSON 信封。错误日志保留，向用户展示时转换为业务提示。

## 服务与功能

| 服务 | SDK 资源入口 | 功能 |
| --- | --- | --- |
| 用户与身份认证 | Node `user`；Java `users()`，`loginBy*`；JS `connectUserverAuth` | 密码、验证码、Token、Basic、微信、QQ 与站点 accessToken 登录，创建用户，读取用户信息与权限，更新站点用户角色，查询静音通知账户；浏览器登录态、回调与会话交接 |
| 站点 API Key | Node `key`；Java `keys()` | 列出、创建、为用户创建、轮换与撤销站点 API Key |
| 文件 | Node `file`；Java `files()`、`UserverFileUploader`、`Ufile` | 申请预签名上传地址、直传对象存储、按用户解析文件、删除站点文件；浏览器响应附件与下载 |
| 邮件与邮箱 | Node `mail`、`mailbox`；Java `mail()`、`mailbox` 实体 | 发送站点邮件与个人邮件；管理站点邮箱，测试 SMTP/IMAP，同步邮箱，读取最近邮件，管理 Microsoft OAuth 授权 |
| 通知中心 | Node `notification`、`Uinbox`；Java `notifications()`、`inbox()`；JS 通知绑定 | 向站点用户发送通知，绑定与停用设备，读取收件箱、未读数与已读状态；安卓壳页面登录后自动同步设备 |
| 讨论主题与私聊 | Node `thread`、`Uthread`、`UthreadMessage`；Java `threads()`、`Uthread`；JS `thread`、`agent` | 主题列表与分区、创建主题与私聊、回复、附件与图片、点赞、状态流转、@ 用户、已读回执、私聊收件箱与增量消息；浏览器与 Node 实时主题监听 |
| 支付与退款 | Node `payment`、`Upayment`、`Urefund`；Java `payments()` | 创建、查询、取消支付，构建收银台地址，创建退款与退款查询，人工退款凭证补录，系统支付创建 |
| 钱包 | Node `wallet`；Java `wallet()` | 查询站点钱包余额与流水，创建和执行用户转账请求，发起与查询站点提现 |
| AI | Java `ai()`；Node `ai` | Java 封装文本、图片、视频、音频、语音、搜索六类能力的模型发现、连接配置、生成、查询、取消、完成监听与用量查询；Node 提供站点 AI 算力账户、转移、撤回、用户策略、充值方案与订单 |
| 文章 | Node `article`、`Uarticle`；Java `article()`；JS `auth` | Markdown 文章与递归分类管理，草稿、发布、公开、隐私与保护可见性；生成阅读地址，浏览器携带登录态打开保护文章 |
| 问答 | Node `question`、`Uquestion`；Java `question()` | 创建问题并生成回答链接，读取问题与提交回答 |
| 内容审核 | Node `moderation`；Java `moderation()` | 同步审核文本或图片，异步提交审核任务，按风险阈值监听审核完成、违规、通过和失败事件 |
| RSS | Node `rss`；Java `rss()` | 读取站点可见的 RSS 订阅源、文章摘要列表与文章详情 |
| Agent | Node `agent`；Java `agents()`；JS `agent` 与 `thread` | 为站点用户创建、授权、撤销和认证 Agent；Agent 读取主题、消息与事件，并监听指定主题的只读增量事件 |
| 短链 | Node `shortLink`；Java `shortLinks()`、`createShortLink` | 将绝对 http/https 地址转换为归属站点的短链，返回 `code`、`shortUrl`、`targetUrl` 与创建时间 |
| 日志与追踪 | Node `eventLog`、`httpContentLog`、`tracking`；Java `eventLogs()`、`httpContentLogs()`、`tracking()`；JS `createUserverTracker` | 写入事件日志与 HTTP 内容日志，记录行为计数；Spring 自动采集站点 HTTP 内容日志并过滤敏感字段 |
| 回调与实时事件 | Node `callback`、`userver.on`；Java `callbacks()`、Spring 回调注册；JS `UserverThreadClient`、`UserverAgentClient` | 接收支付、退款、用户更新、主题、邮件、钱包转账、内容审核、AI 生成完成和自定义业务事件；支持 HTTP 回调与共享 WebSocket 自动重连 |
| 二维码 | Node、Java `qrCodeUrl`、`generateQrCode`；JS `createUserverQrCode` | 无需站点凭据生成 A1/A2 样式二维码地址或 PNG 字节，支持透明背景 |
| 站点管理 | Node `admin`；Java `UserverAdminApiClient` | 使用平台授权创建、读取站点与查询站点统计；创建站点时可指定拥有者 `creatorAccessId` |

## 回调与实时事件

Node 使用 `userver.on(type, listener)` 注册站点事件监听器，返回取消注册函数。HTTP 回调模式把 `POST /userver/callback/{type}` 接到 `userver.callback.handle(type, request)`；第一个监听器注册时 SDK 建立共享 WebSocket，断线自动重连，取消最后一个监听器后释放连接。事件可能重投，处理逻辑须按事件 ID 或业务标识幂等。

Java 通过 `UserverCallbackContributor` 为站点注册回调，Spring 自动暴露回调路由并校验站点凭据。内容审核与 AI 生成完成监听器分别由 `moderation().listen(...)`、`ai().<capability>().listen(...)` 注册。

## 二维码

```ts
const imageUrl = userver.qrCodeUrl('https://example.com')
const png = await userver.generateQrCode('https://example.com', { style: 'a2', background: 'transparent' })
```

Java 与 Node 方法同名，Java 返回 `String` 与 `byte[]`。浏览器端：

```ts
import { createUserverQrCode } from '@laiqi/uclient-js'

const qr = createUserverQrCode({ baseUrl: 'https://userver.example.com' })
const imageUrl = qr.qrCodeUrl('https://example.com')
const png = await qr.generateQrCode('https://example.com')
```

## 构建

```bash
# Node 服务端与浏览器包
pnpm --dir uclient-node verify
pnpm --dir uclient-js verify

# Java 与 Spring
./gradlew build
```

Java 构建需要 Spring Boot BOM 与 `cn.firco:base`。独立构建使用本仓库的 `base` 子模块，克隆后执行 `git submodule update --init --recursive` 即可；在包含相邻 `app/_sub/base` 的工作区中 Gradle 直接使用该目录的源码。

## 相关文档

- [Node SDK](uclient-node/README.md)
- [浏览器与 UniApp SDK](uclient-js/README.md)
- [Java 服务端 SDK 入口](uclient-core/src/main/java/cn/firco/uclient/Userver.java)
- [Spring 自动配置](uclient-spring/src/main/java/cn/firco/uclient/spring/UserverSpringAutoConfiguration.java)
- [API Key 与站点鉴权约定](uclient-core/src/main/java/cn/firco/uclient/authorizer/AccessTokenCodec.java)
