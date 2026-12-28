---
description: 在服务端接收 Userver 的 HTTP 回调或 WebSocket 事件，以支付通知为例处理重复投递并核对结果。
---

# 回调与实时事件

按 [快速开始](/getting-started) 配置服务端凭据。以 [订单支付](/services/payment#order) 为例，业务系统应当用订单号和事件 ID 去重，重复投递时返回成功。

## Node 监听与 HTTP 接收

Node 使用 `userver.on(type, listener)` 注册站点事件监听器，返回取消注册函数。HTTP 回调模式把 `POST /userver/callback/{type}` 接到 `userver.callback.handle(type, request)`。第一个监听器注册时 SDK 建立共享 WebSocket，断线自动重连，取消最后一个监听器后释放连接。事件可能重投，处理逻辑须按事件 ID 或业务标识幂等。

```ts
const stop = userver.on<{ orderId: string; paymentStatus: string }>('payment', async (notify, eventId) => {
  await orders.markPaid(notify.orderId, eventId)
})

const response = await userver.callback.handle('payment', request)


## Spring 注册回调

通过 `UserverCallbackContributor` 为站点注册回调，Spring 自动暴露回调路由并校验站点凭据：

```java
@Bean
UserverCallbackContributor userverCallbacks(OrderService orders) {
    return UserverCallbackContributor.forSite("demo", callbacks -> {
        callbacks.payment(notify -> {
            orders.markPaid(notify.getOrderId());
            return Result.success();
        });
        callbacks.refund(refund -> Result.success());
        callbacks.userUpdate(update -> Result.success());
        callbacks.thread(thread -> Result.success());
        callbacks.mail(mail -> Result.success());
        callbacks.walletTransfer(request -> Result.success());
        callbacks.event("order-shipped", OrderShipped.class, event -> Result.success());
    });
}


内容审核与 AI 生成完成监听器分别由 `moderation().listen(...)`、`ai().<capability>().listen(...)` 注册。浏览器实时主题监听使用 `@laiqi/uclient-js/thread` 的 `UserverThreadClient`，Agent 读取使用 `@laiqi/uclient-js/agent` 的 `UserverAgentClient`。

## 验证投递

在站点配置中核对接收地址和回调路径前缀。将收到的原始 `Request` 交给 SDK，保留 `Website-Uuid`、`Website-Secret` 和 `X-Userver-Event-Id` 请求头，原样返回 `handle` 的 `Response`。示例中的 `orders` 是应用自己的订单服务。

| HTTP 状态 | 排查方法 |
| --- | --- |
| 403 | 核对站点 UUID、密钥和代理转发的请求头 |
| 404 | 核对路径中的事件类型与注册的监听器 |
| 405 / 400 | 确认使用 POST 且请求体是完整 JSON |
| 500 | 检查业务监听器的异常以及重复投递处理 |

异步内容审核参见 [内容审核](/services/moderation)，媒体任务参见 [AI 网关](/services/ai)。
