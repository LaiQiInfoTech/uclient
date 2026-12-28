# API Key

## 从控制台获取密钥 {#create}

1. 登录 [Userver 控制台](https://next.firco.cn/app/userver/console/website)，选择要接入的站点并打开 **站点 API Key**。尚未创建站点时，先[申请新站点](https://next.firco.cn/app/userver/console/website/new)。
2. 输入密钥名称，点击 **创建 API Key**。把返回的密钥复制到服务端的密钥配置。
3. 接入 HTTP 或 SDK 时，回到[准备接入信息](/getting-started#credentials)配置环境变量并验证。为 Agent 创建的密钥可以直接用于[连接站点 MCP](/agents#mcp)。

控制台列表显示密钥前缀。创建或轮换时请保存新值。更新服务器配置后，再验证站点接口是否可访问。应用服务端使用密钥调用 Userver，日志和浏览器代码里不要包含完整值。

## 密钥归属与权限 {#permissions}

| 归属 | 获取方式 | 使用范围 |
| --- | --- | --- |
| 站点 Key | 在站点控制台创建，或使用站点 API 创建 | 承载站点服务端请求。站点必须开通所调用的服务。AI 算力通常由站点承担 |
| 站点管理员 Key | 在 **API 密钥 → 我的管理员密钥** 中查看，需有当前站点的管理员权限 | 绑定个人管理员身份，用于站点管理和 CLI。失去管理员资格后会停用 |
| 个人委派 Key | 站点服务端用 `POST /apiw/w/{id}/apikey/user/{userId}` 为指定用户签发 | 归属用户并限定在当前站点，可调用站点开放的 AI 能力并使用该用户的算力 |

站点管理员 Key 与个人委派 Key 的权限不同。给业务系统发独立站点 Key，给用户签发个人委派 Key，分别设定算力上限。站点管理接口要求当前站点所属的 Key，个人委派 Key 无法调用这些接口。Userver 用户登录产生的 access token 用于用户身份相关接口。

## 站点接口 {#api}

`/apiw/w/{id}/apikey` 使用数字站点 ID 和当前站点的 Bearer API Key，且站点已开通 API Key 服务。管理轮换和撤销时使用密钥记录的 `uuid`。这个值和站点 UUID 用途不同。

| 方法与路径 | 用途 |
| --- | --- |
| `GET /apiw/w/{id}/apikey` | 读取站点范围内的密钥 |
| `POST /apiw/w/{id}/apikey` | 创建站点 Key |
| `POST /apiw/w/{id}/apikey/user/{userId}` | 为数字用户 ID 创建个人委派 Key |
| `POST /apiw/w/{id}/apikey/{uuid}/rotate` | 轮换该站点的业务 Key，返回新凭据 |
| `DELETE /apiw/w/{id}/apikey/{uuid}` | 撤销该站点的业务 Key |

创建请求可带 `name` 和 `maxPoints`。名称最多 128 个字符，`maxPoints` 为非负算力上限。可选 `externalKey` 是外部系统用于关联的标识，最多 255 个字符。个人委派的创建还受站点配置的每日和每月数量限制。站点 Key 管理接口的轮换和撤销只处理本身可管理的站点 Key。站点用户可用自己的登录态在 `GET /api/w/{id}/apikey` 列出为自己签发的站点委派 Key，并通过 `DELETE /api/w/{id}/apikey/{uuid}` 撤销。

## 验证凭据 {#verify}

```bash
curl --fail-with-body "$USERVER_BASE_URL/apiw/w/$WEBSITE_ID/apikey" \
  -H "Authorization: Bearer $API_KEY" \
  | jq '{code, msg, isf, count: (.data // [] | length)}'
```

响应的 `isf` 为 `false` 表示成功。即使 HTTP 状态为 200，也要检查 `isf`，例如服务未开通时响应会带业务错误。遇到 401 时核对密钥归属、有效状态和数字站点 ID。排查 AI 网关调用时可直接 [验证 AI 连接](/services/ai#connection)。

## SDK 示例 {#sdk}

示例使用 [快速开始](/getting-started) 中已初始化的 `userver`，创建结果的 `key` 应交给密钥存储，后续管理操作使用 `uuid`。

```ts
const keys = await userver.key.list()
if (keys.isf) throw new Error(keys.msg)

const created = await userver.key.create({ name: '订单服务', maxPoints: 100 })
if (created.isf || !created.data) throw new Error(created.msg)
const { uuid, key } = created.data
```

```java
var keys = userver.keys().list().orThrow(UserverException::new);
var created = userver.keys().create(new CreateApiKeyDto("订单服务", new BigDecimal("100")))
        .orThrow(UserverException::new);
String uuid = created.uuid();
String apiKey = created.key();
```

Node 用 `userver.key.createUser(userId, input)` 创建个人委派 Key，Java 用 `userver.keys().createUser(userId, input)`。

轮换会让旧凭据失效。对正在运行的服务，可先创建独立的新 Key，更新服务配置并验证，再撤销旧 Key。主动轮换时，使用尚有效的管理 Key 调用 `rotate`，取回新值后及时更新相关服务。

```ts
const rotated = await userver.key.rotate(uuid)
if (rotated.isf || !rotated.data) throw new Error(rotated.msg)
const { key: replacementKey } = rotated.data
```

```java
var rotated = userver.keys().rotate(uuid).orThrow(UserverException::new);
String replacementKey = rotated.key();
```

需要撤销已停用的业务凭据时，Node 使用 `userver.key.revoke(uuid)`，Java 使用 `userver.keys().revoke(uuid)`。用于鉴权的站点接入 Key 如受保护，会要求走轮换流程。
