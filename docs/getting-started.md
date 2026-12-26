# 快速开始

## 1. 准备站点凭据

1. 登录 Userver 控制台，选择订阅套餐并创建或开通站点。
2. 在站点控制台确认站点已开通所需服务，并创建站点 API Key。
3. 记录站点 ID、站点 UUID 与站点 API Key。站点 API Key 只配置在网站服务端，不写入浏览器代码。
4. 浏览器端通过 Userver 登录页完成站点用户登录，网站服务端校验获得的 accessToken。

## 2. 安装 SDK

### Node 服务端

```bash
pnpm add "git+https://github.com/LaiQiInfoTech/uclient.git#<commit>&path:/uclient-node"
```

`<commit>` 填写完整提交 hash，git 依赖不跟随上游分支。`dist/` 不入库，安装时通过 `prepack` 构建，使用方需放行构建脚本：

```yaml
# pnpm-workspace.yaml
onlyBuiltDependencies:
  - "@laiqi/uclient"
```

运行时要求 Node >= 26，包为 ESM，自带 TypeScript 类型，无运行时依赖。

### 浏览器与 UniApp

```bash
pnpm add "git+https://github.com/LaiQiInfoTech/uclient.git#<commit>&path:/uclient-js"
```

各入口直接指向 `src`，安装后无需构建。

### Java 与 Spring

以子模块或源码目录引入消费项目：

```bash
git submodule add https://github.com/LaiQiInfoTech/uclient.git third_party/uclient
git submodule update --init --recursive
```

```kotlin
// settings.gradle.kts
includeBuild("third_party/uclient")
```

```kotlin
// build.gradle.kts
dependencies {
    implementation("cn.firco:uclient-spring")
}
```

坐标为 `cn.firco:uclient-core` 与 `cn.firco:uclient-spring`，Gradle 用源码构建替换同名模块，消费方无需声明版本。Java 版本与 Spring Boot BOM 见 [gradle.properties](https://github.com/LaiQiInfoTech/uclient/blob/main/gradle.properties)，需与消费方运行时一致。

## 3. 发起第一个服务端请求

### Node

```ts
import { Userver } from '@laiqi/uclient'

const userver = new Userver({
  baseUrl: 'https://userver.example.com',
  website: {
    id: 123,
    uuid: process.env.USERVER_WEBSITE_UUID!,
    secret: process.env.USERVER_WEBSITE_SECRET!,
  },
})

const articles = await userver.article.list()
if (articles.isf) throw new Error(articles.msg)
console.log(articles.data)
```

### Java

```java
var config = UserverConfig.builder()
    .protocol("https")
    .baseUrl("userver.example.com")
    .websiteCredential(new UserverWebsiteCredential(123L, websiteUuid, websiteSecret))
    .userTokenSecret(userTokenSecret)
    .build();
var userver = new Userver(config);

var result = userver.article().list();
if (result.isFailed()) {
    throw new IllegalStateException(result.getMessage());
}
System.out.println(result.getData());
```

### Spring

```java
@Bean
Userver userver(
        UserverFactory factory,
        @Value("${userver.website.id}") long id,
        @Value("${userver.website.uuid}") String uuid,
        @Value("${userver.website.secret}") String secret,
        @Value("${userver.user-token-secret}") String userTokenSecret) {
    return factory.site(
            "demo",
            "/api/demo/userver",
            "/api/demo/userver/callback",
            new UserverWebsiteCredential(id, uuid, secret),
            userTokenSecret);
}
```

Spring 应用配置：

```yaml
userver:
  base-url: userver.example.com
cache:
  cache-names: userver.user-info, userver.response-attachment
```

## 4. 在浏览器中使用站点登录态

```ts
import { connectUserverAuth } from '@laiqi/uclient-js'

const client = await connectUserverAuth({
  site: 'demo',
  appBasePath: '/m',
  baseUrl: 'https://userver.example.com',
  loginPage: '/page/account/login',
  afterLogin: '/m/#/?view=me',
})

const response = await client.auth.fetch('/api/wallet')
const wallet = await response.json()
```

浏览器端登录态按站点隔离保存，accessToken 只保存在网站域的 `userver:{websiteId}:access_token`。

## 5. 校验站点用户令牌

Node 服务端：

```ts
import { verifyAccessToken, authorizeAccess, userverTokenAudience, Role } from '@laiqi/uclient'

const auth = verifyAccessToken(token, {
  secret: websiteUserTokenSecret,
  audience: userverTokenAudience(websiteUuid),
})
if (authorizeAccess(auth, Role.USER) !== 'PASS') throw new Error('unauthorized')
```

Java 服务端：

```java
AccessAuth auth = userver.authenticate("Bearer " + accessToken, Role.USER);
Result<UserverUserInfo> user = userver.getUserInfo(auth);
```

Spring 控制器：

```java
@GetMapping("/api/me")
public UserverUserInfo me(
        @UserverWebsiteUserAccessControl(site = "demo", role = Role.USER) AccessAuth auth) {
    return userver.getUserInfo(auth).orThrow(UserverException::new);
}
```

## 结果与错误

Node 与 Java 的站点请求统一返回 Userver 结果信封：

```ts
interface Result<T> {
  code: string
  msg: string
  data: T | null
  isf: boolean
}
```

`isf === false` 表示成功；`isf === true` 表示业务或传输失败，并保留 Userver 错误码。Node 的网络、超时和中断错误使用 `HTTP_ERROR`，非信封响应使用 `INVALID_RESPONSE`。Java 操作返回 `Result<T>`，HTTP 层使用 `IResponse<T>` 承接 JSON 信封。错误日志保留，向用户展示时转换为业务提示。