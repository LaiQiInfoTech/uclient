---
description: 用 Userver 问答接口提交问题并取得专属回答链接，将链接发给答题人后，按问题 UUID 查询答复。
---

# 问答

提交问题后，把专属回答链接交给答题人，再用问题 UUID 查询答复。先按 [快速开始](/getting-started) 初始化服务端 `userver`。以下路径以 `/apiw/w/{id}` 为前缀，`id` 是数字站点 ID，请求使用 [站点 API Key](/services/apikey)。

## 创建并获取回答链接

`POST /question` 提交 `{"question":"如何接入 Userver？"}`。保留返回的 `uuid`，把 `answerUrl` 发给答题人。下面的示例先查询一次状态。

### Node

```ts
const question = await userver.question.create('如何接入 Userver？')
if (question.isf || !question.data) throw new Error(question.msg)
console.log(question.data.answerUrl)

const detail = await userver.question.get(question.data.uuid)
if (detail.isf || !detail.data) throw new Error(detail.msg)
console.log(detail.data.answer ?? "等待答复")


### Java

```java
Result<QuestionView> question = userver.question().create("如何接入 Userver？");
System.out.println(question.orThrow(UserverException::new).answerUrl());

Result<QuestionView> detail = userver.question().get(question.orThrow(UserverException::new).uuid());


## 读取或代为提交答复

`GET /question/{uuid}` 返回问题详情。未作答时 `answer` 和 `answeredTime` 为空，答题人提交后再次读取即可看到答案和时间。

如果答案由自己的系统采集，可以直接 `PUT /question/{uuid}/answer`，请求体为 `{"answer":"请从快速开始验证凭据。"}`。Node 调用 `userver.question.answer(uuid, answer)`，Java 调用 `userver.question().answer(uuid, answer)`。同一问题只能回答一次，遇到 `ALREADY_ANSWERED` 时重新读取详情。
