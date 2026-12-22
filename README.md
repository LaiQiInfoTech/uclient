# uclient

uclient 是 Userver 面向站点的 SDK。站点 API Key 与站点用户会话按各自的授权访问本站服务，例如 IPDeep 和 Karvl。平台 API Key 和酷安、知乎等私有账户操作由 [upclient](https://github.com/LaiQiInfoTech/upclient) 管理。四个站点 SDK 从同一个提交取用。

| 平台 | 包 | 说明 |
| --- | --- | --- |
| Node 服务端 | [`@laiqi/uclient`](uclient-node/README.md) | 站点凭据访问 `/apiw/w/{id}` |
| 浏览器与 UniApp | [`@laiqi/uclient-js`](uclient-js/README.md) | 站点用户会话 |
| Java | `dev.w0fv1:uclient-core` | DTO、Value Object、HTTP Client |
| Spring | `dev.w0fv1:uclient-spring` | `@UserverWebsiteUserAccessControl`、参数解析、站点缓存 |

## 从 GitHub 安装

包都在本仓库的子目录里：Node 侧用 pnpm 的 `&path:` 指定包目录，Java 侧用 Gradle 复合构建把本仓库当源码编译。`<commit>` 填完整 hash，git 依赖不跟随上游。

### Node 服务端

```bash
pnpm add "git+ssh://git@github.com:LaiQiInfoTech/uclient.git#<commit>&path:/uclient-node"
```

`dist/` 不入库，安装时由 `prepack` 构建，使用方需放行构建脚本：

```yaml
# pnpm-workspace.yaml
onlyBuiltDependencies:
  - "@laiqi/uclient"
```

### 浏览器与 UniApp

```bash
pnpm add "git+ssh://git@github.com:LaiQiInfoTech/uclient.git#<commit>&path:/uclient-js"
```

各入口直接指向 `src`，安装后无需构建。

### Java 与 Spring

以子模块放入消费项目：

```bash
git submodule add git@github.com:LaiQiInfoTech/uclient.git third_party/uclient
```

```kotlin
// settings.gradle.kts
includeBuild("third_party/uclient")
```

```kotlin
// build.gradle.kts
dependencies {
    implementation("dev.w0fv1:uclient-spring")
}
```

坐标的 `group` 与模块名由本仓库决定，Gradle 用源码构建替换同名模块，消费方无需声明版本。Java 版本与 Spring Boot BOM 见 [gradle.properties](gradle.properties)，需与消费方运行时一致。

## 构建

```bash
./gradlew build
```

Userver 主仓通过复合构建依赖本仓库，不重复编译其中任何模块。

Java 第三方服务操作：[Karvl](uclient-core/src/main/java/dev/w0fv1/uclient/operation/UserverKarvlOperation.java)、[IPDeep](uclient-core/src/main/java/dev/w0fv1/uclient/operation/UserverIpdeepOperation.java)。凭据隔离与 HTTP 契约验证：[UserverThirdPartyTest](uclient-core/src/test/java/dev/w0fv1/uclient/UserverThirdPartyTest.java)。

站点服务端请求使用 `Authorization: Bearer <站点 API Key>`。Java 服务端可用 `Userver.authenticate(authorization, role)` 验证网站用户令牌，复用 HTTP 参数解析器的签名、受众、有效期及角色校验。平台私有操作使用 [upclient](https://github.com/LaiQiInfoTech/upclient)。

站点 Key 管理入口为 [`Userver.keys()`](uclient-core/src/main/java/dev/w0fv1/uclient/operation/UserverApiKeyOperation.java)。使用平台 API Key 创建站点时，在 [`saveWebsite`](uclient-core/src/main/java/dev/w0fv1/uclient/client/UserverAdminApiClient.java) 提供站点拥有者的 `creatorAccessId`。

## 短链

站点通过 [`Userver.shortLinks()`](uclient-core/src/main/java/dev/w0fv1/uclient/operation/UserverShortLinkOperation.java) 创建短链，返回的 `shortUrl` 可直接送达用户。Node 入口见 [`shortLink`](uclient-node/src/resources/short-link.ts)。

```java
String shortUrl = userver.shortLinks().create("https://next.firco.cn/manage/magent?view=task&task=...").orThrow(UserverException::new).shortUrl();
```

## 站点 AI

Java 服务端通过当前站点凭据获取 OpenAI 兼容连接配置及算力用量。

```java
userver.ai().text().connection();
userver.ai().text().usage();
userver.ai().text().usageThisMonth();
userver.ai().text().usage(YearMonth.of(2026, 11));
```

连接返回 Base URL、站点 API Key 和可用模型名。用量查询返回当前可用算力余额、查询期间已消费算力、请求次数和各类 Token 数量。当月按照北京时间自然月计算。

统一生成 API 使用模型自己的输入参数，并返回生成状态、输出和实际算力消费。

```java
userver.ai().text().models();
userver.ai().image().models();
userver.ai().image().generate(new AiGenerationRequest("flux-pro", Map.of("prompt", "a cat")));
userver.ai().image().getGeneration(id);
userver.ai().image().cancelGeneration(id);
userver.ai().image().listen(completed -> handle(completed));
userver.ai().image().generate(new AiGenerationRequest("flux-pro", Map.of("prompt", "a cat"), true));
```

六种能力提供便捷调用，见 [UserverAiOperation](uclient-core/src/main/java/dev/w0fv1/uclient/operation/UserverAiOperation.java)。

## 二维码

Java 和 Spring 使用同一个 `Userver` 实例。图片地址可用于页面展示，PNG 字节可用于下载或写入文件。

```java
String imageUrl = userver.qrCodeUrl("https://next.firco.cn");
byte[] png = userver.generateQrCode("https://next.firco.cn");
```

可用 `QrCodeOptions` 选择样式和背景。浏览器与 UniApp 入口见 [uclient-js](uclient-js/README.md)，Node 入口见 [uclient-node](uclient-node/README.md)。
