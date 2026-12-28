---
description: 用 Userver 通知中心向指定用户发送消息，登记接收设备，查询用户收件箱并更新已读状态。
---

# 通知中心

站点服务端可以向指定用户发送业务通知。应用登记接收设备后，用户可接收相应渠道的消息，并在收件箱查阅、标记已读。

先按 [快速开始](/getting-started) 初始化服务端 SDK。下文用 `userver` 表示已初始化的客户端。在执行发送示例前，准备本站用户的 `accessId`，并将 `site` 换成实际使用的通知渠道。

## 发送通知和查询收件箱

### Node

```ts
const sent = await userver.notification.send({
  channel: 'site',
  accessId,
  eventId: 'order-paid-1001',
  title: 'Order paid',
  body: '订单已支付',
  url: '/orders/1001',
})
await userver.notification.bind(accessId, {
  application: 'demo',
  installation: 'install-1',
  token: process.env.PUSH_TOKEN!,
  enabled: true,
  channels: ['site'],
})
const unread = await userver.notification.unread(accessId, 'site')
const inbox = await userver.notification.inbox(accessId, 'site', 0, 20)
if (!inbox.isf && inbox.data?.[0]) {
  await userver.notification.read(accessId, 'site', inbox.data[0].id)
}
await userver.notification.readAll(accessId, 'site')


### Java

```java
Result<UUID> sent = userver.sendNotification(new SendNotification(
        "site", accessId, "order-paid-1001", "Order paid", "订单已支付", "/orders/1001"));
userver.bindNotificationDevice(accessId, new RegisterNotificationDevice(
        "demo", "install-1", System.getenv("PUSH_TOKEN"), true, Set.of("site")));
Uinbox inbox = userver.inbox(accessId, "site");
long unread = inbox.unread();
List<UserverNotification> notifications = inbox.list(0, 20);
if (!notifications.isEmpty()) inbox.read(notifications.get(0).id());
inbox.readAll();


`eventId` 使用稳定的业务事件标识，同一业务事件重试时继续使用原值。`application` 和 `installation` 标识设备安装实例，`token` 由应用的推送集成取得。应用退出登录或设备停用时，使用 `disable` 或 Java 的 `disableNotificationDevice` 停用绑定。

## 排查接收问题

先检查发送请求和收件箱是否有记录。已有收件箱记录但设备未收到推送时，核对用户、设备令牌、通知渠道和应用安装标识。设备端的绑定见 [浏览器与 UniApp](/browser)。
