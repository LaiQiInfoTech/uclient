---
description: 使用 Userver 的公开二维码接口将文本或网址生成 PNG 图片，无需站点密钥，可通过扫码核对内容。
---

# 二维码

`GET /api/qrcode.png` 可直接生成 PNG，无需站点密钥。把 [服务地址](/getting-started) 填入 `USERVER_BASE_URL`，`content` 使用非空文本或链接。

## 下载并扫码验证

```bash
curl --fail --get "$USERVER_BASE_URL/api/qrcode.png" \
  --data-urlencode 'content=https://example.com/?a=1&b=2' \
  --data-urlencode 'style=a2' \
  --output qrcode.png


打开 `qrcode.png` 扫码，确认两个查询参数都保留下来。链接内有 `&`、`#` 或中文时，用 `--data-urlencode` 或 SDK 编码。需要透明底时增加 `background=transparent`。

## SDK 示例

直接展示时用 `qrCodeUrl` 作为图片地址。保存文件时用 `generateQrCode`，Node 返回 `Uint8Array`，浏览器返回 `ArrayBuffer`。

```ts
const imageUrl = userver.qrCodeUrl('https://example.com')
const png = await userver.generateQrCode('https://example.com', { style: 'a2', background: 'transparent' })


Java 与 Node 方法同名，Java 返回 `String` 与 `byte[]`。下面是浏览器示例，请替换 `baseUrl`。

```ts
import { createUserverQrCode } from '@laiqi/uclient-js'

const qr = createUserverQrCode({ baseUrl: 'https://userver.example.com' })
const imageUrl = qr.qrCodeUrl('https://example.com')
const png = await qr.generateQrCode('https://example.com')
