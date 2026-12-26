# 服务示例

以下 Node 示例使用已初始化的 `userver` 实例；Java 示例省略 import，同样使用已初始化的 `userver` 实例。

## 用户与身份认证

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

## 站点 API Key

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

## 文件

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

## 邮件与邮箱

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

## 通知中心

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

## 讨论主题与私聊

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

## 支付与退款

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

## 钱包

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

## AI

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

## 文章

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

## 问答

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

## 内容审核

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

## RSS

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

## Agent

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

## 短链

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

## 日志与追踪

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

## 回调与实时事件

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

## 站点管理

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