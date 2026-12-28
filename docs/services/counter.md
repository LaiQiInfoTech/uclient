---
description: 使用 Userver 计数器按站点和行为标识累计次数，了解标识格式、首次创建和重试对计数结果的影响。
---

# 计数器

在业务发生时上报一个稳定的行为标识，例如注册按钮点击。Userver 按站点和标识累计次数，首次上报会自动创建对应计数器。

## 上报一次行为

在站点开通 **计数器**，并按 [快速开始](/getting-started) 准备环境变量。

```bash
curl --fail-with-body --silent --show-error \
  "$USERVER_BASE_URL/apiw/w/$WEBSITE_ID/counter/track" \
  -H "Authorization: Bearer $API_KEY" \
  -H 'Content-Type: application/json' \
  --data '{"key":"button.signup.click"}'


响应中的 `isf: false` 表示上报成功，`data` 无需读取。打开控制台 **计数器** 查看 `button.signup.click` 的累计次数。站点统计页可查看行为统计概览。

## SDK

```ts
const result = await userver.tracking.track('button.signup.click')
if (result.isf) throw new Error(result.msg)


```java
Result<Void> result = userver.tracking().track("button.signup.click");


## 标识与重试

标识由 2 至 8 个点分段组成，最长 128 字符。每段用小写字母开头，可包含小写字母、数字、下划线和连字符，每段最长 32 字符。请将 `page.home.open` 这类固定标识用于统计，避免将用户 ID、订单号或动态 URL 放进标识。

每次成功提交都会增加 1 次。请求超时后请先核对业务侧是否已提交，避免自动重试造成重复计数。如果返回失败，检查站点服务授权、站点 ID、Key 归属和响应里的 `msg`。
