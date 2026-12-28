---
description: 为 Userver 站点配置 RSS 订阅源，通过站点 API 读取订阅列表、文章摘要和正文，核对抓取结果。
---

# RSS

在控制台的 RSS 服务中添加订阅源并等待首次抓取。先按 [快速开始](/getting-started) 初始化服务端 `userver`。以下路径以 `/apiw/w/{id}` 为前缀，`id` 是数字站点 ID，请求使用 [站点 API Key](/services/apikey)。

## 从订阅源读取正文

| GET 路径 | 查询参数 | 用途 |
| --- | --- | --- |
| `/rss/source` | `limit` | 找到订阅源的数字 `id` 和文章数量 |
| `/rss/article` | `sourceId`、`keyword`、`since`、`limit` | 按来源、关键词和带时区的时间筛选摘要 |
| `/rss/article/detail` | `articleId` 或 `articleUuid`，可选 `format` | 获取文章正文和原文链接 |

### Node

```ts
const sources = await userver.rss.listSources(20)
if (sources.isf) throw new Error(sources.msg)
const source = sources.data?.find(item => item.articleCount > 0)
if (!source) throw new Error('请检查订阅源的抓取状态')
const articles = await userver.rss.listArticles({ sourceId: source.id, limit: 20 })
if (articles.isf) throw new Error(articles.msg)
const article = articles.data?.[0]
if (!article) throw new Error('该来源暂无文章')
const detail = await userver.rss.getArticle({ articleUuid: article.uuid, format: 'text' })
if (detail.isf || !detail.data) throw new Error(detail.msg)
console.log(detail.data.textContent ?? detail.data.link)


### Java

```java
var sources = userver.listRssSources(20).orThrow(UserverException::new);
for (var source : sources) {
    if (source.articleCount() == 0) continue;
    var articles = userver.listRssArticles(source.id(), null, null, 20).orThrow(UserverException::new);
    if (articles.isEmpty()) continue;
    var detail = userver.getRssArticleDetail(null, articles.getFirst().uuid(), "text")
            .orThrow(UserverException::new);
    System.out.println(detail.textContent());
    break;
}


## 排查空结果

源列表为空时检查当前站点。文章数量为零时查看 `lastSuccessfulFetchTime` 和 `lastFetchError`。部分源只提供摘要，可读取 `summary` 或跳转 `link`。正文的纯文本与 HTML 分别在 `textContent` 和 `htmlContent`，`contentFormat` 记录所选格式。
