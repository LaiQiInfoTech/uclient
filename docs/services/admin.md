---
description: 使用 Userver 平台管理凭据读取和创建站点、查询统计，区分平台管理权限与单个站点的服务端权限。
---

# 站点管理

供平台管理系统使用。`platformApiKey` 需要平台管理权限。接入已有站点的应用请使用 [站点 API Key](/services/apikey)。

## 先读取站点

在服务端配置 [基础地址](/getting-started)、`PLATFORM_API_KEY` 和数字 `WEBSITE_ID`。只读请求可先确认凭据和站点归属。

```bash
curl --fail-with-body "$USERVER_BASE_URL/apim/userver/website/$WEBSITE_ID" \
  -H "Authorization: Bearer $PLATFORM_API_KEY" | jq '{isf, msg, id: .data.id}'


`GET /apim/userver/statistic` 返回平台统计。遇到 403 时核对平台权限，读取失败时确认传入的 ID 类型。

## 保存站点

以下示例会写入站点。请先替换站点标识、域名、创建者访问 ID 和 [回调路径](/services/callback)。`POST /apim/userver/website` 使用 JSON 请求体，可通过查询参数 `creatorAccessId` 指定创建者。

### Node

```ts
import { Userver } from '@laiqi/uclient'

const platformApiKey = process.env.PLATFORM_API_KEY!
const creatorAccessId = process.env.CREATOR_ACCESS_ID
const admin = new Userver({ baseUrl: process.env.USERVER_BASE_URL! })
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
if (website.isf || !website.data) throw new Error(website.msg)
const detail = await admin.admin.getWebsite(`Bearer ${platformApiKey}`, website.data.id)
const stats = await admin.admin.getStats(`Bearer ${platformApiKey}`)


### Java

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
