---
description: 通过 Userver 视频转文本接口提交视频直链，获取中文转写、媒体时长与 SRT 字幕，检查音轨和链接有效期。
---

# 视频转文本

在站点控制台开通「视频转文本」，按[快速开始](/getting-started)准备环境变量。下列请求在网站服务端执行。`USERVER_BASE_URL` 末尾不加斜杠，`WEBSITE_ID` 填数字站点 ID，`API_KEY` 使用该站点的 API Key。此接口无需 `WEBSITE_UUID`。

## 提交视频直链

向 `POST /apiw/w/{id}/video-transcription` 发送 JSON，请求体包含必填字段 `url`。将示例地址替换为服务端可以直接读取的视频文件地址。

```bash
curl --fail-with-body \
  -H "Authorization: Bearer ${API_KEY}" \
  -H 'Content-Type: application/json' \
  --data '{"url":"https://media.example.org/interview.mp4"}' \
  "${USERVER_BASE_URL}/apiw/w/${WEBSITE_ID}/video-transcription"


`url` 必须以 `https://` 开头，最多 2048 个字符，不能包含用户名、密码或片段。文件必须能通过链接直接读取。使用签名链接时，确保链接在读取完成前有效。视频须包含可解码的音轨。如果只有作品分享页，先通过[平台媒体下载](/services/third-party-video-download)获取可用的媒体直链。

## 读取转写与字幕

接口按中文识别，并在转写完成后返回 JSON。调用端应保持连接，直到收到最终结果。成功时 `isf` 为 `false`，`data.durationMs` 是媒体时长（毫秒），`data.text` 是完整文本，`data.srt` 是可保存为 `.srt` 文件的字幕字符串。

即使 HTTP 状态为 200，也要检查 `isf`。收到 `TRANSCRIPTION_INVALID_URL` 时检查直链格式。收到 `TRANSCRIPTION_FAILED` 时检查文件能否直接打开、链接是否过期、媒体是否包含可播放的音轨，再重试。HTTP 401 时检查 API Key，收到 `SERVICE_NOT_AUTHORIZED` 时检查服务开通状态。

## 计费

视频转文本需站点已开通相应服务。Userver 不为这个接口单独扣除站点 U 点或 AI 算力。
