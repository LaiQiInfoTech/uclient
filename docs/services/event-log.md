---
description: 向 Userver 上报业务事件与 HTTP 请求日志，在站点控制台核对业务节点、请求路径、响应状态和耗时。
---

# 事件日志

业务事件日志记录订单创建、状态变更等业务节点。HTTP 请求日志记录请求方法、路径、响应状态和耗时。两类日志分别在站点控制台的 **事件日志** 和 **HTTP 请求日志** 中查看。

先按 [快速开始](/getting-started) 初始化服务端 SDK。下文用 `userver` 表示已初始化的客户端。

## 写入记录

### Node

```ts
const event = await userver.eventLog.create({ title: 'order-created', logs: ['order=1001'] })
if (event.isf) throw new Error(event.msg)
const http = await userver.httpContentLog.create({
  method: 'POST',
  path: '/api/orders',
  responseStatus: 200,
  durationMillis: 12,
})
if (http.isf) throw new Error(http.msg)


### Java

```java
userver.createEventLog(new CreateEventLog("order-created", List.of("order=1001")));
CreateHttpContentLog log = new CreateHttpContentLog();
log.setMethod("POST");
log.setPath("/api/orders");
log.setResponseStatus(200);
log.setDurationMillis(12L);
userver.httpContentLogs().create(log);


日志内容使用便于定位的业务标识，避免记录密钥、令牌和支付凭据。需要记录用户行为计数时，可使用 SDK 的追踪入口。示例见 [计数器](/services/counter)。

## 核对与排查

写入后，回到当前站点的对应日志页按时间查看。结果失败时，先检查站点授权和请求格式。写入成功但找不到记录时，确认选择了同一个站点和与写入类型对应的页面。
