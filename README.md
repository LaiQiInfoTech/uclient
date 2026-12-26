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

四个包处于同一提交中，Node 侧通过 pnpm 的 `&path:` 选择子目录，Java 侧通过 Gradle 复合构建引入源码。Node 包当前通过 GitHub 分发，未发布到 npm registry；Java 与 Spring 模块同样通过源码构建，未发布到 Maven 仓库。Java 模块通过本仓库的 `base` 子模块构建，构建要求见 [构建](#构建)。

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

浏览器端登录态按站点隔离保存，accessToken 只保存在网站域的 `userver:{websiteId}:access_token`。

### 5. 校验站点用户令牌

Node 服务端：

```ts
import { verifyAccessToken, authorizeAccess, userverTokenAudience, Role } from '@laiqi/uclient'

const auth = verifyAccessToken(token, {
  secret: websiteUserTokenSecret,
  audience: userverTokenAudience(websiteUuid),
})
if (authorizeAccess(auth, Role.USER) !== 'PASS') throw new Error('unauthorized')
```

Java 服务端：

```java
AccessAuth auth = userver.authenticate("Bearer " + accessToken, Role.USER);
Result<UserverUserInfo> user = userver.getUserInfo(auth);
```

Spring 控制器：

```java
@GetMapping("/api/me")
public UserverUserInfo me(
        @UserverWebsiteUserAccessControl(site = "demo", role = Role.USER) AccessAuth auth) {
    return userver.getUserInfo(auth).orThrow(UserverException::new);
}
```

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

## 服务示例

以下 Node 示例使用已初始化的 `userver` 实例；Java 示例省略 import，同样使用已初始化的 `userver` 实例。

### 用户与身份认证

Node：

```ts
const login = await userver.user.loginByPassword('alice', 'secret')
if (login.isf) throw new Error(login.msg)
const accessId = login.data.user.accessId

const created = await userver.user.createUser({
  username: 'bob',
  password: 'secret',
  nickname: 'Bob',
  email: 'bob@example.com',
})
if (created.isf) throw new Error(created.msg)

const info = await userver.user.getUserInfo(accessId)
const byName = await userver.user.getUserByUsername('alice')
const authorized = await userver.user.authorize(accessId)
await userver.user.updateUserRoles(accessId, ['USER'])
```

Java：

```java
Result<UserverLoginData> login = userver.loginByPassword("alice", "secret");
if (login.isFailed()) throw new IllegalStateException(login.getMessage());
String accessId = login.getData().getUser().getAccessId();

CreateUserverUser create = new CreateUserverUser();
create.setUsername("bob");
create.setPassword("secret");
create.setNickname("Bob");
create.setEmail("bob@example.com");
userver.createUser(create);

Result<UserverUserInfo> info = userver.getUserByUsername("alice");
Result<UserverAuthorization> authorized = userver.authorize(
        userver.authenticate("Bearer " + accessToken, Role.USER));
userver.updateUserRoles(accessId, Set.of(Role.USER));
userver.listMutedNotificationAccounts(List.of(accessId));
```

### 站点 API Key

Node：

```ts
const keys = await userver.key.list()
const created = await userver.key.create({ name: 'server', maxPoints: 100 })
if (created.isf) throw new Error(created.msg)
const rotated = await userver.key.rotate(created.data.uuid)
if (rotated.isf) throw new Error(rotated.msg)
await userver.key.revoke(rotated.data.uuid)
```

Java：

```java
Result<List<UserverApiKey>> keys = userver.keys().list();
Result<UserverApiKey> created = userver.keys().create(new CreateApiKeyDto("server", new BigDecimal("100")));
Result<UserverApiKey> rotated = userver.keys().rotate(created.getData().uuid());
userver.keys().revoke(rotated.getData().uuid());
```

### 文件

Node：

```ts
const uploaded = await userver.file.upload(imageBytes, {
  accessId,
  mimeType: 'image/png',
  originalFilename: 'cat.png',
})
if (uploaded.isf) throw new Error(uploaded.msg)

const resolved = await userver.file.resolve(accessId, [uploaded.data.id])
await userver.file.delete(uploaded.data.id, uploaded.data.url)
```

Java：

```java
UserverFileUploader uploader = new UserverFileUploader(userver);
UploadedFile uploaded = uploader.upload(Path.of("cat.png"), "image/png", "cat.png", Files.size(Path.of("cat.png")));
Result<List<UserverFileData>> resolved = userver.resolveFiles(accessId, List.of(uploaded.fileId()));
uploader.delete(uploaded);
```

### 邮件与邮箱

Node：

```ts
await userver.mail.send({
  to: ['owner@example.com'],
  subject: 'New message',
  content: '...',
})

const mailboxes = await userver.mailbox.list()
const mailbox = await userver.mailbox.save({
  name: 'Support',
  emailAddress: 'support@example.com',
  username: 'support@example.com',
  password: 'secret',
  smtpHost: 'smtp.example.com',
  smtpPort: 465,
  smtpSsl: true,
  imapHost: 'imap.example.com',
  imapPort: 993,
  imapSsl: true,
})
if (mailbox.isf) throw new Error(mailbox.msg)
await userver.mailbox.testSmtp(mailbox.data.id)
await userver.mailbox.testImap(mailbox.data.id)
await userver.mailbox.sync(mailbox.data.id)
const mails = await userver.mailbox.listMail(mailbox.data.id, 20)
const authorization = await userver.mailbox.startMicrosoftAuthorization(mailbox.data.id)
await userver.mailbox.completeMicrosoftAuthorization(mailbox.data.id)
await userver.mailbox.clearMicrosoftAuthorization(mailbox.data.id)
await userver.mailbox.delete(mailbox.data.id)
```

Java：

```java
userver.sendMail(new PostEmailData("New message", "...", "owner@example.com"));
userver.sendPersonalMail(accessId, new PostEmailData("New message", "...", "owner@example.com"));

SaveMailbox mailbox = new SaveMailbox();
mailbox.setName("Support");
mailbox.setEmailAddress("support@example.com");
mailbox.setUsername("support@example.com");
mailbox.setPassword("secret");
mailbox.setSmtpHost("smtp.example.com");
mailbox.setSmtpPort(465);
mailbox.setSmtpSsl(true);
mailbox.setImapHost("imap.example.com");
mailbox.setImapPort(993);
mailbox.setImapSsl(true);
Result<UserverMailboxData> saved = userver.saveMailbox(mailbox);
Long mailboxId = saved.getData().getId();
userver.testMailboxSmtp(mailboxId);
userver.testMailboxImap(mailboxId);
userver.syncMailbox(mailboxId);
userver.listMailboxMail(mailboxId, 20);
userver.startMailboxMicrosoftAuthorization(mailboxId);
userver.completeMailboxMicrosoftAuthorization(mailboxId);
userver.clearMailboxMicrosoftAuthorization(mailboxId);
userver.deleteMailbox(mailboxId);
```

### 通知中心

Node：

```ts
const sent = await userver.notification.send({
  channel: 'site',
  accessId,
  eventId: crypto.randomUUID(),
  title: 'Order paid',
  body: '订单已支付',
  url: '/orders/1001',
})
await userver.notification.bind(accessId, {
  application: 'demo',
  installation: 'install-1',
  token: 'push-token',
  enabled: true,
  channels: ['site'],
})
const unread = await userver.notification.unread(accessId, 'site')
const inbox = await userver.notification.inbox(accessId, 'site', 0, 20)
if (!inbox.isf && inbox.data[0]) {
  await userver.notification.read(accessId, 'site', inbox.data[0].id)
}
await userver.notification.readAll(accessId, 'site')
await userver.notification.disable(accessId, 'demo', 'install-1')
```

Java：

```java
Result<UUID> sent = userver.sendNotification(new SendNotification(
        "site", accessId, UUID.randomUUID().toString(), "Order paid", "订单已支付", "/orders/1001"));
userver.bindNotificationDevice(accessId, new RegisterNotificationDevice(
        "demo", "install-1", "push-token", true, Set.of("site")));
Uinbox inbox = userver.inbox(accessId, "site");
long unread = inbox.unread();
List<UserverNotification> notifications = inbox.list(0, 20);
if (!notifications.isEmpty()) inbox.read(notifications.get(0).id());
inbox.readAll();
userver.disableNotificationDevice(accessId, "demo", "install-1");
```

### 讨论主题与私聊

Node：

```ts
const thread = await userver.thread.create({
  title: 'Hello',
  content: 'First message',
  accessId,
  status: 'NORMAL',
  idempotencyKey: crypto.randomUUID(),
})
if (thread.isf) throw new Error(thread.msg)

const reply = await userver.thread.createMessage(thread.data.uuid, {
  content: 'Reply',
  accessId,
  idempotencyKey: crypto.randomUUID(),
})
if (reply.isf) throw new Error(reply.msg)
const messages = await userver.thread.listMessages(thread.data.uuid, {
  viewerAccessId: accessId,
  page: 0,
  size: 20,
})
await userver.thread.setLike(thread.data.uuid, reply.data.uuid, accessId, true)

const direct = await userver.thread.createDirect({
  title: '私聊',
  content: '你好',
  creatorAccessId: accessId,
  memberAccessIds: [accessId, otherAccessId],
  idempotencyKey: crypto.randomUUID(),
})
if (direct.isf) throw new Error(direct.msg)
const inbox = await userver.thread.listDirectInbox(accessId)
const history = await userver.thread.listDirectMessages(direct.data.uuid, accessId, { limit: 50 })
const directMessage = await userver.thread.createMessage(direct.data.uuid, {
  content: '你好',
  accessId,
  idempotencyKey: crypto.randomUUID(),
})
if (directMessage.isf) throw new Error(directMessage.msg)
await userver.thread.markReadThrough(direct.data.uuid, accessId, directMessage.data.uuid)
```

Java：

```java
CreateUThread create = new CreateUThread();
create.setTitle("Hello");
create.setContent("First message");
create.setAccessId(accessId);
create.setStatus(Status.NORMAL);
create.setIdempotencyKey(UUID.randomUUID().toString());
Uthread thread = userver.createUthread(create);

CreateUThreadMessage reply = new CreateUThreadMessage();
reply.setContent("Reply");
reply.setAccessId(accessId);
reply.setIdempotencyKey(UUID.randomUUID().toString());
UthreadMessage message = thread.reply(reply);
message.setLiked(accessId, true);
UThreadMessagePage messages = thread.messages(accessId, 0, 20);

CreateDirectUThread direct = new CreateDirectUThread();
direct.setTitle("私聊");
direct.setContent("你好");
direct.setCreatorAccessId(accessId);
direct.setMemberAccessIds(List.of(accessId, otherAccessId));
direct.setIdempotencyKey(UUID.randomUUID().toString());
UThreadData directThread = userver.threads().createDirectUThread(direct).orThrow(UserverException::new);
var inbox = userver.threads().listDirectUThreadInbox(accessId).orThrow(UserverException::new);
var history = userver.threads().listDirectUThreadMessages(
        directThread.getUuid(), accessId, null, 50).orThrow(UserverException::new);
CreateUThreadMessage directMessage = new CreateUThreadMessage();
directMessage.setContent("你好");
directMessage.setAccessId(accessId);
directMessage.setIdempotencyKey(UUID.randomUUID().toString());
UThreadMessageData directMessageData = userver.threads()
        .createUThreadMessage(directThread.getUuid(), directMessage)
        .orThrow(UserverException::new);
userver.threads().markUThreadReadThrough(
        directThread.getUuid(), accessId, directMessageData.getUuid()).orThrow(UserverException::new);
```

### 支付与退款

Node：

```ts
const payment = await userver.payment.create({
  orderId: 'order-1001',
  goodsId: 'vip',
  goodsName: 'VIP',
  amount: 99,
  userAccessId: accessId,
  returnUrl: 'https://site.example.com/orders/1001',
})
if (payment.isf) throw new Error(payment.msg)
const payUrl = userver.payment.buildPayUrl(payment.data.uuid)
const paymentResult = await userver.payment.getResult(payment.data.uuid)

const refund = await userver.payment.refund({
  requestId: crypto.randomUUID(),
  paymentUuid: payment.data.uuid,
  refundAmount: 99,
  refundReason: '用户申请退款',
})
if (refund.isf) throw new Error(refund.msg)
const refundResult = await userver.payment.getRefund(refund.data.requestId)
await userver.payment.manualRefund(refund.data.requestId, {
  channel: 'ALIPAY',
  transactionId: 'tx-1',
  recipient: 'alice',
  fundingAccount: 'alipay-account',
  evidence: 'https://site.example.com/evidence/1.png',
  paidAt: new Date().toISOString(),
  operator: 'admin',
})
await userver.payment.cancel(payment.data.uuid)
```

Java：

```java
CreatePayment create = new CreatePayment(
        "order-1001", accessId, "vip", "VIP",
        "https://site.example.com/orders/1001", new BigDecimal("99"), null, null);
Result<UserverWebsitePayment> payment = userver.createPayment(create);
String payUrl = userver.buildPayUrl(payment.getData().getUuid());
Result<UserverWebsitePayment> paymentResult = userver.getPaymentResult(payment.getData().getUuid());

Result<UserverRefund> refund = userver.refundPayment(
        new CreateRefund(payment.getData().getUuid(), new BigDecimal("99"), "用户申请退款"));
Result<UserverRefund> refundResult = userver.getRefund(refund.getData().requestId());
userver.manualRefund(refund.getData().requestId(), new ManualRefundEvidence(
        ManualRefundEvidence.Channel.ALIPAY, "tx-1", "alice", "alipay-account",
        "https://site.example.com/evidence/1.png", OffsetDateTime.now(), "admin"));
userver.cancelPayment(payment.getData().getUuid());
```

### 钱包

Node：

```ts
const wallet = await userver.wallet.get()
const transactions = await userver.wallet.listTransactions(0, 20)
const request = await userver.wallet.createUserTransferRequest({
  userAccessId: accessId,
  amount: 10,
  requestId: crypto.randomUUID(),
  title: '退款到余额',
  description: '订单退款',
})
if (request.isf) throw new Error(request.msg)
const transferred = await userver.wallet.transferUserRequestIfSufficient(request.data.uuid)
const cashout = await userver.wallet.createCashout({
  amount: 100,
  receiveType: 'ALIPAY',
  remark: '结算',
})
const cashouts = await userver.wallet.listCashouts(0, 20)
```

Java：

```java
Result<UserverWallet> wallet = userver.wallet().get();
Result<UserverWalletTransactionPage> transactions = userver.wallet().listTransactions(0L, 20);

CreateWebsiteUserTransferRequest request = new CreateWebsiteUserTransferRequest();
request.setUserAccessId(accessId);
request.setAmount(new BigDecimal("10"));
request.setRequestId(UUID.randomUUID().toString());
request.setTitle("退款到余额");
request.setDescription("订单退款");
Result<UserverWalletTransferRequest> created = userver.createWebsiteUserTransferRequest(request);
Result<UserverWalletTransferRequest> transferred =
        userver.transferWebsiteUserRequestIfSufficient(created.getData().getUuid());

CreateWebsiteCashout cashout = new CreateWebsiteCashout();
cashout.setAmount(new BigDecimal("100"));
cashout.setReceiveType(UserReceiveType.ALIPAY);
cashout.setRemark("结算");
userver.wallet().createCashout(cashout);
userver.wallet().listCashouts(0L, 20);
```

### AI

Java 服务端提供六类能力的连接、模型、生成、查询、取消、完成监听与用量查询：

```java
Result<UserverAiConnection> connection = userver.ai().text().connection();
Result<List<AiModel>> models = userver.ai().image().models();
Result<UserverAiUsage> usage = userver.ai().text().usageThisMonth();

Result<AiGeneration> generated = userver.ai().image().generate(
        new AiGenerationRequest("flux-pro", Map.of("prompt", "a cat")));
String generationId = generated.getData().id();
Result<AiGeneration> status = userver.ai().image().getGeneration(generationId);

try (AutoCloseable listener = userver.ai().image().listen(generation -> handle(generation))) {
    userver.ai().image().generate(
            new AiGenerationRequest("flux-pro", Map.of("prompt", "a cat"), true));
}
userver.ai().image().cancelGeneration(generationId);

userver.ai().video().generate("video-model", "a cat running", 1280, 720, 5);
userver.ai().speech().generate("tts-model", "你好", "voice-id");
userver.ai().speech().clone("clone-model", "sample.wav", audioBytes);
userver.ai().search().generate("search-model", "Userver", 5);
```

Node 提供站点 AI 算力账户、转移、用户策略与充值订单：

```ts
const credit = await userver.ai.getCredit()
const plans = await userver.ai.listCreditPlans()
if (plans.isf) throw new Error(plans.msg)
const order = await userver.ai.createCreditOrder(plans.data[0].uuid)
if (order.isf) throw new Error(order.msg)
await userver.ai.payCreditOrder(order.data.uuid)
await userver.ai.transfer({ userId: 1, amount: 10, remark: '活动奖励' })
const policy = await userver.ai.getPolicy()
await userver.ai.updatePolicy({ userId: null, dailyKeyLimit: 100, monthlyKeyLimit: 1000 })
```

### 文章

Node：

```ts
const category = await userver.article.saveCategory(null, {
  title: '产品文档',
  parentUuid: null,
  sortOrder: 0,
})
if (category.isf) throw new Error(category.msg)

const article = await userver.article.save(null, {
  title: '开始使用',
  markdown: '## 第一步\n欢迎使用我们的服务。',
  categoryUuid: category.data.uuid,
  visibility: 'PUBLIC',
  publication: 'PUBLISHED',
  sortOrder: 0,
})
if (article.isf) throw new Error(article.msg)
console.log(article.data.readingUrl)

const workspace = await userver.article.list()
await userver.article.delete(article.data.uuid)
await userver.article.deleteCategory(category.data.uuid)
```

Java：

```java
Result<ArticleCategoryView> category = userver.article().saveCategory(
        null, new ArticleCategoryInput("产品文档", null, 0));
Result<ArticleView> article = userver.article().save(null, new ArticleInput(
        "开始使用", "## 第一步\n欢迎使用我们的服务。", category.getData().uuid(),
        ArticleVisibility.PUBLIC, ArticlePublication.PUBLISHED, null, 0));
System.out.println(article.getData().readingUrl());
Result<ArticleWorkspace> workspace = userver.article().list();
userver.article().delete(article.getData().uuid());
userver.article().deleteCategory(category.getData().uuid());
```

### 问答

Node：

```ts
const question = await userver.question.create('如何接入 Userver？')
if (question.isf) throw new Error(question.msg)
console.log(question.data.answerUrl)
const answered = await userver.question.answer(question.data.uuid, '阅读 uclient README。')
const detail = await userver.question.get(question.data.uuid)
```

Java：

```java
Result<QuestionView> question = userver.question().create("如何接入 Userver？");
System.out.println(question.getData().answerUrl());
Result<QuestionView> answered = userver.question().answer(question.getData().uuid(), "阅读 uclient README。");
Result<QuestionView> detail = userver.question().get(question.getData().uuid());
```

### 内容审核

Node：

```ts
const checked = await userver.moderation.check('TEXT', ['hello'])
const jobId = await userver.moderation.push('TEXT', ['hello'], 'post-1')
const stop = userver.moderation.listen('MEDIUM', {
  onViolation(event, item) {
    console.log('violation', event.businessId, item)
  },
  onPass(event, item) {},
  onFailure(event, item) {},
})
```

Java：

```java
Result<List<ModerationResult>> checked = userver.moderation().check(
        ModerationKind.TEXT, List.of("hello"));
Result<UUID> jobId = userver.moderation().push(
        ModerationKind.TEXT, List.of("hello"), "post-1");
AutoCloseable listener = userver.moderation().listen(
        ModerationRisk.MEDIUM,
        (event, item) -> handleViolation(event, item),
        (event, item) -> {},
        (event, item) -> {});
```

### RSS

Node：

```ts
const sources = await userver.rss.listSources(20)
const articles = await userver.rss.listArticles({ sourceId: sources.data?.[0]?.id, limit: 20 })
const detail = await userver.rss.getArticle({
  articleUuid: articles.data?.[0]?.uuid,
  format: 'markdown',
})
```

Java：

```java
Result<List<UserverRssSourceData>> sources = userver.listRssSources(20);
Result<List<UserverRssArticleSummaryData>> articles = userver.listRssArticles(
        sources.getData().get(0).id(), null, OffsetDateTime.now().minusDays(7), 20);
Result<UserverRssArticleDetailData> detail = userver.getRssArticleDetail(
        null, articles.getData().get(0).uuid(), "markdown");
```

### Agent

Node：

```ts
const created = await userver.agent.create(accessId, {
  name: 'assistant',
  permission: 'READ_ONLY',
})
if (created.isf) throw new Error(created.msg)
const agents = await userver.agent.list(accessId)
const authorized = await userver.agent.authorize(accessId, created.data.agent.uuid, {
  permission: 'READ_WRITE',
})
const identity = await userver.agent.authenticate(`Bearer ${created.data.secret}`)
await userver.agent.revoke(accessId, created.data.agent.uuid)
```

Java：

```java
Result<CreatedUserAgent> created = userver.agents().create(
        accessId, new CreateUserAgent("assistant", AgentPermission.READ_ONLY));
Result<List<UserAgentData>> agents = userver.agents().list(accessId);
Result<CreatedUserAgent> authorized = userver.agents().authorize(
        accessId, created.getData().agent().uuid(),
        new AuthorizeUserAgent(AgentPermission.READ_WRITE));
Result<UserAgentIdentity> identity = userver.agents().authenticate(
        "Bearer " + created.getData().secret());
userver.agents().revoke(accessId, created.getData().agent().uuid());
```

### 短链

Node：

```ts
const shortLink = await userver.shortLink.create('https://site.example.com/orders/1001')
if (shortLink.isf) throw new Error(shortLink.msg)
console.log(shortLink.data.shortUrl)
```

Java：

```java
Result<ShortLinkView> shortLink = userver.shortLinks().create("https://site.example.com/orders/1001");
System.out.println(shortLink.getData().shortUrl());
```

### 日志与追踪

Node：

```ts
await userver.eventLog.create({ title: 'order-created', logs: ['order=1001'] })
await userver.httpContentLog.create({
  method: 'POST',
  path: '/api/orders',
  responseStatus: 200,
  durationMillis: 12,
})
await userver.tracking.track('order.created')
```

Java：

```java
userver.createEventLog(new CreateEventLog("order-created", List.of("order=1001")));
CreateHttpContentLog log = new CreateHttpContentLog();
log.setMethod("POST");
log.setPath("/api/orders");
log.setResponseStatus(200);
log.setDurationMillis(12L);
userver.httpContentLogs().create(log);
userver.track("order.created");
```

### 回调与实时事件

Node 使用 `userver.on(type, listener)` 注册站点事件监听器，返回取消注册函数。HTTP 回调模式把 `POST /userver/callback/{type}` 接到 `userver.callback.handle(type, request)`；第一个监听器注册时 SDK 建立共享 WebSocket，断线自动重连，取消最后一个监听器后释放连接。事件可能重投，处理逻辑须按事件 ID 或业务标识幂等。

```ts
const stop = userver.on<{ orderId: string; paymentStatus: string }>('payment', async (notify, eventId) => {
  await orders.markPaid(notify.orderId, eventId)
})

const response = await userver.callback.handle('payment', request)
```

Java 通过 `UserverCallbackContributor` 为站点注册回调，Spring 自动暴露回调路由并校验站点凭据：

```java
@Bean
UserverCallbackContributor userverCallbacks(OrderService orders) {
    return UserverCallbackContributor.forSite("demo", callbacks -> {
        callbacks.payment(notify -> {
            orders.markPaid(notify.getOrderId());
            return Result.success();
        });
        callbacks.refund(refund -> Result.success());
        callbacks.userUpdate(update -> Result.success());
        callbacks.thread(thread -> Result.success());
        callbacks.mail(mail -> Result.success());
        callbacks.walletTransfer(request -> Result.success());
        callbacks.event("order-shipped", OrderShipped.class, event -> Result.success());
    });
}
```

内容审核与 AI 生成完成监听器分别由 `moderation().listen(...)`、`ai().<capability>().listen(...)` 注册；浏览器实时主题监听使用 `@laiqi/uclient-js/thread` 的 `UserverThreadClient`，Agent 读取使用 `@laiqi/uclient-js/agent` 的 `UserverAgentClient`。

### 二维码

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

### 站点管理

Node：

```ts
const admin = new Userver({ baseUrl: 'https://userver.example.com' })
const website = await admin.admin.saveWebsite(
  `Bearer ${platformApiKey}`,
  {
    key: 'demo',
    title: 'Demo',
    domain: 'demo.example.com',
    callbackPathPrefix: '/api/demo/userver/callback',
  },
  creatorAccessId,
)
const detail = await admin.admin.getWebsite(`Bearer ${platformApiKey}`, website.data.id)
const stats = await admin.admin.getStats(`Bearer ${platformApiKey}`)
```

Java：

```java
var admin = new UserverAdminApiClient(config);
SaveWebsiteDto website = new SaveWebsiteDto();
website.setKey("demo");
website.setTitle("Demo");
website.setDomain("demo.example.com");
website.setCallbackPathPrefix("/api/demo/userver/callback");
IResponse<WebsiteData> saved = admin.saveWebsite("Bearer " + platformApiKey, website, creatorAccessId);
IResponse<WebsiteData> detail = admin.getWebsite("Bearer " + platformApiKey, saved.getData().getId());
IResponse<UserverStatsData> stats = admin.getStats("Bearer " + platformApiKey);
```

## 构建

```bash
# Node 服务端与浏览器包
pnpm --dir uclient-node verify
pnpm --dir uclient-js verify

# Java 与 Spring
./gradlew build
```

Java 构建需要 Spring Boot BOM 与 `base` 子模块。克隆后执行 `git submodule update --init --recursive` 即可构建。

## 相关文档

- [Node SDK](uclient-node/README.md)
- [浏览器与 UniApp SDK](uclient-js/README.md)
- [Java 服务端 SDK 入口](uclient-core/src/main/java/cn/firco/uclient/Userver.java)
- [Spring 自动配置](uclient-spring/src/main/java/cn/firco/uclient/spring/UserverSpringAutoConfiguration.java)
- [API Key 与站点鉴权约定](uclient-core/src/main/java/cn/firco/uclient/authorizer/AccessTokenCodec.java)
