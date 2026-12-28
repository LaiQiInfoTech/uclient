---
description: 通过 Userver 按 X 用户名读取公开帖文，使用时间参数查询较早的内容，并处理账号或查询错误。
---

# X 公开帖文读取

在站点控制台开通「X 公开帖文读取」，按[快速开始](/getting-started)准备环境变量。下列请求在网站服务端执行。`USERVER_BASE_URL` 末尾不加斜杠，`WEBSITE_ID` 填数字站点 ID，`API_KEY` 使用该站点的 API Key。此接口无需 `WEBSITE_UUID`。

## 读取账号的公开帖文

向 `GET /apiw/w/{id}/x-posts` 发请求。将示例中的 `NASA` 替换为要读取的账号用户名。

```bash
curl --fail-with-body --get \
  -H "Authorization: Bearer ${API_KEY}" \
  --data-urlencode 'id=NASA' \
  "${USERVER_BASE_URL}/apiw/w/${WEBSITE_ID}/x-posts"


`id` 必填，使用 1 至 15 个英文字母、数字或下划线组成的用户名，可带前导 `@`。需要按发布时间筛选时，增加 `--data-urlencode 'before=2026-01-01T00:00:00Z'`。仅返回早于该时间的帖子，每次最多 20 条。接口返回当前可读取的公开时间线，指定历史时间也可能得到空列表。

## 读取结果

成功时 `isf` 为 `false`，`data` 是帖子数组。常用字段包括帖子 ID `id`、正文 `text`、发布时间 `publishedAt`、原文地址 `url`、账号 `username` 和置顶标记 `pinned`。`media` 中的图片带有 `type: "photo"` 和 `url`，视频带有 `type: "video"`、`url`、`posterUrl` 和 `durationMs`。有引用帖时可从 `ref` 中读取。

即使 HTTP 状态为 200，也要检查 `isf`。收到 `X_POSTS_UNAVAILABLE` 时，先核对用户名和帖子是否公开，再稍后重试。HTTP 401 时检查 API Key，收到 `SERVICE_NOT_AUTHORIZED` 时检查服务开通状态。

## 计费

X 公开帖文读取需站点已开通相应服务。Userver 不为这个接口单独扣除站点 U 点或 AI 算力。
