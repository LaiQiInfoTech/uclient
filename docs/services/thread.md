---
description: 使用 Userver 站点接口创建讨论主题、回复和私聊，按主题与消息 UUID 加载历史、点赞并更新已读位置。
---

# 讨论主题与私聊

站点可以创建主题、回复和分区，也可以为指定成员创建私聊。业务系统保存主题 UUID 和消息 UUID，用于加载历史、处理点赞和更新已读位置。

先按 [快速开始](/getting-started) 初始化服务端 SDK。下文用 `userver` 表示已初始化的客户端。 `accessId` 和 `otherAccessId` 分别是当前用户和对方在同一站点的标识。

## 创建主题、回复与私聊

### Node

```ts
const thread = await userver.thread.create({
  title: 'Hello',
  content: 'First message',
  accessId,
  status: 'NORMAL',
  idempotencyKey: crypto.randomUUID(),
})
if (thread.isf || !thread.data) throw new Error(thread.msg)

const reply = await userver.thread.createMessage(thread.data.uuid, {
  content: 'Reply',
  accessId,
  idempotencyKey: crypto.randomUUID(),
})
if (reply.isf || !reply.data) throw new Error(reply.msg)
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
if (direct.isf || !direct.data) throw new Error(direct.msg)
const inbox = await userver.thread.listDirectInbox(accessId)
const history = await userver.thread.listDirectMessages(direct.data.uuid, accessId, { limit: 50 })
const directMessage = await userver.thread.createMessage(direct.data.uuid, {
  content: '你好',
  accessId,
  idempotencyKey: crypto.randomUUID(),
})
if (directMessage.isf || !directMessage.data) throw new Error(directMessage.msg)
await userver.thread.markReadThrough(direct.data.uuid, accessId, directMessage.data.uuid)


### Java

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


## 分区、阅读和重试

先通过 `listSections` 查询分区。创建主题后，用主题 UUID 查询消息列表。私聊历史与收件箱按成员读取，回填已读位置时使用当前会话的消息 UUID。

创建主题、私聊和消息时，分别为每一次业务操作保存 `idempotencyKey`，遇到超时用同一个值重试。列表缺少记录时，检查当前访问用户是否属于私聊、能否访问对应分区，以及分页参数是否正确。客户端订阅消息变更见 [浏览器与 UniApp](/browser) 和 [回调与实时事件](/services/callback)。
