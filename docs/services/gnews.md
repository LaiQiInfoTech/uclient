---
description: 通过 Userver 新闻搜索接口按关键词、语言和时间范围查询报道，了解请求参数、返回字段及常见错误。
---

# 新闻搜索

在站点控制台开通「新闻搜索」，按[快速开始](/getting-started)准备环境变量。下列请求在网站服务端执行。`USERVER_BASE_URL` 末尾不加斜杠，`WEBSITE_ID` 填数字站点 ID，`API_KEY` 使用该站点的 API Key。此接口无需 `WEBSITE_UUID`。

## 按关键词检索新闻

向 `GET /apiw/w/{id}/gnews` 发请求。下例检索以中文发布的新闻。

```bash
curl --fail-with-body --get \
  -H "Authorization: Bearer ${API_KEY}" \
  --data-urlencode 'query=海上风电' \
  --data-urlencode 'language=zh' \
  --data-urlencode 'limit=10' \
  "${USERVER_BASE_URL}/apiw/w/${WEBSITE_ID}/gnews"


| 参数 | 用法 |
| --- | --- |
| `query` | 必填关键词，最多 200 个 Unicode 字符。 |
| `language` | 可选语言代码，例如 `zh`。省略时不按语言过滤。 |
| `from`、`to` | 可选发布时间范围，使用 ISO 8601 时间，例如 `2026-01-01T00:00:00Z`。可单独使用任一参数，结束时间不得早于开始时间。 |
| `limit` | 可选结果数量，范围 1 至 100，默认 20。实际返回数量可能更少。 |

## 读取结果

成功时 `isf` 为 `false`，`data` 是按发布时间排序的新闻列表。每条包含标题 `title`、摘要 `description`、原文地址 `url`、配图地址 `image`、发布时间 `publishedAt` 和来源 `source`。来源包含 `name` 和 `url`。

即使 HTTP 状态为 200，也要检查 `isf`。收到 `GNEWS_INVALID_QUERY` 时检查关键词、结果数量和日期。收到 `GNEWS_429` 时延后重试。收到 `GNEWS_UNAVAILABLE` 或 `GNEWS_RESPONSE` 时稍后重试。HTTP 401 时检查 API Key，收到 `SERVICE_NOT_AUTHORIZED` 时检查服务开通状态。

## 计费

新闻搜索需站点已开通相应服务。Userver 不为这个接口单独扣除站点 U 点或 AI 算力。
