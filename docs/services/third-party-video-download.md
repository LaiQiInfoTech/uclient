---
description: 用 Userver 平台媒体下载服务解析作品分享链接，选择媒体资源并下载文件，了解链接和下载请求的使用条件。
---

# 平台媒体下载

在站点控制台开通「平台媒体下载」，按[快速开始](/getting-started)准备环境变量。下列请求在网站服务端执行。`USERVER_BASE_URL` 末尾不加斜杠，`WEBSITE_ID` 填数字站点 ID，`API_KEY` 使用该站点的 API Key。此接口无需 `WEBSITE_UUID`。

## 下载作品

向 `POST /apiw/w/{id}/third-party-video-download/download` 发送作品地址并保存文件。将示例 BV 号换成要下载的作品。

```bash
curl --fail \
  -H "Authorization: Bearer ${API_KEY}" \
  -H 'Content-Type: application/json' \
  --data '{"url":"BV1izo7YbEtr","mode":"auto","format":"video"}' \
  --dump-header download-headers.txt \
  --output media.mp4 \
  "${USERVER_BASE_URL}/apiw/w/${WEBSITE_ID}/third-party-video-download/download"


请求体的 `url` 必填，可填写公开作品链接、包含链接的分享文案，或 B 站 BV 号。`mode` 默认 `auto`，自动选择可用渠道，也可指定 `direct` 或 `api`。`format` 默认 `video`，B 站还支持 `audio` 输出 M4A。保存文件时以响应的 `Content-Type` 为准。

## 解析作品或获取直链

同一前缀 `/apiw/w/{id}/third-party-video-download` 下提供以下接口。两者都接收与下载相同的 JSON 请求体。

| 接口 | 返回 |
| --- | --- |
| `POST /resolve` | `data` 包含 `title`、`size`（字节数，可能为空或为估算值）、`platform`、`provider` 和 `url`。将 `data.url` 拼接到 Userver 基础地址后，用同一个站点 API Key 发起 GET 下载。这个站点路径有效期为 30 分钟。 |
| `POST /media-url` | 渠道支持直链时，`data.url` 为可直接读取的媒体地址，`data.expiresAt` 为已知过期时间，未知时可为空。可将直链提交给[视频转文本](/services/video-transcription)。 |

需要断点续传时，使用文件响应的 `Content-Location` 作为 GET 路径，携带同一站点凭据及 `Range: bytes=N-`，其中 `N` 为已保存的字节数。收到 `206 Partial Content` 并确认 `Content-Range` 起点后，才把响应追加到文件。若渠道不支持 Range，重新下载完整文件。若收到 `404 download_link_expired`，重新解析获取下载路径。

## 搜索视频

向 `POST /apiw/w/{id}/third-party-video-download/search` 发送平台和关键词。

```bash
curl --fail-with-body \
  -H "Authorization: Bearer ${API_KEY}" \
  -H 'Content-Type: application/json' \
  --data '{"platform":"bilibili","query":"海上风电","count":5,"page":1}' \
  "${USERVER_BASE_URL}/apiw/w/${WEBSITE_ID}/third-party-video-download/search"


`platform` 和 `query` 必填，当前可用的检索平台是 `bilibili`。关键词最多 200 字符。可选 `count` 默认 10、上限 20，`page` 从 1 起算、上限 50，`order` 可用 `totalrank`（默认）、`click`、`pubdate`、`dm`、`stow`。

JSON 响应先检查 `isf`，搜索还须检查 `data.status`。`ok` 时从 `data.items` 读取视频，条目包含 `videoId`、`url`、`title`、`author` 等字段。`empty` 表示没有结果。`rate_limited` 时参考 `data.retryAfterMs` 后重试。`access_denied`、`timeout`、`upstream_error` 和 `unsupported_platform` 可结合 `data.errorCode` 定位。`cacheHit` 表示结果是否命中缓存。

下载失败时服务返回 JSON 错误。HTTP 401 时检查 API Key，收到 `SERVICE_NOT_AUTHORIZED` 时检查服务开通状态。HTTP 416 表示字节范围无效，HTTP 429 时参考响应的 `Retry-After`（若有）。

## 计费

平台媒体下载需站点已开通相应服务。Userver 不为这个接口单独扣除站点 U 点或 AI 算力。
