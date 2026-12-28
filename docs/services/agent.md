---
description: 通过 Userver 用户委派流程让 Agent 代表一名用户访问站点，了解授权凭据与站点 MCP 使用的 API Key 有何区别。
---

# 用户向 Agent 授权

这里介绍如何让程序使用某一用户授予的权限。要让编程助手阅读文档或通过站点密钥查询数据，请看 [Agent 与 MCP](/agents)。

用户可将访问能力授予自动化程序。先按 [快速开始](/getting-started) 初始化服务端 `userver`。以下路径以 `/apiw/w/{id}` 为前缀，`id` 是数字站点 ID，请求使用 [站点 API Key](/services/apikey)。

## 创建只读授权

先完成 [用户认证](/services/identity)，从可信登录态取得 `accessId`。创建、列出、重新授权和撤销均需要 `User-Access-Id` 请求头，SDK 通过首个参数传入。

| 请求 | 用途 |
| --- | --- |
| `POST /identity/agent` | 提交 `name` 和 `permission`，把返回的 `secret` 交给对应程序保存 |
| `GET /identity/agent` | 列出当前用户的 Agent |
| `POST /identity/agent/authenticate` | 服务端将收到的 Agent 令牌放入 `{"token":"…"}` 验证身份 |
| `PUT /identity/agent/{uuid}/authorization` | 提交新的 `permission`，用返回的新密钥替换旧值 |
| `DELETE /identity/agent/{uuid}` | 撤销授权 |

### Node

```ts
const created = await userver.agent.create(accessId, {
  name: 'assistant',
  permission: 'READ_ONLY',
})
if (created.isf || !created.data) throw new Error(created.msg)
const agents = await userver.agent.list(accessId)
const identity = await userver.agent.authenticate(`Bearer ${created.data.secret}`)
if (identity.isf) throw new Error(identity.msg)


### Java

```java
Result<CreatedUserAgent> created = userver.agents().create(
        accessId, new CreateUserAgent("assistant", AgentPermission.READ_ONLY));
Result<List<UserAgentData>> agents = userver.agents().list(accessId);
Result<UserAgentIdentity> identity = userver.agents().authenticate(
        "Bearer " + created.orThrow(UserverException::new).secret());
identity.orThrow(UserverException::new);


## 变更权限

只在用户授予写权限时调用 `userver.agent.authorize(accessId, uuid, { permission: 'READ_WRITE' })`。Java 使用 `userver.agents().authorize(accessId, uuid, new AuthorizeUserAgent(AgentPermission.READ_WRITE))`。重新授权后凭据会变化，若校验失败，先确认应用已更新 `secret`。停止使用时调用 `revoke(accessId, uuid)`。
