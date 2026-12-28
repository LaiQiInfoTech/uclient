---
description: 通过 Userver 站点 API 管理文章分类和 Markdown 正文，保存草稿、发布文章并按 UUID 读取内容。
---

# 文章

在站点中维护 Markdown 文档。先按 [快速开始](/getting-started) 初始化服务端 `userver`。以下路径以 `/apiw/w/{id}` 为前缀，`id` 是数字站点 ID，请求使用 [站点 API Key](/services/apikey)。

## 建立分类并发布

先调用 `GET /article` 查看 `categories`、`articles` 和管理权限 `canManage`。已有分类时可直接复用其 `uuid`。以下示例会新建分类并公开发布文章，准备阶段可将 `PUBLISHED` 改为 `DRAFT`。

### Node

```ts
const category = await userver.article.saveCategory(null, {
  title: '产品文档',
  parentUuid: null,
  sortOrder: 0,
})
if (category.isf || !category.data) throw new Error(category.msg)

const article = await userver.article.save(null, {
  title: '开始使用',
  markdown: '## 第一步\n欢迎使用我们的服务。',
  categoryUuid: category.data.uuid,
  visibility: 'PUBLIC',
  publication: 'PUBLISHED',
  sortOrder: 0,
})
if (article.isf || !article.data) throw new Error(article.msg)
console.log(article.data.readingUrl)

const workspace = await userver.article.list()
if (workspace.isf) throw new Error(workspace.msg)


### Java

```java
Result<ArticleCategoryView> category = userver.article().saveCategory(
        null, new ArticleCategoryInput("产品文档", null, 0));
Result<ArticleView> article = userver.article().save(null, new ArticleInput(
        "开始使用", "## 第一步\n欢迎使用我们的服务。", category.orThrow(UserverException::new).uuid(),
        ArticleVisibility.PUBLIC, ArticlePublication.PUBLISHED, null, 0));
System.out.println(article.orThrow(UserverException::new).readingUrl());
Result<ArticleWorkspace> workspace = userver.article().list();



## 修改与验证

| 操作 | 方法和路径 | 请求 |
| --- | --- | --- |
| 新建分类 | `POST /article/category` | `title`、`sortOrder`，根分类的 `parentUuid` 留空 |
| 新建文章 | `POST /article` | 传入示例中保存文章的字段，可加 `authorAccessId` |
| 更新 | `PUT /article/{uuid}` 或 `PUT /article/category/{uuid}` | 提交完整文章或分类，SDK 保存方法的首个参数传对应 UUID |
| 删除 | `DELETE /article/{uuid}` 或 `DELETE /article/category/{uuid}` | 先处理分类中的文章和子分类 |

以目标读者的身份打开 `readingUrl`。打不开时先确认 `publication` 已发布，再核对 `visibility`（`PUBLIC`、`PROTECTED` 或 `PRIVATE`）与访问者权限。
