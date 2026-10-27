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

### Shared text generation (opt-in)

`userver.ai.generateText({ accessId, prompt, maxOutputTokens })` calls the site's `/ai/text` endpoint. The server must enable `userver.ai.enabled`; website credentials and site membership are required. The result includes output text, model, request ID and upstream token usage (nullable). `billingStatus: "NOT_SETTLED"` means usage is reported without wallet settlement. This endpoint does not yet enforce a monetary budget.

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

## Results

Every call resolves to `Result<T>` and never throws for transport or business failures. Invalid configuration throws.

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
| `website.id` | yes | Site id used in `/apiw/w/{id}` |
| `website.uuid` | yes | Sent as `Website-Uuid` |
| `website.secret` | yes | Sent as `Website-Secret` |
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
| `notification` | `send`, `bind`, `disable`, `inbox`, `unread`, `readAll`, `read` |
| `thread` | `getSubscription`, `list`, `listByStatus`, `listMessagesByStatus`, `listSections`, `createSection`, `updateSection`, `create`, `createDirect`, `listDirectInbox`, `markRead`, `close`, `get`, `update`, `listMessages`, `createMessage`, `setLike`, `updateMessageStatus`, `listAiteUsers`, `listDirectMessages`, `markReadThrough` |
| `payment` | `create`, `cancel`, `getResult`, `refund`, `getRefund`, `manualRefund`, `createSystemPayment`, `buildPayUrl` |
| `wallet` | `get`, `listTransactions`, `createUserTransferRequest`, `transferUserRequestIfSufficient`, `createCashout`, `listCashouts` |
| `rss` | `listSources`, `listArticles`, `getArticle` |
| `agent` | `create`, `list`, `authorize`, `revoke`, `authenticate` |
| `eventLog` / `httpContentLog` / `tracking` | `create` / `create` / `track` |
| `callback` | `authenticate` |
| `admin` | `saveWebsite`, `getWebsite`, `getWebsiteBySecret`, `getStats` |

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

```bash
pnpm typecheck
pnpm test
pnpm build
pnpm verify
```

Tests start a real local HTTP server and assert every endpoint's method, path, query and body, plus upload, result semantics and token verification.
