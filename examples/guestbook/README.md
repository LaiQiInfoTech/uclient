# 留言板示例

用 `@w0fv1/uclient` 接入 Userver 的留言板：注册登录、主题留言、回复、点赞、图片上传、新留言邮件提醒、回复通知。

数据不落在本服务：每条留言是 Userver 的一个主题，回复是主题消息，图片走 Userver 文件上传。本服务只保存 HMAC 签名的会话 Cookie。

需要 Node >= 22.18（直接运行 TypeScript）和已部署的 Userver 站点凭据。

## 运行

```bash
cd app/uclient/examples/guestbook
pnpm install
cp .env.example .env
pnpm start
```

默认监听 `http://127.0.0.1:3000`。启动前会构建 `../..` 的 SDK。

## 环境变量

| 变量 | 必填 | 说明 |
| --- | --- | --- |
| `USERVER_BASE_URL` | 是 | Userver 地址，例如 `https://userver.example.com` |
| `USERVER_WEBSITE_ID` | 是 | 站点 id |
| `USERVER_WEBSITE_UUID` | 是 | 站点 uuid |
| `USERVER_WEBSITE_SECRET` | 是 | 站点密钥 |
| `SESSION_SECRET` | 是 | 会话 Cookie 签名密钥，至少 16 位 |
| `HOST` | 否 | 监听地址，默认 `127.0.0.1` |
| `PORT` | 否 | 监听端口，默认 `3000` |
| `GUESTBOOK_SECTION` | 否 | 分区名，首次启动自动创建，默认 `留言板` |
| `GUESTBOOK_NOTIFY_EMAIL` | 否 | 新留言邮件提醒地址 |

## 接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/api/session` | 当前会话 |
| `POST` | `/api/register` | 注册并登录 |
| `POST` | `/api/login` | 登录 |
| `POST` | `/api/logout` | 退出 |
| `GET` | `/api/messages` | 留言列表，`page`/`size` |
| `POST` | `/api/messages` | 发布留言 |
| `GET` | `/api/messages/:uuid` | 留言与回复 |
| `POST` | `/api/messages/:uuid/replies` | 回复，可带 `imageIds` |
| `POST` | `/api/messages/:uuid/likes` | 点赞/取消点赞 |
| `POST` | `/api/upload` | 上传图片，`filename` 查询参数 |

## 测试

```bash
pnpm test
```

测试启动一个内存版 Userver，走真实 HTTP 跑通注册、留言、回复、点赞、上传、通知和邮件提醒。
