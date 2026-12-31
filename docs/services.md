---
description: 按业务场景查找 Userver 站点服务的接入指南、鉴权要求和请求示例，覆盖身份认证、AI、文件、消息、支付及 WebSocket。
layout: page
pageClass: directory-page
---

# 服务目录

- [快速开始](/getting-started)
- [Agent 与 MCP](/agents)
- [站点 API Key](/services/apikey)
- [AI 网关](/services/ai)

## 每日参考汇率

公开接口 `GET /api/exchange-rate` 接收 `base` 和 `quote` 两个 ISO 4217 币种代码，无需站点密钥。Java SDK 返回 `Result<ExchangeRateQuote>`。

```java
Result<ExchangeRateQuote> result = userver.exchangeRate(
        Currency.getInstance("USD"), Currency.getInstance("CNY"));
```

报价包含精确汇率 `rate`、报价日期 `date` 和来源 `source`。`source` 的值可能是 `ECB`、`IDENTITY` 或 `FALLBACK`。调用方按业务场景计算和舍入，并处理 `RATE_UNAVAILABLE`。
