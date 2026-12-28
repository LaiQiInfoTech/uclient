---
description: 在 Userver 连接邮箱并验证 SMTP 和 IMAP，发送业务邮件、同步收件箱并核对发件记录。
---

# 邮箱客户端

控制台的 **邮箱客户端** 支持维护邮箱账号、查看收件箱和发件记录。服务端可发送业务邮件、校验 SMTP 与 IMAP 联通性，并同步收件箱。

先按 [快速开始](/getting-started) 初始化服务端 SDK。下文用 `userver` 表示已初始化的客户端。 添加邮箱前，从邮件提供方取得 SMTP 和 IMAP 地址、端口、加密设置及授权凭据。

## 配置邮箱并验证收发

### Node

```ts
const mailbox = await userver.mailbox.save({
  name: 'Support',
  emailAddress: 'support@example.com',
  username: 'support@example.com',
  password: process.env.MAILBOX_PASSWORD!,
  smtpHost: 'smtp.example.com',
  smtpPort: 465,
  smtpSsl: true,
  imapHost: 'imap.example.com',
  imapPort: 993,
  imapSsl: true,
})
if (mailbox.isf || !mailbox.data) throw new Error(mailbox.msg)
const smtp = await userver.mailbox.testSmtp(mailbox.data.id)
if (smtp.isf) throw new Error(smtp.msg)
const imap = await userver.mailbox.testImap(mailbox.data.id)
if (imap.isf) throw new Error(imap.msg)
const synced = await userver.mailbox.sync(mailbox.data.id)
if (synced.isf) throw new Error(synced.msg)
const mails = await userver.mailbox.listMail(mailbox.data.id, 20)
if (mails.isf) throw new Error(mails.msg)


### Java

```java
SaveMailbox mailbox = new SaveMailbox();
mailbox.setName("Support");
mailbox.setEmailAddress("support@example.com");
mailbox.setUsername("support@example.com");
mailbox.setPassword(System.getenv("MAILBOX_PASSWORD"));
mailbox.setSmtpHost("smtp.example.com");
mailbox.setSmtpPort(465);
mailbox.setSmtpSsl(true);
mailbox.setImapHost("imap.example.com");
mailbox.setImapPort(993);
mailbox.setImapSsl(true);
Result<UserverMailboxData> saved = userver.saveMailbox(mailbox);
if (saved.isFailed()) throw new IllegalStateException(saved.getMessage());
Long mailboxId = saved.getData().getId();
userver.testMailboxSmtp(mailboxId);
userver.testMailboxImap(mailboxId);
userver.syncMailbox(mailboxId);
userver.listMailboxMail(mailboxId, 20);


先保存账号并取得 `id`，再使用 `testSmtp` 验证发信、`testImap` 验证读信。测试通过后，使用 `sync` 拉取邮件并用 `listMail` 验证结果。保存外部邮箱配置时，把示例地址替换为自己的邮件服务器。

## 发送站点邮件

```ts
const sent = await userver.mail.send({
  to: ['owner@example.com'],
  subject: '订单已支付',
  content: '您的订单已经支付成功。',
})
if (sent.isf) throw new Error(sent.msg)


Java 使用 `userver.sendMail(new PostEmailData(subject, content, address))`。发送前在控制台确认站点发件配置，之后可在发件记录中检查结果。

## 授权 Microsoft 邮箱

Node 使用 `userver.mailbox.startMicrosoftAuthorization(mailboxId)` 获取 `authorizationUrl`。在浏览器用 `expectedMailbox` 对应的 Microsoft 账户完成授权，再调用 `completeMicrosoftAuthorization`，使用 `getMicrosoftAuthorization` 查询状态。Java 使用 `startMailboxMicrosoftAuthorization` 和 `completeMailboxMicrosoftAuthorization` 执行相同步骤。连接失败时，检查邮箱地址、授权状态、加密协议和对应端口。
