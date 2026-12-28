---
description: 配置 Userver 站点的登录回跳来源和服务协议，使用站点 API 查询用户资料、读取角色并验证用户登录身份。
---

# 身份认证

站点用户登录后，服务端使用 `accessId` 查找当前站点的用户资料，或读取其站点角色。控制台的 **身份认证 → 登录配置** 用于维护允许回跳的来源和服务协议地址，成员邀请见 [团队与成员](/services/user)。

先按 [快速开始](/getting-started) 初始化服务端 SDK。下文用 `userver` 表示已初始化的客户端。浏览器和 UniApp 端的登录、回调和会话存储见 [浏览器与 UniApp](/browser)。

## 登录并查找站点用户

### Node

```ts
const login = await userver.user.loginByPassword('alice', process.env.DEMO_USER_PASSWORD!)
if (login.isf || !login.data) throw new Error(login.msg)
const accessId = login.data.user.accessId

const created = await userver.user.createUser({
  username: 'bob',
  password: process.env.DEMO_USER_PASSWORD!,
  nickname: 'Bob',
  email: 'bob@example.com',
})
if (created.isf) throw new Error(created.msg)

const info = await userver.user.getUserInfo(accessId)
if (info.isf) throw new Error(info.msg)
const byName = await userver.user.getUserByUsername('alice')
const authorized = await userver.user.authorize(accessId)


### Java

```java
Result<UserverLoginData> login = userver.loginByPassword("alice", System.getenv("DEMO_USER_PASSWORD"));
if (login.isFailed()) throw new IllegalStateException(login.getMessage());
String accessId = login.getData().getUser().getAccessId();

CreateUserverUser create = new CreateUserverUser();
create.setUsername("bob");
create.setPassword(System.getenv("DEMO_USER_PASSWORD"));
create.setNickname("Bob");
create.setEmail("bob@example.com");
Result<UserverLoginData> created = userver.createUser(create);
if (created.isFailed()) throw new IllegalStateException(created.getMessage());

Result<UserverUserInfo> info = userver.getUserByUsername("alice");


## 校验身份与权限

密码登录返回用户资料和登录凭据。浏览器完成站点登录后，应将对应的站点 `accessToken` 用于业务请求，由服务端校验有效期、站点和角色。若业务需要更新站点角色，可由已授权的管理员流程调用 `updateUserRoles`。

用户查询失败时，先检查 `accessId` 是否来自当前站点，登录回跳失败时检查应用来源和控制台允许列表是否一致。令牌校验见 [快速开始](/getting-started)。
