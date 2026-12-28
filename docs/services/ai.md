---
description: 用站点 API Key 连接 Userver AI 网关，查询模型和输入参数，调用语言大模型、图像、视频、语音和联网搜索，核对调用记录与算力。
---

# AI 网关

在 Userver 站点控制台开通 **AI 网关**，从 [API Key](/services/apikey) 页面创建站点密钥。先按 [快速开始](/getting-started) 准备服务端环境变量 `USERVER_BASE_URL`、`WEBSITE_ID`、`WEBSITE_UUID` 和 `API_KEY`。基础地址不带尾斜杠，`WEBSITE_ID` 是数字 ID，`WEBSITE_UUID` 用于指定网关调用的站点。

## 验证连接 {#connection}

`GET /api/ai/v1/models` 可验证鉴权并获取模型。请求使用 `Authorization: Bearer <API_KEY>` 与 `Website-Uuid`，也可用数字 `Website-Id` 指定站点。

```bash
curl --fail-with-body "$USERVER_BASE_URL/api/ai/v1/models" \
  -H "Authorization: Bearer $API_KEY" \
  -H "Website-Uuid: $WEBSITE_UUID"
```

从响应的 `data` 找到对应能力的模型，使用 `id` 作为请求中的 `model`。`type` 表示能力，`capability` 表示协议，`input_schema` 给出统一生成接口的输入字段。图片、视频、语音和搜索应选择 `pricing_configured` 为 `true` 的模型。

以下 Node 示例使用原生 `fetch`。先将这段初始化代码保存为 `demo.mjs`，再追加需要的功能示例，在已设置环境变量的终端运行 `node demo.mjs`。请求按所选模型的配置结算。Java 示例使用已初始化的 `userver`，示例中的模型标识来自目录或站点配置。

```js
const { USERVER_BASE_URL, WEBSITE_UUID, API_KEY } = process.env
const gateway = USERVER_BASE_URL + '/api/ai/v1'
const headers = { Authorization: 'Bearer ' + API_KEY, 'Website-Uuid': WEBSITE_UUID }

async function readJson(path, body) {
  const response = await fetch(gateway + path, body === undefined
    ? { headers }
    : {
        method: 'POST',
        headers: { ...headers, 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
      })
  const result = await response.json()
  if (!response.ok) {
    throw new Error(result.error?.code ?? result.error?.message ?? String(response.status))
  }
  return result
}

const { data: models } = await readJson('/models')

function modelFor(type, protocol) {
  const model = models.find(item => item.type === type
    && (type === 'TEXT' || item.pricing_configured)
    && (!protocol || item.capability === protocol))
  if (!model) throw new Error('当前没有可用的 ' + (protocol ?? type) + ' 模型')
  return model.id
}
```

Java 可用 `userver.ai().text().connection()` 获取连接地址、当前凭据和 Chat Completions 模型列表。请勿记录返回的 API Key。通过 `userver.ai().text().models()` 可查看文本模型及其输入 Schema，其他能力也提供相同的 `models()` 方法。

## 语言大模型 {#text}

先 [初始化连接](#connection) 获取模型列表，再追加下面的调用。

| 方法与路径 | 输入 | 结果 |
| --- | --- | --- |
| `POST /api/ai/v1/chat/completions` | `model`、`messages`、可选 `stream` | 非流式文本位于 `choices[0].message.content` |
| `POST /api/ai/v1/responses` | `model`、`input`、可选 `stream` | 非流式文本从 `output` 中的消息内容读取 |
| `POST /api/ai/v1/generations` | `type: "TEXT"`、`model`、协议对应的 `input` 对象 | 统一结果中的 `output` 包含模型响应 |

使用支持对应协议的模型。两个兼容接口都可用 `stream: true` 接收 SSE，统一生成只支持非流式文本。多轮对话由调用方维护上下文，调用 Chat Completions 时把历史消息和新问题一并放入 `messages`。

```js
const completion = await readJson('/chat/completions', {
  model: modelFor('TEXT', 'OPENAI_COMPATIBLE'),
  messages: [{ role: 'user', content: '用一句话介绍 Userver' }],
  stream: false,
})
console.log(completion.choices[0].message.content)
```

```java
var text = userver.ai().text().generate(new AiGenerationRequest(chatModelId,
        Map.of("messages", List.of(Map.of("role", "user", "content", "用一句话介绍 Userver")))))
        .orThrow(UserverException::new);
System.out.println(text.output());
```

## 图片生成 {#image}

先 [初始化连接](#connection) 并确认图片模型已定价。

`POST /api/ai/v1/images/generations` 接受 `model`、`prompt`、`size`，默认尺寸 `1024x1024`。每次只生成一张，`n` 仅支持 `1`，`response_format` 仅支持 `b64_json`。成功后从 `data[0].b64_json` 读取 Base64 图片。提示词为 1 至 3000 个字符，宽高各为 128 至 4096 像素。

```js
import { writeFile } from 'node:fs/promises'

const image = await readJson('/images/generations', {
  model: modelFor('IMAGE'),
  prompt: '窗边打盹的橘猫，午后阳光',
  size: '1024x1024',
  n: 1,
  response_format: 'b64_json',
})
await writeFile('image.bin', Buffer.from(image.data[0].b64_json, 'base64'))
```

需要统一任务结果时，使用 `POST /api/ai/v1/generations`，将 `prompt`、`width` 和 `height` 放入 `input`，并按[任务状态](#tasks)读取结果。Java 简写如下。

```java
var image = userver.ai().image().generate(imageModelId, "窗边打盹的橘猫", 1024, 1024)
        .orThrow(UserverException::new);
System.out.println(image.id());
```

## 视频生成 {#video}

先 [初始化连接](#connection) 并确认视频模型已定价。

`POST /api/ai/v1/video/generation` 接受 `model`、`prompt`、`width`、`height`、`seconds`。提示词为 1 至 3000 个字符，宽高各为 128 至 4096 像素，时长为 3 至 30 秒。返回 `requestId` 和 `status`，可通过 `GET /api/ai/v1/task/{requestId}` 查询。结果可用时，从 `output.data` 对应任务条目的 `videoURL` 取视频地址。

```js
const video = await readJson('/video/generation', {
  model: modelFor('VIDEO'),
  prompt: '橘猫穿过雨后花园，镜头平稳跟拍',
  width: 1280,
  height: 720,
  seconds: 5,
})
const status = await readJson('/task/' + encodeURIComponent(video.requestId))
console.log(status.status)
```

Java 简写使用统一生成接口，对应 `POST /api/ai/v1/generations`。媒体参数放入 `input`，省略时长时统一接口默认 5 秒。

```java
var video = userver.ai().video().generate(videoModelId, "橘猫穿过雨后花园", 1280, 720, 5)
        .orThrow(UserverException::new);
var status = userver.ai().video().getGeneration(video.id()).orThrow(UserverException::new);
System.out.println(status.status());
```

## 语音与音色 {#speech}

先 [初始化连接](#connection)，合成语音和克隆音色需要分别选择模型。

`POST /api/ai/v1/audio/speech` 用于文本转语音。传入合成模型、`input` 和 `voice`。输入为 1 至 10000 个字符，仅支持标准语速和 MP3。成功返回 `audio/mpeg` 二进制。统一生成接口使用 `input: { text, voice }`，结果可用时从 `output.data.audio` 取音频地址。

```js
import { writeFile } from 'node:fs/promises'

const speech = await fetch(gateway + '/audio/speech', {
  method: 'POST',
  headers: { ...headers, 'Content-Type': 'application/json', Accept: 'audio/mpeg, application/json' },
  body: JSON.stringify({
    model: modelFor('SPEECH', 'MINIMAX_TTS'),
    input: '欢迎使用 Userver。',
    voice: 'male-qn-qingse',
    response_format: 'mp3',
  }),
})
if (!speech.ok) throw new Error((await speech.json()).error?.message ?? String(speech.status))
await writeFile('speech.mp3', Buffer.from(await speech.arrayBuffer()))
```

`POST /api/ai/v1/audio/voice` 使用 `multipart/form-data`，字段为克隆模型 `model` 和文件 `audio`。接受 MP3、M4A、WAV，内容须与扩展名一致，大小最多 20 MiB，时长 10 秒至 5 分钟。响应 `output.voiceId` 可用于同一供应商的语音合成。统一生成接口则用 `input: { filename, audioBase64 }` 提交样本。

```java
byte[] audio = Files.readAllBytes(Path.of("sample.wav"));
var clone = userver.ai().speech().clone(cloneModelId, "sample.wav", audio)
        .orThrow(UserverException::new);
System.out.println(clone.output());
var speech = userver.ai().speech().generate(ttsModelId, "欢迎使用 Userver。", voiceId)
        .orThrow(UserverException::new);
System.out.println(speech.output());
```

## 联网搜索 {#search}

示例使用 [初始化连接](#connection) 中的 `readJson` 和 `modelFor`。

`POST /api/ai/v1/search` 接受 `model`、`query`、可选 `count`。搜索词为 1 至 128 个字符，数量为 1 至 50，默认 10。成功响应的结果列表位于 `output.results`。统一生成接口用 `type: "SEARCH"` 和 `input: { query, count }`。

```js
const search = await readJson('/search', {
  model: modelFor('SEARCH'),
  query: 'Userver 开发文档',
  count: 5,
})
console.log(search.output.results)
```

```java
var search = userver.ai().search().generate(searchModelId, "Userver 开发文档", 5)
        .orThrow(UserverException::new);
System.out.println(search.output());
```

## 任务状态与结果文件 {#tasks}

`POST /api/ai/v1/generations` 使用 `{ model, type, input, callback }` 提交任务。用响应的 `id` 请求 `GET /api/ai/v1/generations/{id}`，可附带 `type`。处理中的 HTTP 状态为 202，终态可能返回 200。业务代码须检查 `status` 是否为 `SUCCEEDED`，失败时读取 `error`。扣费值位于 `usage.credits`。旧版专用任务查询的标识是 `requestId`，扣费字段是 `chargedPoints`。

```js
const generation = await readJson('/generations', {
  type: 'IMAGE',
  model: modelFor('IMAGE'),
  input: { prompt: '一只坐在书架旁的橘猫', width: 1024, height: 1024 },
})
const task = await readJson('/generations/' + encodeURIComponent(generation.id) + '?type=IMAGE')
console.log(task.status, task.usage.credits)
```

处理中可间隔查询，避免重复提交。查询使用创建任务时的密钥。站点 Key 提交图片和视频时可设 `callback: true` 订阅完成事件，Java 可提前注册 `userver.ai().image().listen(listener)` 或视频对应方法。

`POST /api/ai/v1/generations/{id}/cancel` 目前只会对已取消任务返回现有状态，其他任务返回 `409 AI_CANCEL_UNSUPPORTED`。结果中的私有文件可通过 `GET /api/ai/v1/file/{uuid}` 下载，并携带授权头和站点信息。应用应从服务端读取这些文件。

## 用量与调用记录 {#usage}

控制台 **用量与调用记录** 显示站点历史，功能页只显示对应能力。排查时保留请求 ID、状态和时间。专用和统一生成接口可以按任务标识查询结果。

| 方法与路径 | 用途 |
| --- | --- |
| `GET /apiw/w/{id}/ai/connection?type=TEXT` | 获取连接地址、当前凭据及指定能力的模型 |
| `GET /apiw/w/{id}/ai/usage` | 读取站点调用记录 |
| `GET /apiw/w/{id}/ai/usage/summary?type=TEXT&month=2026-12` | 读取成功的站点 Key 调用汇总 |

这些路径中的 `{id}` 使用数字 `WEBSITE_ID`，`Authorization` 使用该站点的 API Key，响应读取 `isf` 和 `data`。汇总的 `type` 和 `month` 均可省略。指定月份按北京时间计算。汇总包含可用算力、已消耗算力、请求数和 Token 计数。

```java
var usage = userver.ai().text().usageThisMonth().orThrow(UserverException::new);
System.out.println(usage.requestCount());
```

## 算力与流水 {#credit}

有效站点 Key 的调用通常计入站点算力账户。个人委派 Key 使用所属用户的算力。模型定价和 Key 额度都会影响调用。控制台 **算力流水** 可核对账户变动。

| 方法与路径 | 用途 |
| --- | --- |
| `GET /apiw/w/{id}/ai` | 读取站点算力账户 |
| `GET /apiw/w/{id}/ai/ledger` | 读取算力流水 |
| `POST /apiw/w/{id}/ai/credit/transfer` | 将站点算力发放给指定用户 |
| `POST /apiw/w/{id}/ai/credit/transfer/batch` | 批量发放 |
| `POST /apiw/w/{id}/ai/credit/transfer/{ledgerUuid}/reverse` | 撤回指定发放 |
| `GET` 或 `PUT /apiw/w/{id}/ai/policy` | 查询或设置用户 Key 创建策略 |
| `GET /apiw/w/{id}/ai/credit/plan` | 列出充值方案 |
| `GET` 或 `POST /apiw/w/{id}/ai/credit/order` | 列出或创建充值订单 |
| `POST /apiw/w/{id}/ai/credit/order/{orderUuid}/pay` | 使用站点 U 点支付充值订单 |

Node SDK 用已初始化的 `userver` 操作站点账户。确认方案后调用 `createCreditOrder(planUuid)` 和 `payCreditOrder(orderUuid)`。

```ts
const credit = await userver.ai.getCredit()
if (credit.isf || !credit.data) throw new Error(credit.msg)
console.log(credit.data.balance)

const plans = await userver.ai.listCreditPlans()
if (plans.isf || !plans.data) throw new Error(plans.msg)
console.log(plans.data.map(plan => ({ id: plan.uuid, price: plan.priceUPoint })))
```

## 失败排查 {#troubleshooting}

| 现象 | 检查项 |
| --- | --- |
| 401 | 检查 Bearer 密钥是否有效、站点是否匹配、是否已开通 AI 网关 |
| 400 | 根据模型的 `input_schema` 确认协议、参数和大小限制 |
| 402 | 查看返回的业务错误码，检查算力余额、Key 额度及模型定价 |
| 404 | 确认模型 ID 来自当前目录，或任务 ID 和创建任务的密钥一致 |
| 502、503 或任务失败 | 保留错误码和调用时间，查站点记录。异步任务先查询既有任务状态 |
| `output` 为空 | 检查请求状态与结果是否归档可用，必要时继续查询同一任务 |
