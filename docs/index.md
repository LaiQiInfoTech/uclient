---
layout: home

hero:
  name: uclient
  text: Userver 站点接入 SDK
  tagline: 一个仓库，四个运行时：Node、浏览器与 UniApp、Java、Spring
  actions:
    - theme: brand
      text: 快速开始
      link: /getting-started
    - theme: alt
      text: 服务示例
      link: /services
    - theme: alt
      text: GitHub
      link: https://github.com/LaiQiInfoTech/uclient

features:
  - title: 一个仓库，四个运行时
    details: '@laiqi/uclient、@laiqi/uclient-js、cn.firco:uclient-core、cn.firco:uclient-spring 从同一提交取用。'
  - title: 完整的站点 API 覆盖
    details: 身份认证、API Key、文件、邮件、通知、主题与私聊、支付退款、钱包、AI、文章、问答、内容审核、RSS、Agent、短链、日志追踪、二维码与站点管理。
  - title: 一致的错误处理
    details: 统一 { code, msg, data, isf } 结果信封，保留业务错误码与异常链。
  - title: 浏览器登录与令牌校验
    details: 按站点隔离登录态、登录回调、跨端会话交接与本地 JWT 校验。
  - title: 业务消息与实时事件
    details: HTTP 回调、共享 WebSocket 自动重连、主题与 Agent 增量事件监听、审核与 AI 完成回调。
  - title: 可独立构建的 Java 模块
    details: 通过公开的 base 子模块提供共享结果类型，无需额外 Maven 制品。
---

## Introduction

uclient 是 Userver 面向接入站点的多运行时官方 SDK：网站服务端使用站点 API Key 调用账户、支付、AI、文件、消息和内容服务；浏览器使用站点用户登录态与 accessToken，不持有站点密钥。平台 API Key 与平台私有账户操作不在本仓库范围内。

## Packages

| 运行时 | 包 | 说明 |
| --- | --- | --- |
| Node 服务端 | `@laiqi/uclient` | 使用站点凭据访问 `/apiw/w/{id}`，提供 `Userver` 门面、结果处理、本地令牌校验与站点业务消息 |
| 浏览器与 UniApp | `@laiqi/uclient-js` | 站点用户登录态、带身份请求、文章阅读、设备身份、通知绑定、行为追踪、实时主题与二维码 |
| Java | `cn.firco:uclient-core` | DTO、Value Object、HTTP Client、JWT 校验与 `Userver` 门面 |
| Spring | `cn.firco:uclient-spring` | 自动配置、`@UserverWebsiteUserAccessControl`、站点缓存、回调接收与内容日志过滤 |

Node 包当前通过 GitHub 分发，未发布到 npm registry；Java 与 Spring 模块通过 Gradle 复合构建引入源码，未发布到 Maven 仓库。

## 从这里开始

- [快速开始](/getting-started)：站点准备、安装、Spring 配置、第一个请求、令牌校验与结果处理。
- [Node 服务端](/node)：`@laiqi/uclient` 配置、完整资源 API、回调与开发命令。
- [浏览器与 UniApp](/browser)：`@laiqi/uclient-js` 登录态、请求拦截、通知绑定、设备身份、实时主题与二维码。
- [服务示例](/services)：全部服务的 Node 与 Java 完整示例。
- [GitHub 仓库](https://github.com/LaiQiInfoTech/uclient)：源码、Issue、贡献指南与安全策略。
