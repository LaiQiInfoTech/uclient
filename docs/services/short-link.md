---
description: 通过 Userver 接口将长网址转换为可分享的短链，获取跳转地址并结合二维码服务生成扫码入口。
---

# 短链

把长链接转换成可分享的短地址，也可以把结果交给 [二维码](/services/qrcode) 生成图片。先在 [快速开始](/getting-started) 配置服务地址与站点密钥。

## 创建短链

```bash
curl --fail-with-body "$USERVER_BASE_URL/api/short-link" \
  -H "Authorization: Bearer $API_KEY" \
  -H 'Content-Type: application/json' \
  -d '{"targetUrl":"https://example.com/orders/1001"}'


`targetUrl` 使用不超过 2048 个字符的完整 HTTP 或 HTTPS 地址。请求成功后保存 `data.shortUrl`，响应还包含短码 `code` 和创建时间 `createdTime`。在浏览器打开短链，核对跳转后的路径与查询参数。

## SDK 示例

### Node

```ts
const shortLink = await userver.shortLink.create('https://site.example.com/orders/1001')
if (shortLink.isf || !shortLink.data) throw new Error(shortLink.msg)
console.log(shortLink.data.shortUrl)


### Java

```java
Result<ShortLinkView> shortLink = userver.shortLinks().create("https://site.example.com/orders/1001");
System.out.println(shortLink.orThrow(UserverException::new).shortUrl());
