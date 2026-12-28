---
description: 接入 Userver 手机号服务，核对站点登记的接收号码，配置设备心跳、上报短信并按号码查询消息。
---

# 手机号

手机号服务用于接收设备上报的短信和心跳，也可由站点服务端查询最近收到的短信。在控制台打开 **手机号**，核对登记号码、设备名称和最后心跳。如果名单里没有需要接入的号码，请联系平台管理员登记到当前站点。远程配置还需要为该号码关联有效的站点 API Key。

## 验证设备心跳

按 [快速开始](/getting-started) 准备环境变量，将 `PHONE_NUMBER` 设置为在当前站点登记的接收号码。

```bash
curl --fail-with-body --silent --show-error \
  "$USERVER_BASE_URL/apiw/w/$WEBSITE_ID/phone/sms/$PHONE_NUMBER" \
  -H "Authorization: Bearer $API_KEY"


返回纯文本 `ok` 后，可在控制台刷新并核对 **最后心跳时间**。用数字站点 ID，号码需属于该站点。

## 上报收到的短信

通过同一地址提交 `POST`。`senderPhone` 是发件号码，`msg` 是短信文本。收件号码来自 URL 路径。

```bash
curl --fail-with-body --silent --show-error \
  "$USERVER_BASE_URL/apiw/w/$WEBSITE_ID/phone/sms/$PHONE_NUMBER" \
  -H "Authorization: Bearer $API_KEY" \
  -H 'Content-Type: application/json' \
  --data '{"senderPhone":"10086","msg":"设备接入测试短信"}'


成功响应是纯文本 `ok`。在 **手机号 → 短信** 查询，或从服务端读取最近收到的短信。

```bash
curl --fail-with-body --silent --show-error --get \
  "$USERVER_BASE_URL/apiw/w/$WEBSITE_ID/phone/sms" \
  -H "Authorization: Bearer $API_KEY" \
  --data-urlencode "receiverPhone=$PHONE_NUMBER" \
  --data-urlencode 'limit=20'


从成功响应的 `data` 数组读取 `receiverPhone`、`senderPhone`、`content` 和 `createdTime`。`limit` 默认 20、最大 100。还可用数字 `phoneId` 或带时区的 ISO 8601 `since` 筛选，记录按接收时间倒序返回。

## 读取设备配置

`GET /apiw/w/{id}/phone/{phoneNumber}/config` 使用本站 API Key。设备按返回的 `revision` 判断配置变化，并从 `config` 读取投递地址、请求模板、心跳间隔和认证配置。响应包含上报凭据，设备应私下保存。

请求未通过时先核对 API Key 归属与 **手机号** 服务授权。设备接口返回 404 时，检查号码登记。配置接口还要求该号码关联的密钥有效。短信已入库但下游没有收到时，检查 [转发](/services/forward) 的投递日志。
