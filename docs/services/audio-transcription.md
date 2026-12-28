---
description: 向 Userver 提交可访问的 HTTPS 音频直链，读取中文转写文本、时长和 SRT 字幕，排查文件读取与转写错误。
---

# 音频转文本

在站点控制台开通「音频转文本」，按[快速开始](/getting-started)准备环境变量。下列请求在网站服务端执行。`USERVER_BASE_URL` 末尾不加斜杠，`WEBSITE_ID` 填数字站点 ID，`API_KEY` 使用该站点的 API Key。此接口无需 `WEBSITE_UUID`。

## 提交音频直链

向 `POST /apiw/w/{id}/audio-transcription` 发送 JSON，请求体包含必填字段 `url`。将示例地址替换为服务端可以直接读取的音频文件地址。

```bash
curl --fail-with-body \
  -H "Authorization: Bearer ${API_KEY}" \
  -H 'Content-Type: application/json' \
  --data '{"url":"https://media.example.org/interview.m4a"}' \
  "${USERVER_BASE_URL}/apiw/w/${WEBSITE_ID}/audio-transcription"


`url` 必须以 `https://` 开头，最多 2048 个字符，不能包含用户名、密码或片段。文件必须能通过链接直接读取。使用签名链接时，确保链接在读取完成前有效。

## 读取转写与字幕

接口按中文识别，并在转写完成后返回 JSON。调用端应保持连接，直到收到最终结果。成功时 `isf` 为 `false`，`data.durationMs` 是媒体时长（毫秒），`data.text` 是完整文本，`data.srt` 是可保存为 `.srt` 文件的字幕字符串。

即使 HTTP 状态为 200，也要检查 `isf`。收到 `TRANSCRIPTION_INVALID_URL` 时检查直链格式。收到 `TRANSCRIPTION_FAILED` 时检查文件能否直接打开、链接是否过期、媒体能否正常播放，再重试。HTTP 401 时检查 API Key，收到 `SERVICE_NOT_AUTHORIZED` 时检查服务开通状态。

## 计费

音频转文本需站点已开通相应服务。Userver 不为这个接口单独扣除站点 U 点或 AI 算力。
