---
description: 使用 Userver 审核文本和图片，按场景选择同步检查或异步提交，通过任务 ID 关联审核结果。
---

# 内容审核

先按 [快速开始](/getting-started) 初始化服务端 `userver`。以下路径以 `/apiw/w/{id}` 为前缀，`id` 是数字站点 ID，请求使用 [站点 API Key](/services/apikey)。

## 选择同步或异步

- 页面提交时需要立即判断，使用 `POST /moderation/check`，传入 `{"kind":"TEXT","items":["待审核内容"]}`，按结果的 `index` 对应原文。图片使用 `IMAGE`。
- 后台批量审核使用 `POST /moderation/push`，请求可增加 `businessId`。先注册 [事件监听器](/services/callback)，保存返回的任务 ID，再用 `moderation-completed` 事件的 `jobId` 和 `businessId` 关联任务。

## 接收逐项结果

### Node

```ts
const checked = await userver.moderation.check('TEXT', ['hello'])
const stop = userver.moderation.listen('MEDIUM', {
  onViolation(event, item) {
    console.log('violation', event.businessId, item)
  },
  onPass(event, item) { console.log("pass", event.jobId, item.index) },
  onFailure(event, item) { console.error(event.jobId, item.error) },
})
const job = await userver.moderation.push('TEXT', ['hello'], 'post-1')
if (job.isf) throw new Error(job.msg)
console.log(job.data)


### Java

```java
Result<List<ModerationResult>> checked = userver.moderation().check(
        ModerationKind.TEXT, List.of("hello"));
AutoCloseable listener = userver.moderation().listen(
        ModerationRisk.MEDIUM,
        (event, item) -> handleViolation(event, item),
        (event, item) -> {},
        (event, item) -> {});
Result<UUID> jobId = userver.moderation().push(
        ModerationKind.TEXT, List.of("hello"), "post-1");


示例将 `MEDIUM` 和 `HIGH` 交给违规处理，`NONE` 与 `LOW` 交给通过处理。查看 `labels` 了解具体风险。`error` 有值或缺少 `riskLevel` 表示审核失败，应重试或交给人工。结束监听时调用 `stop()` 或 `listener.close()`。
