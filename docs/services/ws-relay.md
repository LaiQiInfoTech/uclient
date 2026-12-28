---
description: 在 Userver 创建 WebSocket 连接中继，使用配对的 Client 和 Server 地址连接设备与接收端，验证双向消息。
---

# WS 连接中继

连接中继将一个 **Client** 连接与一个或多个 **Server** 连接配对，转发双方发送的 WebSocket 文本或二进制消息。

## 创建并验证连接

1. 在目标站点打开 **WS 连接中继**，点击 **创建连接中继**，填写名称并保存为启用。
2. 从同一行复制 **Client** 与 **Server** 地址。两者中继 UUID 相同，查询参数分别为 `role=client` 和 `role=server`。
3. 将设备连到 **Client**，将接收端连到 **Server**。两边连接成功后发送一条测试消息，在对端检查收到的内容。

可以用浏览器开发者工具做一次往返测试。把下面地址替换为对应的控制台复制值。

```js
const receiver = new WebSocket('wss://your-userver.example/ws/relay/your-relay-uuid?role=server')
const device = new WebSocket('wss://your-userver.example/ws/relay/your-relay-uuid?role=client')

receiver.addEventListener('message', (event) => {
  console.log('Server 收到', event.data)
  receiver.send('pong')
})
device.addEventListener('message', (event) => console.log('Client 收到', event.data))

await Promise.all([receiver, device].map((socket) => new Promise((resolve, reject) => {
  if (socket.readyState === WebSocket.OPEN) resolve()
  else {
    socket.addEventListener('open', resolve, { once: true })
    socket.addEventListener('error', reject, { once: true })
  }
})))
device.send('ping')


## 排查和部署

同一个中继只容纳一个在线 **Client**。设备侧重新连接前，先关闭原连接。Client 发出的消息广播给在线 Server，Server 发出的消息传给 Client。两端应同时在线，并路由到同一个 Userver 应用实例。地址只提供给需要使用该通道的连接端。

控制台可能一并展示 **HTTP** 地址。该入口须由平台管理员配置和授权，并由支持 HTTP 中继协议的设备接收。普通站点 API Key 用于站点 API，接入本页的站点 WebSocket 通道时使用控制台复制的 Client 和 Server 地址。
