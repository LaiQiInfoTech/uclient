---
description: 在 Userver 配置 WebSocket 上游代理，选择连接器、创建代理地址并验证客户端到上游服务的连接。
---

# WS 上游代理

WS 上游代理将客户端的 WebSocket 连接接到一个已配置的上游服务。进入当前站点的 **WS 上游代理**，点击 **创建代理**，填写名称并选择连接器。

- **静态地址**填写上游的完整 `ws://...` 或 `wss://...` 地址。地址可带查询参数，不能带 `#` 片段。
- **飞书**填写应用配置 JSON，`AppID` 和 `AppSecret` 均为字符串。

```json
{
  "AppID": "cli_your_app_id",
  "AppSecret": "your_app_secret"
}


保存启用后，点击列表中的 **连接地址** 复制。将客户端原先使用的 WebSocket 地址换成该地址即可验证。连接地址形如 `wss://<Userver 域名>/ws/proxy/<代理 UUID>`。

## 验证静态上游

使用能正常接收并回复文本的测试上游。在浏览器开发者工具中，将地址替换为复制值，再发送测试消息。

```js
const socket = new WebSocket('wss://your-userver.example/ws/proxy/your-proxy-uuid')
socket.addEventListener('message', (event) => console.log(event.data))
socket.addEventListener('close', (event) => console.log(event.code, event.reason))
socket.addEventListener('open', () => socket.send('ping'))


确认上游收到消息，并且返回的文本出现在控制台。上游自己的消息格式和凭据仍由上游协议决定。代理会将客户端 URL 的查询参数追加到上游地址，并转交可透传的握手请求头，请仅发送上游需要的凭据。

## 连接失败

- 连接升级返回 404 时，核对所复制地址、代理启用状态和站点 **WS 上游代理** 授权。
- 握手建立后立即关闭时，检查上游能否从 Userver 网络访问、TLS 是否有效，以及飞书应用凭据是否正确。
- 地址应仅提供给需要使用该代理的客户端。控制台创建、编辑和删除操作使用站点管理员的登录权限。
