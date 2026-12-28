# uclient

[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
![Node](https://img.shields.io/badge/node-%3E%3D26-339933?logo=node.js&logoColor=white)
![Java](https://img.shields.io/badge/java-25-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.2-6DB33F?logo=springboot&logoColor=white)
[![Docs](https://img.shields.io/badge/docs-docs.userver.laiqi.club-3451b2.svg)](https://docs.userver.laiqi.club/)
[![PRs Welcome](https://img.shields.io/badge/PRs-welcome-brightgreen.svg)](CONTRIBUTING.md)

在线文档：[https://docs.userver.laiqi.club/](https://docs.userver.laiqi.club/)

Userver 面向接入站点的多运行时官方 SDK：网站服务端使用站点 API Key 调用账户、支付、AI、文件、消息和内容服务；浏览器使用站点用户登录态与 accessToken，不持有站点密钥。平台 API Key 与平台私有账户操作不在本仓库范围内。

## Introduction

uclient 将 Node、浏览器与 UniApp、Java、Spring 四个运行时收敛到同一套契约和同一个仓库，所有包从同一个提交取用。每个运行时都提供一致的 `Userver` 门面、站点凭据处理、结果信封、令牌校验和业务回调接入方式，让站点可以按自己的技术栈选择 SDK，而不需要重复实现协议细节。

### Features

- **一个仓库，四个运行时**：`@laiqi/uclient`、`@laiqi/uclient-js`、`cn.firco:uclient-core`、`cn.firco:uclient-spring`
- **完整的站点 API 覆盖**：身份认证、API Key、文件、邮件、通知、主题与私聊、支付退款、钱包、AI、文章、问答、内容审核、RSS、Agent、短链、日志追踪、二维码与站点管理
- **一致的错误处理**：统一 `{ code, msg, data, isf }` 结果信封，保留业务错误码与异常链
- **浏览器登录与令牌校验**：按站点隔离登录态、登录回调、跨端会话交接与本地 JWT 校验
- **业务消息与实时事件**：HTTP 回调、共享 WebSocket 自动重连、主题与 Agent 增量事件监听、审核与 AI 完成回调
- **可独立构建的 Java 模块**：通过公开的 [base](https://github.com/LaiQiInfoTech/base) 子模块提供共享结果类型，无需额外 Maven 制品

## Packages

| 运行时 | 包 | 目录 | 说明 |
| --- | --- | --- | --- |
| Node 服务端 | `@laiqi/uclient` | [uclient-node](uclient-node/README.md) | 使用站点凭据访问 `/apiw/w/{id}`，提供 `Userver` 门面、结果处理、本地令牌校验与站点业务消息 |
| 浏览器与 UniApp | `@laiqi/uclient-js` | [uclient-js](uclient-js/README.md) | 站点用户登录态、带身份请求、文章阅读、设备指纹、通知绑定、行为追踪、实时主题与二维码 |
| Java | `cn.firco:uclient-core` | [uclient-core](uclient-core) | DTO、Value Object、HTTP Client、JWT 校验与 `Userver` 门面 |
| Spring | `cn.firco:uclient-spring` | [uclient-spring](uclient-spring) | 自动配置、`@UserverWebsiteUserAccessControl`、站点缓存、回调接收与内容日志过滤 |

Node 包当前通过 GitHub 分发，未发布到 npm registry；Java 与 Spring 模块通过 Gradle 复合构建引入源码，未发布到 Maven 仓库。

## Quick Start

### 准备站点凭据

1. 登录 [Userver 控制台](https://next.firco.cn/app/userver/console/website) 选择站点。首次使用可先[查看套餐](https://next.firco.cn/app/userver/pricing)，再[申请新站点](https://next.firco.cn/app/userver/console/website/new)。
2. 在站点的服务中心确认可用服务，按需[管理订阅](https://next.firco.cn/app/userver/console/subscription)，再[创建站点 API Key](https://docs.userver.laiqi.club/services/apikey.html#create)。
3. 按[快速开始](https://docs.userver.laiqi.club/getting-started.html#credentials)完成接入信息配置和连接验证。编程助手接入见 [Agent 与 MCP](https://docs.userver.laiqi.club/agents.html) 和 [llms.txt](https://docs.userver.laiqi.club/llms.txt)。

### 安装

**Node 服务端：**

```bash
pnpm add "git+https://github.com/LaiQiInfoTech/uclient.git#<commit>&path:/uclient-node"
```

`dist/` 不入库，安装时由 `prepack` 构建，需要在 `pnpm-workspace.yaml` 的 `onlyBuiltDependencies` 中允许 `@laiqi/uclient`。

**浏览器与 UniApp：**

```bash
pnpm add "git+https://github.com/LaiQiInfoTech/uclient.git#<commit>&path:/uclient-js"
```

**Java 与 Spring：**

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

Java 版本与 Spring Boot BOM 见 [gradle.properties](gradle.properties)，需与消费方运行时一致。`<commit>` 请填写完整提交 hash，git 依赖不跟随上游分支。

### 第一个请求

**Node：**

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

**Java：**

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

**浏览器：**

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

安装、Spring 配置、令牌校验与错误处理见 [快速开始](docs/getting-started.md)。按用途查找接口、示例和操作步骤，请打开 [服务目录](https://docs.userver.laiqi.club/services.html)。

## Services

| 服务 | SDK 资源入口 | 功能 |
| --- | --- | --- |
| 用户与身份认证 | Node `user`；Java `users()`，`loginBy*`；JS `connectUserverAuth` | 密码、验证码、Token、Basic、微信、QQ 与站点 accessToken 登录，创建用户，读取用户信息与权限，更新站点用户角色；Java 查询静音通知账户；浏览器登录态、回调与会话交接 |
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

## Documentation

| 文档 | 内容 |
| --- | --- |
| [快速开始](https://docs.userver.laiqi.club/getting-started.html) | 站点准备、各运行时安装、Spring 配置、第一个请求、令牌校验、结果与错误 |
| [服务目录](https://docs.userver.laiqi.club/services.html) | 按服务查找接入条件、接口、SDK 示例与验证方法 |
| [Node SDK](https://docs.userver.laiqi.club/node.html) | `@laiqi/uclient` 配置、完整资源 API、回调与开发命令 |
| [浏览器与 UniApp SDK](https://docs.userver.laiqi.club/browser.html) | `@laiqi/uclient-js` 登录态、请求拦截、通知绑定、设备身份、实时主题与二维码 |
| [Java 服务端入口](uclient-core/src/main/java/cn/firco/uclient/Userver.java) | `Userver` 门面与全部操作入口 |
| [Spring 自动配置](uclient-spring/src/main/java/cn/firco/uclient/spring/UserverSpringAutoConfiguration.java) | 访问控制注解、参数解析、站点缓存、回调路由与内容日志过滤 |

## Development

```bash
# 文档站
pnpm install
pnpm docs:build

# Node 服务端与浏览器包
pnpm --dir uclient-node verify
pnpm --dir uclient-js verify

# Java 与 Spring
./gradlew build
```

Java 构建需要 Spring Boot BOM 与 `base` 子模块。克隆后执行 `git submodule update --init --recursive` 即可构建。

## Contributing

欢迎提交 Issue 与 Pull Request。开始前请阅读 [Contributing Guide](CONTRIBUTING.md)；安全问题请按 [Security Policy](SECURITY.md) 私下报告，不要直接公开披露。

## License

本项目基于 [MIT License](LICENSE) 开源。
