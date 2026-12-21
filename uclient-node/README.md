# @laiqi/uclient

Node SDK for Userver site APIs. Mirrors the Java `uclient-core` `Userver` facade: website credentials, `/apiw/w/{id}` endpoints, `{ code, msg, data, isf }` results.

- Runtime: Node >= 22 (native `fetch`, `Blob`, `AbortSignal`)
- Package: ESM, TypeScript declarations, no runtime dependencies
- Server API source of truth: `src/main/java/dev/w0fv1/userver/apiw`

## Install

The package lives in `uclient-node` of the `uclient` repository, so `&path:` selects it; the repository is private and reachable over SSH:

```bash
pnpm add "git+ssh://git@github.com:LaiQiInfoTech/uclient.git#<commit>&path:/uclient-node"
```

`dist/` is not committed, so pnpm builds the package through `prepack` and the consumer must allow its build scripts:

```yaml
# pnpm-workspace.yaml
onlyBuiltDependencies:
  - "@laiqi/uclient"
```

Pin `<commit>` to a full hash: a git dependency never follows upstream branches.

Workspace path:

```json
{ "dependencies": { "@laiqi/uclient": "file:app/uclient/uclient-node" } }
```

## Quick start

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

await userver.thread.create({
  title: 'Hello',
  content: 'First message',
  accessId: login.data.user.accessId,
  status: 'NORMAL',
  idempotencyKey: crypto.randomUUID(),
})

await userver.mail.send({ to: ['owner@example.com'], subject: 'New message', content: '...' })
```

## Public QR codes

The public QR endpoint uses `baseUrl` and works without website credentials. The SDK requests A2 by default. The server uses an opaque background unless you request transparency.

```ts
const userver = new Userver({ baseUrl: 'https://userver.example.com' })
const imageUrl = userver.qrCodeUrl('Hello', { style: 'a2', background: 'transparent' })
const png = await userver.generateQrCode('Hello', { style: 'a1' })
```

`qrCodeUrl` returns a URL for displaying the image. `generateQrCode` returns the PNG as a `Uint8Array` using the configured fetch implementation and timeout. Both methods require non-blank content. The fetch rejects on request failure or a non-PNG response.

## Results

Resource calls returning `Result<T>` resolve transport and business failures through the result envelope. Invalid configuration throws.

```ts
interface Result<T> {
  code: string
  msg: string
  data: T | null
  isf: boolean
}
```

- `isf === false` means success and `data` is present for methods that return data.
- Operation failures keep the Userver code and prefix `msg` with the operation, matching Java `IResponse.requireData`.
- `HTTP_ERROR` covers network, timeout and abort failures; `INVALID_RESPONSE` covers non-envelope responses.

## Config

| Field | Required | Description |
| --- | --- | --- |
| `baseUrl` | yes | Userver origin, no path/query/hash |
| `website.id` | for site APIs | Site id used in `/apiw/w/{id}` |
| `website.uuid` | for site APIs | Site UUID used for callback verification |
| `website.secret` | for site APIs | Site Secret used with UUID as `Authorization: Basic <Base64(UTF-8 UUID:Secret)>` |
| `timeoutMs` | no | Per-request timeout, default `30000` |
| `fetch` | no | Custom fetch implementation |
| `apiwUrl` / `apimUrl` | no | Override derived API roots |

## API

| Resource | Methods |
| --- | --- |
| `user` | `getUserInfo`, `listUserInfo`, `authorize`, `login`, `loginByPassword`, `loginByToken`, `loginByWebsiteAccessToken`, `loginByCode`, `loginById`, `loginByWechat`, `loginByQq`, `loginByBasicAuthorization`, `createUser`, `getUserByUsername`, `updateUserRoles` |
| `file` | `generateUploadUrl`, `generateWebsiteUploadUrl`, `upload`, `resolve`, `delete` |
| `mail` | `send` |
| `mailbox` | `list`, `save`, `delete`, `sync`, `testSmtp`, `testImap`, `listMail`, `getMicrosoftAuthorization`, `startMicrosoftAuthorization`, `completeMicrosoftAuthorization`, `clearMicrosoftAuthorization` |
| [`notification`](src/types/notification.ts) | `send`, `bind`, `disable`, `inbox`, `unread`, `readAll`, `read` |
| `thread` | `getSubscription`, `list`, `listByStatus`, `listMessagesByStatus`, `listSections`, `createSection`, `updateSection`, `create`, `createDirect`, `listDirectInbox`, `markRead`, `close`, `get`, `update`, `listMessages`, `createMessage`, `setLike`, `updateMessageStatus`, `listAiteUsers`, `listDirectMessages`, `markReadThrough` |
| `payment` | `create`, `cancel`, `getResult`, `refund`, `getRefund`, `manualRefund`, `createSystemPayment`, `buildPayUrl` |
| `wallet` | `get`, `listTransactions`, `createUserTransferRequest`, `transferUserRequestIfSufficient`, `createCashout`, `listCashouts` |
| `rss` | `listSources`, `listArticles`, `getArticle` |
| `agent` | `create`, `list`, `authorize`, `revoke`, `authenticate` |
| `key` | `list`, `create`, `rotate`, `revoke` |
| `eventLog` / `httpContentLog` / `tracking` | `create` / `create` / `track` |
| [`shortLink`](src/types/short-link.ts) | `create` |
| `callback` | `authenticate` |
| `admin` | `saveWebsite`, `getWebsite`, `getStats` |

Pass `creatorAccessId` as the third argument of `admin.saveWebsite` when creating a site with a platform API Key.

`file.upload` creates the upload URL, PUTs the bytes to object storage and returns `UserverFileData`.

## Token verification

Site backends can verify the `Access-Authorization` JWT locally:

```ts
import { verifyAccessToken, authorizeAccess, userverTokenAudience, Role } from '@laiqi/uclient'

const auth = verifyAccessToken(token, {
  secret: websiteUserTokenSecret,
  audience: userverTokenAudience(websiteUuid),
})

if (authorizeAccess(auth, Role.USER) !== 'PASS') throw new Error('unauthorized')
```

## Errors from Userver

Failed responses keep the server code and message, for example `{ code: 'S9Nm!', msg: '获取用户信息失败：没有权限访问', isf: true }`.

## Development

Article and category management is available through `userver.article`. See [ArticleResource](src/resources/article.ts) for UUID-based operations, [article types](src/types/article.ts) for Markdown, publication and visibility fields, and [HTTP tests](tests/article.test.ts) for usage.

```bash
pnpm typecheck
pnpm test
pnpm build
pnpm verify
```

Tests start a real local HTTP server and assert every endpoint's method, path, query and body, plus upload, result semantics and token verification.

Use [userver.question](src/resources/question.ts) to create a question, open its returned `answerUrl` for the recipient, and retrieve the answer by UUID.

讨论主题与回复见 [Uthread](src/uthread.ts)，问题、文章、支付、退款、邮箱、收件箱与文件见 [站点资源对象](src/entities.ts)。

## 站点业务消息

使用 `userver.on(type, listener)` 注册监听器。返回函数用于取消注册。监听器收到业务对象和事件 ID，遇到处理失败时抛出异常。事件可能重投，处理器应按事件 ID 或业务标识保证幂等。

HTTP 模式把 `POST /userver/callback/{type}` 接到 `userver.callback.handle(type, request)`，使用站点已配置的回调路径前缀。适配器接收 Fetch `Request` 并返回 `Response`，在分发前校验站点回调凭据。

第一个监听器注册时，SDK 自动建立一条共享 WebSocket，断线后自动重连。站点选择 HTTP 回调时，连接保持空闲。后台切换投递方式后，服务端对新领取的消息使用新配置，监听器无需重新注册。取消最后一个监听器时 SDK 释放连接。
